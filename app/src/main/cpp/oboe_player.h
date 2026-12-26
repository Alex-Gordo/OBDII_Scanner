#pragma once

bool oboe_start(int engineIndex);
void oboe_stop();
void oboe_set_engine(int engineIndex);
void oboe_set_target(float rpm, float load, float volume, int audible);
float oboe_latency_ms();
bool oboe_running();
