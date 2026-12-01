package com.ezanvakti.app.data.remote

import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

interface QuranFoundationApiService {
    @GET("chapter_recitations/{recitation_id}/{chapter_id}")
    suspend fun getChapterRecitation(
        @Path("recitation_id") recitationId: Int,
        @Path("chapter_id") chapterId: Int,
        @Query("segments") segments: Boolean
    ): ChapterRecitationResponse
}
