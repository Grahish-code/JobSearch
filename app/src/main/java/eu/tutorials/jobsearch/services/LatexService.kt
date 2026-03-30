package eu.tutorials.jobsearch.screen

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

object LatexService {

    /**
     * Sends the LaTeX code to latex.online, downloads the PDF byte stream,
     * saves it to the Android Downloads folder, and returns the local file URI.
     */
    suspend fun compileAndDownloadPdf(context: Context, latexCode: String, fileName: String = "Tailored_Resume.pdf"): Uri? {
        return withContext(Dispatchers.IO) {
            try {
                // 1. Setup connection to latex.online
                val url = URL("https://latex.online/compile")
                val connection = url.openConnection() as HttpURLConnection
                connection.requestMethod = "POST"
                // latex.online expects standard form-urlencoded data
                connection.setRequestProperty("Content-Type", "application/x-www-form-urlencoded")
                connection.doOutput = true

                // 2. Encode and send the LaTeX string
                val postData = "text=" + URLEncoder.encode(latexCode, "UTF-8")
                OutputStreamWriter(connection.outputStream).use { writer ->
                    writer.write(postData)
                    writer.flush()
                }

                // 3. If compilation is successful, download and save the PDF
                if (connection.responseCode == HttpURLConnection.HTTP_OK) {
                    savePdfToDownloads(context, connection.inputStream, fileName)
                } else {
                    val error = connection.errorStream?.bufferedReader()?.use { it.readText() }
                    Log.e("LatexService", "Compilation Failed: $error")
                    null
                }
            } catch (e: Exception) {
                e.printStackTrace()
                null
            }
        }
    }

    // Safely writes the PDF stream to the user's Downloads folder without needing special permissions
    private fun savePdfToDownloads(context: Context, inputStream: java.io.InputStream, fileName: String): Uri? {
        val resolver = context.contentResolver
        val contentValues = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
            put(MediaStore.MediaColumns.MIME_TYPE, "application/pdf")
            put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
        }

        val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, contentValues)

        uri?.let {
            resolver.openOutputStream(it)?.use { outputStream ->
                inputStream.copyTo(outputStream)
            }
        }
        return uri
    }

    // Helper to instantly open the downloaded PDF in the user's default PDF viewer
    fun openPdf(context: Context, uri: Uri) {
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/pdf")
            flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK
        }
        try {
            context.startActivity(intent)
        } catch (e: Exception) {
            Log.e("LatexService", "No PDF viewer found on device.")
        }
    }
}