package com.backupmymedia.app.data.repository

import com.backupmymedia.app.data.api.ApiService
import com.backupmymedia.app.data.model.HashCheckRequest
import com.backupmymedia.app.data.model.Photo
import com.backupmymedia.app.data.model.TagGroups
import com.backupmymedia.app.data.model.UploadResponse
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PhotoRepository @Inject constructor(
    private val api: ApiService,
) {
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

    suspend fun checkExistingHashes(hashes: List<String>): Set<String> {
        if (hashes.isEmpty()) return emptySet()
        return api.checkHashes(HashCheckRequest(hashes)).existing.toSet()
    }

    suspend fun uploadFiles(files: List<File>): UploadResponse {
        val parts = files.map { file ->
            val requestBody = file.asRequestBody("image/jpeg".toMediaType())
            MultipartBody.Part.createFormData("photos", file.name, requestBody)
        }
        // Pass null for optional tags/force fields
        return api.uploadPhotos(photos = parts, tags = null, force = null)
    }
}
