#pragma once

// Portable firing-order driver. No Android or iOS headers.
// The simulation itself is Meenic/firing-order (MIT).

#ifdef __cplusplus
extern "C" {
#endif

int fo_engine_count(void);
const char* fo_engine_name(int index);
float fo_engine_idle(int index);
float fo_engine_redline(int index);
int fo_default_engine(void);
int fo_output_rate(void);

// Returns an opaque handle, or null if the engine index is out of range.
void* fo_create(int engineIndex);
void fo_destroy(void* handle);

void fo_set_engine(void* handle, int engineIndex);
// cut drops the spark, as in an upshift. slewMs is how fast the engine follows rpm.
void fo_set_target(void* handle, float rpm, float load, float volume, int audible, int cut, float slewMs);

// The mechanical sound of a gear engaging.
void fo_gear_in(void* handle);

// Writes interleaved stereo floats at fo_output_rate(). frames is the frame count.
void fo_render(void* handle, float* stereo, int frames);

// FTZ/DAZ is per-thread. Call this once on the audio callback thread.
void fo_flush_denormals(void);

#ifdef __cplusplus
}
#endif
