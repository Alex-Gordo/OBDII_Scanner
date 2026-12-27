#include "engine_core.h"

#include <cmath>
#include <cstdint>
#include <cstdio>
#include <cstdlib>
#include <vector>

static float demoRpm(float t) {
    if (t < 1.4f) return 0.f;
    if (t < 2.6f) return 900.f;
    if (t < 6.4f) return 900.f + (t - 2.6f) / 3.8f * 5500.f;
    if (t < 7.6f) return 6400.f;
    if (t < 10.4f) return 6400.f - (t - 7.6f) / 2.8f * 5200.f;
    return 1100.f;
}

static void writeWav(const char* path, const std::vector<int16_t>& pcm, int rate) {
    FILE* f = std::fopen(path, "wb");
    if (!f) return;
    const uint32_t dataBytes = static_cast<uint32_t>(pcm.size() * 2);
    auto u32 = [&](uint32_t v) { std::fwrite(&v, 4, 1, f); };
    auto u16 = [&](uint16_t v) { std::fwrite(&v, 2, 1, f); };
    std::fwrite("RIFF", 1, 4, f); u32(36 + dataBytes); std::fwrite("WAVE", 1, 4, f);
    std::fwrite("fmt ", 1, 4, f); u32(16); u16(1); u16(2); u32(static_cast<uint32_t>(rate));
    u32(static_cast<uint32_t>(rate * 4)); u16(4); u16(16);
    std::fwrite("data", 1, 4, f); u32(dataBytes);
    std::fwrite(pcm.data(), 2, pcm.size(), f);
    std::fclose(f);
}

int main(int argc, char** argv) {
    const char* path = argc > 1 ? argv[1] : "firing-order-demo.wav";
    const float seconds = argc > 2 ? std::strtof(argv[2], nullptr) : 12.f;
    const int engine = argc > 3 ? std::atoi(argv[3]) : fo_default_engine();
    const int rate = fo_output_rate();
    void* core = fo_create(engine);
    if (!core) return 2;
    const int frames = static_cast<int>(seconds * rate);
    std::vector<int16_t> pcm(static_cast<size_t>(frames) * 2);
    const int block = 256;
    std::vector<float> buf(static_cast<size_t>(block) * 2);
    int written = 0;
    while (written < frames) {
        const int n = std::min(block, frames - written);
        const float t = written / static_cast<float>(rate);
        const float rpm = demoRpm(t);
        const float load = rpm < 400.f ? 0.05f : (t >= 7.6f ? 0.08f : 0.25f + (rpm / 8000.f) * 0.7f);
        fo_set_target(core, rpm, load, 0.9f, rpm >= 400.f ? 1 : 0, 0, 40.f);
        fo_render(core, buf.data(), n);
        for (int i = 0; i < n * 2; ++i) {
            float x = buf[static_cast<size_t>(i)];
            if (x > 1.f) x = 1.f;
            if (x < -1.f) x = -1.f;
            pcm[static_cast<size_t>(written) * 2 + static_cast<size_t>(i)] =
                static_cast<int16_t>(std::lrint(x * 32767.f));
        }
        written += n;
    }
    fo_destroy(core);
    writeWav(path, pcm, rate);
    std::printf("%s\n", path);
    return 0;
}
