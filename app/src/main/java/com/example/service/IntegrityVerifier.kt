package com.example.service

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.security.MessageDigest

data class DigestResult(
    val fileName: String,
    val fileSizeBytes: Long,
    val algorithm: String,
    val digestHex: String
)

class IntegrityVerifier(private val context: Context) {

    suspend fun computeDigest(
        uri: Uri,
        algorithm: String = "SHA-256",
        onProgress: (bytesRead: Long, totalBytes: Long, fileName: String) -> Unit = { _, _, _ -> }
    ): Result<DigestResult> = withContext(Dispatchers.IO) {
        runCatching {
            val (name, size) = queryMeta(uri)
            val md = MessageDigest.getInstance(algorithm)
            val buffer = ByteArray(64 * 1024)
            var totalRead = 0L

            val stream = context.contentResolver.openInputStream(uri)
                ?: throw IllegalStateException("Could not open selected file for reading.")

            stream.use { input ->
                var read: Int
                while (input.read(buffer).also { read = it } != -1) {
                    md.update(buffer, 0, read)
                    totalRead += read
                    if (totalRead % (512 * 1024) < buffer.size || (size > 0 && totalRead >= size)) {
                        onProgress(totalRead, size, name)
                    }
                }
            }
            val hex = md.digest().joinToString("") { "%02x".format(it) }
            DigestResult(
                fileName = name,
                fileSizeBytes = if (size > 0) size else totalRead,
                algorithm = algorithm,
                digestHex = hex
            )
        }
    }

    private fun queryMeta(uri: Uri): Pair<String, Long> {
        var name = uri.lastPathSegment ?: "selected_file"
        var size = 0L
        runCatching {
            context.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (nameIdx >= 0 && !cursor.isNull(nameIdx)) name = cursor.getString(nameIdx)
                    if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) size = cursor.getLong(sizeIdx)
                }
            }
        }
        return name to size
    }
}
