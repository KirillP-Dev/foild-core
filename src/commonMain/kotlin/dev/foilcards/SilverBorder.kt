package dev.foilcards

import kotlin.math.hypot

private const val CORNER = 10
/** The strip with the artist's name stays black. */
private const val STRIP = 858
private const val SILVER = 0.824f
private const val INK = 0.45f

/**
 * Turns the black border at the top and sides of a card silver, which is the bare foil. Starts from the edges and goes
 * on while it finds black or nearly black, so that artwork reaching over the border stays, and fades into the silver.
 */
fun paintBorderSilver(image: IntArray, width: Int, height: Int, card: Card) {
    val scale = width / PICTURE_WIDTH
    // How far the border reaches in. The other frames have a black line around the artwork.
    val side = ((if (card.mask == Mask.JAPAN_SHOWCASE) 27 else 34) * scale).toInt()
    val bottom = (STRIP * scale).toInt().coerceAtMost(height)
    val seen = BooleanArray(image.size)
    val queue = IntArray(image.size)
    var end = 0
    val corner = (CORNER * scale).toInt()
    fun brightest(p: Int) = maxOf(red(p), green(p), blue(p))
    fun inside(x: Int, y: Int): Boolean {
        val dx = minOf(x, width - 1 - x) - side
        val dy = y - side
        return dx >= 0 && dy >= 0 && (dx >= corner || dy >= corner || hypot((corner - dx).toFloat(), (corner - dy).toFloat()) <= corner)
    }
    fun visit(x: Int, y: Int) {
        if (x !in 0 until width || y !in 0 until bottom || inside(x, y)) return
        val i = y * width + x
        if (seen[i] || brightest(image[i]) > INK) return
        seen[i] = true
        queue[end++] = i
    }
    for (x in 0 until width) visit(x, 0)
    for (y in 0 until bottom) { visit(0, y); visit(width - 1, y) }
    var next = 0
    while (next < end) {
        val i = queue[next++]
        val x = i % width
        val y = i / width
        visit(x - 1, y); visit(x + 1, y); visit(x, y - 1); visit(x, y + 1)
    }
    for (k in 0 until end) {
        val i = queue[k]
        // Glows fade to black there, and to silver here.
        val silver = SILVER * (1 - step(0.2f * INK, INK, brightest(image[i])))
        fun part(shift: Int) = minOf((image[i] shr shift and 0xFF) + (255 * silver).toInt(), 255) shl shift
        image[i] = BLACK or part(16) or part(8) or part(0)
    }
}
