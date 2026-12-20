package app.personalocr

enum class Script { ARABIC, LATIN, MIXED, NONE }

data class ScriptCounts(val arabic: Int, val latin: Int, val other: Int) {
    val letters: Int get() = arabic + latin + other
}

/** Pure-Kotlin script statistics used to route/score OCR output. Digits and marks are ignored. */
object ScriptDetector {
    fun count(text: String): ScriptCounts {
        var ar = 0
        var la = 0
        var ot = 0
        var i = 0
        while (i < text.length) {
            val cp = text.codePointAt(i)
            i += Character.charCount(cp)
            if (!Character.isLetter(cp)) continue
            when (Character.UnicodeScript.of(cp)) {
                Character.UnicodeScript.ARABIC -> ar++
                Character.UnicodeScript.LATIN -> la++
                else -> ot++
            }
        }
        return ScriptCounts(ar, la, ot)
    }

    /** Fraction (0..1) of all letters that belong to [script]. */
    fun share(text: String, script: Script): Double {
        val c = count(text)
        if (c.letters == 0) return 0.0
        val n = when (script) {
            Script.ARABIC -> c.arabic
            Script.LATIN -> c.latin
            else -> 0
        }
        return n.toDouble() / c.letters
    }

    fun classify(text: String, dominance: Double = 0.85): Script {
        val c = count(text)
        val main = c.arabic + c.latin
        if (main == 0) return Script.NONE
        val ar = c.arabic.toDouble() / main
        return when {
            ar >= dominance -> Script.ARABIC
            (1.0 - ar) >= dominance -> Script.LATIN
            else -> Script.MIXED
        }
    }
}
