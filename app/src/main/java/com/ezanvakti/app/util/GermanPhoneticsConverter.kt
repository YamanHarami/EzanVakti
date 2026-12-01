package com.ezanvakti.app.util

object GermanPhoneticsConverter {

    /**
     * Converts a standard Latin transcription of the Quran to German phonetics.
     * Example: "Bismillahir Rahmanir Rahim" -> "Bismillahir Rahmanir Rahim"
     * Example: "Inna a'tainakal kawthar" -> "Inna a'tainakal kawthar"
     * Example: "Qul ya ayyuhal kafiroon" -> "Qul ja ajyuhal kafirun"
     */
    fun convert(text: String): String {
        var converted = text
            .replace("sh", "sch")
            .replace("Sh", "Sch")
            .replace("SH", "SCH")
            .replace("j", "dsch")
            .replace("J", "Dsch")
            .replace("kh", "ch")
            .replace("Kh", "Ch")
            .replace("oo", "u")
            .replace("ee", "i")
            .replace("aa", "a")
            
        // Handle 'y' -> 'j' but be careful with vowels
        // Usually, 'y' before a vowel is 'j' in German
        converted = converted.replace(Regex("y([aeiou])"), "j$1")
        converted = converted.replace(Regex("Y([aeiou])"), "J$1")
        
        // Arabic 'w' is closer to German 'w' (which sounds like English 'v')
        // English 'v' (if any) should be handled. Usually transcription doesn't have 'v' for Arabic.
        
        return converted
    }
}
