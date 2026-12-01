package com.ezanvakti.app.domain.repository

import android.util.Log
import com.ezanvakti.app.data.local.dao.QuranDao
import com.ezanvakti.app.data.local.entity.SuraEntity
import com.ezanvakti.app.data.local.entity.VerseEntity
import com.ezanvakti.app.data.remote.QuranApiService
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay

import com.ezanvakti.app.util.QuranAudioDownloader
import com.ezanvakti.app.util.QuranFileScanner
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull
import com.ezanvakti.app.util.AppConstants
import com.ezanvakti.app.util.QuranUtils

@Singleton
class QuranRepositoryImpl @Inject constructor(
    private val quranDao: QuranDao,
    private val verseTimingDao: com.ezanvakti.app.data.local.dao.VerseTimingDao,
    private val quranApiService: QuranApiService,
    private val quranFoundationApiService: com.ezanvakti.app.data.remote.QuranFoundationApiService,
    private val audioDownloader: QuranAudioDownloader,
    private val fileScanner: QuranFileScanner,
    private val preferencesManager: com.ezanvakti.app.util.PreferencesManager
) : QuranRepository {

    override fun getSuras(): Flow<List<SuraEntity>> = quranDao.getAllSuras()

    override fun getVerses(suraId: Int): Flow<List<VerseEntity>> = quranDao.getVersesForSura(suraId)

    override fun getVersesByJuz(juzId: Int): Flow<List<VerseEntity>> = quranDao.getVersesForJuz(juzId)

    override suspend fun fetchSuras() {
        val response = quranApiService.getSurahs()
        if (response.code == 200) {
            val entities = response.data.map { dto ->
                SuraEntity(
                    id = dto.number,
                    name = dto.englishName,
                    nameArabic = dto.name,
                    verseCount = dto.numberOfAyahs,
                    revelationPlace = if (dto.revelationType == AppConstants.QuranMetadata.MECCAN_API_KEY) "Mekke" else "Medine"
                )
            }
            quranDao.insertSuras(entities)
        }
    }

    override suspend fun fetchSurahDetail(suraId: Int, reciterId: String) {
        val cached = quranDao.getVersesForSuraList(suraId)
        val rawLang = preferencesManager.appLanguage.first()
        val resolvedLang = com.ezanvakti.app.util.LanguageUtils.resolveLanguage(rawLang)
        val targetLangCode = if (resolvedLang == AppConstants.Language.GERMAN) "de" else "tr"
        val isCacheValid = cached.isNotEmpty() && cached.all { 
            it.audioUrl?.contains(reciterId) == true && it.translationLang == targetLangCode
        }

        if (isCacheValid) {
             Log.d("QuranDebug", "Sura $suraId already cached with audio for $reciterId, skipping fetch.")
             return
        }

        val translationId = if (resolvedLang == AppConstants.Language.GERMAN) "de.bubenheim" else AppConstants.QuranMetadata.EDITION_TURKISH
        Log.d("QuranDebug", "Fetching surah detail for number: $suraId with reciter: $reciterId, translation: $translationId")
        val response = quranApiService.getSurahDetail(suraId, translationId, reciterId)
        
        if (response.code == 200 && response.data.isNotEmpty()) {
            val data = response.data
            val existingByNum = cached.associateBy { it.verseNumber }
            val appCtx = preferencesManager.getContext()

            val arabicDetail = data.find { it.edition.identifier == AppConstants.QuranMetadata.EDITION_ARABIC }
            val translationDetail = data.find { it.edition.identifier == translationId }
            val transcriptionDetail = data.find { it.edition.identifier == AppConstants.QuranMetadata.EDITION_TRANSLITERATION }
            val audioDetail = data.find { it.edition.identifier == reciterId }
            
            if (arabicDetail != null && translationDetail != null && transcriptionDetail != null && audioDetail != null) {
                val verses = arabicDetail.ayahs.mapIndexed { index, ayahDto ->
                    val audioUrl = audioDetail.ayahs.getOrNull(index)?.audio?.replaceFirst("http://", "https://")
                    val existingVerse = existingByNum[ayahDto.numberInSurah]
                    val localFile = com.ezanvakti.app.util.QuranAudioStorageHelper.getVerseFile(reciterId, suraId, ayahDto.numberInSurah, appCtx)
                    val localPath = if (localFile.exists() && localFile.length() > 0L) localFile.absolutePath else null
                    val preservedUri = existingVerse?.localAudioUri?.takeIf { it.contains(reciterId) }
                    
                    VerseEntity(
                        id = existingVerse?.id ?: 0,
                        suraId = suraId,
                        verseNumber = ayahDto.numberInSurah,
                        text = ayahDto.text,
                        translation = translationDetail.ayahs.getOrNull(index)?.text ?: "",
                        transcription = let {
                            val formatted = QuranUtils.formatTranscription(transcriptionDetail.ayahs.getOrNull(index)?.text)
                            if (resolvedLang == AppConstants.Language.GERMAN) {
                                com.ezanvakti.app.util.GermanPhoneticsConverter.convert(formatted)
                            } else {
                                formatted
                            }
                        },
                        juz = ayahDto.juz,
                        audioUrl = audioUrl,
                        localAudioPath = localPath,
                        localAudioUri = preservedUri,
                        translationLang = targetLangCode,
                        timestampMs = existingVerse?.timestampMs
                    )
                }
                quranDao.insertVerses(verses)
                Log.d("QuranDebug", "Successfully saved ${verses.size} verses for Sura $suraId")
            } else {
                Log.e("QuranDebug", "Failed to find all required editions in API response!")
            }
        } else {
            Log.e("QuranDebug", "API Error or empty response for Sura $suraId: Code ${response.code}")
        }
    }

    override suspend fun fetchJuzDetail(juzId: Int, reciterId: String) {
        val rawLang = preferencesManager.appLanguage.first()
        val resolvedLang = com.ezanvakti.app.util.LanguageUtils.resolveLanguage(rawLang)
        val targetLangCode = if (resolvedLang == AppConstants.Language.GERMAN) "de" else "tr"
        val cached = quranDao.getVersesForJuzList(juzId)
        val isCacheValid = cached.isNotEmpty() && cached.size > 50 && cached.all { 
            it.audioUrl?.contains(reciterId) == true && it.translationLang == targetLangCode
        }

        if (isCacheValid) {
             Log.d("QuranDebug", "Juz $juzId (Count: ${cached.size}) already cached with audio for $reciterId, skipping fetch.")
             return
        }

        Log.d("QuranDebug", "Fetching juz detail for $juzId (Parallel fetching)")
        
        try {
            kotlinx.coroutines.coroutineScope {
                val translationId = if (resolvedLang == AppConstants.Language.GERMAN) "de.bubenheim" else AppConstants.QuranMetadata.EDITION_TURKISH
                val existingMap = cached.associateBy { "${it.suraId}_${it.verseNumber}" }
                val appCtx = preferencesManager.getContext()

                val arabicDeferred = async { quranApiService.getJuzDetailSingle(juzId, AppConstants.QuranMetadata.EDITION_ARABIC) }
                val translationDeferred = async { quranApiService.getJuzDetailSingle(juzId, translationId) }
                val transcriptionDeferred = async { quranApiService.getJuzDetailSingle(juzId, AppConstants.QuranMetadata.EDITION_TRANSLITERATION) }
                val audioDeferred = async { quranApiService.getJuzDetailSingle(juzId, reciterId) }

                val (arabic, translation, transcription, audio) = awaitAll(arabicDeferred, translationDeferred, transcriptionDeferred, audioDeferred)

                if (arabic.code == 200 && translation.code == 200 && transcription.code == 200 && audio.code == 200) {
                    val verses = arabic.data.ayahs.mapIndexed { index, ayahDto ->
                        val sId = ayahDto.surah?.number ?: 1
                        val vNum = ayahDto.numberInSurah
                        val existingVerse = existingMap["${sId}_${vNum}"] ?: quranDao.getVerseBySurahAndNumber(sId, vNum)
                        val localFile = com.ezanvakti.app.util.QuranAudioStorageHelper.getVerseFile(reciterId, sId, vNum, appCtx)
                        val localPath = if (localFile.exists() && localFile.length() > 0L) localFile.absolutePath else null
                        val preservedUri = existingVerse?.localAudioUri?.takeIf { it.contains(reciterId) }

                        VerseEntity(
                            id = existingVerse?.id ?: 0,
                            suraId = sId,
                            verseNumber = vNum,
                            text = ayahDto.text,
                            translation = translation.data.ayahs.getOrNull(index)?.text ?: "",
                            transcription = let {
                                val raw = transcription.data.ayahs.getOrNull(index)?.text ?: ""
                                val formatted = QuranUtils.formatTranscription(raw)
                                if (resolvedLang == AppConstants.Language.GERMAN) {
                                    com.ezanvakti.app.util.GermanPhoneticsConverter.convert(formatted)
                                } else {
                                    formatted
                                }
                            },
                            juz = juzId, 
                            audioUrl = audio.data.ayahs.getOrNull(index)?.audio?.replaceFirst("http://", "https://"),
                            localAudioPath = localPath,
                            localAudioUri = preservedUri,
                            translationLang = targetLangCode,
                            timestampMs = existingVerse?.timestampMs
                        )
                    }
                    quranDao.insertVerses(verses)
                    Log.d("QuranDebug", "Successfully saved ${verses.size} verses for Juz $juzId")
                }
            }
        } catch (e: Exception) {
            Log.e("QuranDebug", "Failed to fetch Juz $juzId", e)
        }
    }

    override suspend fun downloadFullQuran(reciterId: String) {
        withContext(Dispatchers.IO) {
            try {
                // 1. Ensure Suras Metadata exists
                var suras = quranDao.getAllSuras().firstOrNull() ?: emptyList()
                if (suras.isEmpty()) {
                    Log.d("QuranDebug", "No suras found, fetching suras from API...")
                    fetchSuras()
                    suras = quranDao.getAllSuras().firstOrNull() ?: emptyList()
                }

                if (suras.isEmpty()) {
                    Log.e("QuranDebug", "Failed to load suras metadata even after fetch.")
                    return@withContext
                }

                Log.d("QuranDebug", "Starting robust download for ${suras.size} suras...")

                // Process surahs sequentially (verses inside each surah are downloaded in bounded batches of 6)
                suras.forEach { sura ->
                    try {
                        fetchSurahDetail(sura.id, reciterId)
                        val verses = quranDao.getVersesForSuraList(sura.id)
                        audioDownloader.downloadVerses(verses, reciterId)
                        Log.d("QuranDebug", "Downloaded audio for Sura ${sura.id} (${verses.size} verses)")
                    } catch (e: Exception) {
                        Log.e("QuranDebug", "Error processing Sura ${sura.id} during bulk download", e)
                    }
                }
                Log.d("QuranDebug", "Full Quran download enqueuing finished successfully.")
            } catch (e: Exception) {
                Log.e("QuranDebug", "Robust bulk download process failed", e)
            }
        }
    }

    override suspend fun syncAllMetadata(reciterId: String) {
        withContext(Dispatchers.IO) {
            try {
                var suras = quranDao.getAllSuras().firstOrNull() ?: emptyList()
                if (suras.isEmpty()) {
                    fetchSuras()
                    suras = quranDao.getAllSuras().firstOrNull() ?: emptyList()
                }

                suras.forEach { sura ->
                    try {
                        // 1. Sync Verse Metadata (Text/Audio URLs)
                        val existing = quranDao.getVersesForSuraList(sura.id)
                        if (existing.isEmpty() || existing.any { it.audioUrl?.contains(reciterId) == false }) {
                            Log.d("QuranDebug", "Proactively syncing metadata for Sura ${sura.id}")
                            fetchSurahDetail(sura.id, reciterId)
                        }
                        
                        // 2. Sync Word Timings
                        fetchVerseTimings(sura.id, reciterId)
                        
                    } catch (e: Exception) {
                        Log.e("QuranDebug", "Background sync failed for sura ${sura.id}", e)
                    }
                }
            } catch (e: Exception) {
                Log.e("QuranDebug", "Critical failure in background sync", e)
            }
        }
    }

    override suspend fun scanLocalFiles() {
        fileScanner.scanAndLinkFiles()
    }

    override suspend fun clearLocalLinks() {
        fileScanner.clearAllLinks()
    }

    override fun getDownloadedVerseCount(reciterId: String): Flow<Int> {
        return quranDao.getDownloadedVerseCount(reciterId)
    }

    override fun getDownloadedSuraTimingCount(reciterId: String): Flow<Int> {
        return verseTimingDao.getDownloadedSuraTimingCount(reciterId)
    }

    override fun getVerseTimings(suraId: Int, reciterId: String): Flow<List<com.ezanvakti.app.data.local.entity.VerseTimingEntity>> {
        return verseTimingDao.getTimingsForSura(suraId, reciterId)
    }
    
    override fun getVerseTimingsByJuz(juzId: Int, reciterId: String): Flow<List<com.ezanvakti.app.data.local.entity.VerseTimingEntity>> {
        return verseTimingDao.getTimingsForJuz(juzId, reciterId)
    }

    override suspend fun fetchVerseTimings(suraId: Int, reciterId: String) {
        withContext(Dispatchers.IO) {
            try {
                val cachedCount = verseTimingDao.getTimingCount(suraId, reciterId)
                if (cachedCount > 0) {
                    Log.d("QuranDebug", "Timings already cached for sura $suraId, reciter $reciterId, skipping fetch.")
                    return@withContext
                }
                
                Log.d("QuranDebug", "Fetching timings for sura $suraId, reciter $reciterId")
                
                // 1. Map reciterId to Quran.com recitationId
                val recitationId = getRecitationId(reciterId) ?: return@withContext

                // 2. Fetch from API (Explicitly passing segments = true)
                val response = quranFoundationApiService.getChapterRecitation(recitationId, suraId, true)
                val timingEntities = mutableListOf<com.ezanvakti.app.data.local.entity.VerseTimingEntity>()

                val verseTimings = response.audio_file.timestamps
                if (verseTimings == null) {
                    Log.e("QuranDebug", "API returned NO timestamps for sura $suraId")
                    return@withContext
                }

                verseTimings.forEach { vt ->
                    val vNum = vt.verse_key.split(":").lastOrNull()?.toIntOrNull() ?: return@forEach
                    val verseStartOffset = vt.timestamp_from ?: 0f
                    
                    vt.segments?.forEach { segmentElement ->
                        try {
                            val segment = segmentElement as? kotlinx.serialization.json.JsonArray ?: return@forEach
                            if (segment.size >= 3) {
                                val wIdx = segment[0].let { (it as? kotlinx.serialization.json.JsonPrimitive)?.content?.toFloat()?.toInt() ?: 0 }
                                val startRaw = segment[1].let { (it as? kotlinx.serialization.json.JsonPrimitive)?.content?.toFloat() ?: 0f }
                                val endRaw = segment[2].let { (it as? kotlinx.serialization.json.JsonPrimitive)?.content?.toFloat() ?: 0f }
                                
                                // Normalize timings: make them relative to the start of this specific verse
                                val startMs = startRaw - verseStartOffset
                                val endMs = endRaw - verseStartOffset
                                
                                if (wIdx > 0) {
                                    timingEntities.add(
                                        com.ezanvakti.app.data.local.entity.VerseTimingEntity(
                                            suraId = suraId,
                                            verseNumber = vNum,
                                            reciterId = reciterId,
                                            wordIndex = wIdx,
                                            startTime = if (startMs < 0) 0f else startMs,
                                            endTime = if (endMs < 0) 0f else endMs
                                        )
                                    )
                                }
                            }
                        } catch (e: Exception) {
                            Log.e("QuranDebug", "Error parsing segment for sura $suraId", e)
                        }
                    }
                }

                if (timingEntities.isNotEmpty()) {
                    verseTimingDao.deleteTimingsForSura(suraId, reciterId)
                    verseTimingDao.insertTimings(timingEntities)
                    Log.d("QuranDebug", "Saved ${timingEntities.size} word timings for sura $suraId, reciter $reciterId")
                }
            } catch (e: Exception) {
                Log.e("QuranDebug", "Failed to fetch verse timings for sura $suraId", e)
            }
        }
    }


    override suspend fun syncAllTimings(reciterId: String, onProgress: ((Int) -> Unit)?) {
        withContext(Dispatchers.IO) {
            try {
                Log.d("QuranDebug", "Starting proactive timing sync for reciter: $reciterId")
                var completedCount = 0
                for (suraId in 1..114) {
                    fetchVerseTimings(suraId, reciterId)
                    completedCount++
                    onProgress?.invoke(completedCount)
                    
                    // Small delay to be polite to the API
                    if (suraId % 5 == 0) delay(100) 
                }
                Log.d("QuranDebug", "Proactive timing sync finished for $reciterId")
            } catch (e: Exception) {
                Log.e("QuranDebug", "SyncAllTimings failed for $reciterId", e)
            }
        }
    }

    private fun getRecitationId(reciterId: String): Int? {
        return when (reciterId) {
            AppConstants.ReciterIds.ABDULBASIT -> 1
            AppConstants.ReciterIds.SUDAIS -> 3
            AppConstants.ReciterIds.SHAATREE -> 4
            AppConstants.ReciterIds.MINSHAWI -> 5
            AppConstants.ReciterIds.ALAFASY -> 7
            AppConstants.ReciterIds.MAHER -> 159
            else -> null
        }
    }

    // Helper to calculate juz index if needed from absolute ayah number (1-index)
    private fun ayahIdToIndex(ayahId: Int): Int {
        // Fallback or precise mapping if needed
        return 1 // Placeholder for now or logic from common constants
    }
}
