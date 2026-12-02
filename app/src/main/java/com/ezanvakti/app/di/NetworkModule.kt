package com.ezanvakti.app.di

import com.ezanvakti.app.data.remote.ApiService
import com.ezanvakti.app.data.remote.ImsakiyemApiService
import com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.serialization.json.Json
import okhttp3.Dns
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import java.net.Inet6Address
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    private val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
    }

    /**
     * Prioritizes IPv4 (A) records ahead of IPv6 (AAAA) records while preserving IPv6 as fallback.
     * Prevents OkHttp 4.x sequential connect timeouts when VPN/mesh interfaces (e.g. Tailscale
     * fd7a:115c:a1e0::/48) cause Android DNS to return unreachable IPv6 addresses first on IPv4-only ISPs.
     */
    private val preferIpv4Dns: Dns = object : Dns {
        override fun lookup(hostname: String): List<java.net.InetAddress> {
            return Dns.SYSTEM.lookup(hostname).sortedBy { it is Inet6Address }
        }
    }

    @Provides
    @Singleton
    fun provideOkHttpClient(): OkHttpClient {
        val logging = HttpLoggingInterceptor().apply {
            level = if (com.ezanvakti.app.BuildConfig.DEBUG) {
                HttpLoggingInterceptor.Level.BASIC
            } else {
                HttpLoggingInterceptor.Level.NONE
            }
        }
        return OkHttpClient.Builder()
            .dns(preferIpv4Dns)
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
            .addInterceptor(logging)
            .build()
    }

    @Provides
    @Singleton
    fun provideRetrofit(okHttpClient: OkHttpClient): Retrofit {
        val contentType = "application/json".toMediaTypeOrNull()!!
        return Retrofit.Builder()
            .baseUrl("https://ezanvakti.emushaf.net/") // Real Diyanet Mirror API
            .client(okHttpClient)
            .addConverterFactory(json.asConverterFactory(contentType))
            .build()
    }

    @Provides
    @Singleton
    fun provideApiService(retrofit: Retrofit): ApiService {
        return retrofit.create(ApiService::class.java)
    }

    @Provides
    @Singleton
    fun provideImsakiyemApiService(okHttpClient: OkHttpClient): ImsakiyemApiService {
        val contentType = "application/json".toMediaTypeOrNull()!!
        return Retrofit.Builder()
            .baseUrl("https://ezanvakti.imsakiyem.com/")
            .client(okHttpClient)
            .addConverterFactory(json.asConverterFactory(contentType))
            .build()
            .create(ImsakiyemApiService::class.java)
    }

    @Provides
    @Singleton
    fun provideQuranApiService(okHttpClient: OkHttpClient): com.ezanvakti.app.data.remote.QuranApiService {
        val contentType = "application/json".toMediaTypeOrNull()!!
        return Retrofit.Builder()
            .baseUrl("https://api.alquran.cloud/v1/")
            .client(okHttpClient)
            .addConverterFactory(json.asConverterFactory(contentType))
            .build()
            .create(com.ezanvakti.app.data.remote.QuranApiService::class.java)
    }

    @Provides
    @Singleton
    fun provideMapApiService(okHttpClient: OkHttpClient): com.ezanvakti.app.ui.map.MapApiService {
        val contentType = "application/json".toMediaTypeOrNull()!!
        // Compliant User-Agent + dedicated timeouts sharing the main connection pool
        val mapHttpClient = okHttpClient.newBuilder()
            .connectTimeout(5, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .addInterceptor { chain ->
                val req = chain.request().newBuilder()
                    .header("User-Agent", com.ezanvakti.app.ui.map.MapApiService.OSM_USER_AGENT)
                    .header("Accept", "application/json")
                    .build()
                chain.proceed(req)
            }
            .build()
        return Retrofit.Builder()
            .baseUrl("https://nominatim.openstreetmap.org/")
            .client(mapHttpClient)
            .addConverterFactory(json.asConverterFactory(contentType))
            .build()
            .create(com.ezanvakti.app.ui.map.MapApiService::class.java)
    }

    @Provides
    @Singleton
    fun provideQuranFoundationApiService(okHttpClient: OkHttpClient): com.ezanvakti.app.data.remote.QuranFoundationApiService {
        val contentType = "application/json".toMediaTypeOrNull()!!
        return Retrofit.Builder()
            .baseUrl("https://api.quran.com/api/v4/")
            .client(okHttpClient)
            .addConverterFactory(json.asConverterFactory(contentType))
            .build()
            .create(com.ezanvakti.app.data.remote.QuranFoundationApiService::class.java)
    }
}
