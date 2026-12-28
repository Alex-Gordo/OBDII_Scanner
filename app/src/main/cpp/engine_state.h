#pragma once

// Internal to engine_core.cpp. The simulation is a single source file, so it is
// compiled into this one translation unit.

#define FIRING_ORDER_NO_APP
#include "third_party/firing-order/firing-order.cpp"

#include "lfa_engine.h"
#include "lfa_voice.h"

#include <algorithm>
#include <atomic>
#include <cmath>
#include <mutex>
#include <vector>

namespace {

constexpr int kHoldFrames = 48;
// The outside microphone is louder. This keeps full throttle under the limiter.
constexpr float kOutsideMicTrim = 0.76f;
// A recorded LFA falls about 12 dB between gears. Without this the unburnt fuel would bark there instead.
constexpr float kShiftGain = 0.25f;

std::vector<EngineSpec>& specs() {
    // Added at the end, because the app saves the chosen engine by its place in this list.
    static std::vector<EngineSpec> list = [] {
        auto all = makeEngines();
        all.push_back(lfaEngine());
        return all;
    }();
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
    LfaVoice lfa;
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

    void renderBlock(float* out, int n, float target, float load, float slewMs, bool playing, bool sparkCut) {
        slewedRpm += (target - slewedRpm) * (1.f - std::exp(-static_cast<float>(n) / (slewMs * 0.001f * RATE)));
        const bool on = playing && slewedRpm >= 400.f;
        engine->hold(slewedRpm, on ? load : 0.0, sparkCut, on);
        studio.render(*engine, out, n);
        if (engine->spec.name == kLfaName) lfa.process(out, n, slewedRpm);
        const float want = !on ? 0.f : sparkCut ? kShiftGain : 1.f;
        for (int i = 0; i < n; ++i) {
            gate += (want - gate) * 0.0025f;
            out[2 * i] *= gate;
            out[2 * i + 1] *= gate;
        }
    }
};

}  // namespace
