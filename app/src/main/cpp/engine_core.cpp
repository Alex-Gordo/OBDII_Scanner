#include "engine_core.h"

#include "engine_state.h"

#include <string>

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
        core->renderBlock(stereo + done * 2, n, target, load, slewMs, audible, cut);
        done += n;
    }
}
