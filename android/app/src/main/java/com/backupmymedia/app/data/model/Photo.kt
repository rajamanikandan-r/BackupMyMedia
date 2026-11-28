package com.backupmymedia.app.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class Photo(
    val name: String = "",
    @SerialName("orig_url")  val origUrl: String = "",
    @SerialName("thumb_url") val thumbUrl: String = "",
    val tags: List<String> = emptyList(),
    @SerialName("date_taken") val dateTaken: String = "",
    val camera: String = "",
    val make: String = "",
    val location: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    @SerialName("file_size") val fileSize: Long = 0L,
    @SerialName("content_hash") val contentHash: String = "",
)

@Serializable
data class PhotosResponse(
    val photos: List<Photo>,
    val total: Int,
    val page: Int,
    @SerialName("total_pages") val totalPages: Int,
)

@Serializable
data class TagGroups(
    val locations: List<String> = emptyList(),
    val years: List<String> = emptyList(),
    val cameras: List<String> = emptyList(),
    val user: List<String> = emptyList(),
)

@Serializable
data class TagsResponse(
    @SerialName("tag_groups") val tagGroups: TagGroups,
    val total: Int,
)

@Serializable
data class AuthRequest(
    @SerialName("id_token") val idToken: String,
)

@Serializable
data class AuthResponse(
    val token: String,
    val email: String,
)

@Serializable
data class UploadResult(
    val name: String,
    val status: String,  // "uploaded" | "skipped"
)

@Serializable
data class UploadResponse(
    val uploaded: Int,
    val skipped: Int,
    val results: List<UploadResult>,
)

@Serializable
data class HashCheckRequest(
    val hashes: List<String>,
)

@Serializable
data class HashCheckResponse(
    val existing: List<String>,
)
