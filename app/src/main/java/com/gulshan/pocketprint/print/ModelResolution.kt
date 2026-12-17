package com.gulshan.pocketprint.print

/**
 * The print resolution a TSC model name gives away, or null when it says
 * nothing.
 *
 * Setup used to assume 203 dpi for every label printer. A TSC TE310 is 300 dpi,
 * so everything sized in dots - fonts, margins, barcode bars, the raster width
 * a picture was scaled to - printed at 203/300 of its size: a 4 x 6 in layout
 * landed in a 69 x 103 mm corner of the label, which was reported as "4 x 6
 * labels print at 75 x 75". TSPL has no command that reports the resolution,
 * but the model it does report encodes it.
 *
 * TSC's numbering puts the resolution in the first digit after the family
 * letters: TE210 / TE310, TTP-244 / TTP-344, TC200 / TC300, TX200 / TX300 /
 * TX600, RE210 / RE310, MH240 / MH340 / MH640. A 2 or a 4 there is 203 dpi
 * (TTP-244 is the 203 dpi one, TTP-247 too), a 3 is 300 and a 6 is 600.
 *
 * Only TSC family prefixes are matched. Other makers number differently - a
 * Zenpert 3R20P is a 203 dpi printer whose name merely starts with a 3 - and
 * a wrong guess here is worse than none, because none falls back to whatever
 * the printer was already set to.
 */
fun dpiForModel(model: String?): Int? {
    val name = model?.trim()?.uppercase() ?: return null
    val match = TSC_MODEL.find(name) ?: return null
    return when (match.groupValues[1]) {
        "2", "4" -> 203
        "3" -> 300
        "6" -> 600
        else -> null
    }
}

/** A TSC family prefix, an optional dash or space, then the first digit of the number. */
private val TSC_MODEL =
    Regex("""^(?:TTP|TDP|TE|TC|TX|TA|DA|RE|ML|MH|MB|MX|ME|TH|TT)[- ]?(\d)\d\d""")
