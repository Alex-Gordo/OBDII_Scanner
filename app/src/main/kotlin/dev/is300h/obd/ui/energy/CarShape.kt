package dev.is300h.obd.ui.energy

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Path

/** Millimetres of the car to hundredths of the drawing's width. */
private const val SCALE = 0.0205f

/** The road, in hundredths of the drawing's width. */
internal const val GROUND = 33.6f

/** A place on the car: [x] mm ahead of the rear bumper and [h] mm above the road. */
internal fun at(x: Int, h: Int) = Offset(2f + x * SCALE, GROUND - h * SCALE)

internal const val WHEEL = 335 * SCALE
private const val ARCH = 385 * SCALE

/** The side of a Lexus IS from the outside: about 4.68 m long, 1.43 m high, with 2.8 m between the wheels. */
internal val Body = Path().apply {
    start(330, 215)
    curve(200, 225, 95, 250, 70, 330)
    curve(45, 420, 10, 500, 5, 590)
    curve(0, 660, 35, 740, 40, 800)
    curve(45, 880, 50, 950, 62, 1030)
    curve(230, 1052, 420, 1064, 610, 1082)
    curve(900, 1240, 1240, 1420, 1900, 1430)
    curve(2350, 1434, 2620, 1390, 2830, 1290)
    curve(3040, 1190, 3230, 1085, 3400, 1010)
    curve(3760, 985, 4160, 920, 4430, 800)
    curve(4540, 750, 4610, 700, 4640, 640)
    curve(4668, 560, 4684, 480, 4676, 400)
    curve(4670, 320, 4640, 250, 4560, 215)
    arch(3840)
    line(3440, 190)
    line(1440, 190)
    arch(1040)
    close()
}

/** The side windows, with the kink at the rear door. */
internal val Glass = Path().apply {
    start(985, 1085)
    curve(1230, 1260, 1480, 1362, 1900, 1366)
    curve(2320, 1370, 2560, 1330, 2770, 1230)
    curve(2930, 1150, 3060, 1080, 3150, 1020)
    curve(2500, 1000, 1800, 1010, 1240, 1030)
    curve(1130, 1036, 1040, 1055, 985, 1085)
    close()
}

/** Pillars, doors, the crease that rises to the tail light, and the edge of the bonnet. */
internal val Creases = Path().apply {
    start(2130, 1366); line(2180, 1006)
    curve(2205, 800, 2200, 500, 2150, 300)
    start(1330, 1262); line(1395, 1024)
    start(3120, 1010)
    curve(3190, 800, 3200, 560, 3130, 300)
    start(3420, 262)
    curve(2700, 250, 1900, 270, 1560, 380)
    start(3300, 860)
    curve(2500, 850, 1500, 850, 420, 905)
    start(3330, 975)
    curve(3760, 930, 4080, 880, 4330, 790)
}

/** The slim head light with the tick-shaped day light under it, and the pointed tail light. */
internal val HeadLight = Path().apply {
    start(4135, 742); curve(4270, 752, 4420, 726, 4560, 662)
    line(4480, 640); curve(4360, 668, 4240, 700, 4135, 742); close()
}
internal val DayLight = Path().apply { start(4215, 640); line(4330, 560); line(4545, 610) }
internal val TailLight = Path().apply {
    start(45, 915); line(420, 890); line(265, 850); curve(190, 820, 170, 770, 150, 730)
    line(38, 790); close()
}

/** The side of the grille, and the air intake. */
internal val Nose = Path().apply {
    start(4622, 655); curve(4570, 560, 4560, 500, 4590, 420)
    curve(4600, 340, 4580, 290, 4530, 225)
    start(4330, 420); line(4500, 470); line(4470, 330); line(4360, 320); close()
}

internal val Mirror = Path().apply {
    start(2985, 1030); curve(2960, 1090, 3000, 1120, 3070, 1115)
    curve(3130, 1105, 3150, 1060, 3140, 1030); close()
}

private fun Path.start(x: Int, h: Int) = at(x, h).let { moveTo(it.x, it.y) }
private fun Path.line(x: Int, h: Int) = at(x, h).let { lineTo(it.x, it.y) }
private fun Path.curve(x1: Int, h1: Int, x2: Int, h2: Int, x: Int, h: Int) {
    val (a, b, c) = listOf(at(x1, h1), at(x2, h2), at(x, h))
    cubicTo(a.x, a.y, b.x, b.y, c.x, c.y)
}

/** The opening over the wheel at [x], drawn from the front to the rear. */
private fun Path.arch(x: Int) = arcTo(Rect(at(x, 335), ARCH), 20f, -220f, false)
