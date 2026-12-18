package id.haho.muslimdaily.core.share

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File

/** Files shared out of the app live in the cache `export/` folder, served by our FileProvider. */
object ShareFiles {
    /** The cache folder for files handed to other apps (created if missing). Call off the main thread. */
    fun exportDir(context: Context): File = File(context.cacheDir, "export").apply { mkdirs() }

    fun uriFor(context: Context, file: File): Uri =
        FileProvider.getUriForFile(context, "${context.packageName}.files", file)

    /** Offers [file] to the share sheet with [text] alongside. */
    fun share(context: Context, file: File, mime: String, text: String, chooserTitle: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mime
            putExtra(Intent.EXTRA_STREAM, uriFor(context, file))
            putExtra(Intent.EXTRA_TEXT, text)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, chooserTitle))
    }
}
