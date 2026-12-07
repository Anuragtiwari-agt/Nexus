package com.nexusremote.network.api

import com.nexusremote.network.protocol.DiscoveryApiResponse
import com.nexusremote.network.protocol.FileUploadResponseDto
import com.nexusremote.network.protocol.PairingRequestDto
import com.nexusremote.network.protocol.PairingResponseDto
import okhttp3.MultipartBody
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part
import retrofit2.http.Path
import retrofit2.http.Query
import retrofit2.http.Streaming

interface NexusHostApi {

    @GET("/api/v1/discovery/info")
    suspend fun getDiscoveryInfo(): DiscoveryApiResponse

    @POST("/api/v1/pairing/request")
    suspend fun requestPairing(@Body body: PairingRequestDto): PairingResponseDto

    @GET("/api/v1/pairing/status/{approvalId}")
    suspend fun getPairingStatus(@Path("approvalId") approvalId: String): PairingResponseDto

    @Streaming
    @GET("/api/v1/files/download")
    suspend fun downloadFile(
        @Query("path") path: String,
        @Header("X-Device-Id") deviceId: String,
        @Header("X-Auth-Token") authToken: String,
    ): Response<ResponseBody>

    @Multipart
    @POST("/api/v1/files/upload")
    suspend fun uploadFile(
        @Query("target_dir") targetDir: String,
        @Query("expected_sha256") expectedSha256: String?,
        @Header("X-Device-Id") deviceId: String,
        @Header("X-Auth-Token") authToken: String,
        @Part file: MultipartBody.Part,
    ): FileUploadResponseDto
}
