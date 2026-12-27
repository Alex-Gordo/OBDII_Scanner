#include "engine_core.h"

#include <chrono>
#include <cmath>
#include <cstdio>
#include <cstdlib>
#include <vector>

int main(int argc, char** argv) {
    const int engine = argc > 1 ? std::atoi(argv[1]) : fo_default_engine();
    const int seconds = argc > 2 ? std::atoi(argv[2]) : 4;
    const int rate = fo_output_rate();
    auto t0 = std::chrono::steady_clock::now();
    void* core = fo_create(engine);
    auto t1 = std::chrono::steady_clock::now();
    if (!core) return 2;
    const int block = 256;
    std::vector<float> buf(static_cast<size_t>(block) * 2);
    const int frames = seconds * rate;
    double peak = 0;
    auto t2 = std::chrono::steady_clock::now();
    for (int i = 0; i < frames; i += block) {
        const float t = i / static_cast<float>(rate);
        const float rpm = 900.f + t * 900.f;
        fo_set_target(core, rpm, 0.55f, 0.8f, 1, 0, 40.f);
        fo_render(core, buf.data(), block);
        for (float x : buf) peak = std::max(peak, std::fabs(static_cast<double>(x)));
    }
    auto t3 = std::chrono::steady_clock::now();
    fo_destroy(core);
    auto ms = [](auto a, auto b) {
        return std::chrono::duration<double, std::milli>(b - a).count();
    };
    const double audioMs = seconds * 1000.0;
    const double renderMs = ms(t2, t3);
    std::printf("engine %s\nrate %d\ncreate_ms %.1f\nrender_ms %.1f\naudio_ms %.1f\nrealtime_factor %.3f\ncpu_percent %.1f\npeak %.3f\n",
                fo_engine_name(engine), rate, ms(t0, t1), renderMs, audioMs,
                audioMs / renderMs, 100.0 * renderMs / audioMs, peak);
    return peak > 0.01 ? 0 : 3;
}
