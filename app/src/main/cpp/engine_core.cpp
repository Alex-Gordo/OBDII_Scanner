#include "engine_core.h"

#define FIRING_ORDER_NO_APP
#include "third_party/firing-order/firing-order.cpp"

#include <algorithm>
#include <cmath>
#include <mutex>
#include <string>
#include <vector>

namespace {

std::vector<EngineSpec>& specs() {
    static std::vector<EngineSpec> list = makeEngines();
    return list;
}

int clampEngine(int index) {
    const int n = static_cast<int>(specs().size());
    if (n <= 0) return 0;
    if (index < 0) return 0;
    if (index >= n) return n - 1;
    return index;
}

struct Core {
    std::mutex mu;
    int engineIndex = 0;
    Engine* engine = nullptr;
    Studio studio;
    float rpm = 0;
    float load = 0.2f;
    float volume = 0.55f;
    bool audible = false;
    float slewedRpm = 0;
    float gate = 0;

    explicit Core(int index) {
        studio.mic = static_cast<int>(Mic::Cabin);
        studio.volume = 1.0;
        rebuild(index);
    }

    ~Core() { delete engine; }

    void rebuild(int index) {
        engineIndex = clampEngine(index);
        delete engine;
        engine = new Engine(specs()[static_cast<size_t>(engineIndex)]);
        engine->warmStart();
        studio.forget();
        slewedRpm = 0;
    }
};

}  // namespace

int fo_engine_count(void) { return static_cast<int>(specs().size()); }

const char* fo_engine_name(int index) {
    static thread_local std::string name;
    name = specs()[static_cast<size_t>(clampEngine(index))].name;
    return name.c_str();
}

int fo_default_engine(void) {
    auto& list = specs();
    for (int i = 0; i < static_cast<int>(list.size()); ++i) {
        if (list[static_cast<size_t>(i)].name == "Exotic V10") return i;
    }
    return 0;
}

int fo_output_rate(void) { return RATE; }

void fo_flush_denormals(void) { flushDenormals(); }

void* fo_create(int engineIndex) {
    flushDenormals();
    return new Core(engineIndex);
}

void fo_destroy(void* handle) { delete static_cast<Core*>(handle); }

void fo_set_engine(void* handle, int engineIndex) {
    auto* core = static_cast<Core*>(handle);
    if (!core) return;
    const int nextIndex = clampEngine(engineIndex);
    {
        std::lock_guard<std::mutex> lock(core->mu);
        if (nextIndex == core->engineIndex && core->engine) return;
    }
    auto* next = new Engine(specs()[static_cast<size_t>(nextIndex)]);
    next->warmStart();
    Engine* previous = nullptr;
    {
        std::lock_guard<std::mutex> lock(core->mu);
        previous = core->engine;
        core->engine = next;
        core->engineIndex = nextIndex;
        core->studio.forget();
        core->slewedRpm = 0;
    }
    delete previous;
}

void fo_set_target(void* handle, float rpm, float load, float volume, int audible) {
    auto* core = static_cast<Core*>(handle);
    if (!core) return;
    const float safeRpm = std::isfinite(rpm) ? std::min(12'000.f, std::max(0.f, rpm)) : 0.f;
    const float safeLoad = std::isfinite(load) ? std::min(1.f, std::max(0.f, load)) : 0.f;
    const float safeVolume = std::isfinite(volume) ? std::min(1.f, std::max(0.f, volume)) : 0.f;
    std::lock_guard<std::mutex> lock(core->mu);
    core->rpm = safeRpm;
    core->load = safeLoad;
    core->volume = safeVolume;
    core->audible = audible != 0;
}

void fo_render(void* handle, float* stereo, int frames) {
    auto* core = static_cast<Core*>(handle);
    if (!core || !stereo || frames <= 0) return;
    std::unique_lock<std::mutex> lock(core->mu, std::try_to_lock);
    if (!lock.owns_lock() || !core->engine) {
        std::fill(stereo, stereo + frames * 2, 0.f);
        return;
    }
    const float target = core->audible ? core->rpm : 0.f;
    // About 40 ms to follow a tach step, so a Bluetooth lead does not zipper.
    const float slew = 1.f - std::exp(-static_cast<float>(frames) / (0.040f * RATE));
    core->slewedRpm += (target - core->slewedRpm) * slew;
    const bool on = core->audible && core->slewedRpm >= 400.f;
    core->engine->hold(core->slewedRpm, on ? core->load : 0.0, false, on);
    core->studio.volume = core->volume;
    core->studio.render(*core->engine, stereo, frames);
    const float want = on ? 1.f : 0.f;
    for (int i = 0; i < frames; ++i) {
        core->gate += (want - core->gate) * 0.0025f;
        stereo[2 * i] *= core->gate;
        stereo[2 * i + 1] *= core->gate;
    }
}
