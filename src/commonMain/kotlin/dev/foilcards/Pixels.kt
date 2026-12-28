package dev.foilcards

import kotlin.math.abs
import kotlin.math.hypot

/** The size of Scryfall's "large" pictures. All positions on a card are measured in their pixels. */
const val PICTURE_WIDTH = 672f
const val PICTURE_HEIGHT = 936f

const val CARD_WIDTH_MM = 63
const val CARD_HEIGHT_MM = 88

internal const val BLACK = 0xFF000000.toInt()
internal const val WHITE = 0xFFFFFFFF.toInt()

/** How a region mask marks the frame, and the calmer middle of boxes that are printed like it. */
internal const val FRAME = 0xFF00FF00.toInt()
internal const val CALM_FRAME = 0xFF009966.toInt()
internal const val PANEL = 0xFF0000FF.toInt()

internal fun red(p: Int) = (p shr 16 and 0xFF) / 255f
internal fun green(p: Int) = (p shr 8 and 0xFF) / 255f
internal fun blue(p: Int) = (p and 0xFF) / 255f
internal fun light(p: Int) = 0.299f * red(p) + 0.587f * green(p) + 0.114f * blue(p)
internal fun brightest(p: Int) = maxOf(red(p), green(p), blue(p))

/** Roughly how far a point is outside a box with round corners, negative inside. */
internal fun outsideBox(x: Float, y: Float, left: Int, top: Int, width: Int, height: Int, radius: Float): Float {
    val dx = abs(x - left - width / 2f) - width / 2f + radius
    val dy = abs(y - top - height / 2f) - height / 2f + radius
    return hypot(maxOf(dx, 0f), maxOf(dy, 0f)) + minOf(maxOf(dx, dy), 0f) - radius
}
