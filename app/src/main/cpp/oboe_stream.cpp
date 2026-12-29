#include "oboe_stream.h"

#include <android/log.h>

#define LOGI(...) __android_log_print(ANDROID_LOG_INFO, "EngineSound", __VA_ARGS__)

namespace {
constexpr int32_t kCushionMs = 40;
}  // namespace

std::shared_ptr<oboe::AudioStream> oboe_open_stream(EngineCallback& callback) {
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
        ->setDataCallback(&callback)
        ->setErrorCallback(&callback);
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
        return nullptr;
    }
    if (stream->getSampleRate() != fo_output_rate()) {
        LOGI("stream rate %d does not match sim rate %d", stream->getSampleRate(), fo_output_rate());
        stream->close();
        return nullptr;
    }
    // A low-latency buffer lasts a few milliseconds, so a busy phone could leave gaps in the
    // sound. The needle already waits for the measured latency, so a longer buffer costs nothing.
    const int32_t cushion = stream->getSampleRate() * kCushionMs / 1000;
    if (stream->getBufferSizeInFrames() < cushion) stream->setBufferSizeInFrames(cushion);
    callback.prepareScratch(stream->getBufferCapacityInFrames());
    result = stream->requestStart();
    if (result != oboe::Result::OK) {
        stream->close();
        return nullptr;
    }
    LOGI("opened rate %d channels %d buffer %d api %s", stream->getSampleRate(), stream->getChannelCount(),
         stream->getBufferSizeInFrames(),
         stream->getAudioApi() == oboe::AudioApi::AAudio ? "AAudio" : "OpenSL");
    return stream;
}

float oboe_stream_latency_ms(oboe::AudioStream& stream) {
    auto latency = stream.calculateLatencyMillis();
    if (latency) return static_cast<float>(latency.value());
    oboe::FrameTimestamp stamp;
    auto ts = stream.getTimestamp(CLOCK_MONOTONIC);
    if (!ts) return 0.f;
    stamp = ts.value();
    const int64_t framesWritten = stream.getFramesWritten();
    const int64_t pending = framesWritten - stamp.position;
    const int32_t rate = stream.getSampleRate();
    if (rate <= 0 || pending <= 0) return 0.f;
    return static_cast<float>(pending) * 1000.f / static_cast<float>(rate);
}
