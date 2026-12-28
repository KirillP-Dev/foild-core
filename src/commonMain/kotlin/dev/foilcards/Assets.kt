package dev.foilcards

/** Where the pictures in assets/watermarks lie on a card. */
const val WATERMARK_LEFT = 50
const val WATERMARK_TOP = 585

/** The symbols of mana foil. They repeat, at [MANA_SCALE] pixels per mm, and start from a random place. */
const val MANA_PATTERN = "patterns/mana.webp"
const val MANA_SCALE = 12

/** The five symbols alone, side by side in squares. Much smaller to download. */
const val MANA_SYMBOLS = "patterns/mana_symbols.webp"

private val WITH_CROWN = setOf(Mask.M15, Mask.M15_EXTENDED, Mask.M15_EXTENDED_SHORT, Mask.BORDERLESS, Mask.BORDERLESS_SHORT)

fun maskFile(card: Card, foil: Foil): String = when {
    foil == Foil.GILDED -> "masks/art_deco_gilded.webp"
    card.crown && card.mask in WITH_CROWN -> "masks/${card.mask}_legendary.webp"
    else -> "masks/${card.mask}.webp"
}

/** The picture with the pattern, ink or ribs of a foil. The app shows a card without it when the file doesn't exist. */
fun patternFile(card: Card, foil: Foil): String? = when (foil) {
    Foil.DRAGONSCALE -> "patterns/dragonscale.webp"
    Foil.MANA -> MANA_PATTERN
    Foil.INVISIBLE_INK, Foil.FACET, Foil.GOLD, Foil.METALLIC_INK, Foil.METALLIC_LINES, Foil.TEXTURED, Foil.STEP_AND_COMPLEAT ->
        card.varnish?.let { "patterns/$it.webp" }
    else -> null
}

/** Where the artwork, frame, boxes and stamp of this very card are. Changes [mask], the picture from [maskFile]. */
fun regionsOf(card: Card, foil: Foil, mask: IntArray, width: Int, height: Int): IntArray {
    if (foil == Foil.GILDED) return gildedRegions(mask, width, height, card)
    card.stamp?.let { addStamp(mask, width, height, it) }
    card.powerBox?.let { addPowerBox(mask, width, height, it) }
    card.faceMarks?.let { addFaceMarks(mask, width, height, it) }
    return mask
}
