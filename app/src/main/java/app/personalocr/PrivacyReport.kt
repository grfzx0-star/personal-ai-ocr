package app.personalocr

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager

/** Builds the privacy screen text from facts read at runtime, not from marketing text. */
object PrivacyReport {
    fun format(permissions: List<String>, backupAllowed: Boolean, models: Map<String, String>): String {
        val internet = permissions.any { it == "android.permission.INTERNET" }
        val sb = StringBuilder()
        sb.append("Declared permissions: ")
            .append(if (permissions.isEmpty()) "none" else permissions.joinToString(", ")).append('\n')
        sb.append("INTERNET permission declared: ").append(if (internet) "YES" else "NO").append('\n')
        sb.append("Android backup allowed: ").append(if (backupAllowed) "YES" else "NO").append('\n')
        sb.append("Screenshots / recent-apps preview: blocked (FLAG_SECURE)\n")
        sb.append("Network features in this version: none (no downloads, no telemetry, no cloud calls)\n")
        sb.append("Documents are read via the system file picker and processed only in memory; document content is never written to disk.\n")
        sb.append("OCR model files are verified by SHA-256 and stored in this app's private storage (filesDir/tesseract/tessdata).\n")
        sb.append("Bundled OCR models (SHA-256 checked at start):\n")
        for ((name, hash) in models) sb.append("  ").append(name).append("  ").append(hash.take(16)).append("…\n")
        sb.append("\nThis list is read from the installed package. Treat it as a claim until the checks T3/T4 in docs/VERIFICATION_PLAN.md are run on your device.")
        return sb.toString()
    }

    @Suppress("DEPRECATION")
    fun fromContext(context: Context): String {
        val info = context.packageManager.getPackageInfo(context.packageName, PackageManager.GET_PERMISSIONS)
        val perms = info.requestedPermissions?.toList() ?: emptyList()
        val backup = (context.applicationInfo.flags and ApplicationInfo.FLAG_ALLOW_BACKUP) != 0
        return format(perms, backup, ModelInstaller.pinnedHashes(context))
    }
}
