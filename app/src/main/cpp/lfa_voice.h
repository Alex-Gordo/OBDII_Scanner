#pragma once

// Included by engine_state.h after the simulation.

namespace {

/**
 * What the simulation leaves out of an LFA: the silencer valve, which opens at about 3,000 rpm and
 * lets the exhaust past the damping chambers, and the intake duct tuned to 500 Hz.
 */
class LfaVoice {
public:
    LfaVoice() {
        for (int side = 0; side < 2; ++side) {
            damper_[side].lowpass(900, 0.7, RATE);
            duct_[side].bandpass(500, 1.0, RATE);
        }
    }

    void process(float* stereo, int frames, float rpm) {
        const double target = smooth01((rpm - 2700.0) / 700.0);
        for (int i = 0; i < 2 * frames; ++i) {
            // About 30 ms, so the valve swings open instead of clicking.
            if (i % 2 == 0) open_ += (target - open_) / (0.03 * RATE);
            const int side = i % 2;
            const double x = stereo[i];
            const double damped = 0.72 * damper_[side].run(x);
            const double free = 0.88 * (x + 0.355 * duct_[side].run(x));
            stereo[i] = static_cast<float>(damped + (free - damped) * open_);
        }
    }

private:
    Biquad damper_[2], duct_[2];
    double open_ = 0;
};

}  // namespace
