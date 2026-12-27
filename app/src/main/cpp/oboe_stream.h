#pragma once

#include "oboe_callback.h"

#include <memory>

// Opens and starts a stereo media stream at fo_output_rate(). Null on failure.
std::shared_ptr<oboe::AudioStream> oboe_open_stream(EngineCallback& callback);

// Output delay, or 0 when the device does not report it.
float oboe_stream_latency_ms(oboe::AudioStream& stream);
