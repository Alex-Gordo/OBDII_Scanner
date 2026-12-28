// Desktop check of the LFA-style V10. Not part of the app. From this folder:
//   g++ -std=c++17 -O2 -I. host_lfa_check.cpp engine_core.cpp -o /tmp/lfa_check && /tmp/lfa_check
//
// Compares its harmonics at full throttle, as the revs climb, with those measured in a recording of a real LFA. The numbers
// in brackets are the recording's. Only these numbers are kept here, not the recording.

#include "engine_core.h"

#include <algorithm>
#include <cmath>
#include <cstdio>
#include <vector>

namespace {

constexpr int kBlock = 480;
constexpr int kWarmUp = 100;  // A cold exhaust sounds different.

struct Sound {
    std::vector<float> mono;
    std::vector<double> turns;
    double peak = 0;
};

/** Full throttle while the revs climb through [rpm], so one resonance does not decide the result. */
Sound pull(void* core, float rpm, float volume) {
    Sound s;
    std::vector<float> block(kBlock * 2);
    double turns = 0;
    for (int i = 0; i < 200; ++i) {
        const float now = rpm + 5.f * static_cast<float>(std::max(i, kWarmUp) - kWarmUp - 50);
        fo_set_target(core, now, 1.f, volume, 1, 0, 1.f);
        fo_render(core, block.data(), kBlock);
        if (i < kWarmUp) continue;
        for (int k = 0; k < kBlock; ++k) {
            turns += now / 60 / fo_output_rate();
            s.turns.push_back(turns);
            s.mono.push_back(0.5f * (block[2 * k] + block[2 * k + 1]));
        }
        for (float v : block) s.peak = std::max(s.peak, std::fabs(static_cast<double>(v)));
    }
    return s;
}

/** Energy in one order of engine speed, in pieces of a fifth of a second. */
double energy(const Sound& s, double order) {
    const size_t piece = fo_output_rate() / 5;
    double sum = 0;
    for (size_t from = 0; from + piece <= s.mono.size(); from += piece / 2) {
        double re = 0, im = 0;
        for (size_t i = 0; i < piece; ++i) {
            const double w = 0.5 - 0.5 * std::cos(2 * M_PI * i / piece), a = 2 * M_PI * order * s.turns[from + i];
            re += w * s.mono[from + i] * std::cos(a);
            im += w * s.mono[from + i] * std::sin(a);
        }
        sum += re * re + im * im;
    }
    return sum;
}

/** Harmonics of a recorded LFA pulling hard, in dB of the whole sound: orders 5 and 10, and what lies between. */
struct Heard {
    float rpm;
    double fifth, tenth, between;
};
constexpr Heard kHeard[] = {
    {5'500.f, -1.6, -7.7, -13.8}, {6'000.f, -1.8, -7.8, -13.2}, {6'500.f, -1.8, -7.7, -12.6},
    {7'000.f, -1.5, -8.2, -14.3}, {7'500.f, -1.5, -8.7, -12.2},
};

}  // namespace

int main() {
    void* core = fo_create(fo_default_engine());
    bool ok = true;
    for (const Heard& h : kHeard) {
        const Sound s = pull(core, h.rpm, 0.55f);
        double all = 0, between = 0;
        for (double order = 2.5; order <= 26; order += 0.5) {
            const double part = energy(s, order);
            all += part;
            if (order > 3 && order < 10 && order != 5) between += part;
        }
        const auto db = [all](double part) { return 10 * std::log10(part / all); };
        const double fifth = db(energy(s, 5)), tenth = db(energy(s, 10));
        const double peak = pull(core, h.rpm, 1.f).peak;
        const bool good = std::fabs(fifth - h.fifth) < 3 && std::fabs(tenth - h.tenth) < 5 &&
                          std::fabs(db(between) - h.between) < 6 && peak <= 1.0;
        std::printf("%5.0f rpm  order 5 %5.1f (%5.1f)  order 10 %5.1f (%5.1f)  between %5.1f (%5.1f)  peak %.2f  %s\n", h.rpm,
                    fifth, h.fifth, tenth, h.tenth, db(between), h.between, peak, good ? "ok" : "FAIL");
        ok = ok && good;
    }
    fo_destroy(core);
    return ok ? 0 : 1;
}
