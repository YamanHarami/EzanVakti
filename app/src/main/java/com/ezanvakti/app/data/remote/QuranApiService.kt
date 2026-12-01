package com.ezanvakti.app.data.remote

import retrofit2.http.GET
import retrofit2.http.Path

interface QuranApiService {
    @GET("surah")
    suspend fun getSurahs(): QuranResponse<List<SurahDto>>

    // Fetches multiple editions at once: Original Arabic (Uthmani), Translation, Turkish Transliteration and Audio
    @GET("surah/{number}/editions/quran-uthmani,{translationId},tr.transliteration,{reciterId}")
    suspend fun getSurahDetail(
        @Path("number") number: Int,
        @Path("translationId") translationId: String,
        @Path("reciterId") reciterId: String
    ): QuranResponse<List<SurahDetailDto>>
    @GET("juz/{number}/{edition}")
    suspend fun getJuzDetailSingle(
        @Path("number") number: Int,
        @Path("edition") edition: String
    ): QuranResponse<JuzDetailDto>
}
