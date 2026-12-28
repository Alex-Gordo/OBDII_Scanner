// Desktop check of the LFA-style V10. Not part of the app. From this folder:
//   g++ -std=c++17 -O2 -I. host_lfa_check.cpp engine_core.cpp -o /tmp/lfa_check && /tmp/lfa_check
//
// Lexus says it built the LFA's sound on the first three harmonics of the firing note, which for a
// V10 are orders 5, 10 and 15 of engine speed. The check fails if they fade, if the
// growl of a single bank comes through, if the level sags as the revs climb, or if it clips.

#include "engine_core.h"

#include <algorithm>
#include <cmath>
#include <cstdio>
#include <vector>

namespace {

constexpr int kBlock = 480;

struct Sound {
    std::vector<float> mono;
    double rms = 0, peak = 0;
};

Sound hold(void* core, float rpm, float volume) {
    Sound s;
    std::vector<float> block(kBlock * 2);
    for (int i = 0; i < 180; ++i) {
        fo_set_target(core, rpm, 1.f, volume, 1, 0, 12.f);
        fo_render(core, block.data(), kBlock);
        if (i < 80) continue;
        for (int k = 0; k < kBlock; ++k) s.mono.push_back(0.5f * (block[2 * k] + block[2 * k + 1]));
        for (float v : block) s.peak = std::max(s.peak, std::fabs(static_cast<double>(v)));
    }
    for (float v : s.mono) s.rms += v * v;
    s.rms = std::sqrt(s.rms / s.mono.size());
    return s;
}

/** Share of the sound's energy in one order of engine speed. */
double share(const Sound& s, double rpm, double order) {
    const double w = 2 * M_PI * order * rpm / 60 / fo_output_rate(), n = s.mono.size();
    double re = 0, im = 0;
    for (size_t i = 0; i < s.mono.size(); ++i) {
        re += s.mono[i] * std::cos(w * i);
        im += s.mono[i] * std::sin(w * i);
    }
    return 2 * (re * re + im * im) / (n * n * s.rms * s.rms);
}

}  // namespace

int main() {
    void* core = fo_create(fo_default_engine());
    bool ok = true;
    double quieter = 0;
    for (float rpm : {2'000.f, 3'500.f, 5'000.f, 6'500.f, 8'000.f, 8'700.f}) {
        const Sound s = hold(core, rpm, 0.55f);
        const double firing = share(s, rpm, 5) + share(s, rpm, 10) + share(s, rpm, 15);
        const double bank = share(s, rpm, 2.5) + share(s, rpm, 7.5);
        const double peak = hold(core, rpm, 1.f).peak;
        const bool good = firing > 0.4 && bank < 0.05 && peak <= 1.0 && s.rms > quieter;
        std::printf("%5.0f rpm  firing %.2f  bank %.3f  level %.3f  peak %.2f  %s\n", rpm, firing, bank, s.rms, peak, good ? "ok" : "FAIL");
        ok = ok && good;
        quieter = s.rms * 0.85;  // Louder with revs, give or take a resonance.
    }
    fo_destroy(core);
    return ok ? 0 : 1;
}
