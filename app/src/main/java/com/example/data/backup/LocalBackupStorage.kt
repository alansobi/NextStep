package com.example.data.backup

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.IOException
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object LocalBackupStorage {
    private const val MAX_BACKUP_FILE_BYTES = 128L * 1024L * 1024L
    private const val STREAM_BUFFER_BYTES = 32 * 1024

    fun defaultBackupFilename(nowMs: Long = System.currentTimeMillis()): String {
        val stamp = SimpleDateFormat("yyyy-MM-dd-HHmm", Locale.US).format(Date(nowMs))
        return "nextstep-backup-$stamp.json"
    }

    suspend fun writeBackupToUri(
        context: Context,
        uri: Uri,
        archive: BackupArchiveV1,
    ) = withContext(Dispatchers.IO) {
        val outputStream = openWritableStream(context, uri)
        BufferedOutputStream(outputStream, STREAM_BUFFER_BYTES).use { buffered ->
            BackupCodec.encodeToStream(archive, buffered)
            buffered.flush()
        }
    }

    suspend fun deleteDanglingDocument(context: Context, uri: Uri) = withContext(Dispatchers.IO) {
        runCatching {
            DocumentsContract.deleteDocument(context.contentResolver, uri)
        }
    }

    suspend fun readAndValidateBackupFromUri(
        context: Context,
        uri: Uri,
    ): BackupArchivePreview = withContext(Dispatchers.IO) {
        val reportedSize = runCatching {
            context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { it.length } ?: -1L
        }.getOrDefault(-1L)

        if (reportedSize == 0L) {
            throw IllegalArgumentException("Selected backup file is empty.")
        }
        if (reportedSize > MAX_BACKUP_FILE_BYTES) {
            throw IllegalArgumentException("Selected file is too large to be a NextStep backup.")
        }

        val inputStream = context.contentResolver.openInputStream(uri)
            ?: throw IOException("Unable to open the selected backup file.")

        BufferedInputStream(inputStream, STREAM_BUFFER_BYTES).use { buffered ->
            if (!startsWithJsonObject(buffered)) {
                throw IllegalArgumentException("This file is not a valid NextStep backup.")
            }
            BackupCodec.decodeAndValidateFromStream(buffered)
        }
    }

    private fun openWritableStream(context: Context, uri: Uri): OutputStream {
        val resolver = context.contentResolver
        return runCatching { resolver.openOutputStream(uri, "wt") }.getOrNull()
            ?: runCatching { resolver.openOutputStream(uri, "w") }.getOrNull()
            ?: resolver.openOutputStream(uri)
            ?: throw IOException("Unable to open destination file for writing.")
    }

    private fun startsWithJsonObject(stream: BufferedInputStream): Boolean {
        stream.mark(1024)
        var bytesScanned = 0
        var first = stream.read()
        // Skip optional UTF-8 BOM (0xEF 0xBB 0xBF)
        if (first == 0xEF) {
            val b2 = stream.read()
            val b3 = stream.read()
            bytesScanned += 3
            if (b2 == 0xBB && b3 == 0xBF) {
                first = stream.read()
                bytesScanned++
            } else {
                stream.reset()
                return false
            }
        } else {
            bytesScanned++
        }

        while (first != -1 && bytesScanned <= 512) {
            if (first == '{'.code) {
                stream.reset()
                return true
            }
            if (first != ' '.code && first != '\n'.code && first != '\r'.code && first != '\t'.code) {
                stream.reset()
                return false
            }
            first = stream.read()
            bytesScanned++
        }

        if (first == -1 && bytesScanned <= 1) {
            stream.reset()
            throw IllegalArgumentException("Selected backup file is empty.")
        }
        stream.reset()
        return false
    }
}
