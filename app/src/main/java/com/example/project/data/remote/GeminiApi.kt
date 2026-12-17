package com.example.project.data.remote

import retrofit2.http.Body
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Path

/**
 * Retrofit interface for Gemini REST endpoints (`embedContent`, `batchEmbedContents`, `generateContent`).
 * API keys are supplied strictly via the `x-goog-api-key` header (never in URL query strings).
 */
interface GeminiApi {

    @POST("v1beta/models/{model}:embedContent")
    suspend fun embedContent(
        @Path("model") model: String,
        @Header("x-goog-api-key") apiKey: String,
        @Body request: EmbedContentRequest
    ): EmbedContentResponse

    @POST("v1beta/models/{model}:batchEmbedContents")
    suspend fun batchEmbedContents(
        @Path("model") model: String,
        @Header("x-goog-api-key") apiKey: String,
        @Body request: BatchEmbedContentsRequest
    ): BatchEmbedContentsResponse

    @POST("v1beta/models/{model}:generateContent")
    suspend fun generateContent(
        @Path("model") model: String,
        @Header("x-goog-api-key") apiKey: String,
        @Body request: GenerateContentRequest
    ): GenerateContentResponse
}
