package com.example.data.backup

import android.content.Context
import android.net.Uri
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object LocalBackupStorage {
    fun defaultBackupFilename(nowMs: Long = System.currentTimeMillis()): String {
        val dateStamp = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(nowMs))
        return "nextstep-backup-$dateStamp.json"
    }

    suspend fun writeBackupToUri(
        context: Context,
        uri: Uri,
        archive: BackupArchiveV1,
    ) = withContext(Dispatchers.IO) {
        val payload = BackupCodec.encode(archive)
        val outputStream = context.contentResolver.openOutputStream(uri, "wt")
            ?: context.contentResolver.openOutputStream(uri)
            ?: throw IOException("Unable to open destination file for writing.")
        outputStream.bufferedWriter(Charsets.UTF_8).use { writer ->
            writer.write(payload)
            writer.flush()
        }
    }

    suspend fun readAndValidateBackupFromUri(
        context: Context,
        uri: Uri,
    ): BackupArchivePreview = withContext(Dispatchers.IO) {
        val inputStream = context.contentResolver.openInputStream(uri)
            ?: throw IOException("Unable to open the selected backup file.")
        val rawJson = inputStream.bufferedReader(Charsets.UTF_8).use { reader ->
            reader.readText()
        }
        BackupCodec.decodeAndValidate(rawJson)
    }
}
