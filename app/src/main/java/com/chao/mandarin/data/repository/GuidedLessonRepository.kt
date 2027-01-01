package com.chao.mandarin.data.repository

import com.chao.mandarin.domain.model.AppLanguage
import com.chao.mandarin.domain.model.ChineseSegment
import javax.inject.Inject
import javax.inject.Singleton

enum class ToneCampCategory {
    TONES_BASIC,
    TONE_PAIRS,
    TRICKY_SOUNDS
}

data class ToneCampCard(
    val id: String,
    val category: ToneCampCategory,
    val segments: List<ChineseSegment>,
    val patternLabel: String,
    val translationTr: String,
    val translationEn: String,
    val tipTr: String,
    val tipEn: String
) {
    val plainText: String get() = segments.joinToString("") { it.hanzi }
    fun translation(language: AppLanguage): String = if (language == AppLanguage.TURKISH) translationTr else translationEn
    fun tip(language: AppLanguage): String = if (language == AppLanguage.TURKISH) tipTr else tipEn
}

enum class GuidedStepType {
    LISTEN_AND_REPEAT,
    FILL_IN_AND_SPEAK
}

data class FillChoice(
    val hanzi: String,
    val pinyin: String,
    val isCorrect: Boolean
)

data class GuidedStep(
    val id: String,
    val type: GuidedStepType,
    val promptHanziSegments: List<ChineseSegment>,
    val promptTr: String,
    val promptEn: String,
    val targetSegments: List<ChineseSegment>,
    val translationTr: String,
    val translationEn: String,
    val blankSegmentIndex: Int? = null,
    val choices: List<FillChoice> = emptyList()
) {
    val targetPlainText: String get() = targetSegments.joinToString("") { it.hanzi }
    val promptPlainText: String get() = promptHanziSegments.joinToString("") { it.hanzi }
    fun promptText(language: AppLanguage): String = if (language == AppLanguage.TURKISH) promptTr else promptEn
    fun translation(language: AppLanguage): String = if (language == AppLanguage.TURKISH) translationTr else translationEn
}

data class GuidedLesson(
    val id: String,
    val number: Int,
    val hskLevel: Int,
    val titleTr: String,
    val titleEn: String,
    val subtitleTr: String,
    val subtitleEn: String,
    val steps: List<GuidedStep>
) {
    fun title(language: AppLanguage): String = if (language == AppLanguage.TURKISH) titleTr else titleEn
    fun subtitle(language: AppLanguage): String = if (language == AppLanguage.TURKISH) subtitleTr else subtitleEn
}

private fun seg(
    hanzi: String,
    pinyin: String,
    tones: List<Int>,
    tr: String = "",
    en: String = ""
) = ChineseSegment(hanzi, pinyin, tones, tr, en)

private fun punct(p: String) = ChineseSegment(hanzi = p, pinyin = "", isPunctuation = true)

@Singleton
class GuidedLessonRepository @Inject constructor() {

    fun getToneCampCards(category: ToneCampCategory): List<ToneCampCard> = when (category) {
        ToneCampCategory.TONES_BASIC -> basicTones
        ToneCampCategory.TONE_PAIRS -> tonePairs
        ToneCampCategory.TRICKY_SOUNDS -> trickySounds
    }

    fun getLessons(): List<GuidedLesson> = lessons

    fun getLesson(id: String): GuidedLesson? = lessons.firstOrNull { it.id == id }

    private val basicTones = listOf(
        ToneCampCard(
            "t_ma1", ToneCampCategory.TONES_BASIC, listOf(seg("妈", "mā", listOf(1), "anne", "mother")),
            "1. Ton · 55 →", "anne", "mother",
            "Yüksek ve dümdüz tut; şarkı söyler gibi tek notada sabit kalsın.",
            "Keep your pitch high and completely flat, like holding a single note."
        ),
        ToneCampCard(
            "t_ma2", ToneCampCategory.TONES_BASIC, listOf(seg("麻", "má", listOf(2), "kenevir / uyuşuk", "hemp / numb")),
            "2. Ton · 35 ↗", "kenevir / uyuşuk", "hemp / numb",
            "Türkçedeki şaşkınlık 'Ha?' sorusu gibi orta tondan yukarı yüksel.",
            "Rise smoothly from mid to high pitch, like asking 'What?' in surprise."
        ),
        ToneCampCard(
            "t_ma3", ToneCampCategory.TONES_BASIC, listOf(seg("马", "mǎ", listOf(3), "at", "horse")),
            "3. Ton · 214 ↘↗", "at", "horse",
            "Sesi iyice aşağı indirip hafif yukarı topla. Çoğu cümlede sadece alçak kısım (21) yeter.",
            "Dip low into your vocal floor, then lift gently. In connected speech the low half-third suffices."
        ),
        ToneCampCard(
            "t_ma4", ToneCampCategory.TONES_BASIC, listOf(seg("骂", "mà", listOf(4), "azarlamak", "scold")),
            "4. Ton · 51 ↘", "azarlamak", "scold",
            "Kararlı bir 'Hayır!' der gibi en tepeden hızla dibe düş.",
            "Drop sharply and decisively from high to low, like a firm 'No!'."
        ),
        ToneCampCard(
            "t_ma5", ToneCampCategory.TONES_BASIC, listOf(seg("吗", "ma", listOf(5), "soru eki", "question particle")),
            "5. Ton · Nötr ·", "soru eki (mi/mı)", "question particle",
            "Çok kısa, hafif ve vurgusuz söyle.",
            "Pronounce very lightly, briefly, and without stress."
        ),
        ToneCampCard(
            "t_ni1", ToneCampCategory.TONES_BASIC, listOf(seg("你", "nǐ", listOf(3), "sen", "you")),
            "3. Ton · 214 ↘↗", "sen", "you",
            "Sesini en alt rahata indirerek söyle; gırtlağını sıkma.",
            "Drop down gently without tensing your throat."
        ),
        ToneCampCard(
            "t_shi4", ToneCampCategory.TONES_BASIC, listOf(seg("是", "shì", listOf(4), "olmak", "to be")),
            "4. Ton · 51 ↘", "olmak (isim cümlesi)", "to be",
            "Dil ucunu hafif geriye kıvır (sh) ve sesi keskin aşağı düşür.",
            "Curl the tongue tip back slightly for 'sh' and drop pitch sharply."
        ),
        ToneCampCard(
            "t_ba4", ToneCampCategory.TONES_BASIC, listOf(seg("爸", "bà", listOf(4), "baba", "dad")),
            "4. Ton · 51 ↘", "baba", "dad",
            "'b' harfi nefessiz (yumuşak p/b arası), ton tepeden aşağı sert iner.",
            "Keep 'b' unaspirated and drop pitch briskly from high to low."
        )
    )

    private val tonePairs = listOf(
        ToneCampCard("p_11", ToneCampCategory.TONE_PAIRS, listOf(seg("今天", "jīntiān", listOf(1, 1), "bugün", "today")), "1 + 1", "bugün", "today", "İki heceyi de aynı yüksek düz çizgide tut.", "Hold both syllables on the same high flat line."),
        ToneCampCard("p_12", ToneCampCategory.TONE_PAIRS, listOf(seg("中国", "Zhōngguó", listOf(1, 2), "Çin", "China")), "1 + 2", "Çin", "China", "Yüksek düz başla, ikinci hecede orta-alçaktan tekrar tepeye çık.", "Start high flat, dip slightly, then rise smoothly on guó."),
        ToneCampCard("p_13", ToneCampCategory.TONE_PAIRS, listOf(seg("听懂", "tīngdǒng", listOf(1, 3), "dinleyip anlamak", "understand listening")), "1 + 3", "dinleyip anlamak", "understand by listening", "Yüksek başla, ikinci hecede dibe in.", "Start high flat, then drop low on dǒng."),
        ToneCampCard("p_14", ToneCampCategory.TONE_PAIRS, listOf(seg("高兴", "gāoxìng", listOf(1, 4), "mutlu", "happy")), "1 + 4", "mutlu", "happy", "Yüksek düz çizgiden sertçe aşağı düş.", "Stay high flat on gāo, then plunge down on xìng."),
        ToneCampCard("p_21", ToneCampCategory.TONE_PAIRS, listOf(seg("明天", "míngtiān", listOf(2, 1), "yarın", "tomorrow")), "2 + 1", "yarın", "tomorrow", "Yukarı çık ve çıktığın tepede düz devam et.", "Rise to the top, then hold flat at that high level."),
        ToneCampCard("p_22", ToneCampCategory.TONE_PAIRS, listOf(seg("同学", "tóngxué", listOf(2, 2), "sınıf arkadaşı", "classmate")), "2 + 2", "sınıf arkadaşı", "classmate", "İki ayrı çıkış yap: çık, sıfırla, tekrar çık.", "Make two distinct rises: rise, reset down, rise again."),
        ToneCampCard("p_23", ToneCampCategory.TONE_PAIRS, listOf(seg("牛奶", "niúnǎi", listOf(2, 3), "süt", "milk")), "2 + 3", "süt", "milk", "Tırmanıştan sonra yumuşakça dibe in.", "Rise up on niú, then glide softly down on nǎi."),
        ToneCampCard("p_24", ToneCampCategory.TONE_PAIRS, listOf(seg("名字", "míngzi", listOf(2, 4), "isim", "name")), "2 + 4", "isim", "name", "Çık ve tepede kısa dokunup aşağı kes.", "Rise cleanly, then drop down firmly."),
        ToneCampCard("p_31", ToneCampCategory.TONE_PAIRS, listOf(seg("老师", "lǎoshī", listOf(3, 1), "öğretmen", "teacher")), "3 + 1 (Yarım 3)", "öğretmen", "teacher", "lǎo sadece alçakta kalır (yukarı çıkma!), shī yüksek düz.", "Keep lǎo low only (half-third), then jump high flat on shī."),
        ToneCampCard("p_32", ToneCampCategory.TONE_PAIRS, listOf(seg("美国", "Měiguó", listOf(3, 2), "ABD", "USA")), "3 + 2 (Yarım 3)", "ABD", "USA", "Měi alçakta kalır, guó oradan yukarı tırmanır.", "Keep Měi low, then sweep upward on guó."),
        ToneCampCard("p_33", ToneCampCategory.TONE_PAIRS, listOf(seg("你好", "nǐhǎo", listOf(3, 3), "merhaba", "hello")), "3 + 3 → 2 + 3 Sandhi", "merhaba", "hello", "İlk 3. ton konuşmada 2. tona dönüşür: 'ní hǎo'!", "Tone sandhi: first 3rd tone becomes 2nd tone — say 'ní hǎo'!"),
        ToneCampCard("p_34", ToneCampCategory.TONE_PAIRS, listOf(seg("米饭", "mǐfàn", listOf(3, 4), "pilav", "rice")), "3 + 4 (Yarım 3)", "pilav", "rice", "mǐ alçak, ardından tepeden fàn olarak keskin düş.", "Stay low on mǐ, jump high, then drop sharply on fàn."),
        ToneCampCard("p_41", ToneCampCategory.TONE_PAIRS, listOf(seg("咖啡", "kāfēi", listOf(1, 1), "kahve", "coffee")), "1 + 1", "kahve", "coffee", "Alıştırma: iki heceyi de yüksek ve düz oku.", "Both syllables stay bright, high, and flat."),
        ToneCampCard("p_42", ToneCampCategory.TONE_PAIRS, listOf(seg("汉语", "Hànyǔ", listOf(4, 3), "Çince", "Chinese language")), "4 + 3", "Çince", "Chinese language", "Sert inişten sonra alt tonda dinlen.", "Drop sharply on Hàn, then linger low on yǔ."),
        ToneCampCard("p_43", ToneCampCategory.TONE_PAIRS, listOf(seg("电脑", "diànnǎo", listOf(4, 3), "bilgisayar", "computer")), "4 + 3", "bilgisayar", "computer", "diàn hızla iner, nǎo alçakta kalır.", "Fall briskly on diàn, keep nǎo low."),
        ToneCampCard("p_44", ToneCampCategory.TONE_PAIRS, listOf(seg("再见", "zàijiàn", listOf(4, 4), "görüşürüz", "goodbye")), "4 + 4", "görüşürüz", "goodbye", "İki ayrı keskin iniş yap: düş, tepeye çık, tekrar düş.", "Two crisp falls: drop, reset high, drop again."),
        ToneCampCard("p_45", ToneCampCategory.TONE_PAIRS, listOf(seg("爸爸", "bàba", listOf(4, 5), "baba", "dad")), "4 + Nötr", "baba", "dad", "İlk hece güçlü düşer, ikinci 'ba' çok hafif ve kısa.", "First syllable drops strongly; second 'ba' is light and short."),
        ToneCampCard("p_15", ToneCampCategory.TONE_PAIRS, listOf(seg("妈妈", "māma", listOf(1, 5), "anne", "mom")), "1 + Nötr", "anne", "mom", "İlk hece yüksek düz, ikinci 'ma' hafif düşer.", "First syllable high flat; second 'ma' is short and soft.")
    )

    private val trickySounds = listOf(
        ToneCampCard("s_zh", ToneCampCategory.TRICKY_SOUNDS, listOf(seg("中国", "Zhōngguó", listOf(1, 2), "Çin", "China")), "zh vs c", "Çin", "China", "Türkçe 'c'ye benzer ama dil ucunu üst damağın biraz gerisine kıvır.", "Similar to English 'j', with tongue tip curled back slightly."),
        ToneCampCard("s_ch", ToneCampCategory.TRICKY_SOUNDS, listOf(seg("吃饭", "chīfàn", listOf(1, 4), "yemek yemek", "eat a meal")), "ch vs ç", "yemek yemek", "eat a meal", "Dil ucu geride + güçlü nefes (hava üflemesi) ver.", "Retroflex 'ch' with a strong burst of breath."),
        ToneCampCard("s_sh", ToneCampCategory.TRICKY_SOUNDS, listOf(seg("老师", "lǎoshī", listOf(3, 1), "öğretmen", "teacher")), "sh vs ş", "öğretmen", "teacher", "Türkçe 'ş'den daha kalın; dil ucunu damağa doğru kıvır.", "Curl tongue tip slightly back for a deeper 'sh' sound."),
        ToneCampCard("s_r", ToneCampCategory.TRICKY_SOUNDS, listOf(seg("热", "rè", listOf(4), "sıcak", "hot")), "r (kıvrık)", "sıcak", "hot", "İngilizce 'r' gibi ama dil ucu üst damağa yakın hafif sürtünür.", "Between English 'r' and 'zh' with soft friction."),
        ToneCampCard("s_j", ToneCampCategory.TRICKY_SOUNDS, listOf(seg("今天", "jīntiān", listOf(1, 1), "bugün", "today")), "j (ince)", "bugün", "today", "Gülümser gibi dudakları ger; dil ortası damağa değer, nefessiz.", "Spread lips slightly, tongue flat behind lower teeth, unaspirated."),
        ToneCampCard("s_x", ToneCampCategory.TRICKY_SOUNDS, listOf(seg("谢谢", "xièxie", listOf(4, 5), "teşekkürler", "thank you")), "x (ince ş/s)", "teşekkürler", "thank you", "Türkçe 's' ve 'ş' arasında ince bir tıslama; gülümseyerek çıkar.", "Bright hiss between 's' and 'sh' with spread lips."),
        ToneCampCard("s_u", ToneCampCategory.TRICKY_SOUNDS, listOf(seg("绿茶", "lǜchá", listOf(4, 2), "yeşil çay", "green tea")), "ü (yuvarlak)", "yeşil çay", "green tea", "Türkçedeki 'ü' harfiyle birebir aynı! Çok şanslıyız.", "Identical to Turkish 'ü' — round your lips while saying 'ee'."),
        ToneCampCard("s_p", ToneCampCategory.TRICKY_SOUNDS, listOf(seg("朋友", "péngyou", listOf(2, 5), "arkadaş", "friend")), "p / t / k (nefesli)", "arkadaş", "friend", "Ağzının önüne elini tut; 'p' derken eline belirgin hava çarpsın!", "Hold your hand near your mouth; feel a strong puff of air on 'p'.")
    )

    private val lessons = listOf(
        GuidedLesson(
            id = "hsk1_l1",
            number = 1,
            hskLevel = 1,
            titleTr = "Selamlaşma & Tanışma",
            titleEn = "Greetings & Introductions",
            subtitleTr = "你好, 3+3 sandhi ve kendini tanıtma",
            subtitleEn = "你好, 3+3 sandhi, and introducing yourself",
            steps = listOf(
                GuidedStep(
                    id = "l1_s1",
                    type = GuidedStepType.LISTEN_AND_REPEAT,
                    promptHanziSegments = listOf(seg("请先", "qǐng xiān", listOf(3, 1)), seg("听", "tīng", listOf(1)), punct("，"), seg("再", "zài", listOf(4)), seg("跟读", "gēndú", listOf(1, 2)), punct("。")),
                    promptTr = "Önce dinle, sonra aynı tonla sesli tekrarla.",
                    promptEn = "Listen first, then repeat aloud with the same tone.",
                    targetSegments = listOf(seg("你好", "nǐhǎo", listOf(3, 3), "merhaba", "hello"), punct("！")),
                    translationTr = "Merhaba!",
                    translationEn = "Hello!"
                ),
                GuidedStep(
                    id = "l1_s2",
                    type = GuidedStepType.FILL_IN_AND_SPEAK,
                    promptHanziSegments = listOf(seg("请", "qǐng", listOf(3)), seg("选择", "xuǎnzé", listOf(3, 2)), seg("正确", "zhèngquè", listOf(4, 4)), seg("词语", "cíyǔ", listOf(2, 3)), punct("，"), seg("读出", "dúchū", listOf(2, 1)), seg("句子", "jùzi", listOf(4, 5)), punct("。")),
                    promptTr = "Boşluğa uygun kelimeyi seç ve cümlenin tamamını sesli söyle.",
                    promptEn = "Choose the right word and say the complete sentence aloud.",
                    targetSegments = listOf(
                        seg("我", "Wǒ", listOf(3), "ben", "I"),
                        seg("叫", "jiào", listOf(4), "adı ... olmak", "to be called"),
                        seg("小明", "Xiǎomíng", listOf(3, 2), "Xiaoming (isim)", "Xiaoming (name)"),
                        punct("。")
                    ),
                    translationTr = "Benim adım Xiaoming.",
                    translationEn = "My name is Xiaoming.",
                    blankSegmentIndex = 1,
                    choices = listOf(
                        FillChoice("叫", "jiào", true),
                        FillChoice("是", "shì", false),
                        FillChoice("有", "yǒu", false),
                        FillChoice("喝", "hē", false)
                    )
                ),
                GuidedStep(
                    id = "l1_s3",
                    type = GuidedStepType.LISTEN_AND_REPEAT,
                    promptHanziSegments = listOf(seg("请", "qǐng", listOf(3)), seg("自然地", "zìránde", listOf(4, 2, 5)), seg("说出", "shuōchū", listOf(1, 1)), seg("这句", "zhè jù", listOf(4, 4)), seg("话", "huà", listOf(4)), punct("。")),
                    promptTr = "Bu cümleyi doğal hızda sesli söyle.",
                    promptEn = "Say this sentence aloud at a natural pace.",
                    targetSegments = listOf(
                        seg("很", "Hěn", listOf(3), "çok", "very"),
                        seg("高兴", "gāoxìng", listOf(1, 4), "mutlu / memnun", "happy / glad"),
                        seg("认识", "rènshi", listOf(4, 5), "tanışmak", "to know / meet"),
                        seg("你", "nǐ", listOf(3), "sen", "you"),
                        punct("。")
                    ),
                    translationTr = "Tanıştığımıza çok memnun oldum.",
                    translationEn = "Nice to meet you."
                ),
                GuidedStep(
                    id = "l1_s4",
                    type = GuidedStepType.LISTEN_AND_REPEAT,
                    promptHanziSegments = listOf(seg("请", "qǐng", listOf(3)), seg("注意", "zhùyì", listOf(4, 4)), seg("句尾", "jùwěi", listOf(4, 3)), seg("轻声", "qīngshēng", listOf(1, 1)), seg("吗", "ma", listOf(5)), punct("。")),
                    promptTr = "Son hecedeki hafif soru tonuna dikkat et.",
                    promptEn = "Pay attention to the light neutral tone on 吗.",
                    targetSegments = listOf(
                        seg("你", "Nǐ", listOf(3), "sen", "you"),
                        seg("好", "hǎo", listOf(3), "iyi", "good"),
                        seg("吗", "ma", listOf(5), "mi / mı", "question particle"),
                        punct("？")
                    ),
                    translationTr = "Nasılsın?",
                    translationEn = "How are you?"
                )
            )
        ),
        GuidedLesson(
            id = "hsk1_l2",
            number = 2,
            hskLevel = 1,
            titleTr = "Aile & Milliyet",
            titleEn = "Family & Nationality",
            subtitleTr = "是 yapısı, 爸爸/妈妈 ve CHAO örnek cümlesi",
            subtitleEn = "是 structure, 爸爸/妈妈, and the CHAO demo drill",
            steps = listOf(
                GuidedStep(
                    id = "l2_s1",
                    type = GuidedStepType.FILL_IN_AND_SPEAK,
                    promptHanziSegments = listOf(seg("请", "qǐng", listOf(3)), seg("选择", "xuǎnzé", listOf(3, 2)), seg("合适", "héshì", listOf(2, 4)), seg("词语", "cíyǔ", listOf(2, 3)), punct("，"), seg("说出", "shuōchū", listOf(1, 1)), seg("完整", "wánzhěng", listOf(2, 3)), seg("句子", "jùzi", listOf(4, 5)), punct("。")),
                    promptTr = "Şimdi cümlenin anlamına göre uygun kelimeyi seç ve tamamını sesli söyle.",
                    promptEn = "Now, based on the meaning of the sentence, choose the appropriate word and say the complete sentence.",
                    targetSegments = listOf(
                        seg("他", "Tā", listOf(1), "o (erkek)", "he / his"),
                        seg("爸爸", "bàba", listOf(4, 5), "baba", "father"),
                        seg("是", "shì", listOf(4), "olmak", "to be"),
                        seg("中国", "Zhōngguó", listOf(1, 2), "Çin", "China"),
                        seg("人", "rén", listOf(2), "insan / kişi", "person"),
                        seg("吗", "ma", listOf(5), "soru eki", "question particle"),
                        punct("？")
                    ),
                    translationTr = "Onun babası Çinli mi?",
                    translationEn = "Is his father Chinese?",
                    blankSegmentIndex = 1,
                    choices = listOf(
                        FillChoice("人", "rén", false),
                        FillChoice("爸爸", "bàba", true),
                        FillChoice("她", "tā", false),
                        FillChoice("美国", "Měiguó", false)
                    )
                ),
                GuidedStep(
                    id = "l2_s2",
                    type = GuidedStepType.LISTEN_AND_REPEAT,
                    promptHanziSegments = listOf(seg("请", "qǐng", listOf(3)), seg("大声", "dàshēng", listOf(4, 1)), seg("读出", "dúchū", listOf(2, 1)), seg("这句", "zhè jù", listOf(4, 4)), seg("话", "huà", listOf(4)), punct("。")),
                    promptTr = "Cümleyi sesli oku.",
                    promptEn = "Read the sentence aloud.",
                    targetSegments = listOf(
                        seg("我", "Wǒ", listOf(3), "ben / benim", "I / my"),
                        seg("妈妈", "māma", listOf(1, 5), "anne", "mother"),
                        seg("是", "shì", listOf(4), "olmak", "is"),
                        seg("老师", "lǎoshī", listOf(3, 1), "öğretmen", "teacher"),
                        punct("。")
                    ),
                    translationTr = "Benim annem öğretmen.",
                    translationEn = "My mother is a teacher."
                ),
                GuidedStep(
                    id = "l2_s3",
                    type = GuidedStepType.LISTEN_AND_REPEAT,
                    promptHanziSegments = listOf(seg("请", "qǐng", listOf(3)), seg("问问", "wènwen", listOf(4, 5)), seg("他", "tā", listOf(1)), seg("是", "shì", listOf(4)), seg("哪国人", "nǎ guórén", listOf(3, 2, 2)), punct("。")),
                    promptTr = "Karşındakine nereli olduğunu sor.",
                    promptEn = "Ask the other person what nationality they are.",
                    targetSegments = listOf(
                        seg("你", "Nǐ", listOf(3), "sen", "you"),
                        seg("是", "shì", listOf(4), "olmak", "are"),
                        seg("哪", "nǎ", listOf(3), "hangi", "which"),
                        seg("国", "guó", listOf(2), "ülke", "country"),
                        seg("人", "rén", listOf(2), "kişi", "person"),
                        punct("？")
                    ),
                    translationTr = "Nerelisin?",
                    translationEn = "What country are you from?"
                ),
                GuidedStep(
                    id = "l2_s4",
                    type = GuidedStepType.LISTEN_AND_REPEAT,
                    promptHanziSegments = listOf(seg("请", "qǐng", listOf(3)), seg("注意", "zhùyì", listOf(4, 4)), seg("不", "bù", listOf(4)), seg("的", "de", listOf(5)), seg("变调", "biàndiào", listOf(4, 4)), punct("。")),
                    promptTr = "Dikkat: 是 önünde 不 'bú' (2. ton) okunur!",
                    promptEn = "Tip: 不 before 4th-tone 是 shifts to 2nd tone 'bú'!",
                    targetSegments = listOf(
                        seg("我", "Wǒ", listOf(3), "ben", "I"),
                        seg("不是", "búshì", listOf(4, 4), "değilim", "am not"),
                        seg("美国", "Měiguó", listOf(3, 2), "ABD", "USA"),
                        seg("人", "rén", listOf(2), "kişi", "person"),
                        punct("。")
                    ),
                    translationTr = "Ben Amerikalı değilim.",
                    translationEn = "I am not American."
                )
            )
        ),
        GuidedLesson(
            id = "hsk1_l3",
            number = 3,
            hskLevel = 1,
            titleTr = "Kafe & İçecek Siparişi",
            titleEn = "Café & Ordering Drinks",
            subtitleTr = "想 / 要 kalıpları ve kibar sipariş",
            subtitleEn = "想 / 要 patterns and polite ordering",
            steps = listOf(
                GuidedStep(
                    id = "l3_s1",
                    type = GuidedStepType.LISTEN_AND_REPEAT,
                    promptHanziSegments = listOf(seg("请", "qǐng", listOf(3)), seg("跟读", "gēndú", listOf(1, 2)), seg("服务员", "fúwùyuán", listOf(2, 4, 2)), seg("的", "de", listOf(5)), seg("问题", "wèntí", listOf(4, 2)), punct("。")),
                    promptTr = "Garsonun sorusunu tekrarla.",
                    promptEn = "Repeat the waiter's question.",
                    targetSegments = listOf(
                        seg("请问", "Qǐngwèn", listOf(3, 4), "affedersiniz", "excuse me"),
                        seg("你", "nǐ", listOf(3), "sen", "you"),
                        seg("要", "yào", listOf(4), "istemek", "want"),
                        seg("什么", "shénme", listOf(2, 5), "ne", "what"),
                        punct("？")
                    ),
                    translationTr = "Affedersiniz, ne istersiniz?",
                    translationEn = "Excuse me, what would you like?"
                ),
                GuidedStep(
                    id = "l3_s2",
                    type = GuidedStepType.FILL_IN_AND_SPEAK,
                    promptHanziSegments = listOf(seg("请", "qǐng", listOf(3)), seg("选出", "xuǎnchū", listOf(3, 1)), seg("动词", "dòngcí", listOf(4, 2)), punct("，"), seg("点一杯", "diǎn yìbēi", listOf(3, 1, 1)), seg("茶", "chá", listOf(2)), punct("。")),
                    promptTr = "Doğru fiili seçip çay sipariş et.",
                    promptEn = "Choose the right verb and order tea.",
                    targetSegments = listOf(
                        seg("我", "Wǒ", listOf(3), "ben", "I"),
                        seg("想", "xiǎng", listOf(3), "istemek (kibar)", "would like"),
                        seg("喝", "hē", listOf(1), "içmek", "to drink"),
                        seg("茶", "chá", listOf(2), "çay", "tea"),
                        punct("。")
                    ),
                    translationTr = "Çay içmek istiyorum.",
                    translationEn = "I would like to drink tea.",
                    blankSegmentIndex = 2,
                    choices = listOf(
                        FillChoice("吃", "chī", false),
                        FillChoice("喝", "hē", true),
                        FillChoice("看", "kàn", false),
                        FillChoice("买", "mǎi", false)
                    )
                ),
                GuidedStep(
                    id = "l3_s3",
                    type = GuidedStepType.LISTEN_AND_REPEAT,
                    promptHanziSegments = listOf(seg("请", "qǐng", listOf(3)), seg("注意", "zhùyì", listOf(4, 4)), seg("一杯", "yìbēi", listOf(1, 1)), seg("的", "de", listOf(5)), seg("声调", "shēngdiào", listOf(1, 4)), punct("。")),
                    promptTr = "杯 (1. ton) önünde 一 'yì' (4. ton) okunur.",
                    promptEn = "一 before 1st-tone 杯 shifts to 4th tone 'yì'.",
                    targetSegments = listOf(
                        seg("我", "Wǒ", listOf(3), "ben", "I"),
                        seg("要", "yào", listOf(4), "istemek", "want"),
                        seg("一杯", "yìbēi", listOf(1, 1), "bir bardak/fincan", "a cup of"),
                        seg("咖啡", "kāfēi", listOf(1, 1), "kahve", "coffee"),
                        punct("。")
                    ),
                    translationTr = "Bir fincan kahve istiyorum.",
                    translationEn = "I want a cup of coffee."
                ),
                GuidedStep(
                    id = "l3_s4",
                    type = GuidedStepType.LISTEN_AND_REPEAT,
                    promptHanziSegments = listOf(seg("请", "qǐng", listOf(3)), seg("练习", "liànxí", listOf(4, 2)), seg("问", "wèn", listOf(4)), seg("多少钱", "duōshao qián", listOf(1, 5, 2)), punct("。")),
                    promptTr = "Fiyat sormayı pratik et.",
                    promptEn = "Practice asking the price.",
                    targetSegments = listOf(
                        seg("多少", "Duōshao", listOf(1, 5), "ne kadar", "how much"),
                        seg("钱", "qián", listOf(2), "para", "money"),
                        punct("？")
                    ),
                    translationTr = "Ne kadar?",
                    translationEn = "How much is it?"
                )
            )
        ),
        GuidedLesson(
            id = "hsk1_l4",
            number = 4,
            hskLevel = 1,
            titleTr = "Nezaket & Vedalaşma",
            titleEn = "Politeness & Goodbyes",
            subtitleTr = "Teşekkür, özür ve günlük vedalaşma",
            subtitleEn = "Thanks, apologies, and everyday goodbyes",
            steps = listOf(
                GuidedStep(
                    id = "l4_s1",
                    type = GuidedStepType.LISTEN_AND_REPEAT,
                    promptHanziSegments = listOf(seg("请", "qǐng", listOf(3)), seg("热情地", "rèqíngde", listOf(4, 2, 5)), seg("说声", "shuō shēng", listOf(1, 1)), seg("谢谢", "xièxie", listOf(4, 5)), punct("。")),
                    promptTr = "Sıcak bir şekilde teşekkür et.",
                    promptEn = "Say thank you warmly.",
                    targetSegments = listOf(
                        seg("谢谢", "Xièxie", listOf(4, 5), "teşekkürler", "thank you"),
                        seg("你", "nǐ", listOf(3), "sen", "you"),
                        punct("！")
                    ),
                    translationTr = "Teşekkür ederim!",
                    translationEn = "Thank you!"
                ),
                GuidedStep(
                    id = "l4_s2",
                    type = GuidedStepType.LISTEN_AND_REPEAT,
                    promptHanziSegments = listOf(seg("请", "qǐng", listOf(3)), seg("礼貌地", "lǐmàode", listOf(3, 4, 5)), seg("回答", "huídá", listOf(2, 2)), seg("不客气", "bú kèqi", listOf(4, 4, 5)), punct("。")),
                    promptTr = "Rica ederim diye cevap ver (不 → bú).",
                    promptEn = "Reply 'You're welcome' (不 → bú before 客).",
                    targetSegments = listOf(
                        seg("不客气", "Bú kèqi", listOf(4, 4, 5), "rica ederim", "you're welcome"),
                        punct("。")
                    ),
                    translationTr = "Rica ederim.",
                    translationEn = "You're welcome."
                ),
                GuidedStep(
                    id = "l4_s3",
                    type = GuidedStepType.LISTEN_AND_REPEAT,
                    promptHanziSegments = listOf(seg("请", "qǐng", listOf(3)), seg("练习", "liànxí", listOf(4, 2)), seg("道歉", "dàoqiàn", listOf(4, 4)), seg("和", "hé", listOf(2)), seg("没关系", "méiguānxi", listOf(2, 1, 5)), punct("。")),
                    promptTr = "Özür ve 'sorun değil' ifadesini oku.",
                    promptEn = "Practice saying sorry and 'it's okay'.",
                    targetSegments = listOf(
                        seg("对不起", "Duìbuqǐ", listOf(4, 5, 3), "özür dilerim", "sorry"),
                        punct("，"),
                        seg("没关系", "méiguānxi", listOf(2, 1, 5), "sorun değil", "it's okay"),
                        punct("。")
                    ),
                    translationTr = "Özür dilerim, sorun değil.",
                    translationEn = "Sorry, it's okay."
                ),
                GuidedStep(
                    id = "l4_s4",
                    type = GuidedStepType.LISTEN_AND_REPEAT,
                    promptHanziSegments = listOf(seg("请", "qǐng", listOf(3)), seg("跟", "gēn", listOf(1)), seg("朋友", "péngyou", listOf(2, 5)), seg("说", "shuō", listOf(1)), seg("明天见", "míngtiān jiàn", listOf(2, 1, 4)), punct("。")),
                    promptTr = "Yarın görüşürüz de.",
                    promptEn = "Say see you tomorrow.",
                    targetSegments = listOf(
                        seg("明天", "Míngtiān", listOf(2, 1), "yarın", "tomorrow"),
                        seg("见", "jiàn", listOf(4), "görüşmek", "see you"),
                        punct("！")
                    ),
                    translationTr = "Yarın görüşürüz!",
                    translationEn = "See you tomorrow!"
                )
            )
        ),
        GuidedLesson(
            id = "hsk1_l5",
            number = 5,
            hskLevel = 1,
            titleTr = "Sayılar, Yaş & Tarihler",
            titleEn = "Numbers, Age & Dates",
            subtitleTr = "几月几号, 岁 ve günlük tarih sorma",
            subtitleEn = "几月几号, 岁, and everyday dates",
            steps = listOf(
                GuidedStep(
                    id = "l5_s1",
                    type = GuidedStepType.LISTEN_AND_REPEAT,
                    promptHanziSegments = listOf(seg("请", "qǐng", listOf(3)), seg("用", "yòng", listOf(4)), seg("汉语", "Hànyǔ", listOf(4, 3)), seg("问", "wèn", listOf(4)), seg("今天", "jīntiān", listOf(1, 1)), seg("日期", "rìqī", listOf(4, 1)), punct("。")),
                    promptTr = "Bugünün tarihini Çince sor.",
                    promptEn = "Ask for today's date in Chinese.",
                    targetSegments = listOf(
                        seg("今天", "Jīntiān", listOf(1, 1), "bugün", "today"),
                        seg("几", "jǐ", listOf(3), "kaç", "which / how many"),
                        seg("月", "yuè", listOf(4), "ay", "month"),
                        seg("几", "jǐ", listOf(3), "kaç", "which / how many"),
                        seg("号", "hào", listOf(4), "gün (tarih)", "date"),
                        punct("？")
                    ),
                    translationTr = "Bugün ayın kaçı?",
                    translationEn = "What is the date today?"
                ),
                GuidedStep(
                    id = "l5_s2",
                    type = GuidedStepType.FILL_IN_AND_SPEAK,
                    promptHanziSegments = listOf(seg("请", "qǐng", listOf(3)), seg("选择", "xuǎnzé", listOf(3, 2)), seg("词语", "cíyǔ", listOf(2, 3)), seg("说", "shuō", listOf(1)), seg("年龄", "niánlíng", listOf(2, 2)), punct("。")),
                    promptTr = "Doğru kelimeyi seç ve yaşını söyle.",
                    promptEn = "Choose the right word and say the age.",
                    targetSegments = listOf(
                        seg("我", "Wǒ", listOf(3), "ben", "I"),
                        seg("二十", "èrshí", listOf(4, 2), "yirmi", "twenty"),
                        seg("岁", "suì", listOf(4), "yaş", "years old"),
                        punct("。")
                    ),
                    translationTr = "Ben yirmi yaşındayım.",
                    translationEn = "I am twenty years old.",
                    blankSegmentIndex = 2,
                    choices = listOf(
                        FillChoice("岁", "suì", true),
                        FillChoice("号", "hào", false),
                        FillChoice("月", "yuè", false),
                        FillChoice("点", "diǎn", false)
                    )
                ),
                GuidedStep(
                    id = "l5_s3",
                    type = GuidedStepType.LISTEN_AND_REPEAT,
                    promptHanziSegments = listOf(seg("请", "qǐng", listOf(3)), seg("读出", "dúchū", listOf(2, 1)), seg("昨天", "zuótiān", listOf(2, 1)), seg("的", "de", listOf(5)), seg("日期", "rìqī", listOf(4, 1)), punct("。")),
                    promptTr = "Dünün tarihini sesli oku.",
                    promptEn = "Read yesterday's date aloud.",
                    targetSegments = listOf(
                        seg("昨天", "Zuótiān", listOf(2, 1), "dün", "yesterday"),
                        seg("八", "bā", listOf(1), "sekiz", "eight"),
                        seg("月", "yuè", listOf(4), "ay", "month"),
                        seg("十", "shí", listOf(2), "on", "ten"),
                        seg("号", "hào", listOf(4), "gün", "day"),
                        punct("。")
                    ),
                    translationTr = "Dün 10 Ağustos'tu.",
                    translationEn = "Yesterday was August 10."
                ),
                GuidedStep(
                    id = "l5_s4",
                    type = GuidedStepType.LISTEN_AND_REPEAT,
                    promptHanziSegments = listOf(seg("请", "qǐng", listOf(3)), seg("清楚地", "qīngchude", listOf(1, 5, 5)), seg("从一", "cóng yī", listOf(2, 1)), seg("数到", "shǔ dào", listOf(3, 4)), seg("五", "wǔ", listOf(3)), punct("。")),
                    promptTr = "Bir'den beş'e kadar ritmik söyle.",
                    promptEn = "Count from one to five with clear tones.",
                    targetSegments = listOf(
                        seg("一", "Yī", listOf(1), "bir", "one"),
                        seg("二", "èr", listOf(4), "iki", "two"),
                        seg("三", "sān", listOf(1), "üç", "three"),
                        seg("四", "sì", listOf(4), "dört", "four"),
                        seg("五", "wǔ", listOf(3), "beş", "five"),
                        punct("。")
                    ),
                    translationTr = "Bir, iki, üç, dört, beş.",
                    translationEn = "One, two, three, four, five."
                )
            )
        ),
        GuidedLesson(
            id = "hsk1_l6",
            number = 6,
            hskLevel = 1,
            titleTr = "Saat & Günlük Rutin",
            titleEn = "Clock Time & Daily Routine",
            subtitleTr = "现在几点, 早上/晚上 ve günlük program",
            subtitleEn = "现在几点, morning/evening, and routines",
            steps = listOf(
                GuidedStep(
                    id = "l6_s1",
                    type = GuidedStepType.LISTEN_AND_REPEAT,
                    promptHanziSegments = listOf(seg("请", "qǐng", listOf(3)), seg("问问", "wènwen", listOf(4, 5)), seg("现在", "xiànzài", listOf(4, 4)), seg("几点", "jǐ diǎn", listOf(3, 3)), punct("。")),
                    promptTr = "Saatin kaç olduğunu sor.",
                    promptEn = "Ask what time it is right now.",
                    targetSegments = listOf(
                        seg("现在", "Xiànzài", listOf(4, 4), "şimdi", "now"),
                        seg("几", "jǐ", listOf(3), "kaç", "what / how many"),
                        seg("点", "diǎn", listOf(3), "saat", "o'clock"),
                        punct("？")
                    ),
                    translationTr = "Şimdi saat kaç?",
                    translationEn = "What time is it now?"
                ),
                GuidedStep(
                    id = "l6_s2",
                    type = GuidedStepType.FILL_IN_AND_SPEAK,
                    promptHanziSegments = listOf(seg("请", "qǐng", listOf(3)), seg("选出", "xuǎnchū", listOf(3, 1)), seg("正确", "zhèngquè", listOf(4, 4)), seg("时间", "shíjiān", listOf(2, 1)), seg("动词", "dòngcí", listOf(4, 2)), punct("。")),
                    promptTr = "Doğru zamanı tamamla ve sesli oku.",
                    promptEn = "Fill in the verb and say the full sentence.",
                    targetSegments = listOf(
                        seg("我", "Wǒ", listOf(3), "ben", "I"),
                        seg("晚上", "wǎnshang", listOf(3, 5), "akşam", "evening"),
                        seg("十点", "shí diǎn", listOf(2, 3), "saat on", "ten o'clock"),
                        seg("睡觉", "shuìjiào", listOf(4, 4), "uyumak", "to sleep"),
                        punct("。")
                    ),
                    translationTr = "Akşam saat onda uyurum.",
                    translationEn = "I go to sleep at ten at night.",
                    blankSegmentIndex = 3,
                    choices = listOf(
                        FillChoice("工作", "gōngzuò", false),
                        FillChoice("睡觉", "shuìjiào", true),
                        FillChoice("喝茶", "hē chá", false),
                        FillChoice("下雨", "xiàyǔ", false)
                    )
                ),
                GuidedStep(
                    id = "l6_s3",
                    type = GuidedStepType.LISTEN_AND_REPEAT,
                    promptHanziSegments = listOf(seg("请", "qǐng", listOf(3)), seg("说说", "shuōshuo", listOf(1, 5)), seg("早上", "zǎoshang", listOf(3, 5)), seg("工作", "gōngzuò", listOf(1, 4)), seg("时间", "shíjiān", listOf(2, 1)), punct("。")),
                    promptTr = "Sabah çalışma saatini söyle.",
                    promptEn = "Say when you work in the morning.",
                    targetSegments = listOf(
                        seg("我", "Wǒ", listOf(3), "ben", "I"),
                        seg("早上", "zǎoshang", listOf(3, 5), "sabah", "morning"),
                        seg("九点", "jiǔ diǎn", listOf(3, 3), "saat dokuz", "nine o'clock"),
                        seg("工作", "gōngzuò", listOf(1, 4), "çalışmak", "work"),
                        punct("。")
                    ),
                    translationTr = "Sabah saat dokuzda çalışıyorum.",
                    translationEn = "I work at nine in the morning."
                ),
                GuidedStep(
                    id = "l6_s4",
                    type = GuidedStepType.LISTEN_AND_REPEAT,
                    promptHanziSegments = listOf(seg("请", "qǐng", listOf(3)), seg("说", "shuō", listOf(1)), seg("请等", "qǐng děng", listOf(3, 3)), seg("十分钟", "shí fēnzhōng", listOf(2, 1, 1)), punct("。")),
                    promptTr = "10 dakika bekle de.",
                    promptEn = "Say 'wait ten minutes'.",
                    targetSegments = listOf(
                        seg("请", "Qǐng", listOf(3), "lütfen", "please"),
                        seg("等", "děng", listOf(3), "beklemek", "wait"),
                        seg("十分钟", "shí fēnzhōng", listOf(2, 1, 1), "on dakika", "ten minutes"),
                        punct("。")
                    ),
                    translationTr = "Lütfen on dakika bekleyin.",
                    translationEn = "Please wait ten minutes."
                )
            )
        ),
        GuidedLesson(
            id = "hsk1_l7",
            number = 7,
            hskLevel = 1,
            titleTr = "Yemek & Restoran",
            titleEn = "Food & Restaurant",
            subtitleTr = "好吃, 米饭, 菜 ve yemek seçme",
            subtitleEn = "好吃, 米饭, 菜, and choosing dishes",
            steps = listOf(
                GuidedStep(
                    id = "l7_s1",
                    type = GuidedStepType.LISTEN_AND_REPEAT,
                    promptHanziSegments = listOf(seg("请", "qǐng", listOf(3)), seg("夸夸", "kuākuā", listOf(1, 1)), seg("这个", "zhège", listOf(4, 5)), seg("菜", "cài", listOf(4)), seg("很好吃", "hěn hǎochī", listOf(3, 3, 1)), punct("。")),
                    promptTr = "Yemeğin çok lezzetli olduğunu söyle.",
                    promptEn = "Say this dish is very delicious.",
                    targetSegments = listOf(
                        seg("这个", "Zhège", listOf(4, 5), "bu", "this"),
                        seg("菜", "cài", listOf(4), "yemek", "dish"),
                        seg("很", "hěn", listOf(3), "çok", "very"),
                        seg("好吃", "hǎochī", listOf(3, 1), "lezzetli", "delicious"),
                        punct("！")
                    ),
                    translationTr = "Bu yemek çok lezzetli!",
                    translationEn = "This dish is very delicious!"
                ),
                GuidedStep(
                    id = "l7_s2",
                    type = GuidedStepType.FILL_IN_AND_SPEAK,
                    promptHanziSegments = listOf(seg("请", "qǐng", listOf(3)), seg("选出", "xuǎnchū", listOf(3, 1)), seg("你想", "nǐ xiǎng", listOf(3, 3)), seg("吃", "chī", listOf(1)), seg("的", "de", listOf(5)), seg("食物", "shíwù", listOf(2, 4)), punct("。")),
                    promptTr = "Doğru yemeği seç ve cümleyi oku.",
                    promptEn = "Pick the right food word and read aloud.",
                    targetSegments = listOf(
                        seg("我", "Wǒ", listOf(3), "ben", "I"),
                        seg("想", "xiǎng", listOf(3), "istemek", "would like"),
                        seg("吃", "chī", listOf(1), "yemek", "to eat"),
                        seg("米饭", "mǐfàn", listOf(3, 4), "pilav", "rice"),
                        punct("。")
                    ),
                    translationTr = "Pilav yemek istiyorum.",
                    translationEn = "I would like to eat rice.",
                    blankSegmentIndex = 3,
                    choices = listOf(
                        FillChoice("米饭", "mǐfàn", true),
                        FillChoice("牛奶", "niúnǎi", false),
                        FillChoice("茶", "chá", false),
                        FillChoice("杯子", "bēizi", false)
                    )
                ),
                GuidedStep(
                    id = "l7_s3",
                    type = GuidedStepType.LISTEN_AND_REPEAT,
                    promptHanziSegments = listOf(seg("请", "qǐng", listOf(3)), seg("说说", "shuōshuo", listOf(1, 5)), seg("你", "nǐ", listOf(3)), seg("吃什么", "chī shénme", listOf(1, 2, 5)), seg("早饭", "zǎofàn", listOf(3, 4)), punct("。")),
                    promptTr = "Sabah yemeğini sesli söyle.",
                    promptEn = "Practice saying what you eat for breakfast.",
                    targetSegments = listOf(
                        seg("我", "Wǒ", listOf(3), "ben", "I"),
                        seg("吃", "chī", listOf(1), "yemek", "eat"),
                        seg("面包", "miànbāo", listOf(4, 1), "ekmek", "bread"),
                        seg("和", "hé", listOf(2), "ve", "and"),
                        seg("鸡蛋", "jīdàn", listOf(1, 4), "yumurta", "egg"),
                        punct("。")
                    ),
                    translationTr = "Ekmek ve yumurta yiyorum.",
                    translationEn = "I eat bread and eggs."
                ),
                GuidedStep(
                    id = "l7_s4",
                    type = GuidedStepType.LISTEN_AND_REPEAT,
                    promptHanziSegments = listOf(seg("请", "qǐng", listOf(3)), seg("问问", "wènwen", listOf(4, 5)), seg("饭店", "fàndiàn", listOf(4, 4)), seg("在哪儿", "zài nǎr", listOf(4, 3)), punct("。")),
                    promptTr = "Restoranın nerede olduğunu sor.",
                    promptEn = "Ask where the restaurant is.",
                    targetSegments = listOf(
                        seg("饭店", "Fàndiàn", listOf(4, 4), "restoran", "restaurant"),
                        seg("在", "zài", listOf(4), "-de/-da olmak", "is at"),
                        seg("哪儿", "nǎr", listOf(3), "neresi", "where"),
                        punct("？")
                    ),
                    translationTr = "Restoran nerede?",
                    translationEn = "Where is the restaurant?"
                )
            )
        ),
        GuidedLesson(
            id = "hsk1_l8",
            number = 8,
            hskLevel = 1,
            titleTr = "Alışveriş & Fiyatlar",
            titleEn = "Shopping & Prices",
            subtitleTr = "买/卖 ton ayrımı, 多少钱 ve 贵/便宜",
            subtitleEn = "买 vs 卖 tones, prices, and shopping",
            steps = listOf(
                GuidedStep(
                    id = "l8_s1",
                    type = GuidedStepType.LISTEN_AND_REPEAT,
                    promptHanziSegments = listOf(seg("请", "qǐng", listOf(3)), seg("问问", "wènwen", listOf(4, 5)), seg("苹果", "píngguǒ", listOf(2, 3)), seg("多少钱", "duōshao qián", listOf(1, 5, 2)), punct("。")),
                    promptTr = "Elmanın fiyatını sor.",
                    promptEn = "Ask how much the apples cost.",
                    targetSegments = listOf(
                        seg("苹果", "Píngguǒ", listOf(2, 3), "elma", "apple"),
                        seg("多少", "duōshao", listOf(1, 5), "ne kadar", "how much"),
                        seg("钱", "qián", listOf(2), "para", "money"),
                        punct("？")
                    ),
                    translationTr = "Elma ne kadar?",
                    translationEn = "How much are the apples?"
                ),
                GuidedStep(
                    id = "l8_s2",
                    type = GuidedStepType.FILL_IN_AND_SPEAK,
                    promptHanziSegments = listOf(seg("请", "qǐng", listOf(3)), seg("分清", "fēnqīng", listOf(1, 1)), seg("买", "mǎi", listOf(3)), seg("和", "hé", listOf(2)), seg("卖", "mài", listOf(4)), seg("的", "de", listOf(5)), seg("声调", "shēngdiào", listOf(1, 4)), punct("。")),
                    promptTr = "Satın almak için 买 (3. ton) seç, 卖 (4. ton) değil!",
                    promptEn = "Choose 买 (3rd tone, buy) — not 卖 (4th tone, sell)!",
                    targetSegments = listOf(
                        seg("我", "Wǒ", listOf(3), "ben", "I"),
                        seg("买", "mǎi", listOf(3), "satın almak", "buy"),
                        seg("水果", "shuǐguǒ", listOf(3, 3), "meyve", "fruit"),
                        punct("。")
                    ),
                    translationTr = "Meyve satın alıyorum.",
                    translationEn = "I am buying fruit.",
                    blankSegmentIndex = 1,
                    choices = listOf(
                        FillChoice("买", "mǎi", true),
                        FillChoice("卖", "mài", false),
                        FillChoice("坐", "zuò", false),
                        FillChoice("去", "qù", false)
                    )
                ),
                GuidedStep(
                    id = "l8_s3",
                    type = GuidedStepType.LISTEN_AND_REPEAT,
                    promptHanziSegments = listOf(seg("请", "qǐng", listOf(3)), seg("礼貌地", "lǐmàode", listOf(3, 4, 5)), seg("说", "shuō", listOf(1)), seg("太贵了", "tài guì le", listOf(4, 4, 5)), punct("。")),
                    promptTr = "Çok pahalı olduğunu nazikçe söyle.",
                    promptEn = "Say it's too expensive and ask for a bit cheaper.",
                    targetSegments = listOf(
                        seg("太", "Tài", listOf(4), "çok/aşırı", "too"),
                        seg("贵", "guì", listOf(4), "pahalı", "expensive"),
                        seg("了", "le", listOf(5), "vurgu eki", "particle"),
                        punct("，"),
                        seg("便宜", "piányi", listOf(2, 5), "ucuz", "cheaper"),
                        seg("一点", "yìdiǎn", listOf(1, 3), "biraz", "a little"),
                        punct("。")
                    ),
                    translationTr = "Çok pahalı, biraz ucuz olsun.",
                    translationEn = "Too expensive, a little cheaper."
                ),
                GuidedStep(
                    id = "l8_s4",
                    type = GuidedStepType.LISTEN_AND_REPEAT,
                    promptHanziSegments = listOf(seg("请", "qǐng", listOf(3)), seg("说出", "shuōchū", listOf(1, 1)), seg("你要", "nǐ yào", listOf(3, 4)), seg("买", "mǎi", listOf(3)), seg("几个", "jǐ gè", listOf(3, 4)), punct("。")),
                    promptTr = "Kaç tane istediğini söyle.",
                    promptEn = "Say how many items you want.",
                    targetSegments = listOf(
                        seg("我", "Wǒ", listOf(3), "ben", "I"),
                        seg("要", "yào", listOf(4), "istemek", "want"),
                        seg("三", "sān", listOf(1), "üç", "three"),
                        seg("个", "gè", listOf(4), "tane", "measure word"),
                        seg("苹果", "píngguǒ", listOf(2, 3), "elma", "apple"),
                        punct("。")
                    ),
                    translationTr = "Üç tane elma istiyorum.",
                    translationEn = "I want three apples."
                )
            )
        ),
        GuidedLesson(
            id = "hsk1_l9",
            number = 9,
            hskLevel = 1,
            titleTr = "Yerler & Yön Tarifi",
            titleEn = "Places & Directions",
            subtitleTr = "在, 哪儿, 前面/后面 ve yerler",
            subtitleEn = "在, 哪儿, front/behind, and places",
            steps = listOf(
                GuidedStep(
                    id = "l9_s1",
                    type = GuidedStepType.LISTEN_AND_REPEAT,
                    promptHanziSegments = listOf(seg("请", "qǐng", listOf(3)), seg("礼貌地", "lǐmàode", listOf(3, 4, 5)), seg("问", "wèn", listOf(4)), seg("医院", "yīyuàn", listOf(1, 4)), seg("在哪儿", "zài nǎr", listOf(4, 3)), punct("。")),
                    promptTr = "Hastanenin yerini kibar biçimde sor.",
                    promptEn = "Ask politely where the hospital is.",
                    targetSegments = listOf(
                        seg("请问", "Qǐngwèn", listOf(3, 4), "affedersiniz", "excuse me"),
                        punct("，"),
                        seg("医院", "yīyuàn", listOf(1, 4), "hastane", "hospital"),
                        seg("在", "zài", listOf(4), "-de/-da olmak", "is at"),
                        seg("哪儿", "nǎr", listOf(3), "neresi", "where"),
                        punct("？")
                    ),
                    translationTr = "Affedersiniz, hastane nerede?",
                    translationEn = "Excuse me, where is the hospital?"
                ),
                GuidedStep(
                    id = "l9_s2",
                    type = GuidedStepType.FILL_IN_AND_SPEAK,
                    promptHanziSegments = listOf(seg("请", "qǐng", listOf(3)), seg("选出", "xuǎnchū", listOf(3, 1)), seg("正确", "zhèngquè", listOf(4, 4)), seg("的", "de", listOf(5)), seg("位置", "wèizhi", listOf(4, 5)), seg("词", "cí", listOf(2)), punct("。")),
                    promptTr = "Doğru konum kelimesini seç.",
                    promptEn = "Choose the right location word.",
                    targetSegments = listOf(
                        seg("学校", "Xuéxiào", listOf(2, 4), "okul", "school"),
                        seg("在", "zài", listOf(4), "-de/-da", "is"),
                        seg("前面", "qiánmiàn", listOf(2, 4), "ön taraf", "in front"),
                        punct("。")
                    ),
                    translationTr = "Okul ön tarafta.",
                    translationEn = "The school is ahead.",
                    blankSegmentIndex = 2,
                    choices = listOf(
                        FillChoice("前面", "qiánmiàn", true),
                        FillChoice("早上", "zǎoshang", false),
                        FillChoice("苹果", "píngguǒ", false),
                        FillChoice("多少钱", "duōshao qián", false)
                    )
                ),
                GuidedStep(
                    id = "l9_s3",
                    type = GuidedStepType.LISTEN_AND_REPEAT,
                    promptHanziSegments = listOf(seg("请", "qǐng", listOf(3)), seg("说说", "shuōshuo", listOf(1, 5)), seg("你", "nǐ", listOf(3)), seg("住在", "zhù zài", listOf(4, 4)), seg("北京", "Běijīng", listOf(3, 1)), punct("。")),
                    promptTr = "Pekin'de yaşadığını söyle.",
                    promptEn = "Say you live in Beijing.",
                    targetSegments = listOf(
                        seg("我", "Wǒ", listOf(3), "ben", "I"),
                        seg("住", "zhù", listOf(4), "yaşamak", "live"),
                        seg("在", "zài", listOf(4), "-de/-da", "in"),
                        seg("北京", "Běijīng", listOf(3, 1), "Pekin", "Beijing"),
                        punct("。")
                    ),
                    translationTr = "Pekin'de yaşıyorum.",
                    translationEn = "I live in Beijing."
                ),
                GuidedStep(
                    id = "l9_s4",
                    type = GuidedStepType.LISTEN_AND_REPEAT,
                    promptHanziSegments = listOf(seg("请", "qǐng", listOf(3)), seg("告诉", "gàosu", listOf(4, 5)), seg("我", "wǒ", listOf(3)), seg("商店", "shāngdiàn", listOf(1, 4)), seg("在那儿", "zài nàr", listOf(4, 4)), punct("。")),
                    promptTr = "Mağaza orada de.",
                    promptEn = "Say the shop is over there.",
                    targetSegments = listOf(
                        seg("商店", "Shāngdiàn", listOf(1, 4), "mağaza", "shop"),
                        seg("在", "zài", listOf(4), "-de/-da", "is"),
                        seg("那儿", "nàr", listOf(4), "orası", "there"),
                        punct("。")
                    ),
                    translationTr = "Mağaza orada.",
                    translationEn = "The shop is over there."
                )
            )
        ),
        GuidedLesson(
            id = "hsk1_l10",
            number = 10,
            hskLevel = 1,
            titleTr = "Ulaşım & Hava Durumu",
            titleEn = "Transport & Weather",
            subtitleTr = "出租车, 火车站, 天气 ve 下雨",
            subtitleEn = "Taxi, train station, weather, and rain",
            steps = listOf(
                GuidedStep(
                    id = "l10_s1",
                    type = GuidedStepType.LISTEN_AND_REPEAT,
                    promptHanziSegments = listOf(seg("请", "qǐng", listOf(3)), seg("问问", "wènwen", listOf(4, 5)), seg("今天", "jīntiān", listOf(1, 1)), seg("下雨吗", "xiàyǔ ma", listOf(4, 3, 5)), punct("。")),
                    promptTr = "Bugün yağmur yağıyor mu diye sor.",
                    promptEn = "Ask whether it will rain today.",
                    targetSegments = listOf(
                        seg("今天", "Jīntiān", listOf(1, 1), "bugün", "today"),
                        seg("下雨", "xiàyǔ", listOf(4, 3), "yağmur yağmak", "rain"),
                        seg("吗", "ma", listOf(5), "soru eki", "question particle"),
                        punct("？")
                    ),
                    translationTr = "Bugün yağmur yağıyor mu?",
                    translationEn = "Is it raining today?"
                ),
                GuidedStep(
                    id = "l10_s2",
                    type = GuidedStepType.FILL_IN_AND_SPEAK,
                    promptHanziSegments = listOf(seg("请", "qǐng", listOf(3)), seg("选择", "xuǎnzé", listOf(3, 2)), seg("交通", "jiāotōng", listOf(1, 1)), seg("工具", "gōngjù", listOf(1, 4)), seg("读出", "dúchū", listOf(2, 1)), seg("句子", "jùzi", listOf(4, 5)), punct("。")),
                    promptTr = "Doğru taşıtı seç ve cümleyi oku.",
                    promptEn = "Pick the right vehicle and read aloud.",
                    targetSegments = listOf(
                        seg("我们", "Wǒmen", listOf(3, 5), "biz", "we"),
                        seg("坐", "zuò", listOf(4), "binmek", "take"),
                        seg("出租车", "chūzūchē", listOf(1, 1, 1), "taksi", "taxi"),
                        seg("去", "qù", listOf(4), "gitmek", "go"),
                        punct("。")
                    ),
                    translationTr = "Taksiyle gidiyoruz.",
                    translationEn = "We go by taxi.",
                    blankSegmentIndex = 2,
                    choices = listOf(
                        FillChoice("出租车", "chūzūchē", true),
                        FillChoice("桌子", "zhuōzi", false),
                        FillChoice("电脑", "diànnǎo", false),
                        FillChoice("鸡蛋", "jīdàn", false)
                    )
                ),
                GuidedStep(
                    id = "l10_s3",
                    type = GuidedStepType.LISTEN_AND_REPEAT,
                    promptHanziSegments = listOf(seg("请", "qǐng", listOf(3)), seg("说", "shuō", listOf(1)), seg("我要", "wǒ yào", listOf(3, 4)), seg("去", "qù", listOf(4)), seg("火车站", "huǒchēzhàn", listOf(3, 1, 4)), punct("。")),
                    promptTr = "Tren istasyonuna gitmek istediğini söyle.",
                    promptEn = "Say you want to go to the train station.",
                    targetSegments = listOf(
                        seg("我", "Wǒ", listOf(3), "ben", "I"),
                        seg("去", "qù", listOf(4), "gitmek", "go to"),
                        seg("火车站", "huǒchēzhàn", listOf(3, 1, 4), "tren istasyonu", "train station"),
                        punct("。")
                    ),
                    translationTr = "Tren istasyonuna gidiyorum.",
                    translationEn = "I am going to the train station."
                ),
                GuidedStep(
                    id = "l10_s4",
                    type = GuidedStepType.LISTEN_AND_REPEAT,
                    promptHanziSegments = listOf(seg("请", "qǐng", listOf(3)), seg("说", "shuō", listOf(1)), seg("我坐", "wǒ zuò", listOf(3, 4)), seg("地铁", "dìtiě", listOf(4, 3)), seg("回家", "huíjiā", listOf(2, 1)), punct("。")),
                    promptTr = "Metroya biniyorum de.",
                    promptEn = "Say you're taking the subway home.",
                    targetSegments = listOf(
                        seg("我", "Wǒ", listOf(3), "ben", "I"),
                        seg("坐", "zuò", listOf(4), "binmek", "take"),
                        seg("地铁", "dìtiě", listOf(4, 3), "metro", "subway"),
                        seg("回", "huí", listOf(2), "dönmek", "return"),
                        seg("家", "jiā", listOf(1), "ev", "home"),
                        punct("。")
                    ),
                    translationTr = "Metroyla eve dönüyorum.",
                    translationEn = "I take the subway home."
                )
            )
        ),
        GuidedLesson(
            id = "hsk1_l11",
            number = 11,
            hskLevel = 1,
            titleTr = "Hobiler & Arkadaşlar",
            titleEn = "Hobbies & Friends",
            subtitleTr = "喜欢, 看书, 看电影 ve 会说汉语",
            subtitleEn = "喜欢, reading, movies, and speaking Chinese",
            steps = listOf(
                GuidedStep(
                    id = "l11_s1",
                    type = GuidedStepType.LISTEN_AND_REPEAT,
                    promptHanziSegments = listOf(seg("请", "qǐng", listOf(3)), seg("说说", "shuōshuo", listOf(1, 5)), seg("你喜欢", "nǐ xǐhuan", listOf(3, 3, 5)), seg("看书", "kànshū", listOf(4, 1)), punct("。")),
                    promptTr = "Kitap okumayı sevdiğini söyle.",
                    promptEn = "Say you like reading books.",
                    targetSegments = listOf(
                        seg("我", "Wǒ", listOf(3), "ben", "I"),
                        seg("喜欢", "xǐhuan", listOf(3, 5), "sevmek", "like"),
                        seg("看", "kàn", listOf(4), "okumak/bakmak", "read / watch"),
                        seg("书", "shū", listOf(1), "kitap", "book"),
                        punct("。")
                    ),
                    translationTr = "Kitap okumayı severim.",
                    translationEn = "I like reading books."
                ),
                GuidedStep(
                    id = "l11_s2",
                    type = GuidedStepType.FILL_IN_AND_SPEAK,
                    promptHanziSegments = listOf(seg("请", "qǐng", listOf(3)), seg("选出", "xuǎnchū", listOf(3, 1)), seg("正确", "zhèngquè", listOf(4, 4)), seg("动词", "dòngcí", listOf(4, 2)), seg("提问", "tíwèn", listOf(2, 4)), punct("。")),
                    promptTr = "Doğru fiili seç ve soruyu sesli oku.",
                    promptEn = "Pick the right verb and ask the question aloud.",
                    targetSegments = listOf(
                        seg("你", "Nǐ", listOf(3), "sen", "you"),
                        seg("会", "huì", listOf(4), "bilmek (yetenek)", "can / know how"),
                        seg("说", "shuō", listOf(1), "konuşmak", "speak"),
                        seg("汉语", "Hànyǔ", listOf(4, 3), "Çince", "Chinese"),
                        seg("吗", "ma", listOf(5), "soru eki", "question particle"),
                        punct("？")
                    ),
                    translationTr = "Çince konuşabiliyor musun?",
                    translationEn = "Can you speak Chinese?",
                    blankSegmentIndex = 2,
                    choices = listOf(
                        FillChoice("吃", "chī", false),
                        FillChoice("说", "shuō", true),
                        FillChoice("买", "mǎi", false),
                        FillChoice("睡", "shuì", false)
                    )
                ),
                GuidedStep(
                    id = "l11_s3",
                    type = GuidedStepType.LISTEN_AND_REPEAT,
                    promptHanziSegments = listOf(seg("请", "qǐng", listOf(3)), seg("说说", "shuōshuo", listOf(1, 5)), seg("和朋友", "hé péngyou", listOf(2, 2, 5)), seg("看电影", "kàn diànyǐng", listOf(4, 4, 3)), punct("。")),
                    promptTr = "Arkadaşınla film izlemeyi söyle.",
                    promptEn = "Say you watch movies with friends.",
                    targetSegments = listOf(
                        seg("我", "Wǒ", listOf(3), "ben", "I"),
                        seg("和", "hé", listOf(2), "ile / ve", "with / and"),
                        seg("朋友", "péngyou", listOf(2, 5), "arkadaş", "friend"),
                        seg("看", "kàn", listOf(4), "izlemek", "watch"),
                        seg("电影", "diànyǐng", listOf(4, 3), "film", "movie"),
                        punct("。")
                    ),
                    translationTr = "Arkadaşımla film izliyorum.",
                    translationEn = "I watch movies with my friend."
                ),
                GuidedStep(
                    id = "l11_s4",
                    type = GuidedStepType.LISTEN_AND_REPEAT,
                    promptHanziSegments = listOf(seg("请", "qǐng", listOf(3)), seg("说", "shuō", listOf(1)), seg("我在", "wǒ zài", listOf(3, 4)), seg("学习", "xuéxí", listOf(2, 2)), seg("汉语", "Hànyǔ", listOf(4, 3)), punct("。")),
                    promptTr = "Her gün Çince çalışıyorum de.",
                    promptEn = "Say you study Chinese.",
                    targetSegments = listOf(
                        seg("我", "Wǒ", listOf(3), "ben", "I"),
                        seg("在", "zài", listOf(4), "şimdi (sürüyor)", "currently"),
                        seg("学习", "xuéxí", listOf(2, 2), "öğrenmek/çalışmak", "studying"),
                        seg("汉语", "Hànyǔ", listOf(4, 3), "Çince", "Chinese"),
                        punct("。")
                    ),
                    translationTr = "Çince öğreniyorum.",
                    translationEn = "I am studying Chinese."
                )
            )
        ),
        GuidedLesson(
            id = "hsk1_l12",
            number = 12,
            hskLevel = 1,
            titleTr = "Duygular, Sağlık & Telefon",
            titleEn = "Feelings, Health & Phone",
            subtitleTr = "喂, 打电话, 忙/累 ve final cümlesi",
            subtitleEn = "喂, phone calls, busy/tired, and HSK 1 wrap-up",
            steps = listOf(
                GuidedStep(
                    id = "l12_s1",
                    type = GuidedStepType.LISTEN_AND_REPEAT,
                    promptHanziSegments = listOf(seg("请", "qǐng", listOf(3)), seg("自然地", "zìránde", listOf(4, 2, 5)), seg("接", "jiē", listOf(1)), seg("这个", "zhège", listOf(4, 5)), seg("电话", "diànhuà", listOf(4, 4)), punct("。")),
                    promptTr = "Telefona doğal şekilde cevap ver.",
                    promptEn = "Answer the phone naturally in Chinese.",
                    targetSegments = listOf(
                        seg("喂", "Wèi", listOf(4), "alo", "hello (phone)"),
                        punct("，"),
                        seg("你好", "nǐhǎo", listOf(3, 3), "merhaba", "hello"),
                        punct("！")
                    ),
                    translationTr = "Alo, merhaba!",
                    translationEn = "Hello? Hi!"
                ),
                GuidedStep(
                    id = "l12_s2",
                    type = GuidedStepType.FILL_IN_AND_SPEAK,
                    promptHanziSegments = listOf(seg("请", "qǐng", listOf(3)), seg("选出", "xuǎnchū", listOf(3, 1)), seg("合适", "héshì", listOf(2, 4)), seg("的", "de", listOf(5)), seg("形容词", "xíngróngcí", listOf(2, 2, 2)), punct("。")),
                    promptTr = "Doğru sıfatı seç ve cümleyi sesli söyle.",
                    promptEn = "Choose the right adjective and speak aloud.",
                    targetSegments = listOf(
                        seg("我", "Wǒ", listOf(3), "ben", "I"),
                        seg("今天", "jīntiān", listOf(1, 1), "bugün", "today"),
                        seg("很", "hěn", listOf(3), "çok", "very"),
                        seg("忙", "máng", listOf(2), "meşgul", "busy"),
                        punct("。")
                    ),
                    translationTr = "Bugün çok meşgulüm.",
                    translationEn = "I am very busy today.",
                    blankSegmentIndex = 3,
                    choices = listOf(
                        FillChoice("忙", "máng", true),
                        FillChoice("书", "shū", false),
                        FillChoice("水", "shuǐ", false),
                        FillChoice("月", "yuè", false)
                    )
                ),
                GuidedStep(
                    id = "l12_s3",
                    type = GuidedStepType.LISTEN_AND_REPEAT,
                    promptHanziSegments = listOf(seg("请", "qǐng", listOf(3)), seg("说", "shuō", listOf(1)), seg("很累", "hěn lèi", listOf(3, 4)), punct("，"), seg("想看", "xiǎng kàn", listOf(3, 4)), seg("医生", "yīshēng", listOf(1, 1)), punct("。")),
                    promptTr = "Yorgun olduğunu ve doktor istediğini söyle.",
                    promptEn = "Say you are tired and want to see a doctor.",
                    targetSegments = listOf(
                        seg("我", "Wǒ", listOf(3), "ben", "I"),
                        seg("很", "hěn", listOf(3), "çok", "very"),
                        seg("累", "lèi", listOf(4), "yorgun", "tired"),
                        punct("，"),
                        seg("想", "xiǎng", listOf(3), "istemek", "want to"),
                        seg("看", "kàn", listOf(4), "görmek", "see"),
                        seg("医生", "yīshēng", listOf(1, 1), "doktor", "a doctor"),
                        punct("。")
                    ),
                    translationTr = "Çok yorgunum, doktora görünmek istiyorum.",
                    translationEn = "I am very tired and want to see a doctor."
                ),
                GuidedStep(
                    id = "l12_s4",
                    type = GuidedStepType.LISTEN_AND_REPEAT,
                    promptHanziSegments = listOf(seg("恭喜你", "gōngxǐ nǐ", listOf(1, 3, 3)), punct("！"), seg("大声读出", "dàshēng dúchū", listOf(4, 1, 2, 1)), seg("最后一", "zuìhòu yì", listOf(4, 4, 1)), seg("句", "jù", listOf(4)), punct("。")),
                    promptTr = "HSK 1 kapanış cümlesini gururla oku!",
                    promptEn = "Read your HSK 1 graduation sentence aloud!",
                    targetSegments = listOf(
                        seg("我", "Wǒ", listOf(3), "ben", "I"),
                        seg("爱", "ài", listOf(4), "sevmek", "love"),
                        seg("学习", "xuéxí", listOf(2, 2), "öğrenmek", "studying"),
                        seg("汉语", "Hànyǔ", listOf(4, 3), "Çince", "Chinese"),
                        punct("！")
                    ),
                    translationTr = "Çince öğrenmeyi seviyorum!",
                    translationEn = "I love learning Chinese!"
                )
            )
        )
    )
}
