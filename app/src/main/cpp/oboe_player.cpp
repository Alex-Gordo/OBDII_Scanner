#include "oboe_player.h"

#include "oboe_stream.h"

#include <chrono>
#include <mutex>

namespace {

using Clock = std::chrono::steady_clock;
constexpr auto kRestartBackoff = std::chrono::milliseconds(750);

// gLock guards everything here. The audio thread only touches gCallback's atomics.
std::mutex gLock;
EngineCallback gCallback;
std::shared_ptr<oboe::AudioStream> gStream;
float gRpm = 0.f;
float gLoad = 0.2f;
float gVolume = 0.55f;
float gSlewMs = 40.f;
int gAudible = 0;
bool gWantedRunning = false;
bool gRestarted = false;
Clock::time_point gLastRestart;

void closeStreamLocked() {
    if (!gStream) return;
    gStream->requestStop();
    gStream->close();
    gStream.reset();
}

// The stream dies when the output device changes. Open a new one, at most once per backoff.
void restartIfNeededLocked() {
    if (!gWantedRunning || !gCallback.restart_.load()) return;
    const auto now = Clock::now();
    if (gRestarted && now - gLastRestart < kRestartBackoff) return;
    gRestarted = true;
    gLastRestart = now;
    gCallback.restart_.store(false);
    closeStreamLocked();
    gStream = oboe_open_stream(gCallback);
    if (!gStream) gCallback.restart_.store(true);
}

}  // namespace

bool oboe_start(int engineIndex) {
    std::lock_guard<std::mutex> lock(gLock);
    gCallback.restart_.store(false);
    if (gStream) return gWantedRunning = true;
    void* core = fo_create(engineIndex);
    if (!core) return gWantedRunning = false;
    fo_set_target(core, gRpm, gLoad, gVolume, gAudible, 0, gSlewMs);
    gCallback.core_.store(core);
    gStream = oboe_open_stream(gCallback);
    gWantedRunning = gStream != nullptr;
    if (!gStream) fo_destroy(gCallback.core_.exchange(nullptr));
    return gWantedRunning;
}

void oboe_stop() {
    std::lock_guard<std::mutex> lock(gLock);
    gWantedRunning = false;
    gCallback.restart_.store(false);
    closeStreamLocked();
    fo_destroy(gCallback.core_.exchange(nullptr));
}

void oboe_set_engine(int engineIndex) {
    std::lock_guard<std::mutex> lock(gLock);
    fo_set_engine(gCallback.core_.load(), engineIndex);
}

void oboe_set_target(float rpm, float load, float volume, int audible, int cut, float slewMs) {
    std::lock_guard<std::mutex> lock(gLock);
    gRpm = rpm;
    gLoad = load;
    gVolume = volume;
    gAudible = audible;
    gSlewMs = slewMs;
    fo_set_target(gCallback.core_.load(), rpm, load, volume, audible, cut, slewMs);
    restartIfNeededLocked();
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
    return stream ? oboe_stream_latency_ms(*stream) : 0.f;
}
