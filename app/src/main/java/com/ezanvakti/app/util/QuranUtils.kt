package com.ezanvakti.app.util

import android.content.Context
import com.ezanvakti.app.R

object QuranUtils {
    val suraNamesTurkish = mapOf(
        1 to "Fatiha", 2 to "Bakara", 3 to "Âl-i İmrân", 4 to "Nisâ", 5 to "Mâide",
        6 to "En'âm", 7 to "A'râf", 8 to "Enfâl", 9 to "Tevbe", 10 to "Yûnus",
        11 to "Hûd", 12 to "Yûsuf", 13 to "Ra'd", 14 to "İbrâhîm", 15 to "Hicr",
        16 to "Nahl", 17 to "İsrâ", 18 to "Kehf", 19 to "Meryem", 20 to "Tâhâ",
        21 to "Enbiyâ", 22 to "Hac", 23 to "Mü'minûn", 24 to "Nûr", 25 to "Furkân",
        26 to "Şuarâ", 27 to "Neml", 28 to "Kasas", 29 to "Ankebût", 30 to "Rûm",
        31 to "Lokmân", 32 to "Secde", 33 to "Ahzâb", 34 to "Sebe'", 35 to "Fâtır",
        36 to "Yâsin", 37 to "Sâffât", 38 to "Sâd", 39 to "Zümer", 40 to "Mü'min",
        41 to "Fussilet", 42 to "Şûrâ", 43 to "Zuhruf", 44 to "Duhân", 45 to "Câsiye",
        46 to "Ahkaf", 47 to "Muhammed", 48 to "Fetih", 49 to "Hucurât", 50 to "Kâf",
        51 to "Zâriyât", 52 to "Tûr", 53 to "Necm", 54 to "Kamer", 55 to "Rahmân",
        56 to "Vâkıa", 57 to "Hadîd", 58 to "Mücâdele", 59 to "Haşr", 60 to "Mümtehine",
        61 to "Saff", 62 to "Cuma", 63 to "Münâfikûn", 64 to "Tegâbun", 65 to "Talâk",
        66 to "Tahrîm", 67 to "Mülk", 68 to "Kalem", 69 to "Hâkka", 70 to "Meâric",
        71 to "Nûh", 72 to "Cin", 73 to "Müzzemmil", 74 to "Müddessir", 75 to "Kıyâme",
        76 to "İnsân", 77 to "Mürselât", 78 to "Nebe'", 79 to "Nâziât", 80 to "Abese",
        81 to "Tekvîr", 82 to "İnfitâr", 83 to "Mutaffifîn", 84 to "İnşikâk", 85 to "Burûc",
        86 to "Târık", 87 to "A'lâ", 88 to "Gâşiye", 89 to "Fecr", 90 to "Beled",
        91 to "Şems", 92 to "Leyl", 93 to "Duhâ", 94 to "İnşirâh", 95 to "Tîn",
        96 to "Alak", 97 to "Kadir", 98 to "Beyyine", 99 to "Zilzâl", 100 to "Âdiyât",
        101 to "Kâria", 102 to "Tekâsür", 103 to "Asr", 104 to "Hümeze", 105 to "Fîl",
        106 to "Kureyş", 107 to "Mâûn", 108 to "Kevser", 109 to "Kâfirûn", 110 to "Nasr",
        111 to "Tebbet", 112 to "İhlâs", 113 to "Felak", 114 to "Nâs"
    )

    val suraNamesGerman = mapOf(
        1 to "Al-Fatiha", 2 to "Al-Baqara", 3 to "Al-Imran", 4 to "An-Nisa", 5 to "Al-Ma'ida",
        6 to "Al-An'am", 7 to "Al-A'raf", 8 to "Al-Anfal", 9 to "At-Tawba", 10 to "Yunus",
        11 to "Hud", 12 to "Yusuf", 13 to "Ar-Ra'd", 14 to "Ibrahim", 15 to "Al-Hijr",
        16 to "An-Nahl", 17 to "Al-Isra", 18 to "Al-Kahf", 19 to "Maryam", 20 to "Ta-Ha",
        21 to "Al-Anbiya", 22 to "Al-Hajj", 23 to "Al-Mu'minun", 24 to "An-Nur", 25 to "Al-Furqan",
        26 to "Ash-Shu'ara", 27 to "An-Naml", 28 to "Al-Qasas", 29 to "Al-Ankabut", 30 to "Ar-Rum",
        31 to "Luqman", 32 to "As-Sajda", 33 to "Al-Ahzab", 34 to "Saba", 35 to "Fatir",
        36 to "Ya-Sin", 37 to "As-Saffat", 38 to "Sad", 39 to "Az-Zumar", 40 to "Ghafir",
        41 to "Fussilat", 42 to "Ash-Shura", 43 to "Az-Zukhruf", 44 to "Ad-Dukhan", 45 to "Al-Jathiya",
        46 to "Al-Ahqaf", 47 to "Muhammad", 48 to "Al-Fath", 49 to "Al-Hujurat", 50 to "Qaf",
        51 to "Adh-Dhariyat", 52 to "At-Tur", 53 to "An-Najm", 54 to "Al-Qamar", 55 to "Ar-Rahman",
        56 to "Al-Waqi'a", 57 to "Al-Hadid", 58 to "Al-Mujadila", 59 to "Al-Hashr", 60 to "Al-Mumtahina",
        61 to "As-Saff", 62 to "Al-Jumu'a", 63 to "Al-Munafiqun", 64 to "At-Taghabun", 65 to "At-Talaq",
        66 to "At-Tahrim", 67 to "Al-Mulk", 68 to "Al-Qalam", 69 to "Al-Haqqa", 70 to "Al-Ma'arij",
        71 to "Nuh", 72 to "Al-Jinn", 73 to "Al-Muzzammil", 74 to "Al-Muddathir", 75 to "Al-Qiyama",
        76 to "Al-Insan", 77 to "Al-Mursalat", 78 to "An-Naba", 79 to "An-Nazi'at", 80 to "Abasa",
        81 to "At-Takwir", 82 to "Al-Infitar", 83 to "Al-Mutaffifin", 84 to "Al-Inshiqaq", 85 to "Al-Buruj",
        86 to "At-Tariq", 87 to "Al-A'la", 88 to "Al-Ghashiya", 89 to "Al-Fajr", 90 to "Al-Balad",
        91 to "Ash-Shams", 92 to "Al-Layl", 93 to "Ad-Duha", 94 to "Ash-Sharh", 95 to "At-Tin",
        96 to "Al-Alaq", 97 to "Al-Qadr", 98 to "Al-Bayyina", 99 to "Az-Zalzala", 100 to "Al-Adiyat",
        101 to "Al-Qari'a", 102 to "At-Takathur", 103 to "Al-Asr", 104 to "Al-Humaza", 105 to "Al-Fil",
        106 to "Quraysh", 107 to "Al-Ma'un", 108 to "Al-Kawthar", 109 to "Al-Kafirun", 110 to "An-Nasr",
        111 to "Al-Masad", 112 to "Al-Ikhlas", 113 to "Al-Falaq", 114 to "An-Nas"
    )

    fun getLocalizedName(number: Int, lang: String): String {
        return if (LanguageUtils.isGerman(lang)) {
            suraNamesGerman[number] ?: "Sure $number"
        } else {
            suraNamesTurkish[number] ?: "Sure $number"
        }
    }

    fun getLocalizedRevelationPlace(place: String, context: android.content.Context): String {
        return when {
            place.contains("Mekke", ignoreCase = true) || place.contains("Mecca", ignoreCase = true) -> context.getString(R.string.mecca)
            place.contains("Medine", ignoreCase = true) || place.contains("Medina", ignoreCase = true) -> context.getString(R.string.medina)
            else -> place
        }
    }

    fun getTurkishName(number: Int): String {
        return suraNamesTurkish[number] ?: "Sure $number"
    }

    fun formatTranscription(text: String?): String {
        if (text == null) return ""
        val letters = "ltnrzdsḍṣṭẓLTNRZDSḌṢṬẒ"
        
        // 1. Temizlik: Mevcut tire etrafındaki boşlukları temizleyip standart bir yapıdan başlayalım
        val clean = text.replace(Regex("\\s*-\\s*"), "-")
        
        // 2. Varsayılan: Tüm tirelerin önüne bir boşluk ekle (et -tin durumu gibi)
        val defaultFormatted = clean.replace("-", " -")
        
        // 3. Özel Durum Kaydırma: Eğer tireden önce l,t,n,r,z harflerinden biri YOKSA ve sonra VARSA
        // " -l" yapısını "-l " yapısına çevir (bismi-l lahi durumu)
        return defaultFormatted.replace(Regex("(?<![$letters]) -([$letters])"), "-$1 ")
    }
}


