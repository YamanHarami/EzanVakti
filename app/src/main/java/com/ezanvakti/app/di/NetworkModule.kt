package com.ezanvakti.app.di

import com.ezanvakti.app.data.remote.ApiService
import com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    private val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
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
            .connectTimeout(20, java.util.concurrent.TimeUnit.SECONDS)
            .readTimeout(30, java.util.concurrent.TimeUnit.SECONDS)
            .writeTimeout(20, java.util.concurrent.TimeUnit.SECONDS)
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
        return Retrofit.Builder()
            .baseUrl("https://nominatim.openstreetmap.org/")
            .client(okHttpClient)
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
