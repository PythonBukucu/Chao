package com.chao.mandarin.data.repository

import com.chao.mandarin.core.chinese.ChineseSegmentNormalizer
import com.chao.mandarin.core.chinese.MandarinMiniLexicon
import com.chao.mandarin.core.chinese.PinyinToneUtils
import com.chao.mandarin.domain.model.ChineseSegment
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Curated offline library of 20 copyright-free Simplified Mandarin graded books
 * (10 HSK 1 + 10 HSK 2, each 10 pages = 200 pages total).
 *
 * Uses greedy longest-match segmentation (4 → 1 chars) across:
 * 1) Story proper nouns & high-frequency context overrides (fixes CC-CEDICT rare readings)
 * 2) [MandarinMiniLexicon] (curated TR/EN glosses)
 * 3) [DictionaryRepository.lookupInstant] (121K+ CC-CEDICT entries)
 */
@Singleton
class GradedBooksRepository @Inject constructor() {

    private data class StoryLexEntry(
        val pinyin: String,
        val glossTr: String,
        val glossEn: String
    )

    private val allBooks: List<GradedBook> = Hsk1StoriesData.books + Hsk2StoriesData.books

    private val booksById: Map<String, GradedBook> = allBooks.associateBy { it.id }

    fun getBooks(hskLevel: Int? = null): List<GradedBook> = when (hskLevel) {
        null -> allBooks
        else -> allBooks.filter { it.hskLevel == hskLevel }
    }

    fun getBook(bookId: String): GradedBook? = booksById[bookId]

    fun segmentBook(
        book: GradedBook,
        dictionaryRepository: DictionaryRepository? = null
    ): List<SegmentedBookPage> = book.pages.map { page ->
        SegmentedBookPage(
            pageNumber = page.pageNumber,
            hanzi = page.hanzi,
            segments = segmentPageText(page.hanzi, dictionaryRepository),
            translationTr = page.translationTr,
            translationEn = page.translationEn
        )
    }

    fun segmentPageText(
        hanzi: String,
        dictionaryRepository: DictionaryRepository? = null
    ): List<ChineseSegment> {
        val clean = hanzi.trim()
        if (clean.isEmpty()) return emptyList()

        val result = mutableListOf<ChineseSegment>()
        var i = 0
        while (i < clean.length) {
            val ch = clean[i]
            if (ch.isWhitespace()) {
                i++
                continue
            }
            if (MandarinMiniLexicon.isPunctuation(ch) || ch in extraPunctuation) {
                result.add(ChineseSegment(hanzi = ch.toString(), pinyin = "", isPunctuation = true))
                i++
                continue
            }

            val maxTry = minOf(4, clean.length - i)
            var matched: ChineseSegment? = null
            var matchLen = 0

            for (len in maxTry downTo 1) {
                val candidate = clean.substring(i, i + len)
                if (candidate.any { MandarinMiniLexicon.isPunctuation(it) || it in extraPunctuation || it.isWhitespace() }) {
                    continue
                }

                // 1) Story-specific & context-safe lexicon (handles proper nouns & disambiguates polyphonic chars)
                storyLexicon[candidate]?.let { entry ->
                    matched = ChineseSegment(
                        hanzi = candidate,
                        pinyin = entry.pinyin,
                        lexicalTones = extractTones(entry.pinyin),
                        glossTr = entry.glossTr,
                        glossEn = entry.glossEn
                    )
                    matchLen = len
                }
                if (matched != null) break

                // 2) Curated MandarinMiniLexicon (multi-char & common single-char TR/EN)
                MandarinMiniLexicon.lookup(candidate)?.let { entry ->
                    matched = ChineseSegment(
                        hanzi = candidate,
                        pinyin = entry.pinyin,
                        lexicalTones = entry.lexicalTones,
                        glossTr = entry.glossTr,
                        glossEn = entry.glossEn
                    )
                    matchLen = len
                }
                if (matched != null) break

                // 3) Full 121K+ CC-CEDICT dictionary (multi-char words prioritized, single chars allowed at len == 1)
                if (dictionaryRepository != null) {
                    val dictHit = dictionaryRepository.lookupInstant(candidate)
                    if (dictHit != null && (len > 1 || dictHit.hskLevel != null || candidate in singleCharAllowCedict || len == 1)) {
                        val normPinyin = ChineseSegmentNormalizer.normalizePinyinString(dictHit.pinyin)
                            .replace(" ", "")
                        matched = ChineseSegment(
                            hanzi = candidate,
                            pinyin = normPinyin,
                            lexicalTones = extractTones(normPinyin),
                            glossTr = dictHit.turkishGloss,
                            glossEn = dictHit.englishGloss
                        )
                        matchLen = len
                        break
                    }
                }
            }

            if (matched != null) {
                result.add(matched!!)
                i += matchLen
            } else {
                val single = ch.toString()
                val override = singleCharPinyinFallback[ch]
                result.add(
                    ChineseSegment(
                        hanzi = single,
                        pinyin = override?.pinyin.orEmpty(),
                        lexicalTones = override?.let { extractTones(it.pinyin) }.orEmpty(),
                        glossTr = override?.glossTr.orEmpty(),
                        glossEn = override?.glossEn.orEmpty()
                    )
                )
                i++
            }
        }
        return result
    }

    private fun extractTones(pinyin: String): List<Int> {
        val rawParts = pinyin.trim().split(Regex("[\\s'’-]+")).filter { it.isNotBlank() }
        if (rawParts.size > 1) {
            return rawParts.map { PinyinToneUtils.extractToneNumber(it) }
        }
        // Approximate per-syllable tones for concatenated diacritic pinyin (e.g., "wūyā" -> [1, 1])
        val vowels = setOf('a', 'e', 'i', 'o', 'u', 'ü', 'ā', 'á', 'ǎ', 'à', 'ē', 'é', 'ě', 'è', 'ī', 'í', 'ǐ', 'ì', 'ō', 'ó', 'ǒ', 'ò', 'ū', 'ú', 'ǔ', 'ù', 'ǖ', 'ǘ', 'ǚ', 'ǜ')
        val tones = mutableListOf<Int>()
        var inVowelRun = false
        var runTone = 5
        for (c in pinyin.lowercase()) {
            val isV = c in vowels
            if (isV) {
                val t = when (c) {
                    'ā', 'ē', 'ī', 'ō', 'ū', 'ǖ' -> 1
                    'á', 'é', 'í', 'ó', 'ú', 'ǘ' -> 2
                    'ǎ', 'ě', 'ǐ', 'ǒ', 'ǔ', 'ǚ' -> 3
                    'à', 'è', 'ì', 'ò', 'ù', 'ǜ' -> 4
                    else -> 5
                }
                if (!inVowelRun) {
                    inVowelRun = true
                    runTone = t
                } else if (t != 5) {
                    runTone = t
                }
            } else if (inVowelRun) {
                tones.add(runTone)
                inVowelRun = false
                runTone = 5
            }
        }
        if (inVowelRun) tones.add(runTone)
        return tones.ifEmpty { listOf(PinyinToneUtils.extractToneNumber(pinyin)) }
    }

    companion object {
        private val extraPunctuation = setOf('「', '」', '『', '』', '·', '…', '~', '—')
        private val singleCharAllowCedict = emptySet<String>()

        private fun s(pinyin: String, tr: String, en: String) = StoryLexEntry(pinyin, tr, en)

        private val storyLexicon: Map<String, StoryLexEntry> = mapOf(
            // Proper nouns & characters
            "小明" to s("Xiǎomíng", "Xiaoming (kişi adı)", "Xiaoming (name)"),
            "丽丽" to s("Lìli", "Lili (kişi adı)", "Lili (name)"),
            "大卫" to s("Dàwèi", "David", "David"),
            "米米" to s("Mǐmi", "Mimi (kedi adı)", "Mimi (cat name)"),
            "土耳其人" to s("Tǔ'ěrqírén", "Türk", "Turkish person"),
            "土耳其" to s("Tǔ'ěrqí", "Türkiye", "Turkey"),
            "北京烤鸭" to s("Běijīng kǎoyā", "Pekin ördeği", "Beijing roast duck"),
            "长城" to s("Chángchéng", "Çin Seddi", "the Great Wall"),
            "北京" to s("Běijīng", "Pekin", "Beijing"),
            "杭州" to s("Hángzhōu", "Hangzhou (şehir)", "Hangzhou"),
            "西湖" to s("Xīhú", "Batı Gölü", "West Lake"),
            "孔融" to s("Kǒng Róng", "Kong Rong", "Kong Rong"),
            "李白" to s("Lǐ Bái", "Li Bai (ünlü şair)", "Li Bai (famous poet)"),
            "太极拳" to s("tàijíquán", "Taiji dövüş sanatı", "Tai Chi"),
            "中国新年" to s("Zhōngguó xīnnián", "Çin Yeni Yılı", "Chinese New Year"),
            "中国茶" to s("Zhōngguó chá", "Çin çayı", "Chinese tea"),
            "中国人" to s("Zhōngguórén", "Çinli", "Chinese person"),
            "中国" to s("Zhōngguó", "Çin", "China"),
            "中文" to s("Zhōngwén", "Çince", "Chinese language"),
            "汉语" to s("Hànyǔ", "Çince (Mandarin)", "Mandarin Chinese"),
            "汉字" to s("hànzì", "Çince karakter", "Chinese character"),

            // Story multi-char words (HSK 1 & HSK 2)
            "高高兴兴" to s("gāogāoxìngxìng", "neşeyle", "happily"),
            "大吃一惊" to s("dàchī-yìjīng", "çok şaşırmak", "be shocked"),
            "不客气" to s("bú kèqi", "rica ederim", "you're welcome"),
            "公共汽车" to s("gōnggòng qìchē", "otobüs", "public bus"),
            "热腾腾" to s("rètēngtēng", "sıcacık, dumanı tüten", "steaming hot"),
            "自行车" to s("zìxíngchē", "bisiklet", "bicycle"),
            "运动鞋" to s("yùndòngxié", "spor ayakkabı", "sneakers"),
            "出租车" to s("chūzūchē", "taksi", "taxi"),
            "火车站" to s("huǒchēzhàn", "tren garı", "train station"),
            "服务员" to s("fúwùyuán", "garson / görevli", "waiter / server"),
            "试一试" to s("shì yi shì", "bir denemek", "give it a try"),
            "一点儿" to s("yìdiǎnr", "biraz", "a little bit"),
            "有点儿" to s("yǒudiǎnr", "biraz", "a bit"),
            "一会儿" to s("yíhuìr", "birazdan / bir süre", "a little while"),
            "第一次" to s("dì yī cì", "ilk kez", "the first time"),
            "第一天" to s("dì yī tiān", "ilk gün", "the first day"),
            "第二天" to s("dì èr tiān", "ikinci gün", "the second day"),
            "星期一" to s("xīngqīyī", "pazartesi", "Monday"),
            "星期天" to s("xīngqītiān", "pazar", "Sunday"),
            "下个星期" to s("xià ge xīngqī", "gelecek hafta", "next week"),
            "生日快乐" to s("shēngrì kuàilè", "doğum günün kutlu olsun", "happy birthday"),
            "新年快乐" to s("xīnnián kuàilè", "mutlu yıllar", "happy new year"),
            "小马过河" to s("xiǎo mǎ guò hé", "küçük atın nehri geçmesi", "little horse crosses river"),
            "乌鸦喝水" to s("wūyā hē shuǐ", "karganın su içmesi", "crow drinks water"),
            "龟兔赛跑" to s("guītù sàipǎo", "kaplumbağa tavşan yarışı", "tortoise and hare race"),
            "老奶奶" to s("lǎo nǎinai", "yaşlı nine", "old grandmother"),
            "老家" to s("lǎojiā", "memleket", "hometown"),
            "全家人" to s("quán jiā rén", "bütün aile", "the whole family"),
            "另一边" to s("lìng yì biān", "diğer taraf", "the other side"),
            "山脚下" to s("shānjiǎo xià", "dağın eteği", "foot of the mountain"),
            "山顶" to s("shāndǐng", "dağın zirvesi", "mountaintop"),
            "一颗" to s("yì kē", "bir tane (taş vb.)", "one (small round object)"),
            "除夕" to s("Chúxī", "Yılbaşı arifesi", "New Year's Eve"),
            "饺子" to s("jiǎozi", "Çin mantısı", "dumplings"),
            "硬币" to s("yìngbì", "bozuk para", "coin"),
            "灯笼" to s("dēnglong", "fener", "lantern"),
            "烟花" to s("yānhuā", "havai fişek", "fireworks"),
            "蛋糕" to s("dàngāo", "pasta", "cake"),
            "果汁" to s("guǒzhī", "meyve suyu", "fruit juice"),
            "苹果" to s("píngguǒ", "elma", "apple"),
            "水果" to s("shuǐguǒ", "meyve", "fruit"),
            "咖啡" to s("kāfēi", "kahve", "coffee"),
            "点心" to s("diǎnxin", "atıştırmalık", "snack / dim sum"),
            "面包" to s("miànbāo", "ekmek", "bread"),
            "牛奶" to s("niúnǎi", "süt", "milk"),
            "米饭" to s("mǐfàn", "haşlanmış pirinç", "steamed rice"),
            "小鱼" to s("xiǎoyú", "küçük balık", "small fish"),
            "雨伞" to s("yǔsǎn", "şemsiye", "umbrella"),
            "礼物" to s("lǐwù", "hediye", "gift"),
            "高铁" to s("gāotiě", "hızlı tren", "high-speed rail"),
            "车站" to s("chēzhàn", "istasyon", "station"),
            "进站" to s("jìnzhàn", "istasyona girmek", "enter the station"),
            "靠窗" to s("kào chuāng", "pencere kenarı", "by the window"),
            "座位" to s("zuòwèi", "koltuk", "seat"),
            "窗户" to s("chuānghu", "pencere", "window"),
            "风景" to s("fēngjǐng", "manzara", "scenery"),
            "旅游" to s("lǚyóu", "seyahat etmek", "travel"),
            "照片" to s("zhàopiàn", "fotoğraf", "photo"),
            "酒店" to s("jiǔdiàn", "otel", "hotel"),
            "飞机" to s("fēijī", "uçak", "airplane"),
            "短信" to s("duǎnxìn", "kısa mesaj", "text message"),
            "生词" to s("shēngcí", "yeni kelime", "new vocabulary"),
            "教室" to s("jiàoshì", "sınıf", "classroom"),
            "图书馆" to s("túshūguǎn", "kütüphane", "library"),
            "商店" to s("shāngdiàn", "dükkân / mağaza", "store / shop"),
            "饭馆" to s("fànguǎn", "restoran / lokanta", "restaurant"),
            "医院" to s("yīyuàn", "hastane", "hospital"),
            "公园" to s("gōngyuán", "park", "park"),
            "门口" to s("ménkǒu", "kapı önü / giriş", "doorway / gate"),
            "街角" to s("jiējiǎo", "sokak köşesi", "street corner"),
            "乌鸦" to s("wūyā", "karga", "crow"),
            "乌龟" to s("wūguī", "kaplumbağa", "tortoise"),
            "兔子" to s("tùzi", "tavşan", "hare / rabbit"),
            "松鼠" to s("sōngshǔ", "sincap", "squirrel"),
            "小马" to s("xiǎo mǎ", "küçük at", "little horse"),
            "大牛" to s("dà niú", "büyük öküz", "big ox"),
            "小猫" to s("xiǎo māo", "küçük kedi", "kitten"),
            "石头" to s("shítou", "taş", "stone / pebble"),
            "瓶子" to s("píngzi", "şişe", "bottle"),
            "瓶口" to s("píngkǒu", "şişe ağzı", "bottle neck"),
            "铁棒" to s("tiěbàng", "demir çubuk", "iron bar"),
            "铁杵" to s("tiěchǔ", "demir tokmak/çubuk", "iron pestle"),
            "对岸" to s("duì'àn", "karşı kıyı", "opposite bank"),
            "小河" to s("xiǎo hé", "küçük nehir", "small river"),
            "河水" to s("héshuǐ", "nehir suyu", "river water"),
            "比赛" to s("bǐsài", "yarışma", "race / competition"),
            "跑步" to s("pǎobù", "koşmak", "running"),
            "笑话" to s("xiàohua", "alay etmek / şaka", "laugh at / joke"),
            "鼓掌" to s("gǔzhǎng", "alkışlamak", "applaud"),
            "好奇" to s("hàoqí", "meraklı", "curious"),
            "惊讶" to s("jīngyà", "şaşırmış", "surprised"),
            "懂事" to s("dǒngshì", "anlayışlı / olgun", "thoughtful / sensible"),
            "年纪" to s("niánjì", "yaş", "age"),
            "应该" to s("yīnggāi", "gerekir / -meli", "should"),
            "留给" to s("liú gěi", "-e bırakmak", "leave for"),
            "盘子" to s("pánzi", "tabak", "plate"),
            "偷偷" to s("tōutōu", "gizlice", "secretly"),
            "用力" to s("yònglì", "güç harcayarak", "with effort"),
            "磨成" to s("mó chéng", "törpüleyip dönüştürmek", "grind into"),
            "坚持" to s("jiānchí", "sabretmek / sürdürmek", "persist"),
            "成功" to s("chénggōng", "başarmak", "succeed"),
            "从此" to s("cóngcǐ", "o günden beri", "from then on"),
            "认真" to s("rènzhēn", "ciddi / özenli", "diligent / serious"),
            "干净" to s("gānjìng", "temiz", "clean"),
            "明亮" to s("míngliàng", "aydınlık", "bright"),
            "安静" to s("ānjìng", "sessiz", "quiet"),
            "当地" to s("dāngdì", "yerel", "local"),
            "方便" to s("fāngbiàn", "pratik / kullanışlı", "convenient"),
            "热闹" to s("rènao", "canlı / hareketli", "lively"),
            "起床" to s("qǐchuáng", "yataktan kalkmak", "get up"),
            "出门" to s("chūmén", "dışarı çıkmak", "go out"),
            "动作" to s("dòngzuò", "hareket", "movement"),
            "放松" to s("fàngsōng", "gevşemek", "relax"),
            "身体" to s("shēntǐ", "vücut", "body"),
            "呼吸" to s("hūxī", "nefes almak", "breathe"),
            "习惯" to s("xíguàn", "alışmak / alışkanlık", "get used to / habit"),
            "精神" to s("jīngshen", "enerji / zindelik", "energy / spirit"),
            "结束" to s("jiéshù", "bitmek / sona ermek", "finish / end"),
            "决定" to s("juédìng", "karar vermek", "decide"),
            "丢失" to s("diūshī", "kayıp", "missing / lost"),
            "不见" to s("bú jiàn", "ortadan kaybolmak", "missing"),
            "红色" to s("hóngsè", "kırmızı", "red"),
            "傍晚" to s("bàngwǎn", "akşamüstü", "dusk / early evening"),
            "骑车" to s("qíchē", "bisiklet sürmek", "ride a bike"),
            "着急" to s("zháojí", "telaşlı / endişeli", "anxious / worried"),
            "邻居" to s("línjū", "komşu", "neighbor"),
            "阿姨" to s("āyí", "teyze", "auntie"),
            "脸色" to s("liǎnsè", "yüz rengi / ifade", "complexion / expression"),
            "告诉" to s("gàosu", "söylemek / anlatmak", "tell"),
            "原来" to s("yuánlái", "meğer", "it turns out"),
            "刚才" to s("gāngcái", "az önce", "just now"),
            "脸红" to s("liǎnhóng", "yüzü kızarmak", "blush"),
            "周末" to s("zhōumò", "hafta sonu", "weekend"),
            "爬山" to s("páshān", "dağa tırmanmak", "hike a mountain"),
            "空气" to s("kōngqì", "hava (solunan)", "air"),
            "新鲜" to s("xīnxiān", "taze", "fresh"),
            "鼓励" to s("gǔlì", "cesaret vermek", "encourage"),
            "加油" to s("jiāyóu", "haydi / gayret", "keep going"),
            "终于" to s("zhōngyú", "sonunda", "finally"),
            "城市" to s("chéngshì", "şehir", "city"),
            "虽然" to s("suīrán", "-sa da / gerçi", "although"),
            "难忘" to s("nánwàng", "unutulmaz", "unforgettable"),
            "互相" to s("hùxiāng", "birbirine", "each other"),
            "祝贺" to s("zhùhè", "kutlamak", "congratulate"),
            "好运" to s("hǎoyùn", "iyi şans", "good luck"),
            "温暖" to s("wēnnuǎn", "sıcacık", "warm"),
            "舒服" to s("shūfu", "rahat", "comfortable"),
            "电视" to s("diànshì", "televizyon", "television"),
            "睡觉" to s("shuìjiào", "uyumak", "sleep"),
            "工作" to s("gōngzuò", "çalışmak / iş", "work"),
            "学习" to s("xuéxí", "ders çalışmak", "study"),
            "练习" to s("liànxí", "pratik yapmak", "practice"),
            "继续" to s("jìxù", "devam etmek", "continue"),
            "发现" to s("fāxiàn", "fark etmek / keşfetmek", "discover / notice"),
            "明白" to s("míngbai", "anlamak", "understand"),
            "可能" to s("kěnéng", "mümkün / belki", "possible"),
            "一定" to s("yídìng", "kesinlikle", "definitely"),
            "突然" to s("tūrán", "aniden", "suddenly"),
            "非常" to s("fēicháng", "çok / son derece", "very"),
            "特别" to s("tèbié", "özellikle / çok", "especially / very"),
            "觉得" to s("juéde", "hissetmek / düşünmek", "feel / think"),
            "喜欢" to s("xǐhuan", "sevmek / hoşlanmak", "like"),
            "漂亮" to s("piàoliang", "güzel", "pretty / beautiful"),
            "高兴" to s("gāoxìng", "memnun / mutlu", "happy / glad"),
            "开心" to s("kāixīn", "neşeli / mutlu", "happy"),
            "认识" to s("rènshi", "tanımak", "know / meet"),
            "同学" to s("tóngxué", "sınıf arkadaşı", "classmate"),
            "朋友" to s("péngyou", "arkadaş", "friend"),
            "学校" to s("xuéxiào", "okul", "school"),
            "老师" to s("lǎoshī", "öğretmen", "teacher"),
            "学生" to s("xuésheng", "öğrenci", "student"),
            "医生" to s("yīshēng", "doktor", "doctor"),
            "爸爸" to s("bàba", "baba", "dad"),
            "妈妈" to s("māma", "anne", "mom"),
            "哥哥" to s("gēge", "ağabey", "older brother"),
            "弟弟" to s("dìdi", "erkek kardeş", "younger brother"),
            "妹妹" to s("mèimei", "kız kardeş", "younger sister"),
            "爷爷" to s("yéye", "dede", "grandfather"),
            "奶奶" to s("nǎinai", "büyükanne", "grandmother"),
            "孩子" to s("háizi", "çocuk", "child"),
            "小姐" to s("xiǎojiě", "hanımefendi / görevli", "miss / clerk"),
            "名字" to s("míngzi", "isim / ad", "name"),
            "时间" to s("shíjiān", "zaman", "time"),
            "今天" to s("jīntiān", "bugün", "today"),
            "明天" to s("míngtiān", "yarın", "tomorrow"),
            "昨天" to s("zuótiān", "dün", "yesterday"),
            "早上" to s("zǎoshang", "sabah", "morning"),
            "中午" to s("zhōngwǔ", "öğle", "noon"),
            "下午" to s("xiàwǔ", "öğleden sonra", "afternoon"),
            "晚上" to s("wǎnshang", "akşam", "evening"),
            "天气" to s("tiānqì", "hava durumu", "weather"),
            "衣服" to s("yīfu", "kıyafet", "clothes"),
            "桌子" to s("zhuōzi", "masa", "table"),
            "椅子" to s("yǐzi", "sandalye", "chair"),
            "上面" to s("shàngmiàn", "üstünde", "on top"),
            "下面" to s("xiàmiàn", "altında", "underneath"),
            "里面" to s("lǐmiàn", "içinde", "inside"),
            "外面" to s("wàimiàn", "dışarıda", "outside"),
            "旁边" to s("pángbiān", "yanında", "next to"),
            "东西" to s("dōngxi", "şey / eşya", "thing"),
            "声音" to s("shēngyīn", "ses", "voice / sound"),
            "说话" to s("shuōhuà", "konuşmak", "speak / talk"),
            "散步" to s("sànbù", "yürüyüş yapmak", "take a walk"),
            "电话" to s("diànhuà", "telefon", "phone"),
            "大家" to s("dàjiā", "herkes", "everyone"),
            "我们" to s("wǒmen", "biz", "we"),
            "你们" to s("nǐmen", "siz", "you (plural)"),
            "他们" to s("tāmen", "onlar", "they"),
            "自己" to s("zìjǐ", "kendi", "oneself"),
            "时候" to s("shíhou", "zaman / -dığında", "when / time"),
            "已经" to s("yǐjīng", "çoktan / zaten", "already"),
            "还是" to s("háishi", "yoksa / hâlâ", "or / still"),
            "但是" to s("dànshì", "ama / fakat", "but / however"),
            "然后" to s("ránhòu", "sonra", "then"),
            "所以" to s("suǒyǐ", "bu yüzden", "so"),
            "只要" to s("zhǐyào", "yeter ki", "as long as"),
            "什么" to s("shénme", "ne", "what"),
            "怎么" to s("zěnme", "nasıl", "how"),
            "哪儿" to s("nǎr", "neresi", "where"),
            "那儿" to s("nàr", "orası", "there"),
            "那里" to s("nàli", "orası", "there"),
            "这里" to s("zhèli", "burası", "here"),
            "一起" to s("yìqǐ", "birlikte", "together"),
            "一共" to s("yígòng", "toplam", "altogether"),
            "以后" to s("yǐhòu", "sonra", "after / later"),
            "以前" to s("yǐqián", "önce", "before"),
            "开始" to s("kāishǐ", "başlamak", "start / begin"),
            "起来" to s("qǐlái", "ayağa kalkmak / -maya başlamak", "start up / rise"),
            "下来" to s("xiàlái", "inmek", "come down"),
            "回来" to s("huílái", "geri dönmek", "come back"),
            "出去" to s("chūqù", "dışarı çıkmak", "go out"),
            "过去" to s("guòqù", "geçmek", "go across / past"),
            "过来" to s("guòlái", "buraya gelmek", "come over"),
            "出来" to s("chūlái", "dışarı çıkmak", "come out"),
            "看见" to s("kànjiàn", "görmek", "see"),
            "醒来" to s("xǐnglái", "uyanmak", "wake up"),
            "睡着" to s("shuìzháo", "uyuyakalmak", "fall asleep"),
            "学会" to s("xuéhuì", "öğrenmek / kavramak", "master / learn"),
            "吃到" to s("chīdào", "yemeyi başarmak / denk gelmek", "manage to eat"),
            "喝到" to s("hēdào", "içmeyi başarmak", "manage to drink"),
            "喝不到" to s("hēbudào", "içememek", "cannot reach to drink"),
            "看不见" to s("kànbujiàn", "görememek", "cannot see"),
            "好吃" to s("hǎochī", "lezzetli", "delicious"),
            "很多" to s("hěn duō", "çok fazla", "many"),
            "许多" to s("xǔduō", "birçok", "many"),
            "到处" to s("dàochù", "her yerde", "everywhere"),
            "一直" to s("yìzhí", "sürekli / doğruca", "continuously / always"),
            "不久" to s("bùjiǔ", "kısa süre sonra", "soon"),
            "慢慢" to s("mànmàn", "yavaşça", "slowly"),
            "早早" to s("zǎozǎo", "erkenden", "early"),
            "马上" to s("mǎshàng", "hemen / neredeyse", "right away"),
            "大声" to s("dàshēng", "yüksek sesle", "loudly"),
            "很久" to s("hěn jiǔ", "uzun süre", "for a long time"),
            "总是" to s("zǒngshì", "her zaman", "always"),
            "一下" to s("yíxià", "biraz / bir kez", "a bit / briefly"),
            "一遍" to s("yí biàn", "bir kez (baştan sona)", "once through"),
            "下班" to s("xiàbān", "işten çıkmak", "get off work"),
            "下雨" to s("xiàyǔ", "yağmur yağmak", "rain"),
            "付钱" to s("fùqián", "para ödemek", "pay money"),
            "唱歌" to s("chànggē", "şarkı söylemek", "sing"),
            "看书" to s("kànshū", "kitap okumak", "read books"),
            "读书" to s("dúshū", "okumak / ders çalışmak", "read / study"),
            "回家" to s("huíjiā", "eve dönmek", "go home"),
            "往前" to s("wǎng qián", "ileriye doğru", "forward"),
            "往下" to s("wǎng xià", "aşağıya doğru", "downward"),
            "回头" to s("huítóu", "arkasına bakmak", "look back"),
            "坐着" to s("zuòzhe", "oturarak", "sitting"),
            "走走" to s("zǒuzou", "biraz yürümek", "stroll"),
            "笑着" to s("xiàozhe", "gülümseyerek", "smiling"),
            "包饺子" to s("bāo jiǎozi", "mantı sarmak", "wrap dumplings"),
            "围着" to s("wéizhe", "etrafında toplanarak", "gathered around"),
            "挂着" to s("guàzhe", "asılı olarak", "hanging"),
            "指着" to s("zhǐzhe", "işaret ederek", "pointing at"),
            "挡住" to s("dǎngzhù", "önünü kesmek", "block"),
            "穿好" to s("chuānhǎo", "giyinip hazır olmak", "put on properly"),
            "升高" to s("shēnggāo", "yükselmek", "rise"),
            "放进" to s("fàngjìn", "içine koymak", "put into"),
            "停在" to s("tíng zài", "-e park etmek", "park at"),
            "叫我" to s("jiào wǒ", "beni çağırmak", "call me"),
            "最后" to s("zuìhòu", "sonunda", "finally / last"),
            "现在" to s("xiànzài", "şimdi", "now"),
            "还有" to s("háiyǒu", "ayrıca / hâlâ var", "also have"),
            "还要" to s("háiyào", "ayrıca istemek", "also want"),
            "没有" to s("méiyǒu", "yok / -medi", "do not have / didn't"),
            "不是" to s("bú shì", "değil", "is not"),
            "不会" to s("bú huì", "yapamaz / olmayacak", "won't / can't"),
            "只有" to s("zhǐyǒu", "sadece", "only"),
            "多少" to s("duōshao", "ne kadar", "how much / many"),
            "几岁" to s("jǐ suì", "kaç yaşında", "how old"),
            "十个" to s("shí ge", "on adet", "ten"),
            "四口" to s("sì kǒu", "dört kişi (aile)", "four (family members)"),
            "十月" to s("shíyuè", "Ekim", "October"),
            "八号" to s("bā hào", "ayın 8'i", "the 8th"),
            "块钱" to s("kuài qián", "yuan", "yuan (spoken)"),
            "六岁" to s("liù suì", "altı yaşında", "six years old"),
            "四岁" to s("sì suì", "dört yaşında", "four years old"),
            "十点" to s("shí diǎn", "saat on", "ten o'clock"),
            "五点" to s("wǔ diǎn", "saat beş", "five o'clock"),
            "八点" to s("bā diǎn", "saat sekiz", "eight o'clock"),
            "三点" to s("sān diǎn", "saat üç", "three o'clock"),
            "六点" to s("liù diǎn", "saat altı", "six o'clock"),
            "不到" to s("búdào", "-den az", "less than"),
            "不停" to s("bùtíng", "durmadan", "non-stop"),
            "不太" to s("bútài", "pek değil", "not very"),
            "别" to s("bié", "sakın / -ma", "don't"),
            "着" to s("zhe", "sürerlik eki", "ongoing particle"),
            "地" to s("de", "zarf eki", "adverbial particle"),
            "得" to s("de", "derece eki", "complement particle"),
            "过" to s("guò", "geçmek / deneyim eki", "cross / experiential"),
            "还" to s("hái", "hâlâ / daha", "still / also"),
            "长" to s("cháng", "uzun", "long"),
            "为" to s("wèi", "için", "for"),
            "重" to s("zhòng", "ağır", "heavy"),
            "只" to s("zhī", "sayaç (hayvan)", "measure word (animals)"),
            "匹" to s("pǐ", "sayaç (at)", "measure word (horses)"),
            "辆" to s("liàng", "sayaç (araç)", "measure word (vehicles)"),
            "条" to s("tiáo", "sayaç (nehir vb.)", "measure word (long things)"),
            "袋" to s("dài", "çuval / poşet", "bag / sack"),
            "杯" to s("bēi", "bardak / fincan", "cup / glass"),
            "本" to s("běn", "sayaç (kitap)", "measure word (books)"),
            "件" to s("jiàn", "sayaç (kıyafet)", "measure word (clothes)"),
            "位" to s("wèi", "sayaç (kişi - nazik)", "polite measure word"),
            "根" to s("gēn", "sayaç (çubuk/iğne)", "measure word (sticks/needles)"),
            "颗" to s("kē", "sayaç (taş vb.)", "measure word (small items)"),
            "口" to s("kǒu", "sayaç (aile bireyi)", "measure word (family)"),
            "块" to s("kuài", "yuan (konuşma dili)", "yuan"),
            "上" to s("shàng", "üst / çıkmak", "up / on"),
            "下" to s("xià", "alt / inmek", "down / under"),
            "中" to s("zhōng", "orta / iç", "middle"),
            "乐" to s("lè", "neşeli / mutlu", "happy"),
            "丽" to s("lì", "güzel", "beautiful"),
            "么" to s("me", "sonek", "suffix"),
            "深" to s("shēn", "derin", "deep"),
            "浅" to s("qiǎn", "sığ", "shallow"),
            "渴" to s("kě", "susamış", "thirsty"),
            "饿" to s("è", "aç", "hungry"),
            "累" to s("lèi", "yorgun", "tired"),
            "热" to s("rè", "sıcak", "hot"),
            "冷" to s("lěng", "soğuk", "cold"),
            "慢" to s("màn", "yavaş", "slow"),
            "快" to s("kuài", "hızlı", "fast"),
            "远" to s("yuǎn", "uzak", "far"),
            "甜" to s("tián", "tatlı", "sweet"),
            "香" to s("xiāng", "hoş kokulu", "fragrant"),
            "红" to s("hóng", "kırmızı", "red"),
            "梨" to s("lí", "armut", "pear"),
            "米" to s("mǐ", "pirinç", "rice"),
            "针" to s("zhēn", "iğne", "needle"),
            "磨" to s("mó", "törpülemek / bilemek", "grind / sharpen"),
            "腿" to s("tuǐ", "bacak", "leg"),
            "树" to s("shù", "ağaç", "tree"),
            "花" to s("huā", "çiçek", "flower"),
            "风" to s("fēng", "rüzgâr", "wind"),
            "雪" to s("xuě", "kar", "snow"),
            "门" to s("mén", "kapı", "door"),
            "菜" to s("cài", "yemek / sebze", "dish / vegetable"),
            "茶" to s("chá", "çay", "tea"),
            "水" to s("shuǐ", "su", "water"),
            "伞" to s("sǎn", "şemsiye", "umbrella"),
            "书" to s("shū", "kitap", "book"),
            "词" to s("cí", "kelime", "word"),
            "新" to s("xīn", "yeni", "new"),
            "老" to s("lǎo", "yaşlı / eski", "old"),
            "跑" to s("pǎo", "koşmak", "run"),
            "走" to s("zǒu", "yürümek", "walk"),
            "飞" to s("fēi", "uçmak", "fly"),
            "拍" to s("pāi", "çekmek (fotoğraf)", "take (photo)"),
            "送" to s("sòng", "götürmek / göndermek", "deliver / send"),
            "拿" to s("ná", "almak / tutmak", "take / hold"),
            "选" to s("xuǎn", "seçmek", "choose"),
            "练" to s("liàn", "çalışmak / pratik", "practice"),
            "教" to s("jiāo", "öğretmek", "teach"),
            "夸" to s("kuā", "övmek", "praise"),
            "赢" to s("yíng", "kazanmak", "win"),
            "祝" to s("zhù", "dilemek", "wish"),
            "带" to s("dài", "yanına almak", "bring"),
            "等" to s("děng", "beklemek", "wait"),
            "站" to s("zhàn", "ayakta durmak / istasyon", "stand / station"),
            "坐" to s("zuò", "oturmak / binmek", "sit / ride"),
            "玩" to s("wán", "oynamak", "play"),
            "问" to s("wèn", "sormak", "ask"),
            "听" to s("tīng", "dinlemek", "listen"),
            "读" to s("dú", "okumak", "read"),
            "写" to s("xiě", "yazmak", "write"),
            "买" to s("mǎi", "satın almak", "buy"),
            "吃" to s("chī", "yemek", "eat"),
            "喝" to s("hē", "içmek", "drink"),
            "笑" to s("xiào", "gülmek", "smile / laugh"),
            "找" to s("zhǎo", "aramak / bulmak", "look for"),
            "到" to s("dào", "varmak", "arrive"),
            "进" to s("jìn", "girmek", "enter"),
            "出" to s("chū", "çıkmak", "exit"),
            "开" to s("kāi", "sürmek / açmak", "drive / open"),
            "停" to s("tíng", "durmak", "stop"),
            "把" to s("bǎ", "nesne öne alma edatı", "disposal marker"),
            "它" to s("tā", "o (hayvan / cansız)", "it"),
            "您" to s("nín", "siz (saygılı)", "you (polite)"),
            "谁" to s("shuí", "kim", "who"),
            "更" to s("gèng", "daha", "even more"),
            "最" to s("zuì", "en", "most"),
            "都" to s("dōu", "hepsi / da", "all / both"),
            "就" to s("jiù", "hemen / işte", "then / just"),
            "也" to s("yě", "de / da", "also"),
            "又" to s("yòu", "hem / yine", "again / both"),
            "再" to s("zài", "tekrar", "again"),
            "真" to s("zhēn", "gerçekten", "really"),
            "太" to s("tài", "çok / fazla", "too / so"),
            "很" to s("hěn", "çok", "very"),
            "向" to s("xiàng", "-e doğru", "toward"),
            "从" to s("cóng", "-den", "from"),
            "给" to s("gěi", "-e / vermek", "give / to"),
            "在" to s("zài", "-de / bulunmak", "at / in"),
            "有" to s("yǒu", "var / sahip", "have / there is"),
            "是" to s("shì", "olmak", "be"),
            "做" to s("zuò", "yapmak", "do / make"),
            "去" to s("qù", "gitmek", "go"),
            "来" to s("lái", "gelmek", "come"),
            "回" to s("huí", "dönmek", "return"),
            "住" to s("zhù", "yaşamak", "live"),
            "爱" to s("ài", "sevmek", "love"),
            "想" to s("xiǎng", "istemek / düşünmek", "want / think"),
            "要" to s("yào", "istemek / -ecek", "want / will"),
            "叫" to s("jiào", "adı olmak / çağırmak", "be named / call"),
            "能" to s("néng", "-ebilmek", "can"),
            "会" to s("huì", "bilmek / -ecek", "can / will"),
            "见" to s("jiàn", "görmek / buluşmak", "meet / see"),
            "用" to s("yòng", "kullanmak", "use"),
            "难" to s("nán", "zor", "difficult"),
            "好" to s("hǎo", "iyi", "good"),
            "大" to s("dà", "büyük", "big"),
            "小" to s("xiǎo", "küçük", "small"),
            "多" to s("duō", "çok", "many"),
            "少" to s("shǎo", "az", "few"),
            "人" to s("rén", "insan", "person"),
            "家" to s("jiā", "ev / aile", "home / family"),
            "里" to s("lǐ", "iç", "inside"),
            "外" to s("wài", "dış", "outside"),
            "前" to s("qián", "ön", "front"),
            "后" to s("hòu", "sonra / arka", "after / back"),
            "的" to s("de", "iyelik eki", "possessive particle"),
            "了" to s("le", "geçmiş / değişim eki", "aspect particle"),
            "吗" to s("ma", "soru eki", "question particle"),
            "呢" to s("ne", "ya ...? / vurgu eki", "particle"),
            "吧" to s("ba", "öneri eki", "suggestion particle"),
            "和" to s("hé", "ve", "and"),
            "但" to s("dàn", "ama", "but"),
            "正" to s("zhèng", "şu an (-makta)", "right now"),
            "刚" to s("gāng", "az önce / tam", "just"),
            "才" to s("cái", "ancak", "only then"),
            "让" to s("ràng", "izin vermek / ettirmek", "let / make"),
            "请" to s("qǐng", "lütfen / rica etmek", "please / invite"),
            "先" to s("xiān", "önce", "first"),
            "那" to s("nà", "o", "that"),
            "这" to s("zhè", "bu", "this"),
            "哪" to s("nǎ", "hangi", "which"),
            "个" to s("ge", "genel sayaç", "general measure word"),
            "三" to s("sān", "üç", "three"),
            "四" to s("sì", "dört", "four"),
            "五" to s("wǔ", "beş", "five"),
            "六" to s("liù", "altı", "six"),
            "十" to s("shí", "on", "ten"),
            "二" to s("èr", "iki", "two"),
            "一" to s("yī", "bir", "one"),
            "年" to s("nián", "yıl", "year"),
            "月" to s("yuè", "ay", "month"),
            "号" to s("hào", "gün / numara", "date / number"),
            "天" to s("tiān", "gün / gökyüzü", "day / sky"),
            "点" to s("diǎn", "saat", "o'clock"),
            "分" to s("fēn", "dakika", "minute"),
            "钟" to s("zhōng", "saat / dakika", "clock / minute"),
            "半" to s("bàn", "buçuk / yarım", "half"),
            "岁" to s("suì", "yaş", "years old"),
            "国" to s("guó", "ülke", "country"),
            "猫" to s("māo", "kedi", "cat"),
            "马" to s("mǎ", "at", "horse"),
            "牛" to s("niú", "öküz / inek", "ox / cow"),
            "鱼" to s("yú", "balık", "fish"),
            "车" to s("chē", "araba / bisiklet", "vehicle"),
            "路" to s("lù", "yol", "road"),
            "山" to s("shān", "dağ", "mountain"),
            "河" to s("hé", "nehir", "river"),
            "湖" to s("hú", "göl", "lake"),
            "边" to s("biān", "kenar / taraf", "side"),
            "头" to s("tóu", "baş", "head"),
            "脚" to s("jiǎo", "ayak", "foot"),
            "手" to s("shǒu", "el", "hand"),
            "心" to s("xīn", "kalp", "heart"),
            "饭" to s("fàn", "yemek / pilav", "meal / rice"),
            "钱" to s("qián", "para", "money"),
            "闻" to s("wén", "koklamak / duymak", "smell"),
            "挂" to s("guà", "asmak", "hang"),
            "包" to s("bāo", "sarmak / çanta", "wrap / bag"),
            "亮" to s("liàng", "parlamak / aydınlanmak", "light up"),
            "非" to s("fēi", "değil", "not"),
            "靠" to s("kào", "yakın / yaslanmak", "near / lean"),
            "错" to s("cuò", "yanlış", "wrong"),
            "对" to s("duì", "doğru", "right"),
            "早" to s("zǎo", "erken", "early"),
            "晚" to s("wǎn", "geç / akşam", "late / evening"),
            "美" to s("měi", "güzel", "beautiful"),
            "净" to s("jìng", "temiz", "clean"),
            "静" to s("jìng", "sessiz", "quiet"),
            "每" to s("měi", "her", "every"),
            "各" to s("gè", "her bir", "each"),
            "别的" to s("biéde", "başka", "other / else"),
            "他" to s("tā", "o (erkek)", "he"),
            "她" to s("tā", "o (kadın)", "she"),
            "我" to s("wǒ", "ben", "I / me"),
            "你" to s("nǐ", "sen", "you"),

            // Additional offline story words & disambiguations
            "谢谢你们" to s("xièxie nǐmen", "teşekkür ederim (size)", "thank you all"),
            "孩子们" to s("háizimen", "çocuklar", "children"),
            "好极了" to s("hǎojíle", "son derece iyi / harika", "wonderful"),
            "今年" to s("jīnnián", "bu yıl", "this year"),
            "吃完" to s("chīwán", "yiyip bitirmek", "finish eating"),
            "休息" to s("xiūxi", "dinlenmek", "rest"),
            "生日" to s("shēngrì", "doğum günü", "birthday"),
            "夏天" to s("xiàtiān", "yaz mevsimi", "summer"),
            "网上" to s("wǎngshàng", "internette", "online"),
            "极了" to s("jíle", "son derece", "extremely"),
            "爬到" to s("pádào", "tırmanıp ulaşmak", "climb to"),
            "这次" to s("zhè cì", "bu sefer", "this time"),
            "有趣" to s("yǒuqù", "eğlenceli / ilginç", "interesting / fun"),
            "上桌" to s("shàngzhuō", "sofraya gelmek", "be served on the table"),
            "打" to s("dǎ", "yapmak / oynamak", "practice / play"),
            "完" to s("wán", "bitmek", "finish"),
            "们" to s("men", "çoğul eki", "plural suffix"),
            "睡" to s("shuì", "uyumak", "sleep"),
            "觉" to s("jiào", "uyku (睡觉 içinde)", "sleep"),
            "时" to s("shí", "zaman / -dığında", "when / time"),
            "爬" to s("pá", "tırmanmak", "climb"),
            "次" to s("cì", "kez / defa", "time (occurrence)"),
            "聚" to s("jù", "toplanmak", "gather"),
            "桌" to s("zhuō", "masa / sofra", "table")
        )

        private val singleCharPinyinFallback: Map<Char, StoryLexEntry> = mapOf(
            '跑' to s("pǎo", "koşmak", "run"),
            '叫' to s("jiào", "çağırmak / adı olmak", "call"),
            '像' to s("xiàng", "benzemek", "resemble"),
            '湖' to s("hú", "göl", "lake"),
            '融' to s("róng", "erimek", "melt / blend")
        )
    }
}
