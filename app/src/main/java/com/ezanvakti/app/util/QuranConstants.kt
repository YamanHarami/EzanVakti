package com.ezanvakti.app.util

data class Reciter(
    val id: String,
    val name: String,
    val description: String
)

object QuranConstants {
    const val TOTAL_VERSES = 6236
    val RECITERS = listOf(
        Reciter(AppConstants.ReciterIds.ABDULBASIT, "AbdulBaset AbdulSamad", "Altın Ses olarak bilinen efsanevi Mısırlı hafız"),
        Reciter(AppConstants.ReciterIds.MINSHAWI, "Mohamed Siddiq Al-Minshawi", "Hușu dolu ve derinlikli klasik kıraat"),
        Reciter(AppConstants.ReciterIds.ALAFASY, "Mishary Rashid Alafasy", "Dünya çapında en çok dinlenen modern ses"),
        Reciter(AppConstants.ReciterIds.SUDAIS, "Abdurrahmaan As-Sudais", "Mescid-i Haram (Kabe) Baş İmamı"),
        Reciter(AppConstants.ReciterIds.SHAATREE, "Abu Bakr Al-Shatri", "Melodik ve kendine has üslubuyla tanınan hafız"),
        Reciter(AppConstants.ReciterIds.MAHER, "Mahir el-Muaykli", "Mescid-i Haram İmamı ve güçlü ses")
    )

    fun getReciterName(id: String): String {
        return RECITERS.find { it.id == id }?.name ?: "Bilinmeyen Hafız"
    }
}
