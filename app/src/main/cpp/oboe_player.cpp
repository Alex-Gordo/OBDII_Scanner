#include "oboe_player.h"

#include "engine_core.h"

#include <oboe/Oboe.h>

#include <android/log.h>

#include <algorithm>
#include <atomic>
#include <memory>
#include <mutex>
#include <vector>

#define LOGI(...) __android_log_print(ANDROID_LOG_INFO, "EngineSound", __VA_ARGS__)

namespace {

class EngineCallback : public oboe::AudioStreamDataCallback, public oboe::AudioStreamErrorCallback {
public:
    oboe::DataCallbackResult onAudioReady(oboe::AudioStream* stream, void* audioData, int32_t numFrames) override {
        auto* out = static_cast<float*>(audioData);
        void* core = core_.load();
        if (!core) {
            const int channels = stream->getChannelCount();
            std::fill(out, out + numFrames * channels, 0.f);
            return oboe::DataCallbackResult::Continue;
        }
        if (stream->getChannelCount() == 2) {
            fo_render(core, out, numFrames);
        } else {
            scratch_.resize(static_cast<size_t>(numFrames) * 2);
            fo_render(core, scratch_.data(), numFrames);
            const int channels = stream->getChannelCount();
            for (int i = 0; i < numFrames; ++i) {
                const float mono = 0.5f * (scratch_[static_cast<size_t>(i) * 2] + scratch_[static_cast<size_t>(i) * 2 + 1]);
                for (int c = 0; c < channels; ++c) out[i * channels + c] = mono;
            }
        }
        return oboe::DataCallbackResult::Continue;
    }

    void onErrorAfterClose(oboe::AudioStream* /*stream*/, oboe::Result error) override {
        LOGI("stream closed: %s", oboe::convertToText(error));
        restart_.store(true);
    }

    std::atomic<void*> core_{nullptr};
    std::atomic<bool> restart_{false};
    std::vector<float> scratch_;
};

std::mutex gLock;
EngineCallback gCallback;
std::shared_ptr<oboe::AudioStream> gStream;
int gEngine = 0;
float gRpm = 0;
float gLoad = 0.2f;
float gVolume = 0.55f;
int gAudible = 0;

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
        builder.setSampleRate(oboe::kUnspecified);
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
    if (gStream) return true;
    void* core = fo_create(engineIndex);
    if (!core) return false;
    fo_set_target(core, gRpm, gLoad, gVolume, gAudible);
    gCallback.core_.store(core);
    if (!openStreamLocked()) {
        gCallback.core_.store(nullptr);
        fo_destroy(core);
        return false;
    }
    return true;
}

void oboe_stop() {
    std::lock_guard<std::mutex> lock(gLock);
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

void oboe_set_target(float rpm, float load, float volume, int audible) {
    gRpm = rpm;
    gLoad = load;
    gVolume = volume;
    gAudible = audible;
    void* core = gCallback.core_.load();
    if (core) fo_set_target(core, rpm, load, volume, audible);
    if (gCallback.restart_.exchange(false)) {
        std::lock_guard<std::mutex> lock(gLock);
        if (gStream) {
            gStream->requestStop();
            gStream->close();
            gStream.reset();
        }
        if (!openStreamLocked()) gCallback.restart_.store(true);
    }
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

bool oboe_running() { return gStream != nullptr; }
