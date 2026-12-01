package com.ezanvakti.app.data.repository

import com.ezanvakti.app.data.local.dao.DuaDao
import com.ezanvakti.app.data.local.entity.DuaEntity
import com.ezanvakti.app.domain.repository.DuaRepository
import kotlinx.coroutines.flow.Flow
import com.ezanvakti.app.util.QuranUtils
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DuaRepositoryImpl @Inject constructor(
    private val duaDao: DuaDao
) : DuaRepository {

    override fun getAllDualar(): Flow<List<DuaEntity>> = duaDao.getAllDualar()

    override fun getDualarByCategory(category: String): Flow<List<DuaEntity>> = 
        duaDao.getDualarByCategory(category)

    override fun getCategories(): Flow<List<String>> = duaDao.getCategories()

    override suspend fun getDuaById(id: Int): DuaEntity? = duaDao.getDuaById(id)

    override suspend fun updateDua(dua: DuaEntity) = duaDao.updateDua(dua)

    override suspend fun preloadDualar() {
        if (duaDao.getDuaCount() == 0) {
            val initialDualar = listOf(
                DuaEntity(
                    title = "Uyanınca Okunacak Dua",
                    titleDe = "Gebet beim Aufwachen",
                    category = "Günlük Dualar",
                    categoryDe = "Tägliche Gebete",
                    contentArabic = "اَلْحَمْدُ لِلّٰهِ الَّذ۪ي اَحْيَانَا بَعْدَ مَا اَمَاتَنَا وَاِلَيْهِ النُّشُورُ",
                    transcription = "Elhamdülillâhillezî ahyânâ ba'de mâ emâtenâ ve ileyhi'n-nuşûr.",
                    transcriptionDe = "Alhamdulillahilladhi ahyana ba'da ma amatana wa ilayhin-nushur.",
                    contentTurkish = "Bizi öldürdükten (uyuduktan) sonra dirilten (uyandıran) Allah'a hamdolsun. Dönüş ancak O'nadır.",
                    contentDe = "Alles Lob gebührt Allah, Der uns zum Leben erweckte, nachdem Er uns sterben ließ, und zu Ihm ist die Auferstehung.",
                    source = "Buhârî, Deavât, 7"
                ),
                DuaEntity(
                    title = "Yatağa Girince Okunacak Dua",
                    titleDe = "Gebet vor dem Schlafen",
                    category = "Günlük Dualar",
                    categoryDe = "Tägliche Gebete",
                    contentArabic = "بِاسْمِكَ رَبّ۪ي وَضَعْتُ جَنْب۪ي، وَبِكَ اَرْفَعُهُ",
                    transcription = "Bismike Rabbî vada'tu cenbî ve bike erfeuh.",
                    transcriptionDe = "Bismika Rabbi wada'tu janbi wa bika arfauh.",
                    contentTurkish = "Rabbim! Senin isminle yan tarafıma yattım ve senin yardımınla kalkarım.",
                    contentDe = "In Deinem Namen, mein Herr, lege ich mich hin, und in Deinem Namen stehe ich auf.",
                    source = "Buhârî, Deavât, 13"
                ),
                DuaEntity(
                    title = "Yemek Duası (Kısa)",
                    titleDe = "Tischgebet (Kurz)",
                    category = "Günlük Dualar",
                    categoryDe = "Tägliche Gebete",
                    contentArabic = "اَلْحَمْدُ لِلّٰهِ الَّذ۪ي اَطْعَمَنَا وَسَقَانَا وَجَعَلَنَا مِنَ الْمُسْلِم۪ينَ",
                    transcription = "Elhamdülillâhillezî et'amenâ ve sekânâ ve cealenâ mine'l-müslimîn.",
                    transcriptionDe = "Alhamdulillahilladhi at'amana wa saqana wa ja'alana minal-muslimin.",
                    contentTurkish = "Bizi yediren, içiren ve bizi Müslümanlardan kılan Allah'a hamdolsun.",
                    contentDe = "Alles Lob gebührt Allah, Der uns gespeist, getränkt und uns zu Muslimen gemacht hat.",
                    source = "Ebû Dâvûd, Et'ime, 52"
                ),
                DuaEntity(
                    title = "Nazar Duası (Kalem 51-52)",
                    titleDe = "Schutzgebet gegen den bösen Blick",
                    category = "Sıkıntı ve Korunma",
                    categoryDe = "Not & Schutz",
                    contentArabic = "وَاِنْ يَكَادُ الَّذ۪ينَ كَفَرُوا لَيُزْلِقُونَكَ بِاَبْصَارِهِمْ لَمَّا سَمِعُوا الذِّكْرَ وَيَقُولُونَ اِنَّهُ لَمَجْنُونٌۢ. وَمَا هُوَ اِلَّا ذِكْرٌ لِلْعَالَم۪ينَ",
                    transcription = "Ve in yekâdullezîne keferû leyuzlikûneke bi ebsârihim lemmâ semiûz-zikra ve yekûlûne innehu le mecnûn. Ve mâ huve illâ zikrun lil âlemîn.",
                    transcriptionDe = "Wa in yakadulladhina kafaru layuzliqunaka bi-absarihim lamma sami'uz-dhikra wa yaquluna innahu la-majnun. Wa ma huwa illa dhikrun lil-alamin.",
                    contentTurkish = "Şüphesiz inkâr edenler, Zikr'i (Kur'an'ı) duydukları zaman neredeyse seni gözleriyle devireceklerdi. 'O, gerçekten bir delidir' diyorlar. Halbuki o, âlemler için bir öğütten başka bir şey değildir.",
                    contentDe = "Und wahrlich, diejenigen, die ungläubig sind, möchten dich fast mit ihren Blicken zu Fall bringen, wenn sie die Ermahnung hören, und sie sagen: 'Er ist wahrlich ein Besessener.' Dabei ist es nur eine Ermahnung für die Weltenbewohner.",
                    source = "Kalem Suresi, 51-52"
                ),
                DuaEntity(
                    title = "Sıkıntı Anında Hz. Yunus'un Duası",
                    titleDe = "Gebet des Propheten Jonas in Not",
                    category = "Sıkıntı ve Korunma",
                    categoryDe = "Not & Schutz",
                    contentArabic = "لَآ اِلٰهَ اِلَّآ اَنْتَ سُبْحَانَكَ اِنّ۪ي كُنْتُ مِنَ الظَّالِم۪ينَ",
                    transcription = "Lâ ilâhe illâ ente subhâneke innî kuntu mine'z-zâlimîn.",
                    transcriptionDe = "La ilaha illa anta subhanaka inni kuntu minadh-dhalimin.",
                    contentTurkish = "Senden başka ilâh yoktur. Seni her türlü noksanlıktan tenzih ederim. Şüphesiz ben kendine zulmedenlerden oldum.",
                    contentDe = "Es gibt keinen Gott außer Dir! Preis sei Dir! Ich war wahrlich einer der Ungerechten.",
                    source = "Enbiyâ Suresi, 87"
                ),
                DuaEntity(
                    title = "Rabbi Yessir",
                    titleDe = "Rabbi Yessir (Erleichterung)",
                    category = "İbadet ve Kur'an'dan",
                    categoryDe = "Gottesdienst & Koran",
                    contentArabic = "رَبِّ يَسِّرْ وَلَا تُعَسِّرْ رَبِّ تَمِّمْ بِالْخَيْرِ",
                    transcription = "Rabbi yessir velâ tuassir Rabbi temmim bi'l-hayr.",
                    transcriptionDe = "Rabbi yassir wala tu'assir Rabbi tammim bil-khayr.",
                    contentTurkish = "Rabbim! Kolaylaştır, zorlaştırma. Rabbim! İşimi hayırla tamamla.",
                    contentDe = "Mein Herr! Mach es leicht und nicht schwer. Mein Herr! Lass es in Güte vollenden.",
                    source = "Geleneksel"
                ),
                DuaEntity(
                    title = "Hacet Duası",
                    titleDe = "Gebet bei einem Bedürfnis",
                    category = "Özel Durum Duaları",
                    categoryDe = "Besondere Anlässe",
                    contentArabic = "لَا اِلٰهَ اِلَّا اللّٰهُ الْحَل۪يمُ الْكَر۪يمُ، سُبْحَانَ اللّٰهِ رَبِّ الْعَرْشِ الْعَظ۪يمِ",
                    transcription = "Lâ ilâhe illallâhü'l-halîmü'l-kerîm. Sübhânallâhi rabbi'l-arşi'l-azîm.",
                    transcriptionDe = "La ilaha illallahul-halimul-karim. Subhanallahi rabbil-arshil-azim.",
                    contentTurkish = "Halîm ve Kerîm olan Allah’tan başka ilah yoktur. Arş-ı Azîm’in Rabbi olan Allah’ı tesbih ederim.",
                    contentDe = "Es gibt keinen Gott außer Allah, dem Sanftmütigen und Großzügigen. Preis sei Allah, dem Herrn des gewaltigen Throns.",
                    source = "Tirmizî, Vitr, 17"
                ),
                DuaEntity(
                    title = "Sınav ve Başarı Duası",
                    titleDe = "Gebet für Prüfungen und Erfolg",
                    category = "Özel Durum Duaları",
                    categoryDe = "Besondere Anlässe",
                    contentArabic = "رَبِّ اشْرَحْ ل۪ي صَدْر۪ي. وَيَسِّرْ ل۪ٓي اَمْر۪ي. وَاحْلُلْ عُقْدَةً مِنْ لِسَان۪ي. يَفْقَهُوا قَوْل۪ي",
                    transcription = "Rabbişrah lî sadrî. Ve yessir lî emrî. Vahlul ukdeten min lisânî. Yefkahû kavlî.",
                    transcriptionDe = "Rabbish-rah li sadri. Wa yassir li amri. Wahlul uqdatam-min-lisani. Yafqahu qawli.",
                    contentTurkish = "Rabbim! Gönlüme ferahlık ver. İşimi bana kolaylaştır. Dilimdeki tutukluğu çöz ki sözümü anlasınlar.",
                    contentDe = "Mein Herr! Weite mir meine Brust. Und erleichtere mir meine Angelegenheit. Und löse den Knoten von meiner Zunge, damit sie meine Rede verstehen.",
                    source = "Tâhâ Suresi, 25-28"
                ),
                DuaEntity(
                    title = "Sabah Duaları (Kapsamlı Tam Metin)",
                    titleDe = "Morgengebete (Umfassend)",
                    category = "Sabah ve Akşam",
                    categoryDe = "Morgens & Abends",
                    contentArabic = "اَللَّهُمَّ بِكَ أَصْبَحْنَا وَبِكَ أَمْسَيْنَا وَبِكَ نَحْيَا وَبِكَ نَمُوتُ وَإِلَيْكَ النُّشُورُ\n\nبِسْمِ اللّٰهِ الَّذ۪ي لَا يَضُرُّ مَعَ اسْمِه۪ شَيْءٌ فِي الْاَرْضِ وَلَا فِي السَّمَآءِ وَهُوَ السَّم۪يعُ الْعَل۪يمُ (3 defa)\n\nحَسْبِيَ اللّٰهُ لَآ اِلٰهَ اِلَّا هُوَ عَلَيْهِ تَوَكَّلْتُ وَهُوَ رَبُّ الْعَرْشِ الْعَظ۪يمِ (7 defa)",
                    transcription = "Allahümme bike asbahna ve bike emseyna ve bike nahya ve bike nemütü ve ileyke'n-nüşûr.\n\nBismillâhillezi lâ yedurru measmihî şey’un fil-ardı velâ fis-semâi ve hüves-semîul-alîm.\n\nHasbiyallâhu lâ ilâhe illâ hû, aleyhi tevekkeltü ve hüve rabbü'l-arşi'l-azîm.",
                    transcriptionDe = "Allahumma bika asbahna wa bika amsayna wa bika nahya wa bika namutu wa ilayhin-nushur.",
                    contentTurkish = "Allah’ım! Senin yardımınla sabaha ulaştık, Senin yardımınla akşama kavuştuk, Senin izninle diriliyor ve Senin kudretinle ölüyoruz ve varış sanadır.\n\nİsmiyle birlikte yerde ve gökte hiçbir şeyin zarar veremeyeceği Allah'ın adıyla (3 defa).\n\nBana Allah yeter. O'ndan başka ilah yoktur. Ben O'na tevekkül ettim. O, yüce arşın Rabbidir (7 defa).",
                    contentDe = "O Allah! Durch Dich sind wir in den Morgen gelangt und durch Dich in den Abend. Durch Dich leben wir und durch Dich sterben wir und zu Dir ist die Rückkehr.",
                    source = "Hadis-i Şerif Derlemesi"
                ),
                DuaEntity(
                    title = "Akşam Duaları (Kapsamlı Tam Metin)",
                    titleDe = "Abendgebete (Umfassend)",
                    category = "Sabah ve Akşam",
                    categoryDe = "Morgens & Abends",
                    contentArabic = "اَللَّهُمَّ بِكَ أَمْسَيْنَا وَبِكَ أَصْبَحْنَا وَبِكَ نَحْيَا وَبِكَ نَمُوتُ وَإِلَيْكَ الْمَص۪يرُ\n\nاَعُوذُ بِكَلِمَاتِ اللّٰهِ التَّامَّاتِ مِنْ شَرِّ مَا خَلَقَ (3 defa)\n\nحَسْبِيَ اللّٰهُ لَآ اِلٰهَ اِلَّا هُوَ عَلَيْهِ تَوَكَّلْتُ وَهُوَ رَبُّ الْعَرْشِ الْعَظ۪يمِ (7 defa)",
                    transcription = "Allahümme bike emseyna ve bike asbahna ve bike nahya ve bike nemütü ve ileyke'l-masîr.\n\nEûzü bikelimâtillâhit-tâmmâti min şerri mâ halak.\n\nHasbiyallâhu lâ ilâhe illâ hû, aleyhi tevekkeltü ve hüve rabbü'l-arşi'l-azîm.",
                    transcriptionDe = "Allahumma bika amsayna wa bika asbahna wa bika nahya wa bika namutu wa ilayhil-masir.",
                    contentTurkish = "Allah’ım! Senin yardımınla akşama ulaştık, Senin yardımınla sabaha kavuştuk, Senin izninle diriliyor ve Senin kudretinle ölüyoruz ve dönüş sanadır.\n\nYarattıklarının şerrinden Allah'ın mükemmel kelimelerine sığınırım (3 defa).\n\nBana Allah yeter. O'ndan başka ilah yoktur. Ben O'na tevekkül ettim. O, yüce arşın Rabbidir (7 defa).",
                    contentDe = "O Allah! Durch Dich sind wir in den Abend gelangt und durch Dich in den Morgen. Durch Dich leben wir und durch Dich sterben wir und zu Dir ist die Rückkehr.",
                    source = "Hadis-i Şerif Derlemesi"
                ),
                DuaEntity(
                    title = "Seyyidü'l İstiğfar (İstiğfarın Efendisi)",
                    titleDe = "Sayyid al-Istighfar (Herr der Vergebung)",
                    category = "İbadet ve Kur'an'dan",
                    categoryDe = "Gottesdienst & Koran",
                    contentArabic = "اَللّٰهُمَّ اَنْتَ رَبّ۪ي لَآ اِلٰهَ اِلَّآ اَنْتَ خَلَقْتَن۪ي وَاَنَا عَبْدُكَ وَاَنَا عَلٰى عَهْدِكَ وَوَعْدِكَ مَا اسْتَطَعْتُ اَعُوذُ بِكَ مِنْ شَرِّ مَا صَنَعْتُ اَبُوٓءُ لَكَ بِنِعْمَتِكَ عَلَيَّ وَاَبُوٓءُ بِذَنْب۪ي فَاغْفِرْ ل۪ي فَاِنَّهُ لَا يَغْفِرُ الذُّنُوبَ اِلَّآ اَنْتَ",
                    transcription = "Allâhümme ente Rabbî lâ ilâhe illâ ente halaktenî ve ene abdüke ve ene alâ ahdike ve va’dike mesteta’tü. Eûzü bike min şerri mâ sana’tü ebûü leke bi-ni’metike aleyye ve ebûü bi-zenbî fağfirlî fe-innehû lâ yağfiruz-zünûbe illâ ente.",
                    transcriptionDe = "Allahumma anta Rabbi la ilaha illa anta khalaqtani wa ana abduka wa ana ala ahdika wa wa'dika mastata'tu. A'udhu bika min sharri ma sana'tu abu'u laka bi-ni'matika alayya wa abu'u bi-dhanbi faghfir li fa-innahu la yaghfirudh-dhunuba illa anta.",
                    contentTurkish = "Allah'ım! Sen benim Rabbimsin. Senden başka ilâh yoktur. Beni Sen yarattın. Ben Senin kulunum. Gücüm yettiği kadar Senin ahdin ve va’din üzerindeyim. Yaptıklarımın şerrinden Sana sığınırım. Senin bana verdiğin nimetini itiraf ederim. Günahımı da itiraf ederim. Beni bağışla. Çünkü günahları ancak Sen bağışlarsın.",
                    contentDe = "O Allah! Du bist mein Herr. Es gibt keinen Gott außer Dir. Du hast mich erschaffen und ich bin Dein Diener. Ich stehe zu Deinem Bund und Deinem Versprechen, so gut ich kann. Ich nehme Zuflucht bei Dir vor dem Bösen, das ich getan habe. Ich erkenne Deine Gnade mir gegenüber an und ich erkenne meine Sünde an. So vergib mir, denn niemand außer Dir vergibt Sünden.",
                    source = "Buhârî, Deavât, 2"
                ),
                DuaEntity(
                    title = "İstihare Duası",
                    category = "Özel Durum Duaları",
                    contentArabic = "اَللّٰهُمَّ اِنّ۪ي اَسْتَخ۪يرُكَ بِعِلْمِكَ وَاَسْتَقْدِرُكَ بِقُدْرَتِكَ وَاَسْئَلُكَ مِنْ فَضْلِكَ الْعَظ۪يمِ فَاِنَّكَ تَقْدِرُ وَلَا اَقْدِرُ وَتَعْلَمُ وَلَا اَعْلَمُ وَاَنْتَ عَلَّامُ الْغُيُوبِ",
                    transcription = "Allâhumme innî estehîruke bi-ilmike ve estakdiruke bi-kudretike ve es'eluke min fadlikel-azîm. Feinneke takdiru velâ akdiru ve ta'lemu velâ a'lemu ve ente allâmul-guyûb.",
                    contentTurkish = "Allahım! Senin ilminle Senden hayır istiyor, Senin kudretinle Senden güç bekliyorum ve Senin büyük lütfundan ihsan etmeni istiyorum. Senin gücün her şeye yeter, benimki yetmez. Sen her şeyi bilirsin, ben bilmem. Sen gaybları en iyi bilensin.",
                    source = "Buhârî, Teheccüd, 25"
                ),
                DuaEntity(
                    title = "Kunut Duası 1",
                    category = "İbadet ve Kur'an'dan",
                    contentArabic = "اَللّٰهُمَّ اِنَّا نَسْتَع۪ينُكَ وَنَسْتَغْفِرُكَ وَنَسْتَهْد۪يكَ وَنُؤْمِنُ بِكَ وَنَتُوبُ اِلَيْكَ وَنَتَوَكَّلُ عَلَيْكَ وَنُثْن۪ي عَلَيْكَ الْخَيْرَ كُلَّهُ نَشْكُرُكَ وَلَا نَكْفُرُكَ وَنَخْلَعُ وَنَتْرُكُ مَنْ يَفْجُرُكَ",
                    transcription = "Allâhumme innâ nesteînuke ve nestağfiruke ve nestehdîke ve nu'minu bike ve netûbu ileyk ve netevekkelü aleyke ve nüsnî aleykel-hayra küllehû neşküruke velâ nekfüruke ve nahleu ve netrukü mey yefcüruk.",
                    contentTurkish = "Allahım! Biz Senden yardım dileriz, Senden bağışlanma dileriz, Senden hidayet dileriz. Sana inanır ve Sana tövbe ederiz. Sana tevekkül eder, her hayırla Seni sena ederiz. Sana şükreder, Seni inkar etmeyiz. Sana isyan edeni hal'eder (bağı keser) ve terk ederiz.",
                    source = "İlmihal"
                ),
                DuaEntity(
                    title = "Kunut Duası 2",
                    category = "İbadet ve Kur'an'dan",
                    contentArabic = "اَللّٰهُمَّ اِيَّاكَ نَعْبُدُ وَلَكَ نُصَلّ۪ي وَنَسْجُدُ وَاِلَيْكَ نَسْعٰى وَنَحْفِدُ نَرْجُوا رَحْمَتَكَ وَنَخْشٰى عَذَابَكَ اِنَّ عَذَابَكَ بِالْكُفَّارِ مُلْحِقٌ",
                    transcription = "Allâhumme iyyâke na'büdu ve leke nusallî ve nescüdü ve ileyke nes'â ve nahfid nercû rahmeteke ve nahşâ azâbeke inne azâbeke bil-küffâri mülhık.",
                    contentTurkish = "Allahım! Biz yalnız Sana ibadet ederiz. Yalnız Senin için namaz kılar ve Sana secde ederiz. Sana yaklaşmak için koşar ve çabalarız. Rahmetini umar, azabından korkarız. Şüphesiz Senin azabın kafirlere ulaşacaktır.",
                    source = "İlmihal"
                ),
                DuaEntity(
                    title = "Sabah Zikri (İslam Fıtratı Üzere)",
                    category = "Sabah ve Akşam",
                    contentArabic = "أَصْبَحْنَا عَلَى فِطْرَةِ الْإِسْلَامِ وَعَلَى كَلِمَةِ الْإِخْلَاصِ وَعَلَى دِينِ نَبِيِّنَا مُحَمَّدٍ صَلَّى اللهُ عَلَيْهِ وَسَلَّمَ وَعَلَى مِلَّةِ أَبِينَا إِبْرَاهِيمَ حَنِيفًا مُسْلِمًا وَمَا كَانَ مِنَ الْمُشْرِكِينَ",
                    transcription = "Asbahnâ alâ fıtratil-İslâmi ve alâ kelimetil-ihlâsi ve alâ dîni nebiyyinâ Muhammedin sallallâhu aleyhi ve selleme ve alâ milleti ebînâ İbrâhîme hanîfen müslimen ve mâ kâne minel-müşrikîn.",
                    contentTurkish = "İslâm fıtratı, ihlâs kelimesi (kelime-i tevhid), Peygamberimiz Muhammed (s.a.v)’in dini ve hanif bir müslüman olan, müşriklerden olmayan babamız İbrahim’in milleti üzere sabaha ulaştık.",
                    source = "Hisnü'l-Müslim, No: 91"
                ),
                DuaEntity(
                    title = "Sabah ve Akşam 100 Defa (Günahların Bağışlanması)",
                    category = "Sabah ve Akşam",
                    contentArabic = "سُبْحَانَ اللّٰهِ وَبِحَمْدِه۪",
                    transcription = "Subhânallâhi ve bi-hamdihî (100 Defa)",
                    contentTurkish = "Allah'ı hamd ile tesbih ederim. (Kim bunu günde 100 defa söylerse, günahları denizin köpüğü kadar bile olsa bağışlanır.)",
                    source = "Buhârî, Deavât, 64"
                ),
                DuaEntity(
                    title = "Sabah ve Akşam 100 Defa (Tevhid Zikri)",
                    category = "Sabah ve Akşam",
                    contentArabic = "لَآ اِلٰهَ اِلَّا اللّٰهُ وَحْدَهُ لَا شَر۪يكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلٰى كُلِّ شَيْءٍ قَد۪يرٌ",
                    transcription = "Lâ ilâhe illallâhu vahdehû lâ şerîke leh, lehul-mülkü ve lehul-hamdü ve huve alâ kulli şey’in kadîr. (100 Defa)",
                    contentTurkish = "Allah’tan başka ilâh yoktur, O tektir, O’nun ortağı yoktur. Mülk O’nundur, hamd O’nadır. O, her şeye kâdirdir.",
                    source = "Buhârî, Bed'ul-Halk, 11"
                ),
                DuaEntity(
                    title = "Sabah 3 Defa (Büyük Mükafatlı Zikir)",
                    category = "Sabah ve Akşam",
                    contentArabic = "سُبْحَانَ اللّٰهِ وَبِحَمْدِه۪ عَدَدَ خَلْقِه۪ وَرِضَا نَفْسِه۪ وَزِنَةَ عَرْشِه۪ وَمِدَادَ كَلِمَاتِه۪",
                    transcription = "Subhânallâhi ve bi-hamdihî adede halkıhî ve rıdâ nefsihî ve zinete arşihî ve midâde kelimâtihî. (3 Defa)",
                    contentTurkish = "Mahlukatının sayısı kadar, kendisinin rızası kadar, Arşının ağırlığı kadar ve kelimelerinin mürekkebi (miktarı) kadar Allah’ı hamd ile tesbih ederim.",
                    source = "Müslim, Zikir, 79"
                ),
                DuaEntity(
                    title = "Sabah Namazından Sonra (İlim ve Rızık Duası)",
                    category = "Sabah ve Akşam",
                    contentArabic = "اَللّٰهُمَّ اِنّ۪ي اَسْتَئِلُكَ عِلْمًا نَافِعًا وَرِزْقًا طَيِّبًا وَعَمَلًا مُتَقَبَّلًا",
                    transcription = "Allâhumme innî es’eluke ilmen nâfian ve rızkan tayyiben ve amelen mutekabbelen.",
                    contentTurkish = "Allah’ım! Senden faydalı bir ilim, temiz bir rızık ve kabul olunan bir amel dilerim.",
                    source = "İbn Mâce, İkametü's-Salah, 32"
                ),
                DuaEntity(
                    title = "Günde 100 Defa İstiğfar",
                    category = "İbadet ve Kur'an'dan",
                    contentArabic = "اَسْتَغْفِرُ اللّٰهَ وَاَتُوبُ اِلَيْهِ",
                    transcription = "Estağfirullâhe ve etûbu ileyh. (Günde 100 Defa)",
                    contentTurkish = "Allah’tan bağışlanma diler ve O’na tövbe ederim.",
                    source = "Buhârî, Deavât, 3"
                ),
                DuaEntity(
                    title = "Korkulu Rüya Görünce",
                    category = "Sıkıntı ve Korunma",
                    contentArabic = "اَعُوذُ بِكَلِمَاتِ اللّٰهِ التَّامَّاتِ مِنْ غَضَبِه۪ وَعِقَابِه۪ وَشَرِّ عِبَادِه۪ وَمِنْ هَمَزَاتِ الشَّيَاط۪ينِ وَاَنْ يَحْضُرُونِ",
                    transcription = "Eûzü bi-kelimâtillâhit-tâmmâti min gadabihî ve ikâbihî ve şerri ibâdihî ve min hemezâtiş-şeyâtîni ve en yahdurûn.",
                    contentTurkish = "Allah’ın gazabından, azabından, kullarının şerrinden, şeytanların vesveselerinden ve yanımda bulunmalarından Allah’ın tam kelimelerine sığınırım.",
                    source = "Tirmizî, Deavât, 94"
                ),
                DuaEntity(
                    title = "Uykudan Önce (Teslimiyet Duası)",
                    category = "Günlük Dualar",
                    contentArabic = "اَللّٰهُمَّ اَسْلَمْتُ نَفْس۪ي اِلَيْكَ، وَفَوَّضْتُ اَمْر۪ي اِلَيْكَ، وَاَلْجَاْتُ ظَهْر۪ي اِلَيْكَ، رَغْبَةً وَرَهْبَةً اِلَيْكَ",
                    transcription = "Allâhumme eslemtü nefsî ileyk, ve fevvadtu emrî ileyk, ve elce’tü zahrî ileyk, rağbeten ve rahbeten ileyk.",
                    contentTurkish = "Allah’ım! Kendimi Sana teslim ettim. İşimi Sana havale ettim. Seni hem umarak hem de Senden korkarak sırtımı Sana dayadım. (Sana sığındım).",
                    source = "Hisnü'l-Müslim, No: 31"
                ),
                DuaEntity(
                    title = "Elbise Giyerken",
                    category = "Günlük Dualar",
                    contentArabic = "اَلْحَمْدُ لِلّٰهِ الَّذ۪ي كَسَان۪ي هٰذَا (الثَّوْبَ) وَرَزَقَن۪يهِ مِنْ غَيْرِ حَوْلٍ مِنّ۪ي وَلَا قُوَّةٍ",
                    transcription = "Elhamdülillâhillezî kesânî hâzâ ve razakanîhi min gayri havlin minnî ve lâ kuvvetin.",
                    contentTurkish = "Benden hiçbir güç ve kuvvet olmaksızın bu elbiseyi bana giydiren ve beni onunla rızıklandıran Allah’a hamdolsun.",
                    source = "Hisnü'l-Müslim, No: 7"
                ),
                DuaEntity(
                    title = "Tuvalete Girerken",
                    category = "Günlük Dualar",
                    contentArabic = "بِسْمِ اللّٰهِ. اَللّٰهُمَّ اِنّ۪ي اَعُوذُ بِكَ مِنَ الْخُبُثِ وَالْخَبَآئِثِ",
                    transcription = "Bismillâh. Allâhumme innî eûzü bike minel-hubusi vel-habâis.",
                    contentTurkish = "Allah’ın adıyla. Allah’ım! Pislikten ve pislik yayan (şeytanlar gibi) her türlü şerli varlıktan Sana sığınırım.",
                    source = "Hisnü'l-Müslim, No: 10"
                ),
                DuaEntity(
                    title = "Tuvaletten Çıkarken",
                    category = "Günlük Dualar",
                    contentArabic = "غُفْرَانَكَ",
                    transcription = "Gufrâneke.",
                    contentTurkish = "(Allah’ım!) Senden bağışlanma dilerim.",
                    source = "Hisnü'l-Müslim, No: 11"
                ),
                DuaEntity(
                    title = "Abdest Biterken",
                    category = "İbadet ve Kur'an'dan",
                    contentArabic = "اَشْهَدُ اَنْ لَا اِلٰهَ اِلَّا اللّٰهُ وَحْدَهُ لَا شَر۪يكَ لَهُ وَاَشْهَدُ اَنَّ مُحَمَّدًا عَبْدُهُ وَرَسُولُهُ",
                    transcription = "Eşhedü en lâ ilâhe illallâhu vahdehû lâ şerîke leh ve eşhedü enne Muhammeden abduhû ve rasûluh.",
                    contentTurkish = "Allah’tan başka ilah olmadığına, O’nun tek olup ortağı bulunmadığına şehadet ederim. Yine Muhammed’in O’nun kulu ve Rasûlü olduğuna şehadet ederim.",
                    source = "Müslim, Tahâret, 17"
                ),
                DuaEntity(
                    title = "Evden Çıkarken",
                    category = "Günlük Dualar",
                    contentArabic = "بِسْمِ اللّٰهِ، تَوَكَّلْتُ عَلَى اللّٰهِ، وَلَا حَوْلَ وَلَا قُوَّةَ اِلَّا بِاللّٰهِ",
                    transcription = "Bismillâhi tevekkeltü alallâhi velâ havle velâ kuvvete illâ billâh.",
                    contentTurkish = "Allah’ın adıyla. Allah’a tevekkül ettim. Güç ve kuvvet ancak Allah’ındır.",
                    source = "Hisnü'l-Müslim, No: 16"
                ),
                DuaEntity(
                    title = "Eve Girerken",
                    category = "Günlük Dualar",
                    contentArabic = "بِسْمِ اللّٰهِ وَلَجْنَا، وَبِسْمِ اللّٰهِ خَرَجْنَا، وَعَلَى رَبِّنَا تَوَكَّلْنَا",
                    transcription = "Bismillâhi velecna ve bismillâhi haracnâ ve alâ Rabbinâ tevekkelnâ.",
                    contentTurkish = "Allah’ın adıyla girdik, Allah’ın adıyla çıktık ve Rabbimize tevekkül ettik.",
                    source = "Hisnü'l-Müslim, No: 18"
                ),
                DuaEntity(
                    title = "Camiye Giderken (Nur Duası)",
                    category = "İbadet ve Kur'an'dan",
                    contentArabic = "اَللّٰهُمَّ اجْعَلْ ف۪ي قَلْب۪ي نُورًا، وَف۪ي لِسَان۪ي نُورًا، وَاجْعَلْ ف۪ي سَمْع۪ي نُورًا",
                    transcription = "Allâhumme'c-al fî kalbî nûran ve fî lisânî nûran ve'c-al fî sem'î nûran.",
                    contentTurkish = "Allah’ım! Kalbimde nur kıl, dilimde nur kıl, kulağımda nur kıl.",
                    source = "Müslim, Müsâfirîn, 26"
                ),
                DuaEntity(
                    title = "Camiye Girerken",
                    category = "İbadet ve Kur'an'dan",
                    contentArabic = "اَللّٰهُمَّ افْتَحْ ل۪ي اَبْوَابَ رَحْمَتِكَ",
                    transcription = "Allâhummeftah lî ebvâbe rahmetik.",
                    contentTurkish = "Allah’ım! Bana rahmet kapılarını aç.",
                    source = "Müslim, Müsâfirîn, 68"
                ),
                DuaEntity(
                    title = "Camiden Çıkarken",
                    category = "İbadet ve Kur'an'dan",
                    contentArabic = "اَللّٰهُمَّ اِنّ۪ي اَسْئَلُكَ مِنْ فَضْلِكَ",
                    transcription = "Allâhumme innî es’eluke min fadlik.",
                    contentTurkish = "Allah’ım! Senden lütfunu dilerim.",
                    source = "Müslim, Müsâfirîn, 68"
                ),
                DuaEntity(
                    title = "Ezan Bittikten Sonra",
                    category = "Sabah ve Akşam",
                    contentArabic = "اَللّٰهُمَّ رَبَّ هٰذِهِ الدَّعْوَةِ التَّامَّةِ، وَالصَّلَاةِ الْقَآئِمَةِ، اٰتِ مُحَمَّدًا الْوَس۪يلَةَ وَالْفَض۪يلَةَ",
                    transcription = "Allâhumme Rabbe hâzihid-da’vetit-tâmmeh ves-salâtil-kâimeh, âti Muhammedenil-vesîlete vel-fadîleh.",
                    contentTurkish = "Ey bu mükemmel davetin ve kılınacak namazın Rabbi olan Allah’ım! Muhammed (s.a.v)’e vesile ve fazileti ver.",
                    source = "Buhârî, Ezân, 8"
                ),
                DuaEntity(
                    title = "Namazdan Selam Verdikten Sonra",
                    category = "İbadet ve Kur'an'dan",
                    contentArabic = "اَسْتَغْفِرُ اللّٰهَ (3 defa). اَللّٰهُمَّ اَنْتَ السَّلَامُ وَمِنْكَ السَّلَامُ تَبَارَكْتَ يَا ذَا الْجَلَالِ وَالْاِكْرَامِ",
                    transcription = "Estağfirullâh (3 Defa). Allâhumme entes-selâmu ve minkes-selâmu tebârekte yâ zel-celâli vel-ikrâm.",
                    contentTurkish = "Allah’tan bağışlanma dilerim (3 defa). Allah’ım! Sen selamsın, selamet de Sendendir. Ey celal ve ikram sahibi! Sen ne yücesin.",
                    source = "Müslim, Mesâcid, 135"
                ),
                DuaEntity(
                    title = "Borçtan Kurtulmak İçin",
                    category = "Sıkıntı ve Korunma",
                    contentArabic = "اَللّٰهُمَّ اكْفِن۪ي بِحَلَالِكَ عَنْ حَرَامِكَ وَاَغْنِن۪ي بِفَضْلِكَ عَمَّنْ سِوَاكَ",
                    transcription = "Allâhummek-finî bi-halâlike an harâmike ve ağninî bi-fadlike ammen sivâk.",
                    contentTurkish = "Allah’ım! Beni helal olan nimetlerinle yetindirip haramdan koru. Beni lütfunla Senden başkasına muhtaç etme.",
                    source = "Tirmizî, Deavât, 110"
                ),
                DuaEntity(
                    title = "Yolculuğa Çıkarken (Vasıtaya Binerken)",
                    category = "Özel Durum Duaları",
                    contentArabic = "سُبْحَانَ الَّذ۪ي سَخَّرَ لَنَا هٰذَا وَمَا كُنَّا لَهُ مُقْرِن۪ينَ. وَاِنَّآ اِلٰى رَبِّنَا لَمُنْقَلِبُونَ",
                    transcription = "Subhânellezî sahhara lenâ hâzâ ve mâ künnâ lehû mukrinîn. Ve innâ ilâ Rabbinâ le-münkalibûn.",
                    contentTurkish = "Bunu bizim hizmetimize veren Allah’ı noksan sıfatlardan tenzih ederiz. Yoksa bizim buna gücümüz yetmezdi. Şüphesiz biz Rabbimize döneceğiz.",
                    source = "Zuhruf Suresi, 13-14"
                ),
                DuaEntity(
                    title = "Hasta Ziyaretinde Okunacak Dua",
                    category = "Özel Durum Duaları",
                    contentArabic = "لَا بَاْسَ طَهُورٌ اِنْ شَآءَ اللّٰهُ",
                    transcription = "Lâ be'se tahûrun inşâallâh.",
                    contentTurkish = "Geçmiş olsun, (bu hastalık) günahlardan arınmana vesile olur inşallah.",
                    source = "Buhârî, Merdâ, 10"
                ),
                DuaEntity(
                    title = "Öfkelenince Okunacak Dua",
                    category = "Sıkıntı ve Korunma",
                    contentArabic = "اَعُوذُ بِاللّٰهِ مِنَ الشَّيْطَانِ الرَّج۪يمِ",
                    transcription = "Eûzü billâhi mineş-şeytânir-racîm.",
                    contentTurkish = "Kovulmuş şeytanın şerrinden Allah’a sığınırım.",
                    source = "Müslim, Birr, 109"
                ),
                DuaEntity(
                    title = "Meclisten Kalkarken (Keffâret)",
                    category = "İbadet ve Kur'an'dan",
                    contentArabic = "سُبْحَانَكَ اللّٰهُمَّ وَبِحَمْدِكَ اَشْهَدُ اَنْ لَا اِلٰهَ اِلَّآ اَنْتَ اَسْتَغْفِرُكَ وَاَتُوبُ اِلَيْكَ",
                    transcription = "Subhânekel-lâhumme ve bi-hamdike eşhedü en lâ ilâhe illâ ente estağfiruke ve etûbu ileyk.",
                    contentTurkish = "Allah’ım! Seni hamdınla noksan sıfatlardan tenzih ederim. Senden başka ilah olmadığına şehadet ederim. Senden bağışlanma diler ve Sana tövbe ederim.",
                    source = "Tirmizî, Deavât, 38"
                ),
                DuaEntity(
                    title = "Çarşıya-Pazara Girerken",
                    category = "Özel Durum Duaları",
                    contentArabic = "لَآ اِلٰهَ اِلَّا اللّٰهُ وَحْدَهُ لَا شَر۪يكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ يُحْي۪ي وَيُم۪يتُ وَهُوَ حَيٌّ لَا يَمُوتُ",
                    transcription = "Lâ ilâhe illallâhu vahdehû lâ şerîke leh, lehul-mülkü ve lehul-hamdü yuhyî ve yumît ve huve hayyun lâ yemût.",
                    contentTurkish = "Allah’tan başka ilâh yoktur, O tektir, O’nun ortağı yoktur. Mülk O’nundur, hamd O’nadır. O diriltir ve öldürür. O, hiç ölmeyen Hayy'dır (diridir).",
                    source = "Tirmizî, Deavât, 35"
                ),
                DuaEntity(
                    title = "Şifa Duası (7 Defa)",
                    category = "Sıkıntı ve Korunma",
                    contentArabic = "اَسْئَلُ اللّٰهَ الْعَظ۪يمَ رَبَّ الْعَرْشِ الْعَظ۪يمِ اَنْ يَشْفِيَكَ",
                    transcription = "Es’elullâhel-azîme Rabbel-arşil-azîmi en yeşfiyeke. (7 Defa)",
                    contentTurkish = "Yüce Arş'ın Rabbi olan Yüce Allah’tan sana şifa vermesini dilerim.",
                    source = "Ebû Dâvûd, Cenâiz, 8"
                ),
                DuaEntity(
                    title = "Bir Şeyden Korkunca",
                    category = "Sıkıntı ve Korunma",
                    contentArabic = "لَا اِلٰهَ اِلَّا اللّٰهُ",
                    transcription = "Lâ ilâhe illallâh.",
                    contentTurkish = "Allah'tan başka ilah yoktur.",
                    source = "Buhârî, Fiten, 4"
                )
            ).map { 
                it.copy(
                    transcription = QuranUtils.formatTranscription(it.transcription),
                    transcriptionDe = QuranUtils.formatTranscription(it.transcriptionDe)
                )
            }
            duaDao.insertDualar(initialDualar)
        }
    }
}
