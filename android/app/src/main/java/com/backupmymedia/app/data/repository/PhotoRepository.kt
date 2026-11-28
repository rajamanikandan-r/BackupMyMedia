package com.backupmymedia.app.data.repository

import com.backupmymedia.app.data.api.ApiService
import com.backupmymedia.app.data.model.HashCheckRequest
import com.backupmymedia.app.data.model.Photo
import com.backupmymedia.app.data.model.TagGroups
import com.backupmymedia.app.data.model.UploadResponse
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PhotoRepository @Inject constructor(
    private val api: ApiService,
) {
    /**
     * Load one page of photos, optionally filtered by tags.
     * Returns the photos list and total page count.
     */
    suspend fun getPhotos(
        tags: List<String> = emptyList(),
        page: Int = 1,
        perPage: Int = 50,
    ): Pair<List<Photo>, Int> {
        val response = api.getPhotos(tags = tags, page = page, perPage = perPage)
        return response.photos to response.totalPages
    }

    suspend fun getTags(): TagGroups {
        return api.getTags().tagGroups
    }

    /**
     * Check which of the provided MD5 hashes already exist in the vault.
     * Returns the subset that are already backed up.
     */
    suspend fun checkExistingHashes(hashes: List<String>): Set<String> {
        if (hashes.isEmpty()) return emptySet()
        return api.checkHashes(HashCheckRequest(hashes)).existing.toSet()
    }

    /**
     * Upload a list of files. Each file is sent as a separate part named "photos".
     */
    suspend fun uploadFiles(files: List<File>): UploadResponse {
        val parts = files.map { file ->
            val mediaType = "image/jpeg".toMediaType()
            val requestBody = file.asRequestBody(mediaType)
            MultipartBody.Part.createFormData("photos", file.name, requestBody)
        }
        return api.uploadPhotos(photos = parts)
    }
}
