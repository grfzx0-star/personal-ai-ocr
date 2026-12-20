package app.personalocr

import android.graphics.Bitmap
import com.googlecode.tesseract.android.TessBaseAPI
import java.io.File

/**
 * Tesseract-based engine. TessBaseAPI is not thread-safe: use one instance of this class from one
 * thread only (MainActivity uses a single-thread executor).
 *
 * Routing here is PAGE-level only. Line-level routing is deliberately not implemented until the
 * benchmark in docs/VERIFICATION_PLAN.md (T1/T2) shows it is needed.
 */
class TesseractOcrEngine(
    private val dataRoot: File,
    private val strategy: OcrStrategy
) : OcrEngine {

    private class Pass(val text: String, val confidence: Int)

    private val apis = HashMap<String, TessBaseAPI>()

    private fun api(lang: String): TessBaseAPI {
        apis[lang]?.let { return it }
        val api = TessBaseAPI()
        if (!api.init(dataRoot.absolutePath, lang)) {
            api.recycle()
            throw IllegalStateException("Tesseract init failed for '$lang'")
        }
        apis[lang] = api
        return api
    }

    private fun run(lang: String, bitmap: Bitmap): Pass {
        val api = api(lang)
        api.setImage(bitmap)
        val text = api.getUTF8Text() ?: ""
        val conf = api.meanConfidence()
        api.clear()
        return Pass(text, conf)
    }

    override fun recognize(bitmap: Bitmap): OcrResult = when (strategy) {
        OcrStrategy.COMBINED -> {
            val p = run("ara+deu+eng", bitmap)
            OcrResult(p.text.trim(), p.confidence, "combined")
        }
        OcrStrategy.PAGE_ROUTED -> {
            val arabic = run("ara", bitmap)
            val latin = run("deu+eng", bitmap)
            val arabicScore = arabic.confidence * ScriptDetector.share(arabic.text, Script.ARABIC)
            val latinScore = latin.confidence * ScriptDetector.share(latin.text, Script.LATIN)
            if (arabicScore > latinScore) {
                OcrResult(arabic.text.trim(), arabic.confidence, "routed:ara")
            } else {
                OcrResult(latin.text.trim(), latin.confidence, "routed:latin")
            }
        }
    }

    override fun close() {
        for (api in apis.values) api.recycle()
        apis.clear()
    }
}
