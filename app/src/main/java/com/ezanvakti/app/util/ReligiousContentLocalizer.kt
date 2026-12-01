package com.ezanvakti.app.util

import com.ezanvakti.app.data.ReligiousDay
import com.ezanvakti.app.data.EsmaulHusnaName
import com.ezanvakti.app.data.EsmaulHusnaGermanProvider
import java.time.format.DateTimeFormatter
import java.util.Locale

object ReligiousContentLocalizer {

    fun localizeReligiousDay(day: ReligiousDay, lang: String): ReligiousDay {
        if (!LanguageUtils.isGerman(lang)) return day

        val localizedName = when {
            day.name.contains("Üç Ayların Başlangıcı") -> "Beginn der drei gesegneten Monate"
            day.name.contains("Regaib Kandili") -> "Regaib Kandili (Nacht der Wünsche)"
            day.name.contains("Mirac Kandili") -> "Mirac Kandili (Himmelfahrt des Propheten)"
            day.name.contains("Berat Kandili") -> "Berat Kandili (Nacht der Vergebung)"
            day.name.contains("Ramazan Başlangıcı") -> "Beginn des Ramadan"
            day.name.contains("Kadir Gecesi") -> "Kadir Gecesi (Nacht der Bestimmung)"
            day.name.contains("Arefe (Ramazan)") -> "Arafa-Tag (Ramadan)"
            day.name.contains("Ramazan Bayramı") -> "Ramadanfest (Eid al-Fitr)"
            day.name.contains("Arefe (Kurban)") -> "Arafa-Tag (Hajj)"
            day.name.contains("Kurban Bayramı") -> "Opferfest (Eid al-Adha)"
            day.name.contains("Hicri Yılbaşı") -> "Islamisches Neujahr (Hidschri)"
            day.name.contains("Aşure Günü") -> "Aschura-Tag"
            day.name.contains("Mevlid Kandili") -> "Mevlid Kandili (Geburt des Propheten)"
            else -> day.name
        }

        val localizedDescription = when {
            day.description.contains("Manevi tazelenme") -> "Der erste Tag der drei gesegneten Monate, eine Zeit der spirituellen Erneuerung und des Gottesdienstes."
            day.description.contains("Recep ayının ilk cuma gecesidir") -> "Die erste Freitagnacht im Monat Radschab."
            day.description.contains("göğe yükseldiği") -> "Die gesegnete Nacht, in der unser Prophet (sas) in den Himmel aufstieg."
            day.description.contains("Ramazan'ın müjdecisi") -> "Die Nacht der Vergebung und Vorbote des Ramadan."
            day.description.contains("On bir ayın sultanı") -> "Der erste Tag des gesegneten Monats Ramadan, dem Sultan der elf Monate."
            day.description.contains("Bin aydan daha hayırlı") -> "Die Nacht, die besser ist als tausend Monate, in der der Koran herabgesandt wurde."
            day.description.contains("Ramazan Bayramı'ndan önceki son") -> "Der letzte Tag vor dem Ramadanfest."
            day.description.contains("Ramazan Bayramı'nın ilk") -> "Der erste Tag des Ramadanfestes."
            day.description.contains("Kurban Bayramı'ndan önceki") -> "Der Tag vor dem Opferfest."
            day.description.contains("Kurban Bayramı'nın ilk") -> "Der erste Tag des Opferfestes."
            day.description.contains("hicri takvimin yılbaşıdır") -> "Das islamische Neujahr basierend auf der Hidschra des Propheten."
            day.description.contains("Paylaşmanın ve bereketin simgesi") -> "Das Symbol des Teilens und des Segens, der 10. Tag des Monats Muharram."
            day.description.contains("dünyaya teşrif ettiği") -> "Die Nacht, in der unser Prophet (sas) die Welt beehrte."
            day.description.contains("ikinci günüdür") -> "Der zweite Tag des Festes."
            day.description.contains("üçüncü günüdür") -> "Der dritte Tag des Festes."
            day.description.contains("dördüncü günüdür") -> "Der vierte Tag des Festes."
            else -> day.description
        }

        val deLocale = Locale.GERMANY
        val formatter = DateTimeFormatter.ofPattern("d. MMMM yyyy EEEE", deLocale)
        val localizedGregorian = day.date.format(formatter)

        val localizedHijri = day.hijriDate
            .replace("Recep", "Radschab")
            .replace("Şaban", "Schaban")
            .replace("Ramazan", "Ramadan")
            .replace("Şevval", "Schawwal")
            .replace("Zilkade", "Du l-qa'da")
            .replace("Zilhicce", "Du l-hiddscha")
            .replace("Muharrem", "Muharram")
            .replace("Safer", "Safar")
            .replace("Rebiülevvel", "Rabi'u l-awwal")
            .replace("Rebiülahir", "Rabi'u l-achir")
            .replace("Cemaziyelevvel", "Dschumada l-ula")
            .replace("Cemaziyelahir", "Dschumada l-achira")

        return day.copy(
            name = localizedName,
            description = localizedDescription,
            gregorianDate = localizedGregorian,
            hijriDate = localizedHijri
        )
    }

    fun localizeEsma(esma: EsmaulHusnaName, lang: String): EsmaulHusnaName {
        if (!LanguageUtils.isGerman(lang)) return esma
        
        val germanMeanings = EsmaulHusnaGermanProvider.getGermanMeanings()
        val localizedMeaning = germanMeanings[esma.id] ?: esma.meaning
        
        return esma.copy(meaning = localizedMeaning)
    }
}
