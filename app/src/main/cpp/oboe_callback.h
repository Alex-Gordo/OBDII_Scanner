#pragma once

#include "engine_core.h"

#include <android/log.h>
#include <oboe/Oboe.h>

#include <algorithm>
#include <atomic>
#include <vector>

// Renders the engine on the audio thread.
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
        __android_log_print(ANDROID_LOG_INFO, "EngineSound", "stream closed: %s", oboe::convertToText(error));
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
