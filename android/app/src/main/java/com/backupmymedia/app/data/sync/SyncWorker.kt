package com.backupmymedia.app.data.sync

import android.content.Context
import android.net.Uri
import android.provider.MediaStore
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.WorkerParameters
import com.backupmymedia.app.data.repository.PhotoRepository
import com.backupmymedia.app.util.Md5Util
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import java.io.File

/**
 * Background worker that:
 * 1. Scans device photos (MediaStore)
 * 2. Computes MD5 hashes of photos not yet uploaded
 * 3. Checks which hashes already exist in the vault (batch API call)
 * 4. Uploads the new ones in batches of 5
 *
 * Progress is reported via setProgress() so the UI can observe it.
 */
@HiltWorker
class SyncWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted workerParams: WorkerParameters,
    private val photoRepository: PhotoRepository,
) : CoroutineWorker(appContext, workerParams) {

    companion object {
        const val KEY_PROGRESS_TOTAL = "progress_total"
        const val KEY_PROGRESS_DONE = "progress_done"
        const val KEY_PROGRESS_UPLOADED = "progress_uploaded"
        const val KEY_PROGRESS_SKIPPED = "progress_skipped"
        const val KEY_PROGRESS_MESSAGE = "progress_message"
        const val BATCH_SIZE = 5
        const val HASH_BATCH_SIZE = 100
    }

    override suspend fun doWork(): Result {
        return try {
            reportProgress("Scanning device photos…", 0, 0, 0, 0)

            val devicePhotos = scanDevicePhotos()
            val total = devicePhotos.size
            if (total == 0) {
                reportProgress("No photos found on device.", 0, 0, 0, 0)
                return Result.success()
            }

            reportProgress("Checking $total photos against vault…", total, 0, 0, 0)

            // Compute hashes in chunks and check against the server
            val toUpload = mutableListOf<File>()
            var checked = 0
            for (chunk in devicePhotos.chunked(HASH_BATCH_SIZE)) {
                val hashMap = chunk.associate { file ->
                    Md5Util.md5(file) to file
                }
                val existingHashes = photoRepository.checkExistingHashes(hashMap.keys.toList())
                for ((hash, file) in hashMap) {
                    if (hash !in existingHashes) {
                        toUpload.add(file)
                    }
                }
                checked += chunk.size
                reportProgress("Checked $checked/$total…", total, checked, 0, 0)
            }

            if (toUpload.isEmpty()) {
                reportProgress("All photos already in vault. Nothing to upload.", total, total, 0, total)
                return Result.success()
            }

            reportProgress("Uploading ${toUpload.size} new photos…", toUpload.size, 0, 0, 0)

            var uploaded = 0
            var skipped = 0
            for (batch in toUpload.chunked(BATCH_SIZE)) {
                val response = photoRepository.uploadFiles(batch)
                uploaded += response.uploaded
                skipped += response.skipped
                reportProgress(
                    "Uploaded $uploaded/${toUpload.size}…",
                    toUpload.size, uploaded + skipped, uploaded, skipped
                )
            }

            reportProgress(
                "Sync complete. $uploaded uploaded, $skipped skipped.",
                toUpload.size, toUpload.size, uploaded, skipped
            )
            Result.success()
        } catch (e: Exception) {
            reportProgress("Sync failed: ${e.message}", 0, 0, 0, 0)
            Result.failure()
        }
    }

    private suspend fun reportProgress(
        message: String,
        total: Int,
        done: Int,
        uploaded: Int,
        skipped: Int,
    ) {
        setProgress(
            Data.Builder()
                .putString(KEY_PROGRESS_MESSAGE, message)
                .putInt(KEY_PROGRESS_TOTAL, total)
                .putInt(KEY_PROGRESS_DONE, done)
                .putInt(KEY_PROGRESS_UPLOADED, uploaded)
                .putInt(KEY_PROGRESS_SKIPPED, skipped)
                .build()
        )
    }

    /**
     * Query MediaStore for all JPEG/PNG images on the device.
     * Returns them as File objects (only files that exist and are readable).
     */
    private fun scanDevicePhotos(): List<File> {
        val files = mutableListOf<File>()
        val projection = arrayOf(
            MediaStore.Images.Media._ID,
            MediaStore.Images.Media.DATA,
            MediaStore.Images.Media.MIME_TYPE,
        )
        val selection = "${MediaStore.Images.Media.MIME_TYPE} IN (?,?)"
        val selectionArgs = arrayOf("image/jpeg", "image/png")
        val sortOrder = "${MediaStore.Images.Media.DATE_ADDED} DESC"

        applicationContext.contentResolver.query(
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
            projection,
            selection,
            selectionArgs,
            sortOrder,
        )?.use { cursor ->
            val dataColumn = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DATA)
            while (cursor.moveToNext()) {
                val path = cursor.getString(dataColumn) ?: continue
                val file = File(path)
                if (file.exists() && file.canRead()) {
                    files.add(file)
                }
            }
        }
        return files
    }
}
