#include "oboe_player.h"

#include "engine_core.h"

#include <oboe/Oboe.h>

#include <android/log.h>

#include <algorithm>
#include <atomic>
#include <chrono>
#include <memory>
#include <mutex>
#include <vector>

#define LOGI(...) __android_log_print(ANDROID_LOG_INFO, "EngineSound", __VA_ARGS__)

namespace {

constexpr int64_t kRestartBackoffNs = 750'000'000;

class EngineCallback : public oboe::AudioStreamDataCallback, public oboe::AudioStreamErrorCallback {
public:
    oboe::DataCallbackResult onAudioReady(oboe::AudioStream* stream, void* audioData, int32_t numFrames) override {
        thread_local bool denormalsFlushed = false;
        if (!denormalsFlushed) {
            fo_flush_denormals();
            denormalsFlushed = true;
        }
        auto* out = static_cast<float*>(audioData);
        void* core = core_.load();
        const int channels = stream->getChannelCount();
        if (!core) {
            std::fill(out, out + numFrames * channels, 0.f);
            return oboe::DataCallbackResult::Continue;
        }
        if (channels == 2) {
            fo_render(core, out, numFrames);
        } else {
            const int chunk = scratchFrames();
            int done = 0;
            while (done < numFrames) {
                const int n = std::min(chunk, numFrames - done);
                fo_render(core, scratch_.data(), n);
                for (int i = 0; i < n; ++i) {
                    const float mono = 0.5f * (scratch_[static_cast<size_t>(i) * 2] + scratch_[static_cast<size_t>(i) * 2 + 1]);
                    for (int c = 0; c < channels; ++c) out[(done + i) * channels + c] = mono;
                }
                done += n;
            }
        }
        return oboe::DataCallbackResult::Continue;
    }

    void onErrorAfterClose(oboe::AudioStream* /*stream*/, oboe::Result error) override {
        LOGI("stream closed: %s", oboe::convertToText(error));
        restart_.store(true);
    }

    void prepareScratch(int32_t frames) {
        const int32_t capacity = frames > 0 ? frames : 2048;
        scratch_.assign(static_cast<size_t>(capacity) * 2, 0.f);
    }

    int scratchFrames() const {
        const int frames = static_cast<int>(scratch_.size() / 2);
        return frames > 0 ? frames : 1;
    }

    std::atomic<void*> core_{nullptr};
    std::atomic<bool> restart_{false};
    std::vector<float> scratch_;
};

std::mutex gLock;
EngineCallback gCallback;
std::shared_ptr<oboe::AudioStream> gStream;
int gEngine = 0;
std::atomic<float> gRpm{0.f};
std::atomic<float> gLoad{0.2f};
std::atomic<float> gVolume{0.55f};
std::atomic<int> gAudible{0};
std::atomic<float> gSlewMs{40.f};
std::atomic<bool> gWantedRunning{false};
std::atomic<int64_t> gLastRestartNs{0};

int64_t nowNs() {
    return std::chrono::duration_cast<std::chrono::nanoseconds>(
               std::chrono::steady_clock::now().time_since_epoch())
        .count();
}

bool openStreamLocked() {
    oboe::AudioStreamBuilder builder;
    builder.setDirection(oboe::Direction::Output)
        ->setPerformanceMode(oboe::PerformanceMode::LowLatency)
        ->setSharingMode(oboe::SharingMode::Shared)
        ->setFormat(oboe::AudioFormat::Float)
        ->setChannelCount(2)
        ->setSampleRate(fo_output_rate())
        ->setSampleRateConversionQuality(oboe::SampleRateConversionQuality::Medium)
        ->setUsage(oboe::Usage::Media)
        ->setContentType(oboe::ContentType::Music)
        ->setDataCallback(&gCallback)
        ->setErrorCallback(&gCallback);
    std::shared_ptr<oboe::AudioStream> stream;
    oboe::Result result = builder.openStream(stream);
    if (result != oboe::Result::OK) {
        builder.setPerformanceMode(oboe::PerformanceMode::None);
        builder.setSampleRate(fo_output_rate());
        builder.setSampleRateConversionQuality(oboe::SampleRateConversionQuality::Medium);
        result = builder.openStream(stream);
    }
    if (result != oboe::Result::OK) {
        LOGI("open failed: %s", oboe::convertToText(result));
        return false;
    }
    if (stream->getSampleRate() != fo_output_rate()) {
        LOGI("stream rate %d does not match sim rate %d", stream->getSampleRate(), fo_output_rate());
        stream->close();
        return false;
    }
    gCallback.prepareScratch(stream->getBufferCapacityInFrames());
    result = stream->requestStart();
    if (result != oboe::Result::OK) {
        stream->close();
        return false;
    }
    gStream = stream;
    LOGI("opened rate %d channels %d api %s", stream->getSampleRate(), stream->getChannelCount(),
         stream->getAudioApi() == oboe::AudioApi::AAudio ? "AAudio" : "OpenSL");
    return true;
}

}  // namespace

bool oboe_start(int engineIndex) {
    std::lock_guard<std::mutex> lock(gLock);
    gEngine = engineIndex;
    gWantedRunning.store(true);
    gCallback.restart_.store(false);
    if (gStream) return true;
    void* core = fo_create(engineIndex);
    if (!core) {
        gWantedRunning.store(false);
        return false;
    }
    fo_set_target(core, gRpm.load(), gLoad.load(), gVolume.load(), gAudible.load(), 0, gSlewMs.load());
    gCallback.core_.store(core);
    if (!openStreamLocked()) {
        gCallback.core_.store(nullptr);
        fo_destroy(core);
        gWantedRunning.store(false);
        return false;
    }
    return true;
}

void oboe_stop() {
    std::lock_guard<std::mutex> lock(gLock);
    gWantedRunning.store(false);
    gCallback.restart_.store(false);
    if (gStream) {
        gStream->requestStop();
        gStream->close();
        gStream.reset();
    }
    void* core = gCallback.core_.exchange(nullptr);
    if (core) fo_destroy(core);
}

void oboe_set_engine(int engineIndex) {
    std::lock_guard<std::mutex> lock(gLock);
    gEngine = engineIndex;
    void* core = gCallback.core_.load();
    if (core) fo_set_engine(core, engineIndex);
}

void oboe_set_target(float rpm, float load, float volume, int audible, int cut, float slewMs) {
    gRpm.store(rpm);
    gLoad.store(load);
    gVolume.store(volume);
    gAudible.store(audible);
    gSlewMs.store(slewMs);
    std::lock_guard<std::mutex> lock(gLock);
    void* core = gCallback.core_.load();
    if (core) fo_set_target(core, rpm, load, volume, audible, cut, slewMs);
    if (!gWantedRunning.load() || !gCallback.restart_.load()) return;
    const int64_t now = nowNs();
    const int64_t last = gLastRestartNs.load();
    if (last != 0 && now - last < kRestartBackoffNs) return;
    gLastRestartNs.store(now);
    gCallback.restart_.store(false);
    if (gStream) {
        gStream->requestStop();
        gStream->close();
        gStream.reset();
    }
    if (!gWantedRunning.load()) return;
    if (!openStreamLocked()) gCallback.restart_.store(true);
}

void oboe_gear_in() {
    std::lock_guard<std::mutex> lock(gLock);
    fo_gear_in(gCallback.core_.load());
}

float oboe_latency_ms() {
    std::shared_ptr<oboe::AudioStream> stream;
    {
        std::lock_guard<std::mutex> lock(gLock);
        stream = gStream;
    }
    if (!stream) return 0.f;
    auto latency = stream->calculateLatencyMillis();
    if (latency) return static_cast<float>(latency.value());
    oboe::FrameTimestamp stamp;
    auto ts = stream->getTimestamp(CLOCK_MONOTONIC);
    if (!ts) return 0.f;
    stamp = ts.value();
    const int64_t framesWritten = stream->getFramesWritten();
    const int64_t pending = framesWritten - stamp.position;
    const int32_t rate = stream->getSampleRate();
    if (rate <= 0 || pending <= 0) return 0.f;
    return static_cast<float>(pending) * 1000.f / static_cast<float>(rate);
}

bool oboe_running() {
    std::lock_guard<std::mutex> lock(gLock);
    return gStream != nullptr;
}
