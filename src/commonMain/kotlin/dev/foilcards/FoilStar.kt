package dev.foilcards

import kotlin.math.abs
import kotlin.math.hypot

/**
 * The shooting star at the bottom left of foils in the frame of 1997, also on newer cards with that frame. It is bare
 * foil. The shapes are measured from scans, in pixels of Scryfall's large pictures.
 *
 * [rays] has the tips of the star from its middle at [x] and [y], and [half] is half the width of a ray at its root. The
 * upper edge of the tail runs from the middle through [top] to [end].
 */
enum class FoilStar(
    val x: Float, val y: Float, private val half: Float, private val rays: List<Point>,
    private val tail: Float, private val top: Point, private val end: Point,
) {
    /** The first foils, Seventh Edition, and the cards with the frame in Time Spiral and Ravnica Remastered. */
    LARGE(
        136f, 829.5f, 3.4f,
        listOf(Point(0f, -62f), Point(39f, -39f), Point(80f, 0f), Point(36f, 36f), Point(0f, 57f), Point(-36f, 36f), Point(-70f, 0f), Point(-45f, -44f)),
        17f, Point(127f, -32f), Point(204f, -11f),
    ),
    MEDIUM(
        129.5f, 830f, 2.7f,
        listOf(Point(0f, -47f), Point(25f, -25f), Point(56f, 0f), Point(26f, 27f), Point(0f, 52f), Point(-25f, 26f), Point(-57f, 0f), Point(-25f, -25f)),
        15.5f, Point(137f, -35f), Point(214f, -21.5f),
    ),
    SMALL(
        150.5f, 833.5f, 2.5f,
        listOf(Point(0f, -43f), Point(22f, -22f), Point(47f, 0f), Point(25f, 25f), Point(0f, 48f), Point(-23f, 24f), Point(-47f, 0f), Point(-21f, -21f)),
        14f, Point(129f, -32.5f), Point(190f, -21.5f),
    );

    class Point(val x: Float, val y: Float)

    /** How much of a pixel this far from the middle is covered, from 0 to 1. */
    private fun share(dx: Float, dy: Float): Float {
        var inside = -1f
        for (ray in rays) {
            val length = hypot(ray.x, ray.y)
            val along = (dx * ray.x + dy * ray.y) / length
            if (along >= 0) inside = maxOf(inside, half * (1 - along / length) - abs(dx * ray.y - dy * ray.x) / length)
        }
        if (dx > 0 && dx < end.x) {
            val bend = (end.y / end.x - top.y / top.x) / (end.x - top.x)
            val edge = dx * (top.y / top.x + bend * (dx - top.x))
            inside = maxOf(inside, minOf(dy - edge, edge + tail * (1 - dx / end.x) - dy, -dy))
        }
        return (inside + 0.5f).coerceIn(0f, 1f)
    }

    internal inline fun eachPixel(width: Int, height: Int, action: (Int, Float) -> Unit) {
        val scale = width / PICTURE_WIDTH
        val rows = ((y + rays.minOf { it.y }) * scale).toInt() - 1..minOf(((y + rays.maxOf { it.y }) * scale).toInt() + 1, height - 1)
        val columns = ((x + rays.minOf { it.x }) * scale).toInt() - 1..minOf(((x + end.x) * scale).toInt() + 1, width - 1)
        for (row in rows) for (column in columns) {
            val covered = share((column + 0.5f) / scale - x, (row + 0.5f) / scale - y)
            if (covered > 0) action(row * width + column, covered)
        }
    }
}

private const val STAR_SILVER = 0xFFB0B0B6.toInt()

/** Which star a card has, if any. Pictures of cards that also come without foil don't show it. */
internal fun foilStar(set: String, number: String, released: String, mask: String, finishes: List<String>): FoilStar? = when {
    mask != Mask.CLASSIC_1997 || "foil" !in finishes -> null
    released < "2000-02-01" || set in setOf("7ed", "tsb", "rvr") || number.startsWith("TSB-") -> FoilStar.LARGE
    released < "2015-01-01" -> FoilStar.MEDIUM
    else -> FoilStar.SMALL
}

/** Paints the star into a picture of the card without foil. The rules text is printed over it. */
fun paintFoilStar(image: IntArray, width: Int, height: Int, star: FoilStar) {
    val boxEnd = ((star.y - 3) * width / PICTURE_WIDTH).toInt()
    star.eachPixel(width, height) { i, covered ->
        val ink = if (i / width < boxEnd) 1 - step(0.12f, 0.35f, light(image[i])) else 0f
        image[i] = mixed(image[i], STAR_SILVER, covered * (1 - ink))
    }
}

internal fun openFoilStar(open: FloatArray, image: IntArray, width: Int, height: Int, star: FoilStar) =
    star.eachPixel(width, height) { i, covered -> open[i] = maxOf(open[i], 0.9f * covered * step(0.12f, 0.35f, light(image[i]))) }
