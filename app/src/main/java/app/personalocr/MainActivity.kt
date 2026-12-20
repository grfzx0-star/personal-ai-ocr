package app.personalocr

import android.app.Activity
import android.app.AlertDialog
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.Debug
import android.os.SystemClock
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.ScrollView
import android.widget.TextView
import java.util.concurrent.Executors

class MainActivity : Activity() {
    private val executor = Executors.newSingleThreadExecutor()
    private lateinit var status: TextView
    private lateinit var result: TextView
    private lateinit var routed: RadioButton
    private lateinit var pickButton: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE)

        val column = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(16), dp(16), dp(16))
        }
        column.addView(TextView(this).apply { text = "Personal OCR"; textSize = 22f })
        column.addView(TextView(this).apply { text = "Offline OCR: Arabic · German · English (v0.1, no network permission)" })

        pickButton = Button(this).apply { text = "Choose document (image, PDF, DOCX, TXT)"; setOnClickListener { pick() } }
        column.addView(pickButton)

        val group = RadioGroup(this)
        val combined = RadioButton(this).apply { text = "Combined pass (ara+deu+eng)"; isChecked = true; id = View.generateViewId() }
        routed = RadioButton(this).apply { text = "Page-routed (ara vs deu+eng)"; id = View.generateViewId() }
        group.addView(combined)
        group.addView(routed)
        column.addView(group)

        column.addView(Button(this).apply { text = "Privacy & permissions"; setOnClickListener { showPrivacy() } })
        status = TextView(this).apply { text = "Ready." }
        column.addView(status)
        result = TextView(this).apply {
            textSize = 16f
            setTextIsSelectable(true)
            textDirection = View.TEXT_DIRECTION_FIRST_STRONG
        }
        column.addView(result)
        column.addView(Button(this).apply { text = "Copy text"; setOnClickListener { copy() } })
        column.addView(Button(this).apply { text = "Clear"; setOnClickListener { result.text = ""; status.text = "Cleared." } })

        setContentView(ScrollView(this).apply {
            addView(column, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        })
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private fun pick() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "*/*"
            putExtra(Intent.EXTRA_MIME_TYPES, arrayOf("image/*", "application/pdf", "text/plain", DocumentImporter.DOCX_MIME))
        }
        @Suppress("DEPRECATION")
        startActivityForResult(intent, REQ_PICK)
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        @Suppress("DEPRECATION")
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQ_PICK && resultCode == RESULT_OK) data?.data?.let { process(it) }
    }

    private fun process(uri: Uri) {
        val strategy = if (routed.isChecked) OcrStrategy.PAGE_ROUTED else OcrStrategy.COMBINED
        pickButton.isEnabled = false
        status.text = "Working…"
        result.text = ""
        executor.execute {
            val started = SystemClock.elapsedRealtime()
            try {
                val out = StringBuilder()
                val confidences = ArrayList<String>()
                DocumentImporter.open(contentResolver, uri).use { doc ->
                    when (doc) {
                        is OpenedDocument.TextDoc -> out.append(doc.text)
                        is OpenedDocument.PageDoc -> {
                            val root = ModelInstaller.install(this)
                            TesseractOcrEngine(root, strategy).use { engine ->
                                for (i in 0 until doc.pageCount) {
                                    val bitmap = doc.page(i)
                                    try {
                                        val r = engine.recognize(bitmap)
                                        if (doc.pageCount > 1) out.append("\n— page ${i + 1} —\n")
                                        out.append(r.text).append('\n')
                                        confidences.add("${r.meanConfidence}(${r.label})")
                                    } finally {
                                        doc.release(bitmap)
                                    }
                                }
                            }
                        }
                    }
                    val seconds = (SystemClock.elapsedRealtime() - started) / 1000.0
                    val nativeMb = Debug.getNativeHeapAllocatedSize() / (1024 * 1024)
                    val javaMb = (Runtime.getRuntime().totalMemory() - Runtime.getRuntime().freeMemory()) / (1024 * 1024)
                    val info = "Done: ${doc.label}, %.1f s, confidence per page: %s, native heap %d MB, java heap %d MB"
                        .format(seconds, if (confidences.isEmpty()) "n/a" else confidences.joinToString(), nativeMb, javaMb)
                    runOnUiThread { result.text = out.toString().trim(); status.text = info; pickButton.isEnabled = true }
                }
            } catch (t: Throwable) {
                // Only the error class is shown: messages could contain document-derived data.
                runOnUiThread { status.text = "Failed: ${t.javaClass.simpleName}"; pickButton.isEnabled = true }
            }
        }
    }

    private fun showPrivacy() {
        AlertDialog.Builder(this)
            .setTitle("Privacy & permissions")
            .setMessage(PrivacyReport.fromContext(this))
            .setPositiveButton("OK", null)
            .show()
    }

    private fun copy() {
        val cm = getSystemService(CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText("ocr", result.text))
        status.text = "Copied to clipboard (other apps can read the clipboard)."
    }

    override fun onDestroy() {
        executor.shutdown()
        super.onDestroy()
    }

    private companion object {
        const val REQ_PICK = 1001
    }
}
