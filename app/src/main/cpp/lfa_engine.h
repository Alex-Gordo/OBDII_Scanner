#pragma once

// Included by engine_state.h after the simulation.

namespace {

constexpr const char* kLfaName = "LFA-style V10";

/**
 * A V10 after the Lexus LFA's 1LR-GUE: 88.0 x 79.0 mm, 12.0:1, 72 degrees and even firing, 9,000 rpm.
 * Its equal-length headers and merged tailpipes add the two banks up, so the firing note and its
 * octave lead and the growl of a single bank stays low. Pipe sizes and valve timing are estimates.
 */
EngineSpec lfaEngine() {
    EngineSpec s;
    s.name = kLfaName;
    s.blurb = "4.8 L, even-firing, equal-length headers";
    s.reductionStart = true;
    s.startFast = 350;
    s.startFlare = 1.4;
    s.startLoud = 2.8;
    s.cyl = layout(even(10), {0, 1}, {0.4400, 0.4410, 0.4420, 0.4395, 0.4405, 0.4415, 0.4410, 0.4395, 0.4420, 0.4400});
    s.litres = 4.805;
    s.boreStroke = 88.0 / 79.0;
    s.compression = 12.0;
    s.idle = 900;
    s.redline = 9000;
    s.inertia = 0.12;
    s.breath = 1.3;
    s.evo = 122; s.evc = 380; s.ivo = 342; s.ivc = 604;
    s.burnVar = 0.02;
    s.headerDia = 0.0465;
    s.exhaust = {{0.71, 0.078, 15000, 0.98}, {0.51, 0.120, 8000, 0.95}, {0.63, 0.070, 15000, 0.98}};
    s.crossAfter = 0; s.crossMix = 0.85;
    s.steep = 1.78; s.crackle = 0.8;
    s.deep = 0.4;
    s.runnerLen = 0.28; s.plenum = 4.4;
    s.inLevel = 0.43; s.mechLevel = 0.14;
    s.block = {{1000, 2200, 4200}};
    s.mass = 1480; s.vmax = 325; s.gears = 6; s.shiftTime = 0.2;
    return s;
}

}  // namespace
