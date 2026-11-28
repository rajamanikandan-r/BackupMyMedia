package com.backupmymedia.app.data.api

import com.backupmymedia.app.data.repository.TokenRepository
import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.Response
import javax.inject.Inject

/**
 * Attaches the stored JWT as a Bearer token on every request,
 * except the auth endpoint itself.
 */
class AuthInterceptor @Inject constructor(
    private val tokenRepository: TokenRepository,
) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        // Skip auth header for the login endpoint
        if (request.url.pathSegments.contains("auth")) {
            return chain.proceed(request)
        }
        val token = runBlocking { tokenRepository.getToken() }
        val newRequest = if (token != null) {
            request.newBuilder()
                .addHeader("Authorization", "Bearer $token")
                .build()
        } else {
            request
        }
        return chain.proceed(newRequest)
    }
}
