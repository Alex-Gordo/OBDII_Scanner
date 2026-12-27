#include "engine_core.h"

#define FIRING_ORDER_NO_APP
#include "third_party/firing-order/firing-order.cpp"

#include <algorithm>
#include <atomic>
#include <cmath>
#include <mutex>
#include <string>
#include <vector>

namespace {

constexpr int kHoldFrames = 48;
// The outside microphone is louder. This keeps full throttle under the limiter.
constexpr float kOutsideMicTrim = 0.76f;
// The exhaust barks when the spark is cut at high revs. Keep that from jumping out of the speakers.
constexpr float kShiftGain = 0.55f;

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
    // Targets are atomics, so setting them never makes the audio thread skip a buffer.
    std::atomic<float> rpm{0.f};
    std::atomic<float> load{0.2f};
    std::atomic<float> volume{0.55f};
    std::atomic<float> slewMs{40.f};
    std::atomic<bool> audible{false};
    std::atomic<bool> cut{false};
    std::atomic<bool> gearIn{false};
    float slewedRpm = 0;
    float gate = 0;

    explicit Core(int index) {
        // The car around the listener is already a cabin. The Cabin microphone filters
        // the sound a second time and leaves almost nothing above 1 kHz.
        studio.mic = static_cast<int>(Mic::Outside);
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

float fo_engine_idle(int index) {
    return static_cast<float>(specs()[static_cast<size_t>(clampEngine(index))].idle);
}

float fo_engine_redline(int index) {
    return static_cast<float>(specs()[static_cast<size_t>(clampEngine(index))].redline);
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

void fo_set_target(void* handle, float rpm, float load, float volume, int audible, int cut, float slewMs) {
    auto* core = static_cast<Core*>(handle);
    if (!core) return;
    core->rpm = std::isfinite(rpm) ? std::min(20'000.f, std::max(0.f, rpm)) : 0.f;
    core->load = std::isfinite(load) ? std::min(1.f, std::max(0.f, load)) : 0.f;
    core->volume = std::isfinite(volume) ? std::min(1.f, std::max(0.f, volume)) : 0.f;
    core->slewMs = std::isfinite(slewMs) ? std::min(500.f, std::max(1.f, slewMs)) : 40.f;
    core->audible = audible != 0;
    core->cut = cut != 0;
}

void fo_gear_in(void* handle) {
    if (auto* core = static_cast<Core*>(handle)) core->gearIn = true;
}

void fo_render(void* handle, float* stereo, int frames) {
    auto* core = static_cast<Core*>(handle);
    if (!core || !stereo || frames <= 0) return;
    // Only an engine change holds this lock, and it starts the new engine from silence anyway.
    std::unique_lock<std::mutex> lock(core->mu, std::try_to_lock);
    if (!lock.owns_lock() || !core->engine) {
        std::fill(stereo, stereo + frames * 2, 0.f);
        return;
    }
    const bool audible = core->audible;
    const bool cut = core->cut;
    const float target = audible ? core->rpm.load() : 0.f;
    const float load = core->load;
    const float slewMs = core->slewMs;
    core->studio.volume = core->volume * kOutsideMicTrim;
    if (core->gearIn.exchange(false)) core->engine->click();
    // hold() fixes the speed until the next call. Short blocks keep a large device buffer from stepping the pitch.
    for (int done = 0; done < frames;) {
        const int n = std::min(kHoldFrames, frames - done);
        const float slew = 1.f - std::exp(-static_cast<float>(n) / (slewMs * 0.001f * RATE));
        core->slewedRpm += (target - core->slewedRpm) * slew;
        const bool on = audible && core->slewedRpm >= 400.f;
        core->engine->hold(core->slewedRpm, on ? load : 0.0, cut, on);
        float* out = stereo + done * 2;
        core->studio.render(*core->engine, out, n);
        const float want = !on ? 0.f : cut ? kShiftGain : 1.f;
        for (int i = 0; i < n; ++i) {
            core->gate += (want - core->gate) * 0.0025f;
            out[2 * i] *= core->gate;
            out[2 * i + 1] *= core->gate;
        }
        done += n;
    }
}
