package io.github.secnewt.home.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import io.github.secnewt.home.apps.SkyTone
import io.github.secnewt.ui.blackIce
import kotlin.math.PI
import kotlin.math.max
import kotlin.math.sin
import kotlin.random.Random

/** How long the sky moves after you come home, before it holds still to save battery. */
internal const val SCENE_MOVES_MS = 30_000

/** One loop of the rain, snow and aurora's sway. */
private const val SCENE_LOOP_MS = 6_000

/**
 * The sky behind the clean dark home screen: northern lights at night, the sun at dawn,
 * noon and dusk, and clouds, rain, snow or a storm when the weather says so. It's only a
 * picture: nothing is written on it, and every word on the home screen sits on a solid card
 * in front of it. The mountains' tops are at [horizon], just under the clear "window" at the
 * top of the screen.
 *
 * With the Black ICE colors on, the same eight skies are drawn in the theme's neon over a
 * city skyline with lit windows instead of the mountains.
 *
 * With [animate] (Android's animations on), the rain falls and the lights sway for
 * [SCENE_MOVES_MS] each time home comes back, then it holds still. It's drawn from shapes,
 * not pictures, so it takes no room in the app, and only redraws while it moves.
 */
@Composable
fun SkyScene(tone: SkyTone, horizon: Dp, motion: Animatable<Float, AnimationVector1D>, modifier: Modifier = Modifier) {
    val ice = blackIce()
    val look = remember(tone, ice) { SceneLook.of(tone, ice) }
    // Remembered, so the shapes are only worked out again when the size or the sky changes,
    // not every time the clock ticks.
    val picture = remember(look, horizon, motion) {
        Modifier.drawWithCache {
            val hz = horizon.toPx().coerceAtMost(size.height)
            val fixed = SceneShapes.make(size, hz, look, density)
            onDrawBehind { drawScene(fixed, look, hz, motion.value, motion.isRunning) }
        }
    }
    Box(modifier.clearAndSetSemantics { }.clipToBounds().then(picture))
}

/**
 * Where the sky's motion is, 0 to 1 and round again. Kept by the home page rather than the
 * picture, so typing (which hides the picture) doesn't start the 30 seconds over. Only runs
 * when [enabled]: the picture shows and Android's animations are on.
 */
@Composable
fun rememberSkyMotion(enabled: Boolean): Animatable<Float, AnimationVector1D> {
    val motion = remember { Animatable(0f) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    if (enabled) {
        LaunchedEffect(lifecycle) {
            lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                repeat(SCENE_MOVES_MS / SCENE_LOOP_MS) {
                    motion.snapTo(0f)
                    motion.animateTo(1f, tween(SCENE_LOOP_MS, easing = LinearEasing))
                }
            }
        }
    }
    return motion
}

/** The colors and pieces of one sky. */
internal data class SceneLook(
    val sky: List<Color>,
    val stars: Float = 0f,
    val sun: Sun? = null,
    val curtains: List<Curtain> = emptyList(),
    val puffs: Boolean = false,
    val bands: Color? = null,
    val bandAlpha: Float = 0.5f,
    val fog: Boolean = false,
    val back: Color,
    val front: Color,
    val pines: Color,
    val caps: Boolean = false,
    val rain: Boolean = false,
    val snow: Boolean = false,
    val bolt: Boolean = false,
    /** Black ICE: a city skyline with lit windows stands in for the mountains and pines. */
    val city: City? = null,
    /** A soft glow along the roofline, like the last or first light of the day. */
    val horizonGlow: Color? = null,
    /** A wet street at the foot of the city, with the window lights smeared on it. */
    val wet: Boolean = false,
    val rainColor: Color = Color(0xFF8FB0F5),
    val boltColor: Color = Color(0xFFFFE6B0),
) {
    /**
     * A sun (or its glow) at [x] across and [y] down the window, both 0 to 1. With [stripes]
     * it's cut into bars that thin toward the bottom and fades to [bottom]; with [ring] it
     * has a thin circle around it.
     */
    data class Sun(
        val x: Float,
        val y: Float,
        val radiusDp: Float,
        val color: Color,
        val glow: Color,
        val stripes: Boolean = false,
        val bottom: Color? = null,
        val ring: Color? = null,
    )

    /** The city's windows: how many are lit (0 to 1) and in which colors. */
    data class City(val lit: Float, val windows: List<Color>)

    /** One curtain of northern lights: where its foot sits (0 to 1 down the window), how tall and how strong. */
    data class Curtain(val base: Float, val height: Float, val sway: Float, val alpha: Float, val top: Color, val bottom: Color, val seed: Int)

    companion object {
        private val green = Color(0xFF5CFFB0)
        private val teal = Color(0xFF3FD8D0)
        private val violet = Color(0xFFB07CFF)
        private val pink = Color(0xFFFF7AC8)

        fun of(tone: SkyTone, ice: Boolean = false): SceneLook = if (ice) ice(tone) else classic(tone)

        // Black ICE's own colors, as on the desktop.
        private val iceBg = Color(0xFF05070C)
        private val iceCyan = Color(0xFF00F0FF)
        private val iceGreen = Color(0xFF39FF5A)
        private val icePurple = Color(0xFFA855FF)
        private val iceMagenta = Color(0xFFFF2BD6)
        private val icePink = Color(0xFFFF5CE1)
        private val iceAmber = Color(0xFFFFB340)
        private val iceWhite = Color(0xFFE6F7FF)
        private val iceRed = Color(0xFFFF8494)

        private fun ice(tone: SkyTone): SceneLook = when (tone) {
            SkyTone.NIGHT -> SceneLook(
                sky = listOf(iceBg, Color(0xFF0A1024), Color(0xFF0D1630)),
                stars = 1f,
                curtains = listOf(
                    Curtain(0.62f, 0.6f, 0.05f, 0.85f, icePurple, iceGreen, 1),
                    Curtain(0.76f, 0.45f, 0.04f, 0.7f, iceCyan, iceGreen, 2),
                    Curtain(0.46f, 0.38f, 0.06f, 0.5f, iceMagenta, icePurple, 3),
                ),
                city = City(0.16f, listOf(iceCyan, iceAmber, icePink, iceWhite)),
                back = Color(0xFF0D1630),
                front = iceBg,
                pines = iceBg,
            )
            SkyTone.DAWN -> SceneLook(
                sky = listOf(Color(0xFF070A1C), Color(0xFF2A1250), Color(0xFFA0288C), Color(0xFFFF8A4A)),
                stars = 0.3f,
                sun = Sun(0.72f, 0.58f, 30f, Color(0xFFFFF0A0), Color(0xFFFFF0A0), stripes = true, bottom = icePink),
                horizonGlow = iceAmber,
                city = City(0.07f, listOf(iceAmber, iceWhite)),
                back = Color(0xFF3A1A52),
                front = iceBg,
                pines = iceBg,
            )
            SkyTone.DAY -> SceneLook(
                sky = listOf(Color(0xFF061230), Color(0xFF0C3A78), Color(0xFF1C7FB8)),
                sun = Sun(0.78f, 0.28f, 16f, Color.White, Color.White, bottom = Color(0xFFC8F6FF), ring = iceCyan),
                horizonGlow = iceCyan,
                bands = Color(0xFFBFEAFF), bandAlpha = 0.14f,
                city = City(0.03f, listOf(iceWhite)),
                back = Color(0xFF0F4A7C), front = iceBg, pines = iceBg,
            )
            SkyTone.DUSK -> SceneLook(
                sky = listOf(Color(0xFF0A0720), Color(0xFF3A1466), Color(0xFFC02A8C), Color(0xFFFF6A3A)),
                stars = 0.2f,
                sun = Sun(0.26f, 0.62f, 32f, Color(0xFFFFD060), Color(0xFFFFD060), stripes = true, bottom = iceMagenta),
                horizonGlow = icePink,
                city = City(0.11f, listOf(iceAmber, iceCyan, icePink)),
                back = Color(0xFF34124E),
                front = iceBg,
                pines = iceBg,
            )
            SkyTone.OVERCAST -> SceneLook(
                sky = listOf(Color(0xFF0B1220), Color(0xFF1A2740), Color(0xFF2C3C5A)),
                bands = Color(0xFF8FA3BD),
                bandAlpha = 0.22f,
                fog = true,
                city = City(0.09f, listOf(iceAmber, iceWhite)),
                back = Color(0xFF22304A),
                front = iceBg,
                pines = iceBg,
            )
            SkyTone.RAIN -> SceneLook(
                sky = listOf(Color(0xFF04070F), Color(0xFF0A1630), Color(0xFF122848)),
                bands = Color(0xFF4566A8), bandAlpha = 0.3f, rain = true, wet = true, rainColor = iceCyan,
                city = City(0.14f, listOf(iceCyan, icePink, iceAmber)),
                back = Color(0xFF0F1E38), front = iceBg, pines = iceBg,
            )
            SkyTone.SNOW -> SceneLook(
                sky = listOf(Color(0xFF080E1C), Color(0xFF16243E), Color(0xFF33486A)),
                bands = Color(0xFFA9BBD3), bandAlpha = 0.16f, snow = true, caps = true,
                city = City(0.12f, listOf(iceAmber, iceWhite, iceCyan)),
                back = Color(0xFF1E2E4A), front = iceBg, pines = iceBg,
            )
            SkyTone.STORM -> SceneLook(
                sky = listOf(Color(0xFF060308), Color(0xFF1C0A1E), Color(0xFF3A1230)),
                bands = Color(0xFF7A2A5A), bandAlpha = 0.45f, rain = true, bolt = true,
                rainColor = Color(0xFFCB9BFF), boltColor = Color(0xFFFFF9A8),
                city = City(0.12f, listOf(iceRed, iceAmber)),
                back = Color(0xFF22101E), front = iceBg, pines = iceBg,
            )
        }

        private fun classic(tone: SkyTone): SceneLook = when (tone) {
            SkyTone.NIGHT -> SceneLook(
                sky = listOf(Color(0xFF040812), Color(0xFF0A1630), Color(0xFF0F2A3C)),
                stars = 1f,
                curtains = listOf(
                    Curtain(0.55f, 0.55f, 0.05f, 0.85f, violet, green, 1),
                    Curtain(0.72f, 0.45f, 0.04f, 0.75f, teal, green, 2),
                    Curtain(0.42f, 0.35f, 0.06f, 0.45f, pink, violet, 3),
                ),
                back = Color(0xFF16263A),
                front = Color(0xFF080E16),
                pines = Color(0xFF04080D),
            )
            SkyTone.DAWN -> SceneLook(
                sky = listOf(Color(0xFF1A1440), Color(0xFF5A2A5E), Color(0xFFC2566B), Color(0xFFF29A5C)),
                stars = 0.35f,
                sun = Sun(0.72f, 0.98f, 26f, Color(0xFFFFD08A), Color(0xFFFFB86C)),
                back = Color(0xFF3A2440),
                front = Color(0xFF140C18),
                pines = Color(0xFF0A060C),
            )
            SkyTone.DAY -> SceneLook(
                sky = listOf(Color(0xFF15508F), Color(0xFF3A86C8), Color(0xFF7DBDE8)),
                sun = Sun(0.78f, 0.22f, 20f, Color(0xFFFFF4C2), Color(0xFFFFE08A)),
                puffs = true,
                back = Color(0xFF2E5E78),
                front = Color(0xFF0E2430),
                pines = Color(0xFF07151C),
            )
            SkyTone.DUSK -> SceneLook(
                sky = listOf(Color(0xFF140F33), Color(0xFF3D1F5C), Color(0xFFA0406A), Color(0xFFE8794A)),
                stars = 0.5f,
                sun = Sun(0.25f, 0.92f, 24f, Color(0xFFFFB070), Color(0xFFFF9E64)),
                curtains = listOf(Curtain(0.45f, 0.4f, 0.04f, 0.4f, violet, violet, 4)),
                back = Color(0xFF2E1A3E),
                front = Color(0xFF110A1A),
                pines = Color(0xFF08050D),
            )
            SkyTone.OVERCAST -> SceneLook(
                sky = listOf(Color(0xFF1C2230), Color(0xFF2C3445), Color(0xFF3E4758)),
                bands = Color(0xFF7A869C),
                bandAlpha = 0.35f,
                fog = true,
                back = Color(0xFF2A3242),
                front = Color(0xFF111620),
                pines = Color(0xFF0A0D14),
            )
            SkyTone.RAIN -> SceneLook(
                sky = listOf(Color(0xFF0A111E), Color(0xFF16223A), Color(0xFF22314A)),
                bands = Color(0xFF4A5A78),
                bandAlpha = 0.45f,
                rain = true,
                back = Color(0xFF1A2536),
                front = Color(0xFF0A1018),
                pines = Color(0xFF05090E),
            )
            SkyTone.SNOW -> SceneLook(
                sky = listOf(Color(0xFF0E1828), Color(0xFF1F2E4A), Color(0xFF3A4C6A)),
                stars = 0.25f,
                curtains = listOf(Curtain(0.5f, 0.4f, 0.04f, 0.35f, teal, green, 5)),
                bands = Color(0xFF8FA3C2), bandAlpha = 0.25f, snow = true, caps = true,
                back = Color(0xFF1E2A40), front = Color(0xFF0E1622), pines = Color(0xFF070C14),
            )
            SkyTone.STORM -> SceneLook(
                sky = listOf(Color(0xFF0C0510), Color(0xFF2A0F1E), Color(0xFF4A1A22)),
                bands = Color(0xFF5A2A38),
                bandAlpha = 0.55f,
                rain = true,
                bolt = true,
                back = Color(0xFF2A1420),
                front = Color(0xFF10070C),
                pines = Color(0xFF080306),
            )
        }
    }
}

/** The parts that don't move, worked out once for a size and a sky. */
private class SceneShapes(
    val back: Path,
    val front: Path,
    val pines: Path,
    val caps: Path?,
    val stars: List<Triple<Offset, Float, Float>>,
    val puffs: List<Pair<Offset, Float>>,
    val bands: List<Pair<Offset, Size>>,
    val drops: List<Offset>,
    val bolt: Path?,
    /** Each curtain's brush and its rays: across, how tall (0 to 1) and how strong (0 to 1). */
    val curtains: List<Pair<Brush, List<FloatArray>>>,
    val dp: Float,
    /** The city's lit windows: where, how big, and which color. */
    val windows: List<Triple<Offset, Size, Color>> = emptyList(),
    /** The bars a striped sun shows through. */
    val sunBars: Path? = null,
    /** The street at the foot of the city: the last sky you see before the clock's card. */
    val street: Float = 0f,
) {
    companion object {
        fun make(size: Size, hz: Float, look: SceneLook, density: Float): SceneShapes {
            val w = size.width
            val h = size.height
            val dp = density
            val r = Random(11)
            fun ridge(top: Float, spread: Float, steps: Int): List<Offset> {
                var y = top
                return (0..steps).map { i ->
                    y = (y + (r.nextFloat() - 0.5f) * spread).coerceIn(top - spread, top + spread)
                    Offset(w * i / steps, y)
                }
            }
            fun fill(points: List<Offset>) = Path().apply {
                moveTo(0f, h)
                points.forEach { lineTo(it.x, it.y) }
                lineTo(w, h)
                close()
            }
            val backPts = ridge(hz - 46 * dp, 22 * dp, 9)
            val frontPts = ridge(hz - 14 * dp, 10 * dp, 14)
            // The city is drawn from its own dice, so it's the same city under every sky.
            val street = hz - 10 * dp
            val windows = mutableListOf<Triple<Offset, Size, Color>>()
            val cityBack = Path()
            val cityFront = Path()
            val masts = Path()
            val roofSnow = Path()
            look.city?.let { city ->
                val c = Random(23)
                var x = 0f
                while (x < w) {
                    val bw = (16 + c.nextFloat() * 24) * dp
                    val tall = hz * (0.2f + c.nextFloat() * 0.26f)
                    cityBack.addRect(Rect(x, street - tall, x + bw, h))
                    x += bw + 2 * dp
                }
                // The ground: everything under the street is the theme's black, as under the mountains.
                cityFront.addRect(Rect(0f, street, w, h))
                x = 0f
                while (x < w) {
                    val bw = (14 + c.nextFloat() * 22) * dp
                    val tall = max(hz * (0.1f + c.nextFloat() * 0.3f), 16 * dp)
                    val top = street - tall
                    cityFront.addRect(Rect(x, top, x + bw, h))
                    roofSnow.addRoundRect(RoundRect(x - dp, top - 3 * dp, x + bw + dp, top + 1.5f * dp, CornerRadius(2 * dp)))
                    var wy = top + 6 * dp
                    while (wy < street - 15 * dp) {
                        var wx = x + 4 * dp
                        while (wx < x + bw - 6 * dp) {
                            // Both dice are always thrown, so more or fewer lit windows never moves the rest.
                            val chance = c.nextFloat()
                            val pick = c.nextFloat()
                            if (chance < city.lit) {
                                val color = city.windows[(pick * city.windows.size).toInt().coerceAtMost(city.windows.lastIndex)]
                                windows += Triple(Offset(wx, wy), Size(3 * dp, 4 * dp), color)
                            }
                            wx += 7 * dp
                        }
                        wy += 9 * dp
                    }
                    if (c.nextFloat() < 0.25f) masts.addRect(Rect(x + bw / 2 - dp * 0.75f, top - 10 * dp, x + bw / 2 + dp * 0.75f, top))
                    x += bw + dp
                }
            }
            val sunBars = look.sun?.takeIf { it.stripes }?.let { sun ->
                val rad = sun.radiusDp * dp
                val cx = w * sun.x
                val cy = hz * sun.y
                Path().apply {
                    var y = cy - rad
                    var bar = rad * 0.26f
                    while (y < cy + rad) {
                        addRect(Rect(cx - rad, y, cx + rad, y + bar))
                        y += bar + max(rad * 0.035f, rad * 0.12f - bar * 0.4f)
                        bar = max(rad * 0.06f, bar - rad * 0.03f)
                    }
                }
            }
            val caps = if (look.caps && look.city != null) {
                roofSnow
            } else if (look.caps) {
                Path().apply {
                    // A white cap on each back peak.
                    backPts.zipWithNext().forEach { (a, b) ->
                        val peak = if (a.y < b.y) a else b
                        moveTo(peak.x - 14 * dp, peak.y + 10 * dp)
                        lineTo(peak.x, peak.y)
                        lineTo(peak.x + 14 * dp, peak.y + 10 * dp)
                        close()
                    }
                }
            } else {
                null
            }
            val pines = Path().apply {
                var x = 4 * dp
                while (x < w) {
                    val t = x / w * (frontPts.size - 1)
                    val i = t.toInt().coerceAtMost(frontPts.size - 2)
                    val base = frontPts[i].y + (frontPts[i + 1].y - frontPts[i].y) * (t - i) + 4 * dp
                    val tall = (10 + r.nextFloat() * 14) * dp
                    moveTo(x - tall * 0.3f, base)
                    lineTo(x, base - tall)
                    lineTo(x + tall * 0.3f, base)
                    close()
                    x += (6 + r.nextFloat() * 16) * dp
                }
            }
            val stars = List(90) {
                Triple(Offset(r.nextFloat() * w, r.nextFloat() * hz * 0.9f), (0.6f + r.nextFloat()) * dp, 0.3f + r.nextFloat() * 0.7f)
            }
            val puffs = if (look.puffs) {
                listOf(0.18f to 0.3f, 0.5f to 0.5f, 0.86f to 0.62f).flatMap { (cx, cy) ->
                    val c = Offset(w * cx, hz * cy)
                    listOf(Offset(-18f, 4f) to 14f, Offset(0f, -4f) to 20f, Offset(20f, 2f) to 15f, Offset(6f, 8f) to 14f)
                        .map { (o, rad) -> Offset(c.x + o.x * dp, c.y + o.y * dp) to rad * dp }
                }
            } else {
                emptyList()
            }
            val bands = if (look.bands != null) {
                List(7) { i ->
                    val y = hz * (0.08f + i * 0.11f) + r.nextFloat() * 8 * dp
                    val bw = w * (0.5f + r.nextFloat() * 0.6f)
                    Offset(r.nextFloat() * w - bw / 2, y) to Size(bw, (18 + r.nextFloat() * 18) * dp)
                }
            } else {
                emptyList()
            }
            val drops = List(
                if (look.rain) {
                    110
                } else if (look.snow) {
                    80
                } else {
                    0
                },
            ) { Offset(r.nextFloat() * w, r.nextFloat() * h) }
            val bolt = if (look.bolt) {
                Path().apply {
                    var x = w * 0.32f
                    var y = hz * 0.2f
                    moveTo(x, y)
                    while (y < hz - 40 * dp) {
                        x += (r.nextFloat() - 0.45f) * 22 * dp
                        y += (14 + r.nextFloat() * 12) * dp
                        lineTo(x, y)
                    }
                }
            } else {
                null
            }
            val curtains = look.curtains.map { c ->
                val base = hz * c.base
                val tall = hz * c.height
                val sway = hz * c.sway
                val brush = Brush.verticalGradient(
                    0f to Color.Transparent,
                    0.45f to c.top.copy(alpha = 0.55f),
                    0.9f to c.bottom,
                    1f to c.bottom.copy(alpha = 0.2f),
                    startY = base - tall - sway,
                    endY = base + sway,
                )
                val cr = Random(c.seed)
                val step = 3f * dp
                val rays = List((w / step).toInt() + 1) { i ->
                    floatArrayOf(i * step, 0.45f + 0.55f * cr.nextFloat(), 0.35f + 0.65f * cr.nextFloat())
                }
                brush to rays
            }
            if (look.city != null) {
                return SceneShapes(cityBack, cityFront, masts, caps, stars, puffs, bands, drops, bolt, curtains, dp, windows, sunBars, street)
            }
            return SceneShapes(fill(backPts), fill(frontPts), pines, caps, stars, puffs, bands, drops, bolt, curtains, dp)
        }
    }
}

private fun DrawScope.drawScene(s: SceneShapes, look: SceneLook, hz: Float, phase: Float, moving: Boolean) {
    val w = size.width
    val h = size.height
    val dp = s.dp
    val turn = phase * 2f * PI.toFloat()
    // The sky, top to the horizon; below it the ground covers everything.
    drawRect(Brush.verticalGradient(look.sky, startY = 0f, endY = hz))
    if (look.stars > 0f) {
        s.stars.forEach { (at, rad, a) -> drawCircle(Color.White, rad, at, alpha = a * look.stars) }
    }
    look.sun?.let { sun ->
        val c = Offset(w * sun.x, hz * sun.y)
        val rad = sun.radiusDp * dp
        // The striped and ringed suns are bigger and sharper, so their glow is kept closer in.
        val halo = if (sun.bottom != null) rad * 2.4f else rad * 4.5f
        drawCircle(Brush.radialGradient(listOf(sun.glow.copy(alpha = 0.55f), Color.Transparent), c, halo), halo, c)
        val face = sun.bottom?.let { Brush.verticalGradient(listOf(sun.color, it), c.y - rad, c.y + rad) }
        when {
            face == null -> drawCircle(sun.color, rad, c)
            s.sunBars != null -> clipPath(s.sunBars) { drawCircle(face, rad, c) }
            else -> drawCircle(face, rad, c)
        }
        sun.ring?.let { drawCircle(it, rad + 7 * dp, c, alpha = 0.8f, style = Stroke(1.6f * dp)) }
    }
    look.horizonGlow?.let { glow ->
        // Light along the roofline: wide and low, so it's squashed flat.
        val at = Offset(w / 2, s.street)
        scale(1f, 0.45f, at) {
            drawCircle(Brush.radialGradient(listOf(glow.copy(alpha = 0.5f), Color.Transparent), at, w * 0.75f), w * 0.75f, at)
        }
    }
    look.curtains.forEachIndexed { i, cur -> drawCurtain(cur, s.curtains[i], hz, turn) }
    look.bands?.let { color ->
        s.bands.forEachIndexed { i, (at, sz) ->
            // Clouds drift a little while the sky moves.
            val drift = sin(turn + i) * 6 * dp
            drawOval(color, Offset(at.x + drift, at.y), sz, alpha = look.bandAlpha)
        }
    }
    if (s.puffs.isNotEmpty()) {
        s.puffs.forEach { (c, rad) -> drawCircle(Color(0xFFC8DCEC), rad, Offset(c.x, c.y + 3 * dp)) }
        s.puffs.forEach { (c, rad) -> drawCircle(Color(0xFFF4F8FC), rad, c) }
    }
    s.bolt?.let { bolt ->
        // A flash now and then while it moves; a still storm keeps its bolt showing.
        val flash = if (!moving) {
            0.85f
        } else if (phase % 0.5f < 0.06f) {
            1f
        } else {
            0f
        }
        if (flash > 0f) {
            drawRect(Color(0xFFFFC777), alpha = 0.08f * flash, size = Size(w, hz))
            if (look.city != null) {
                drawPath(bolt, Color(0xFFF5E900), alpha = 0.22f * flash, style = Stroke(8f * dp, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
            drawPath(bolt, look.boltColor, alpha = flash, style = Stroke(2.5f * dp, cap = StrokeCap.Round))
        }
    }
    drawPath(s.back, look.back)
    if (look.city == null) s.caps?.let { drawPath(it, Color(0xFFDDE8F5), alpha = 0.85f) }
    if (look.fog) {
        drawRect(
            Brush.verticalGradient(listOf(Color.Transparent, Color(0xFF8C97AB).copy(alpha = 0.35f), Color.Transparent), hz - 60 * dp, hz),
            Offset(0f, hz - 60 * dp),
            Size(w, 60 * dp),
        )
    }
    drawPath(s.front, look.front)
    drawPath(s.pines, look.pines)
    if (look.city != null) {
        // Snow sits on the near roofs, in front of them.
        s.caps?.let { drawPath(it, Color(0xFFE6F7FF), alpha = 0.92f) }
        s.windows.forEach { (at, sz, color) -> drawRect(color, at, sz, alpha = 0.92f) }
        if (look.wet) {
            val deep = 10 * dp
            drawRect(Color(0xFF0A1630), Offset(0f, s.street - deep), Size(w, deep))
            s.windows.forEachIndexed { i, (at, sz, color) ->
                if (i % 2 == 0) drawRect(color, Offset(at.x, s.street - deep), Size(sz.width, deep), alpha = 0.4f)
            }
        }
    }
    if (look.rain) {
        val fall = phase * h
        s.drops.forEach { d ->
            val y = (d.y + fall) % h
            drawLine(look.rainColor, Offset(d.x, y), Offset(d.x - 3 * dp, y + 14 * dp), 1.2f * dp, alpha = 0.45f)
        }
    }
    if (look.snow) {
        val fall = phase * h * 0.5f
        s.drops.forEachIndexed { i, d ->
            val y = (d.y + fall) % h
            val x = d.x + sin(turn + i) * 6 * dp
            drawCircle(Color.White, (1.2f + (i % 3) * 0.7f) * dp, Offset(x, y), alpha = 0.8f)
        }
    }
}

/** One curtain of light: thin rays standing on a wavy line, bright at the foot, fading up. */
private fun DrawScope.drawCurtain(c: SceneLook.Curtain, made: Pair<Brush, List<FloatArray>>, hz: Float, turn: Float) {
    val w = size.width
    val base = hz * c.base
    val tall = hz * c.height
    val sway = hz * c.sway
    val width = 2.4f * density
    val (brush, rays) = made
    rays.forEach { (x, height, strength) ->
        val foot = base + sway * sin(x / w * 5f + turn + c.seed)
        val ray = tall * height
        drawRect(brush, Offset(x, foot - ray), Size(width, ray), alpha = c.alpha * strength)
    }
}

/** How strong the floor grid's brightest lines are. Nothing you read ever sits on them. */
internal const val GRID_ALPHA = 0.42f

/**
 * Black ICE, terminal look: a neon floor grid running off to a horizon, in the empty lower
 * part of the home screen. Like the sky picture it's only a picture. It never goes behind
 * words: it starts below the last line of the list ([list]), so a long list of favorites
 * or big text leaves less of it, or none. The lines roll toward you while [motion] runs.
 */
@Composable
fun FloorGrid(list: LazyListState, motion: Animatable<Float, AnimationVector1D>, modifier: Modifier = Modifier) {
    val cyan = Color(0xFF00F0FF)
    val magenta = Color(0xFFFF2BD6)
    val picture = remember(list, motion) {
        Modifier.drawWithCache {
            val w = size.width
            val h = size.height
            val dp = density
            val deep = h * 0.42f
            val top = h - deep
            val across = Brush.verticalGradient(
                0f to cyan.copy(alpha = 0f),
                0.35f to cyan.copy(alpha = GRID_ALPHA * 0.55f),
                1f to cyan.copy(alpha = GRID_ALPHA),
                startY = top,
                endY = h,
            )
            val glow = Brush.radialGradient(listOf(cyan.copy(alpha = 0.15f), Color.Transparent), Offset(w / 2, top), w * 0.6f)
            onDrawBehind {
                // Where the list's words end: the grid keeps clear of them.
                val info = list.layoutInfo
                val words = info.visibleItemsInfo.lastOrNull()?.let { it.offset + it.size + info.beforeContentPadding } ?: 0
                val clear = max(top - w * 0.13f, words + 16 * dp)
                if (clear >= h) return@onDrawBehind
                clipRect(top = clear) {
                    // The horizon's glow only when all of it fits: half a glow has a hard edge.
                    if (clear <= top - w * 0.13f) scale(1f, 0.2f, Offset(w / 2, top)) { drawCircle(glow, w * 0.6f, Offset(w / 2, top)) }
                    for (i in -14..14) {
                        drawLine(across, Offset(w / 2 + i * w * 0.018f, top), Offset(w / 2 + i * w * 0.153f, h), 1.6f * dp)
                    }
                    for (k in 0..9) {
                        val t = (k + motion.value) / 10f
                        val fade = if (t < 0.35f) t / 0.35f * 0.55f else 0.55f + (t - 0.35f) / 0.65f * 0.45f
                        val y = top + deep * t * t
                        drawLine(magenta, Offset(0f, y), Offset(w, y), (0.9f + 1.1f * t) * dp, alpha = GRID_ALPHA * fade)
                    }
                }
            }
        }
    }
    Box(modifier.clearAndSetSemantics { }.clipToBounds().then(picture))
}
