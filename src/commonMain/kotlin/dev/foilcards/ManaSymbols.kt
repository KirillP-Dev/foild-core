package dev.foilcards

import kotlin.math.hypot

/**
 * The mana cost lies on the artwork of some cards. The symbols are printed over solid white, so no foil shows through
 * them. On Future Sight's frame each has a fixed place down the left edge, given as x to y. The Japan showcase has
 * them in a row that ends at the right.
 */
private val PLACES = mapOf(
    Mask.FUTURE to listOf(107 to 154, 81 to 211, 74 to 279, 72 to 347, 84 to 417, 125 to 486),
    Mask.FUTURE_TEXTLESS to listOf(107 to 154, 80 to 221, 80 to 300),
)
private const val RADIUS = 26f

private fun placesOf(card: Card) =
    if (card.mask == Mask.JAPAN_SHOWCASE) List(card.manaSymbols) { 606 - 36 * it to 70 }
    else PLACES[card.mask].orEmpty().take(card.manaSymbols)

internal fun closeManaSymbols(open: FloatArray, width: Int, card: Card) {
    val scale = width / PICTURE_WIDTH
    val radius = if (card.mask == Mask.JAPAN_SHOWCASE) 17.5f else RADIUS
    for ((x, y) in placesOf(card)) {
        for (row in ((y - radius - 1) * scale).toInt()..((y + radius + 1) * scale).toInt()) {
            for (column in ((x - radius - 1) * scale).toInt()..((x + radius + 1) * scale).toInt()) {
                val outside = hypot((column + 0.5f) / scale - x, (row + 0.5f) / scale - y) - radius
                open[row * width + column] *= (outside + 0.5f).coerceIn(0f, 1f)
            }
        }
    }
}
