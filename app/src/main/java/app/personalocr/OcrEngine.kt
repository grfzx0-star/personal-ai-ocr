package app.personalocr

import android.graphics.Bitmap

enum class OcrStrategy {
    /** One pass with all three languages loaded together: ara+deu+eng. */
    COMBINED,

    /** Two language-specific passes (ara) and (deu+eng); the better-scoring page result wins. */
    PAGE_ROUTED
}

data class OcrResult(val text: String, val meanConfidence: Int, val label: String)

interface OcrEngine : AutoCloseable {
    fun recognize(bitmap: Bitmap): OcrResult
}
