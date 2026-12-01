package com.ezanvakti.app.data.repository

import com.ezanvakti.app.data.local.dao.ZikirDao
import com.ezanvakti.app.data.local.entity.ZikirEntity
import com.ezanvakti.app.domain.repository.ZikirRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ZikirRepositoryImpl @Inject constructor(
    private val zikirDao: ZikirDao
) : ZikirRepository {

    override fun getAllZikirs(): Flow<List<ZikirEntity>> = zikirDao.getAllZikirs()

    override suspend fun getZikirById(id: Int): ZikirEntity? = zikirDao.getZikirById(id)

    override suspend fun insertZikir(zikir: ZikirEntity): Long = zikirDao.insertZikir(zikir)

    override suspend fun updateZikir(zikir: ZikirEntity) = zikirDao.updateZikir(zikir)

    override suspend fun deleteZikir(zikir: ZikirEntity) = zikirDao.deleteZikir(zikir)

    override suspend fun updateCount(id: Int, count: Int) {
        zikirDao.updateCount(id, count, System.currentTimeMillis())
    }

    override suspend fun incrementTotalCount(id: Int, increment: Int) {
        zikirDao.incrementTotalCount(id, increment, System.currentTimeMillis())
    }

    override suspend fun initializePredefinedZikirs() {
        // If we already have zikirs, don't re-initialize to avoid resetting user progress
        if (zikirDao.getZikirsCount() > 0) return

        // First, clean up OLD predefined dhikrs to remove duplicates
        zikirDao.deletePredefinedZikirs()

        val predefined = listOf(
            ZikirEntity(
                id = 1,
                name = "Ayet-el Kürsi",
                arabic = "اللَّهُ لَا إِلَهَ إِلَّا هُوَ الْحَيُّ الْقَيُّومُ لَا تَأْخُذُهُ سِنَةٌ وَلَا نَوْمٌ لَهُ مَا فِي السَّمَاوَاتِ وَمَا فِي الْأَرْضِ مَنْ ذَا الَّذِي يَشْفَعُ عِنْدَهُ إِلَّا بِإِذْنِهِ يَعْلَمُ مَا بَيْنَ أَيْدِيهِمْ وَمَا خَلْفَهُمْ وَلَا يُحِيطُونَ بِشَيْءٍ مِنْ عِلْمِهِ إِلَّا بِمَا شَاءَ وَسِعَ كُرْسِيُّهُ السَّمَاوَاتِ وَالْأَرْضَ وَلَا يَئُودُهُ حِفْظُهُمَا وَهُوَ الْعَلِيُّ الْعَظِيمُ",
                pronunciation = "Allâhü lâ ilâhe illâ hüvel hayyül kayyûm, lâ te'huzühû sinetün velâ nevm, lehû mâ fissemâvâti vemâ fil'ard, men zellezî yeşfeu indehû illâ biiznih, ya'lemu mâ beyne eydîhim vemâ halfehüm, velâ yuhîtûne bişey'in min ilmihî illâ bimâ şâe, vesia kürsiyyühüssemâvâti vel'ard, velâ yeûduhû hıfzuhümâ ve hüvel aliyyül azîm.",
                meaning = "Allah, O'ndan başka tanrı yoktur; diridir, her şeyin varlığı O'na bağlıdır. Ne uykusu gelir ne de uyur. Göklerde ve yerde ne varsa hepsi O'nundur. O'nun izni olmadıkça katında hiçbir kimse şefaat edemez. Onların önlerinde ve arkalarında olanları O bilir. O'nun ilminden hiçbir şeyi kimse bilgisi içine sığdıramaz. O'nun kürsüsü gökleri ve yeri içine almıştır. Onları korumak kendisine zor gelmez. O yücedir, mutlak büyüktür.",
                targetCount = 313,
                isPredefined = true
            ),
            ZikirEntity(
                id = 2,
                name = "Estağfirullah ve etübu ileyhi",
                arabic = "أَسْتَغْفِرُ اللَّهَ وَأَتُوبُ إِلَيْهِ",
                pronunciation = "Estağfirullâhe ve etûbu ileyh.",
                meaning = "Allah'tan bağışlanma diler ve O'na tövbe ederim.",
                targetCount = 100,
                isPredefined = true
            ),
            ZikirEntity(
                id = 3,
                name = "Fatiha Sûresi",
                arabic = "بِسْمِ اللّٰهِ الرَّحْمٰنِ الرَّح۪يمِ ﴿١﴾ اَلْحَمْدُ لِلّٰهِ رَبِّ الْعَالَم۪ينَۙ ﴿٢﴾ اَلرَّحْمٰنِ الرَّح۪يمِۙ ﴿٣﴾ مَالِكِ يَوْمِ الدّ۪ينِۜ ﴿٤﴾ اِيَّاكَ نَعْبُدُ وَاِيَّاكَ نَسْتَع۪ينُۜ ﴿٥﴾ اِهْدِنَا الصِّرَاطَ الْمُسْتَق۪يمَۙ ﴿٦﴾ صِرَاطَ الَّذ۪ينَ اَنْعَمْتَ عَلَيْهِمْۙ غَيْرِ الْمَغْضُوبِ عَلَيْهِمْ وَلَا الضَّٓالّ۪ينَ ﴿٧﴾",
                pronunciation = "Bismillâhi'r-Rahmâni'r-Rahîm. Elhamdü lillâhi Rabbi'l-âlemîn. Er-Rahmâni'r-Rahîm. Mâliki yevmi'd-dîn. İyyâke na'budü ve iyyâke neste'în. İhdine's-sırâta'l-mustakîm. Sırâta'l-lezîne en'amte aleyhim, ğayri'l-meğdûbi aleyhim ve le'd-dâllîn.",
                meaning = "Rahmân ve Rahîm olan Allah'ın ismiyle. Hamd, âlemlerin Rabbi Allah'a mahsustur. O, Rahmân'dır ve Rahîm'dir. Hesap gününün mâlikidir. (Allahım!) Yalnız sana ibadet ederiz ve yalnız senden yardım dileriz. Bizi doğru yola ilet. Kendilerine lütuf ve ikramda bulunduğun kimselerin yoluna; gazaba uğramışların ve sapmışların yoluna değil.",
                targetCount = 41,
                isPredefined = true
            ),
            ZikirEntity(
                id = 4,
                name = "Hasbunallahu ve nimel vekil",
                arabic = "حَسْبُنَا اللَّهُ وَنِعْمَ الْوَكِيلُ",
                pronunciation = "Hasbünallâhu ve ni'mel vekîl.",
                meaning = "Allah bize yeter; O ne güzel vekildir!",
                targetCount = 500,
                isPredefined = true
            ),
            ZikirEntity(
                id = 5,
                name = "Salavat",
                arabic = "اللَّهُمَّ صَلِّ عَلَى سَيِّدِنَا مُحَمَّدٍ وَعَلَى آلِ سَيِّدِنَا مُحَمَّدٍ",
                pronunciation = "Allâhümme salli alâ seyyidinâ Muhammedin ve alâ âli seyyidinâ Muhammed.",
                meaning = "Allah'ım! Efendimiz Muhammed'e ve O'nun ailesine salat eyle.",
                targetCount = 1000000,
                isPredefined = true
            ),
            ZikirEntity(
                id = 6,
                name = "Salât-ı Tefriciyye (Nâriye)",
                arabic = "اللَّهُمَّ صَلِّ صَلَاةً كَامِلَةً وَسَلِّمْ سَلَامًا تَامًّا عَلَى سَيِّدِنَا مُحَمَّدٍ الَّذِي تَنْحَلُّ بِهِ الْعُقَدُ وَتَنْفرِجُ بِهِ الْكُرَبُ وَتُقْضَى بِهِ الْحَوَائِجُ وَتُنَالُ بِهِ الرَّغَائِبُ وَحُسْنُ الْخَوَاتِمِ وَيُسْتَسْقَى الْغَمَامُ بِوَجْهِهِ الْكَرِيمِ وَعَلَى آلِهِ وَصَحْبِهِ فِي كُلِّ لَمْحَةٍ وَنَفَسٍ بِعَدَدِ كُلِّ مَعْلُومٍ لَكَ",
                pronunciation = "Allâhumme salli salâten kâmileten ve sellim selâmen tâmmen alâ Seyyidinâ Muhammedinillezî tenhallü bihil-ukadü ve tenfericu bihil-kürebü ve tukdâ bihil-havâicu ve tünâlü bihir-reğâibü ve hüsnül-havâtimi ve yustaskal-ğamâmu bivechihil-kerîmi ve alâ âlihî ve sahbihî fî külli lemhatin ve nefesin biadedi külli ma'lûmin lek.",
                meaning = "Allah'ım! Efendimiz Muhammed'e kusursuz bir salât, mükemmel bir selâm ver. O'nun hürmetine düğümler çözülür, sıkıntılar dağılır, ihtiyaçlar yerine getirilir, maksatlara ve güzel sonuçlara ulaşılır. O'nun şerefli yüzü hürmetine bulutlardan yağmur istenilir. O'nun ehl-i beytine ve ashabına da her an, saniye ve her nefes sayısınca salât et.",
                targetCount = 4444,
                isPredefined = true
            ),
            ZikirEntity(
                id = 7,
                name = "Salât-ı Tüncina",
                arabic = "اللَّهُمَّ صَلِّ عَلَى سَيِّدِنَا مُحَمَّدٍ وَعَلَى آلِ سَيِّدِنَا مُحَمَّدٍ صَلاَةً تُنْجِينَا بِهَا مِنْ جَمِيعِ الأَهْوَالِ وَالآفَاتِ وَتَقْضِي لَنَا بِهَا جَمِيعَ الْحَاجَاتِ وَتُطَهِّرُنَا بِهَا مِنْ جَمِيعِ السَّيِّئَاتِ وَتَرْفَعُنَا بِهَا عِنْدَكَ أَعْلَى الدَّرَجَاتِ وَتُبَلِّغُنَا بِهَا أَقْصَى الْغَايَاتِ مِنْ جَمِيعِ الْخَيْرَاتِ فِي الْحَيَاةِ وَبَعْدَ الْمَمَاتِ",
                pronunciation = "Allâhümme salli alâ seyyidinâ Muhammedin ve alâ âli seyyidinâ Muhammedin salâten tüncînâ bihâ min cemî'ıl-ehvâli ve'l-âfât. Ve takdî lenâ bihâ cemî'al-hâcât. Ve tütahhirunâ bihâ min cemî'ıs-seyyiât. Ve terfe'unâ bihâ 'ındeke a'le'd-derecât. Ve tübelliğunâ bihâ aksa'l-ğâyât. Min cemî'ıl-hayrâti fi'l-hayâti ve ba'de'l-memât.",
                meaning = "Allah'ım! Peygamberimiz Muhammed'e ve onun âline öyle bir salât eyle ki, onun hürmetine bizi bütün korku ve afetlerden kurtar, bütün ihtiyaçlarımızı gider, bizi bütün günahlardan temizle, bizi katındaki en yüksek derecelere yükselt, bizi hem hayattayken hem de öldükten sonra bütün hayırlı işlerde en üst mertebelere ulaştır.",
                targetCount = 4444,
                isPredefined = true
            ),
            ZikirEntity(
                id = 8,
                name = "Subhanallahi ve bihamdihi",
                arabic = "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ",
                pronunciation = "Sübhânallâhi ve bi-hamdih.",
                meaning = "Allah'ı hamd ederek her türlü noksan sıfatlardan tenzih ederim.",
                targetCount = 100,
                isPredefined = true
            )
        )
        zikirDao.insertZikirs(predefined)
    }
}
