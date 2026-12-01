package com.ezanvakti.app.data

import java.time.LocalDate

data class ReligiousDay(
    val name: String,
    val gregorianDate: String,
    val hijriDate: String,
    val year: Int,
    val description: String,
    val date: LocalDate,
    val detailedInfo: String = ""
)

object ReligiousDayProvider {
    fun getReligiousDays(year: Int): List<ReligiousDay> {
        return when (year) {
            2025 -> listOf(
                ReligiousDay("Üç Ayların Başlangıcı", "1 Ocak 2025 Çarşamba", "01 Recep 1446", 2025, "Manevi tazelenme ve ibadet mevsimi olan mübarek üç ayların ilk günüdür.", LocalDate.of(2025, 1, 1), "Üç aylar; Recep, Şaban ve Ramazan aylarını içine alan, manevi bereketin arttığı, tövbelerin kabul edildiği mübarek bir zaman dilimidir."),
                ReligiousDay("Regaib Kandili", "2 Ocak 2025 Perşembe", "02 Recep 1446", 2025, "Recep ayının ilk cuma gecesidir.", LocalDate.of(2025, 1, 2), "Regaib; arzulanan, çokça rağbet edilen demektir. Bu gece, Allah'ın rahmet ve lütuflarının bolca ihsan edildiği müstesna bir başlangıçtır."),
                ReligiousDay("Mirac Kandili", "26 Ocak 2025 Pazar", "27 Recep 1446", 2025, "Peygamber Efendimiz'in (SAV) göğe yükseldiği mübarek gecedir.", LocalDate.of(2025, 1, 26), "Peygamber Efendimiz'in (SAV) Mescid-i Haram'dan Mescid-i Aksa'ya, oradan da semaya yükseldiği mucizevi yolculuğun adıdır. Bu gece beş vakit namaz müjdelenmiştir."),
                ReligiousDay("Berat Kandili", "13 Şubat 2025 Perşembe", "15 Şaban 1446", 2025, "Ramazan'ın müjdecisi, günahlardan arınma ve af gecesidir.", LocalDate.of(2025, 2, 13), "Berat; borçtan, suçtan, hastalıktan kurtulmak demektir. Günahlardan arınma ve ilahi rahmete ulaşma gecesi olarak kabul edilir."),
                ReligiousDay("Ramazan Başlangıcı", "1 Mart 2025 Cumartesi", "01 Ramazan 1446", 2025, "On bir ayın sultanı mübarek Ramazan ayının ilk günüdür.", LocalDate.of(2025, 3, 1), "Ramazan ayı Kur'an ayıdır. Sabır, şükür ve yardımlaşma duygularının zirveye çıktığı, oruç ibadetiyle nefislerin terbiye edildiği ayın başlangıcıdır."),
                ReligiousDay("Kadir Gecesi", "26 Mart 2025 Çarşamba", "26 Ramazan 1446", 2025, "Bin aydan daha hayırlı, Kur'an-ı Kerim'in indirilmeye başlandığı gecedir.", LocalDate.of(2025, 3, 26), "Kur'an-ı Kerim'de bin aydan daha hayırlı olduğu bildirilen, meleklerin yeryüzüne indiği ve tan yeri ağarana kadar esenlik dolu olan gecedir."),
                ReligiousDay("Arefe (Ramazan)", "29 Mart 2025 Cumartesi", "29 Ramazan 1446", 2025, "Ramazan Bayramı'ndan önceki son gündür.", LocalDate.of(2025, 3, 29), "Ramazan ayının son günü, bayram heyecanının başladığı ve son duaların yapıldığı gündür."),
                ReligiousDay("Ramazan Bayramı (1. Gün)", "30 Mart 2025 Pazar", "01 Şevval 1446", 2025, "Ramazan Bayramı'nın ilk günüdür.", LocalDate.of(2025, 3, 30), "Bir aylık ibadet ve sabır sürecinin sonunda ulaşılan sevinç günüdür. Birlik ve beraberlik duygularının pekiştiği bayramın başlangıcıdır."),
                ReligiousDay("Ramazan Bayramı (2. Gün)", "31 Mart 2025 Pazartesi", "02 Şevval 1446", 2025, "Ramazan Bayramı'nın ikinci günüdür.", LocalDate.of(2025, 3, 31)),
                ReligiousDay("Ramazan Bayramı (3. Gün)", "1 Nisan 2025 Salı", "03 Şevval 1446", 2025, "Ramazan Bayramı'nın üçüncü günüdür.", LocalDate.of(2025, 4, 1)),
                ReligiousDay("Arefe (Kurban)", "5 Haziran 2025 Perşembe", "09 Zilhicce 1446", 2025, "Kurban Bayramı'ndan önceki gündür.", LocalDate.of(2025, 6, 5)),
                ReligiousDay("Kurban Bayramı (1. Gün)", "6 Haziran 2025 Cuma", "10 Zilhicce 1446", 2025, "Kurban Bayramı'nın ilk günüdür.", LocalDate.of(2025, 6, 6), "Kurban ibadetinin yerine getirildiği, Hz. İbrahim'in sadakatinin hatırlandığı, ihtiyaç sahiplerinin gözetildiği mübarek bayramdır."),
                ReligiousDay("Kurban Bayramı (2. Gün)", "7 Haziran 2025 Cumartesi", "11 Zilhicce 1446", 2025, "Kurban Bayramı'nın ikinci günüdür.", LocalDate.of(2025, 6, 7)),
                ReligiousDay("Kurban Bayramı (3. Gün)", "8 Haziran 2025 Pazar", "12 Zilhicce 1446", 2025, "Kurban Bayramı'nın üçüncü günüdür.", LocalDate.of(2025, 6, 8)),
                ReligiousDay("Kurban Bayramı (4. Gün)", "9 Haziran 2025 Pazartesi", "13 Zilhicce 1446", 2025, "Kurban Bayramı'nın dördüncü günüdür.", LocalDate.of(2025, 6, 9)),
                ReligiousDay("Hicri Yılbaşı", "26 Haziran 2025 Perşembe", "01 Muharrem 1447", 2025, "Hz. Peygamber'in hicretini esas alan hicri takvimin yılbaşıdır.", LocalDate.of(2025, 6, 26), "Müslümanların takvim başlangıcı olan, Peygamber Efendimiz'in hicretini temsil eden hicri yılın ilk günüdür."),
                ReligiousDay("Aşure Günü", "5 Temmuz 2025 Cumartesi", "10 Muharrem 1447", 2025, "Paylaşmanın ve bereketin simgesi, Muharrem ayının 10. günüdür.", LocalDate.of(2025, 7, 5), "Pek çok önemli hadisenin gerçekleştiği, paylaşmanın ve kardeşliğin simgesi olan mübarek aşure günüdür."),
                ReligiousDay("Mevlid Kandili", "3 Eylül 2025 Çarşamba", "11 Rebiülevvel 1447", 2025, "Peygamber Efendimiz'in (SAV) dünyaya teşrif ettiği gecedir.", LocalDate.of(2025, 9, 3), "Alemlere rahmet olarak gönderilen Peygamber Efendimiz Hz. Muhammed Mustafa'nın (SAV) veladet gecesidir.")
            )
            2026 -> listOf(
                ReligiousDay("Mirac Kandili", "15 Ocak 2026 Perşembe", "27 Recep 1447", 2026, "Peygamber Efendimiz'in (SAV) göğe yükseldiği mübarek gecedir.", LocalDate.of(2026, 1, 15), "Miraç gecesi, Peygamber Efendimiz'in Mescid-i Haram'dan Mescid-i Aksa'ya, oradan da yüce makamlara yükseldiği semavi bir yolculuktur.\n\nBu mübarek gecede Müslümanlara en büyük hediye olarak beş vakit namaz verilmiştir. Namaz, müminin miracıdır. Bu gecede dua, istiğfar ve tefekkürle manevi bir arınma amaçlanır."),
                ReligiousDay("Berat Kandili", "2 Şubat 2026 Pazartesi", "15 Şaban 1447", 2026, "Ramazan'ın müjdecisi, günahlardan arınma ve af gecesidir.", LocalDate.of(2026, 2, 2), "Berat gecesi, borçtan, suç ve cezadan kurtulmak demektir. Müslümanlar için günahlardan arınma, ilahi rahmet ve mağfirete ulaşma mevsimidir.\n\nPeygamber Efendimiz (SAV) şöyle buyurur: 'Şaban'ın yarı gecesi olduğunda o geceyi ibadetle geçirin, gündüzünde de oruç tutun. Çünkü Allah o gece güneşin batışından itibaren dünyaya tecelli eder: Yok mu af isteyen affedeyim, yok mu rızık isteyen rızık vereyim...'"),
                ReligiousDay("Ramazan Başlangıcı", "19 Şubat 2026 Perşembe", "01 Ramazan 1447", 2026, "On bir ayın sultanı mübarek Ramazan ayının ilk günüdür.", LocalDate.of(2026, 2, 19), "Mübarek Ramazan ayı, Kur'an'ın indirildiği, orucun farz kılındığı ve rahmet kapılarının ardına kadar açıldığı aydır.\n\nBu ay sabır ayıdır, bu ay yardımlaşma ayıdır. Nefislerin terbiye edildiği, fakirlerin hatırlandığı ve camilerin teravihlerle şenlendiği manevi bir bayram iklimidir."),
                ReligiousDay("Kadir Gecesi", "16 Mart 2026 Pazartesi", "26 Ramazan 1447", 2026, "Bin aydan daha hayırlı, Kur'an-ı Kerim'in indirilmeye başlandığı gecedir.", LocalDate.of(2026, 3, 16), "Kadir Gecesi, Kur'an-ı Kerim'in indirilmeye başlandığı, sema kapılarının açıldığı ve meleklerin yeryüzünü doldurduğu en hayırlı gecedir.\n\nKur'an'da bildirildiği üzere bu gecede yapılan ibadetler bin aydan daha hayırlıdır. Müslümanlar bu geceyi dua, tövbe ve Kur'an tilavetiyle ihya ederler. 'Biz onu Kadir gecesinde indirdik... Kadir gecesi bin aydan daha hayırlıdır.' (Kadir Suresi)"),
                ReligiousDay("Arefe (Ramazan)", "19 Mart 2026 Perşembe", "29 Ramazan 1447", 2026, "Ramazan Bayramı'ndan önceki son gündür.", LocalDate.of(2026, 3, 19), "Ramazan ayının son günü olan Arefe, bayramın müjdecisidir. Bir aylık oruç ibadetinin tamamlandığı ve büyük bayram sancısının yaşandığı kutsal bir gündür."),
                ReligiousDay("Ramazan Bayramı (1. Gün)", "20 Mart 2026 Cuma", "01 Şevval 1447", 2026, "Ramazan Bayramı'nın ilk günüdür.", LocalDate.of(2026, 3, 20), "Ramazan Bayramı, bir ay boyunca Allah rızası için tutulan oruçların, yapılan yardımların ve kılınan namazların bir mükafatı niteliğindedir.\n\nBu bayram sevinç, barış ve kardeşlik günüdür. Kırgınlıklar giderilir, büyükler ziyaret edilir, küçükler sevindirilir. Müslümanlar, ibadetle geçen bir ayın huzuruyla birbirlerini tebrik ederler."),
                ReligiousDay("Ramazan Bayramı (2. Gün)", "21 Mart 2026 Cumartesi", "02 Şevval 1447", 2026, "Ramazan Bayramı'nın ikinci günüdür.", LocalDate.of(2026, 3, 21)),
                ReligiousDay("Ramazan Bayramı (3. Gün)", "22 Mart 2026 Pazar", "03 Şevval 1447", 2026, "Ramazan Bayramı'nın üçüncü günüdür.", LocalDate.of(2026, 3, 22)),
                ReligiousDay("Arefe (Kurban)", "26 Mayıs 2026 Salı", "09 Zilhicce 1447", 2026, "Kurban Bayramı'ndan önceki gündür.", LocalDate.of(2026, 5, 26), "Kurban bayramının arifesi, hacıların Arafat'ta vakfeye durduğu, milyonlarca Müslümanın dua ve niyaz ile Rabbine yöneldiği çok müstesna bir gündür."),
                ReligiousDay("Kurban Bayramı (1. Gün)", "27 Mayıs 2026 Çarşamba", "10 Zilhicce 1447", 2026, "Kurban Bayramı'nın ilk günüdür.", LocalDate.of(2026, 5, 27), "Kurban Bayramı, Allah'a yakınlaşmanın, O'na teslimiyetin ve paylaşmanın simgesidir.\n\nHz. İbrahim ve Hz. İsmail'in sadakatini temsil eden bu bayramda Müslümanlar kurbanlarını keserler, etlerini ihtiyaç sahipleri ve akrabalarıyla paylaşırlar. Bu bayram sosyal dayanışmanın zirvesidir."),
                ReligiousDay("Kurban Bayramı (2. Gün)", "28 Mayıs 2026 Perşembe", "11 Zilhicce 1447", 2026, "Kurban Bayramı'nın ikinci günüdür.", LocalDate.of(2026, 5, 28)),
                ReligiousDay("Kurban Bayramı (3. Gün)", "29 Mayıs 2026 Cuma", "12 Zilhicce 1447", 2026, "Kurban Bayramı'nın üçüncü günüdür.", LocalDate.of(2026, 5, 29)),
                ReligiousDay("Kurban Bayramı (4. Gün)", "30 Mayıs 2026 Cumartesi", "13 Zilhicce 1447", 2026, "Kurban Bayramı'nın dördüncü günüdür.", LocalDate.of(2026, 5, 30)),
                ReligiousDay("Hicri Yılbaşı", "16 Haziran 2026 Salı", "01 Muharrem 1448", 2026, "Hz. Peygamber'in hicretini esas alan hicri takvimin yılbaşıdır.", LocalDate.of(2026, 6, 16), "Peygamber Efendimiz'in Mekke'den Medine'ye hicreti, İslam tarihinin dönüm noktasıdır. Bu hicret, Müslümanlar için yeni bir başlangıç ve İslam takviminin ilk günüdür."),
                ReligiousDay("Aşure Günü", "25 Haziran 2026 Perşembe", "10 Muharrem 1448", 2026, "Paylaşmanın ve bereketin simgesi, Muharrem ayının 10. günüdür.", LocalDate.of(2026, 6, 25), "Aşure Günü; Hz. Nuh'un gemisinin karaya oturması, Hz. Musa'nın Firavun'dan kurtulması gibi pek çok önemli hadisenin yaşandığı, paylaşma kültürünün en güzel örneğidir."),
                ReligiousDay("Mevlid Kandili", "23 Ağustos 2026 Pazar", "11 Rebiülevvel 1448", 2026, "Peygamber Efendimiz'in (SAV) dünyaya teşrif ettiği gecedir.", LocalDate.of(2026, 8, 23), "Alemlere rahmet olarak gönderilen son Peygamber Hz. Muhammed Mustafa'nın (SAV) veladet gecesidir. O'nun ahlakını ve mesajını anlamak için büyük bir fırsattır."),
                ReligiousDay("Üç Ayların Başlangıcı", "10 Aralık 2026 Perşembe", "01 Recep 1448", 2026, "Manevi tazelenme ve ibadet mevsimi olan mübarek üç ayların ilk günüdür.", LocalDate.of(2026, 12, 10)),
                ReligiousDay("Regaib Kandili", "10 Aralık 2026 Perşembe", "01 Recep 1448", 2026, "Recep ayının ilk cuma gecesidir.", LocalDate.of(2026, 12, 10))
            )
            2027 -> listOf(
                ReligiousDay("Mirac Kandili", "4 Ocak 2027 Pazartesi", "26 Recep 1448", 2027, "Peygamber Efendimiz'in (SAV) göğe yükseldiği mübarek gecedir.", LocalDate.of(2027, 1, 4)),
                ReligiousDay("Berat Kandili", "22 Ocak 2027 Cuma", "14 Şaban 1448", 2027, "Ramazan'ın müjdecisi, günahlardan arınma ve af gecesidir.", LocalDate.of(2027, 1, 22)),
                ReligiousDay("Ramazan Başlangıcı", "8 Şubat 2027 Pazartesi", "01 Ramazan 1448", 2027, "On bir ayın sultanı mübarek Ramazan ayının ilk günüdür.", LocalDate.of(2027, 2, 8)),
                ReligiousDay("Kadir Gecesi", "5 Mart 2027 Cuma", "26 Ramazan 1448", 2027, "Bin aydan daha hayırlı, Kur'an-ı Kerim'in indirilmeye başlandığı gecedir.", LocalDate.of(2027, 3, 5)),
                ReligiousDay("Arefe (Ramazan)", "8 Mart 2027 Pazartesi", "29 Ramazan 1448", 2027, "Ramazan Bayramı'ndan önceki son gündür.", LocalDate.of(2027, 3, 8)),
                ReligiousDay("Ramazan Bayramı (1. Gün)", "9 Mart 2027 Salı", "01 Şevval 1448", 2027, "Ramazan Bayramı'nın ilk günüdür.", LocalDate.of(2027, 3, 9)),
                ReligiousDay("Ramazan Bayramı (2. Gün)", "10 Mart 2027 Çarşamba", "02 Şevval 1448", 2027, "Ramazan Bayramı'nın ikinci günüdür.", LocalDate.of(2027, 3, 10)),
                ReligiousDay("Ramazan Bayramı (3. Gün)", "11 Mart 2027 Perşembe", "03 Şevval 1448", 2027, "Ramazan Bayramı'nın üçüncü günüdür.", LocalDate.of(2027, 3, 11)),
                ReligiousDay("Arefe (Kurban)", "15 Mayıs 2027 Cumartesi", "09 Zilhicce 1448", 2027, "Kurban Bayramı'ndan önceki gündür.", LocalDate.of(2027, 5, 15)),
                ReligiousDay("Kurban Bayramı (1. Gün)", "16 Mayıs 2027 Pazar", "10 Zilhicce 1448", 2027, "Kurban Bayramı'nın ilk günüdür.", LocalDate.of(2027, 5, 16)),
                ReligiousDay("Kurban Bayramı (2. Gün)", "17 Mayıs 2027 Pazartesi", "11 Zilhicce 1448", 2027, "Kurban Bayramı'nın ikinci günüdür.", LocalDate.of(2027, 5, 17)),
                ReligiousDay("Kurban Bayramı (3. Gün)", "18 Mayıs 2027 Salı", "12 Zilhicce 1448", 2027, "Kurban Bayramı'nın üçüncü günüdür.", LocalDate.of(2027, 5, 18)),
                ReligiousDay("Kurban Bayramı (4. Gün)", "19 Mayıs 2027 Çarşamba", "13 Zilhicce 1448", 2027, "Kurban Bayramı'nın dördüncü günüdür.", LocalDate.of(2027, 5, 19)),
                ReligiousDay("Hicri Yılbaşı", "6 Haziran 2027 Pazar", "01 Muharrem 1449", 2027, "Hz. Peygamber'in hicretini esas alan hicri takvimin yılbaşıdır.", LocalDate.of(2027, 6, 6)),
                ReligiousDay("Aşure Günü", "15 Haziran 2027 Salı", "10 Muharrem 1449", 2027, "Paylaşmanın ve bereketin simgesi, Muharrem ayının 10. günüdür.", LocalDate.of(2027, 6, 15)),
                ReligiousDay("Mevlid Kandili", "13 Ağustos 2027 Cuma", "11 Rebiülevvel 1449", 2027, "Peygamber Efendimiz'in (SAV) dünyaya teşrif ettiği gecedir.", LocalDate.of(2027, 8, 13)),
                ReligiousDay("Üç Ayların Başlangıcı", "29 Kasım 2027 Pazartesi", "01 Recep 1449", 2027, "Manevi tazelenme ve ibadet mevsimi olan mübarek üç ayların ilk günüdür.", LocalDate.of(2027, 11, 29)),
                ReligiousDay("Regaib Kandili", "2 Aralık 2027 Perşembe", "04 Recep 1449", 2027, "Recep ayının ilk cuma gecesidir.", LocalDate.of(2027, 12, 2)),
                ReligiousDay("Mirac Kandili", "24 Aralık 2027 Cuma", "26 Recep 1449", 2027, "Peygamber Efendimiz'in (SAV) göğe yükseldiği mübarek gecedir.", LocalDate.of(2027, 12, 24))
            )
            2028 -> listOf(
                ReligiousDay("Berat Kandili", "11 Ocak 2028 Salı", "14 Şaban 1449", 2028, "Ramazan'ın müjdecisi, günahlardan arınma ve af gecesidir.", LocalDate.of(2028, 1, 11)),
                ReligiousDay("Ramazan Başlangıcı", "28 Ocak 2028 Cuma", "01 Ramazan 1449", 2028, "On bir ayın sultanı mübarek Ramazan ayının ilk günüdür.", LocalDate.of(2028, 1, 28)),
                ReligiousDay("Kadir Gecesi", "22 Şubat 2028 Salı", "26 Ramazan 1449", 2028, "Bin aydan daha hayırlı, Kur'an-ı Kerim'in indirilmeye başlandığı gecedir.", LocalDate.of(2028, 2, 22)),
                ReligiousDay("Arefe (Ramazan)", "26 Şubat 2028 Cumartesi", "30 Ramazan 1449", 2028, "Ramazan Bayramı'ndan önceki son gündür.", LocalDate.of(2028, 2, 26)),
                ReligiousDay("Ramazan Bayramı (1. Gün)", "27 Şubat 2028 Pazar", "01 Şevval 1449", 2028, "Ramazan Bayramı'nın ilk günüdür.", LocalDate.of(2028, 2, 27)),
                ReligiousDay("Ramazan Bayramı (2. Gün)", "28 Şubat 2028 Pazartesi", "02 Şevval 1449", 2028, "Ramazan Bayramı'nın ikinci günüdür.", LocalDate.of(2028, 2, 28)),
                ReligiousDay("Ramazan Bayramı (3. Gün)", "29 Şubat 2028 Salı", "03 Şevval 1449", 2028, "Ramazan Bayramı'nın üçüncü günüdür.", LocalDate.of(2028, 2, 29)),
                ReligiousDay("Arefe (Kurban)", "4 Mayıs 2028 Perşembe", "09 Zilhicce 1449", 2028, "Kurban Bayramı'ndan önceki gündür.", LocalDate.of(2028, 5, 4)),
                ReligiousDay("Kurban Bayramı (1. Gün)", "5 Mayıs 2028 Cuma", "10 Zilhicce 1449", 2028, "Kurban Bayramı'nın ilk günüdür.", LocalDate.of(2028, 5, 5)),
                ReligiousDay("Kurban Bayramı (2. Gün)", "6 Mayıs 2028 Cumartesi", "11 Zilhicce 1449", 2028, "Kurban Bayramı'nın ikinci günüdür.", LocalDate.of(2028, 5, 6)),
                ReligiousDay("Kurban Bayramı (3. Gün)", "7 Mayıs 2028 Pazar", "12 Zilhicce 1449", 2028, "Kurban Bayramı'nın üçüncü günüdür.", LocalDate.of(2028, 5, 7)),
                ReligiousDay("Kurban Bayramı (4. Gün)", "8 Mayıs 2028 Pazartesi", "13 Zilhicce 1449", 2028, "Kurban Bayramı'nın dördüncü günüdür.", LocalDate.of(2028, 5, 8)),
                ReligiousDay("Hicri Yılbaşı", "25 Mayıs 2028 Perşembe", "01 Muharrem 1450", 2028, "Hz. Peygamber'in hicretini esas alan hicri takvimin yılbaşıdır.", LocalDate.of(2028, 5, 25)),
                ReligiousDay("Aşure Günü", "3 Haziran 2028 Cumartesi", "10 Muharrem 1450", 2028, "Paylaşmanın ve bereketin simgesi, Muharrem ayının 10. günüdür.", LocalDate.of(2028, 6, 3)),
                ReligiousDay("Mevlid Kandili", "2 Ağustos 2028 Çarşamba", "11 Rebiülevvel 1450", 2028, "Peygamber Efendimiz'in (SAV) dünyaya teşrif ettiği gecedir.", LocalDate.of(2028, 8, 2)),
                ReligiousDay("Üç Ayların Başlangıcı", "17 Kasım 2028 Cuma", "01 Recep 1450", 2028, "Manevi tazelenme ve ibadet mevsimi olan mübarek üç ayların ilk günüdür.", LocalDate.of(2028, 11, 17)),
                ReligiousDay("Regaib Kandili", "23 Kasım 2028 Perşembe", "07 Recep 1450", 2028, "Recep ayının ilk cuma gecesidir.", LocalDate.of(2028, 11, 23)),
                ReligiousDay("Mirac Kandili", "13 Aralık 2028 Çarşamba", "27 Recep 1450", 2028, "Peygamber Efendimiz'in (SAV) göğe yükseldiği mübarek gecedir.", LocalDate.of(2028, 12, 13)),
                ReligiousDay("Berat Kandili (2)", "31 Aralık 2028 Pazar", "14 Şaban 1450", 2028, "Ramazan'ın müjdecisi, günahlardan arınma ve af gecesidir.", LocalDate.of(2028, 12, 31))
            )
            else -> emptyList()
        }
    }

    fun getAvailableYears() = listOf(2025, 2026, 2027, 2028)
}
