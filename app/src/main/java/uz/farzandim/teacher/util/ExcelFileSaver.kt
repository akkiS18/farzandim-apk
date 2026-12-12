package uz.farzandim.teacher.util

import android.content.ActivityNotFoundException
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import androidx.core.content.FileProvider
import java.io.File

private const val XLSX_MIME = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"

data class SavedExcelFile(
    val fileName: String,
    val uri: Uri,
    val sizeBytes: Int,
    val locationLabel: String
)

object ExcelFileSaver {

    fun saveXlsx(context: Context, fileName: String, bytes: ByteArray): Result<SavedExcelFile> {
        return try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                put(MediaStore.Downloads.MIME_TYPE, XLSX_MIME)
                put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/Farzandim")
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                ?: return Result.failure(IllegalStateException("Fayl manzilini yaratib bo'lmadi"))
            try {
                resolver.openOutputStream(uri)?.use { out ->
                    out.write(bytes)
                } ?: return Result.failure(IllegalStateException("Fayl oqimini ochib bo'lmadi"))
                values.clear()
                values.put(MediaStore.Downloads.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
            } catch (e: Exception) {
                resolver.delete(uri, null, null)
                throw e
            }
            Result.success(
                SavedExcelFile(
                    fileName = fileName,
                    uri = uri,
                    sizeBytes = bytes.size,
                    locationLabel = "Downloads/Farzandim"
                )
            )
        } else {
            val dir = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
                ?: File(context.cacheDir, "downloads").apply { mkdirs() }
            if (!dir.exists()) dir.mkdirs()
            val file = File(dir, fileName)
            file.writeBytes(bytes)
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            Result.success(
                SavedExcelFile(
                    fileName = fileName,
                    uri = uri,
                    sizeBytes = bytes.size,
                    locationLabel = dir.name
                )
            )
        }
    } catch (e: Exception) {
        Result.failure(e)
    }
    }

    fun openExcelFile(context: Context, uri: Uri) {
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, XLSX_MIME)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        try {
            context.startActivity(Intent.createChooser(intent, "Excel faylni ochish"))
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(context, "Excel ochadigan ilova topilmadi", Toast.LENGTH_SHORT).show()
        }
    }

    fun shareExcelFile(context: Context, uri: Uri, fileName: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = XLSX_MIME
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, fileName)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Hisobotni ulashish"))
    }
}
