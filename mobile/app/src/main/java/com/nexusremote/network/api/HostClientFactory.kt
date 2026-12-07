package com.nexusremote.network.api

import com.nexusremote.BuildConfig
import com.nexusremote.security.authentication.FingerprintCapturingTrustManager
import com.nexusremote.security.authentication.TlsPinningFactory
import kotlinx.serialization.json.Json
import okhttp3.ConnectionSpec
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.TlsVersion
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class HostClientFactory @Inject constructor(
    private val json: Json,
) {
    private val tlsSpec = ConnectionSpec.Builder(ConnectionSpec.MODERN_TLS)
        .tlsVersions(TlsVersion.TLS_1_3, TlsVersion.TLS_1_2)
        .build()

    private fun createLoggingInterceptor(): HttpLoggingInterceptor {
        return HttpLoggingInterceptor().apply {
            level = if (BuildConfig.DEBUG) HttpLoggingInterceptor.Level.BASIC else HttpLoggingInterceptor.Level.NONE
            redactHeader("X-Auth-Token")
            redactHeader("Authorization")
        }
    }

    fun createPinnedOkHttpClient(
        host: String,
        expectedFingerprintSha256: String,
        readTimeoutSeconds: Long = 30L,
    ): OkHttpClient {
        val (sslFactory, trustManager) = TlsPinningFactory.createPinnedSsl(expectedFingerprintSha256)
        return OkHttpClient.Builder()
            .connectionSpecs(listOf(tlsSpec))
            .sslSocketFactory(sslFactory, trustManager)
            .hostnameVerifier(TlsPinningFactory.createFingerprintHostnameVerifier(host))
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(readTimeoutSeconds, TimeUnit.SECONDS)
            .writeTimeout(60, TimeUnit.SECONDS)
            .pingInterval(5, TimeUnit.SECONDS)
            .addInterceptor(createLoggingInterceptor())
            .build()
    }

    fun createDiscoveryClient(host: String): Pair<OkHttpClient, FingerprintCapturingTrustManager> {
        val (sslFactory, capturingTrust) = TlsPinningFactory.createDiscoveryCaptureSsl()
        val client = OkHttpClient.Builder()
            .connectionSpecs(listOf(tlsSpec))
            .sslSocketFactory(sslFactory, capturingTrust)
            .hostnameVerifier(TlsPinningFactory.createFingerprintHostnameVerifier(host))
            .connectTimeout(6, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .addInterceptor(createLoggingInterceptor())
            .build()
        return client to capturingTrust
    }

    fun createPinnedApi(host: String, port: Int, expectedFingerprintSha256: String): NexusHostApi {
        val client = createPinnedOkHttpClient(host, expectedFingerprintSha256, readTimeoutSeconds = 120L)
        return Retrofit.Builder()
            .baseUrl("https://$host:$port/")
            .client(client)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(NexusHostApi::class.java)
    }

    fun createDiscoveryApi(host: String, port: Int): Pair<NexusHostApi, FingerprintCapturingTrustManager> {
        val (client, tm) = createDiscoveryClient(host)
        val api = Retrofit.Builder()
            .baseUrl("https://$host:$port/")
            .client(client)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(NexusHostApi::class.java)
        return api to tm
    }
}
