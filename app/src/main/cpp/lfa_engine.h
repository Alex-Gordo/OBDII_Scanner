#pragma once

// Included by engine_state.h after the simulation.

namespace {

constexpr const char* kLfaName = "LFA-style V10";

/**
 * A V10 after the Lexus LFA's 1LR-GUE: 88.0 x 79.0 mm, 12.0:1, 72 degrees and even firing, 9,000 rpm.
 * Near-equal headers and merged tailpipes add the two banks up, so the firing note and its
 * octave lead. Pipe sizes were fitted to the harmonics of a recorded LFA, see docs/ENGINE_SOUND.md.
 * They are not the car's real ones. The uneven headers give the growl between the harmonics.
 */
EngineSpec lfaEngine() {
    EngineSpec s;
    s.name = kLfaName;
    s.blurb = "4.8 L, even-firing, tuned to a recording";
    s.reductionStart = true;
    s.startFast = 350;
    s.startFlare = 1.4;
    s.startLoud = 2.8;
    s.cyl = layout(even(10), {0, 1},
        {0.510, 0.513, 0.510, 0.507, 0.512, 0.502, 0.515, 0.513, 0.515, 0.509});
    s.litres = 4.805;
    s.boreStroke = 88.0 / 79.0;
    s.compression = 12.0;
    s.idle = 900;
    s.redline = 9000;
    s.inertia = 0.12;
    s.breath = 1.3;
    s.evo = 122; s.evc = 380; s.ivo = 342; s.ivc = 604;
    s.burnVar = 0.0426;
    s.headerDia = 0.0438;
    s.exhaust = {{0.638, 0.077, 15000, 0.98}, {0.460, 0.098, 8000, 0.95}, {0.559, 0.071, 15000, 0.98}};
    s.crossAfter = 0; s.crossMix = 0.847;
    s.steep = 1.04; s.crackle = 0.6;
    s.deep = 0.445;
    s.runnerLen = 0.314; s.plenum = 5.89;
    s.inLevel = 0.571; s.mechLevel = 0.14;
    s.block = {{1000, 2200, 4200}};
    s.mass = 1480; s.vmax = 325; s.gears = 6; s.shiftTime = 0.2;
    return s;
}

}  // namespace
