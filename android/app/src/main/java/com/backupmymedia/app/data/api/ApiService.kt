package com.backupmymedia.app.data.api

import com.backupmymedia.app.data.model.AuthRequest
import com.backupmymedia.app.data.model.AuthResponse
import com.backupmymedia.app.data.model.HashCheckRequest
import com.backupmymedia.app.data.model.HashCheckResponse
import com.backupmymedia.app.data.model.PhotosResponse
import com.backupmymedia.app.data.model.TagsResponse
import com.backupmymedia.app.data.model.UploadResponse
import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part
import retrofit2.http.Query

interface ApiService {

    @POST("api/auth/google")
    suspend fun authWithGoogle(@Body request: AuthRequest): AuthResponse

    // No default values on Retrofit interface methods — callers must pass all params explicitly
    @GET("api/photos")
    suspend fun getPhotos(
        @Query("tags") tags: List<String>,
        @Query("page") page: Int,
        @Query("per_page") perPage: Int,
    ): PhotosResponse

    @GET("api/tags")
    suspend fun getTags(): TagsResponse

    @Multipart
    @POST("api/upload")
    suspend fun uploadPhotos(
        @Part photos: List<MultipartBody.Part>,
        @Part("tags") tags: RequestBody?,
        @Part("force") force: RequestBody?,
    ): UploadResponse

    @POST("api/hashes")
    suspend fun checkHashes(@Body request: HashCheckRequest): HashCheckResponse
}
