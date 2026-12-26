package dev.foilcards

import kotlin.math.abs
import kotlin.math.hypot

/**
 * The black plate with the number of a serialized card, which lies on top of whatever foil the card has. Its rim and
 * its numbers are bare foil.
 */
data class SerialPlate(val left: Int, val top: Int, val width: Int, val height: Int, val gold: Boolean = false) {
    /** Roughly how far a point is outside the plate, negative inside. */
    fun distance(x: Float, y: Float): Float {
        val dx = abs(x - left - width / 2f) - width / 2f + RADIUS
        val dy = abs(y - top - height / 2f) - height / 2f + RADIUS
        return hypot(maxOf(dx, 0f), maxOf(dy, 0f)) + minOf(maxOf(dx, dy), 0f) - RADIUS
    }
}

private const val RADIUS = 9f
private const val RIM = 3.5f
private const val NEAR = 8
private const val INK = 0xFF17161A.toInt()
private const val SILVER = 0xFFC9C9CE.toInt()
private const val GOLD = 0xFFF2B722.toInt()

/**
 * Paints the plate into [image] with the numbers from [scan], Scryfall's picture of the serialized card itself. Clean
 * pictures come from a printing without the plate, and in many scans it has a rainbow of its own.
 */
fun paintSerialPlate(image: IntArray, scan: IntArray, width: Int, height: Int, plate: SerialPlate) {
    val shine = if (plate.gold) GOLD else SILVER
    fun brightest(p: Int) = maxOf(red(p), green(p), blue(p))
    // More than half of the plate is black, which isn't equally dark in all scans.
    val inside = buildList { eachPixel(plate, width, height) { i, outside -> if (outside < -2 * RIM) add(brightest(scan[i])) } }
    val black = inside.sorted()[inside.size / 2]
    // The rainbow in a scan leaves some numbers much darker than others, so each is compared with the ones around it.
    val brightest = FloatArray(width)
    eachPixel(plate, width, height) { i, outside ->
        if (outside < -2 * RIM) for (x in i % width - NEAR..i % width + NEAR) if (x in 0 until width) brightest[x] = maxOf(brightest[x], brightest(scan[i]))
    }
    eachPixel(plate, width, height) { i, outside ->
        val range = maxOf(brightest[i % width] - black, 0.12f)
        val bare = maxOf(step(black + 0.25f * range, black + 0.75f * range, brightest(scan[i])), (outside + RIM + 0.5f).coerceIn(0f, 1f))
        image[i] = mixed(image[i], mixed(INK, shine, bare), (0.5f - outside).coerceIn(0f, 1f))
    }
}

/** Opens the foil under the rim and the numbers of a painted plate, and closes it under the black. */
internal fun openSerialPlate(open: FloatArray, metal: FloatArray, image: IntArray, width: Int, height: Int, plate: SerialPlate) =
    eachPixel(plate, width, height) { i, outside ->
        if (outside < 0) {
            open[i] = step(0.20f, 0.60f, light(image[i]))
            metal[i] = 0f
        }
    }

private inline fun eachPixel(plate: SerialPlate, width: Int, height: Int, action: (Int, Float) -> Unit) {
    val scale = width / PICTURE_WIDTH
    val rows = (plate.top * scale).toInt() - 1..minOf(((plate.top + plate.height) * scale).toInt() + 1, height - 1)
    val columns = (plate.left * scale).toInt() - 1..minOf(((plate.left + plate.width) * scale).toInt() + 1, width - 1)
    for (y in rows) for (x in columns) action(y * width + x, plate.distance((x + 0.5f) / scale, (y + 0.5f) / scale))
}

internal fun mixed(from: Int, to: Int, share: Float): Int {
    fun part(shift: Int): Int {
        val before = from shr shift and 0xFF
        return (before + ((to shr shift and 0xFF) - before) * share + 0.5f).toInt() shl shift
    }
    return BLACK or part(16) or part(8) or part(0)
}
