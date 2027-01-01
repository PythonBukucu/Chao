package com.chao.mandarin.data.repository

import com.chao.mandarin.domain.model.AppLanguage
import javax.inject.Inject
import javax.inject.Singleton

data class HskVocabItem(
    val simplified: String,
    val pinyin: String,
    val lexicalTones: List<Int>,
    val meaningTr: String,
    val meaningEn: String,
    val unitNumber: Int
) {
    fun meaning(language: AppLanguage): String = when (language) {
        AppLanguage.TURKISH -> meaningTr.ifBlank { meaningEn }
        AppLanguage.ENGLISH -> meaningEn.ifBlank { meaningTr }
    }
}

data class HskUnitInfo(
    val unitNumber: Int,
    val lessonId: String,
    val titleTr: String,
    val titleEn: String
) {
    fun title(language: AppLanguage): String =
        if (language == AppLanguage.TURKISH) titleTr else titleEn
}

/**
 * Structured 12-unit HSK 1 Simplified Mandarin (简体) curriculum catalog containing 160 core words
 * with Turkish and English glosses, diacritic Pinyin, and lexical tones.
 */
@Singleton
class Hsk1CurriculumRepository @Inject constructor() {

    private fun w(
        simplified: String,
        pinyin: String,
        tones: List<Int>,
        tr: String,
        en: String,
        unit: Int
    ) = HskVocabItem(simplified, pinyin, tones, tr, en, unit)

    val units: List<HskUnitInfo> = listOf(
        HskUnitInfo(1, "hsk1_l1", "Selamlaşma & Tanışma", "Greetings & Introductions"),
        HskUnitInfo(2, "hsk1_l2", "Aile & Milliyet", "Family & Nationality"),
        HskUnitInfo(3, "hsk1_l3", "Kafe & İçecek Siparişi", "Café & Ordering Drinks"),
        HskUnitInfo(4, "hsk1_l4", "Nezaket & Vedalaşma", "Politeness & Goodbyes"),
        HskUnitInfo(5, "hsk1_l5", "Sayılar, Yaş & Tarihler", "Numbers, Age & Dates"),
        HskUnitInfo(6, "hsk1_l6", "Saat & Günlük Rutin", "Clock Time & Daily Routine"),
        HskUnitInfo(7, "hsk1_l7", "Yemek & Restoran", "Food & Restaurant"),
        HskUnitInfo(8, "hsk1_l8", "Alışveriş & Fiyatlar", "Shopping & Prices"),
        HskUnitInfo(9, "hsk1_l9", "Yerler & Yön Tarifi", "Places & Directions"),
        HskUnitInfo(10, "hsk1_l10", "Ulaşım & Hava Durumu", "Transport & Weather"),
        HskUnitInfo(11, "hsk1_l11", "Hobiler & Arkadaşlar", "Hobbies & Friends"),
        HskUnitInfo(12, "hsk1_l12", "Duygular, Sağlık & Telefon", "Feelings, Health & Phone")
    )

    val words: List<HskVocabItem> = listOf(
        // Unit 1: Greetings & Introductions (14)
        w("你好", "nǐhǎo", listOf(3, 3), "merhaba", "hello", 1),
        w("我", "wǒ", listOf(3), "ben", "I / me", 1),
        w("你", "nǐ", listOf(3), "sen", "you", 1),
        w("您", "nín", listOf(2), "siz (kibar)", "you (polite)", 1),
        w("我们", "wǒmen", listOf(3, 5), "biz", "we / us", 1),
        w("叫", "jiào", listOf(4), "adı ... olmak", "to be called", 1),
        w("什么", "shénme", listOf(2, 5), "ne", "what", 1),
        w("名字", "míngzi", listOf(2, 5), "isim", "name", 1),
        w("认识", "rènshi", listOf(4, 5), "tanımak / tanışmak", "to know / meet", 1),
        w("很", "hěn", listOf(3), "çok", "very", 1),
        w("高兴", "gāoxìng", listOf(1, 4), "memnun / mutlu", "glad / happy", 1),
        w("好", "hǎo", listOf(3), "iyi", "good", 1),
        w("吗", "ma", listOf(5), "soru eki (mi/mı)", "question particle", 1),
        w("呢", "ne", listOf(5), "ya sen? / Peki", "topic particle", 1),

        // Unit 2: Family & Nationality (14)
        w("他", "tā", listOf(1), "o (erkek)", "he / him", 2),
        w("她", "tā", listOf(1), "o (kadın)", "she / her", 2),
        w("爸爸", "bàba", listOf(4, 5), "baba", "father", 2),
        w("妈妈", "māma", listOf(1, 5), "anne", "mother", 2),
        w("家", "jiā", listOf(1), "ev / aile", "home / family", 2),
        w("儿子", "érzi", listOf(2, 5), "oğul", "son", 2),
        w("女儿", "nǚ'ér", listOf(3, 2), "kız evlat", "daughter", 2),
        w("是", "shì", listOf(4), "olmak", "to be", 2),
        w("不", "bù", listOf(4), "değil / olumsuz", "not", 2),
        w("中国", "Zhōngguó", listOf(1, 2), "Çin", "China", 2),
        w("美国", "Měiguó", listOf(3, 2), "ABD", "USA", 2),
        w("土耳其", "Tǔ'ěrqí", listOf(3, 3, 2), "Türkiye", "Turkey", 2),
        w("人", "rén", listOf(2), "insan / kişi", "person", 2),
        w("哪", "nǎ", listOf(3), "hangi", "which", 2),

        // Unit 3: Café & Ordering Drinks (13)
        w("请问", "qǐngwèn", listOf(3, 4), "affedersiniz", "excuse me", 3),
        w("想", "xiǎng", listOf(3), "istemek (kibar)", "would like / think", 3),
        w("要", "yào", listOf(4), "istemek / lazım", "want / need", 3),
        w("喝", "hē", listOf(1), "içmek", "to drink", 3),
        w("水", "shuǐ", listOf(3), "su", "water", 3),
        w("茶", "chá", listOf(2), "çay", "tea", 3),
        w("咖啡", "kāfēi", listOf(1, 1), "kahve", "coffee", 3),
        w("牛奶", "niúnǎi", listOf(2, 3), "süt", "milk", 3),
        w("杯子", "bēizi", listOf(1, 5), "bardak / fincan", "cup / glass", 3),
        w("热", "rè", listOf(4), "sıcak", "hot", 3),
        w("冷", "lěng", listOf(3), "soğuk", "cold", 3),
        w("大", "dà", listOf(4), "büyük", "big / large", 3),
        w("小", "xiǎo", listOf(3), "küçük", "small", 3),

        // Unit 4: Politeness & Goodbyes (12)
        w("谢谢", "xièxie", listOf(4, 5), "teşekkürler", "thank you", 4),
        w("不客气", "bú kèqi", listOf(4, 4, 5), "rica ederim", "you're welcome", 4),
        w("对不起", "duìbuqǐ", listOf(4, 5, 3), "özür dilerim", "sorry", 4),
        w("没关系", "méiguānxi", listOf(2, 1, 5), "sorun değil", "it's okay", 4),
        w("请", "qǐng", listOf(3), "lütfen", "please", 4),
        w("再见", "zàijiàn", listOf(4, 4), "görüşürüz", "goodbye", 4),
        w("明天", "míngtiān", listOf(2, 1), "yarın", "tomorrow", 4),
        w("见", "jiàn", listOf(4), "görmek / görüşmek", "to see / meet", 4),
        w("先生", "xiānsheng", listOf(1, 5), "bey / beyefendi", "Mr. / sir", 4),
        w("小姐", "xiǎojiě", listOf(3, 3), "hanımefendi", "Miss", 4),
        w("老师", "lǎoshī", listOf(3, 1), "öğretmen", "teacher", 4),
        w("学生", "xuésheng", listOf(2, 5), "öğrenci", "student", 4),

        // Unit 5: Numbers, Age & Dates (16)
        w("零", "líng", listOf(2), "sıfır", "zero", 5),
        w("一", "yī", listOf(1), "bir", "one", 5),
        w("二", "èr", listOf(4), "iki", "two", 5),
        w("三", "sān", listOf(1), "üç", "three", 5),
        w("四", "sì", listOf(4), "dört", "four", 5),
        w("五", "wǔ", listOf(3), "beş", "five", 5),
        w("六", "liù", listOf(4), "altı", "six", 5),
        w("七", "qī", listOf(1), "yedi", "seven", 5),
        w("八", "bā", listOf(1), "sekiz", "eight", 5),
        w("九", "jiǔ", listOf(3), "dokuz", "nine", 5),
        w("十", "shí", listOf(2), "on", "ten", 5),
        w("岁", "suì", listOf(4), "yaş", "years old", 5),
        w("今天", "jīntiān", listOf(1, 1), "bugün", "today", 5),
        w("昨天", "zuótiān", listOf(2, 1), "dün", "yesterday", 5),
        w("月", "yuè", listOf(4), "ay", "month", 5),
        w("号", "hào", listOf(4), "gün (tarih)", "day of month", 5),

        // Unit 6: Clock Time & Daily Routine (13)
        w("现在", "xiànzài", listOf(4, 4), "şimdi", "now", 6),
        w("点", "diǎn", listOf(3), "saat (o'clock)", "o'clock", 6),
        w("分钟", "fēnzhōng", listOf(1, 1), "dakika", "minute", 6),
        w("早上", "zǎoshang", listOf(3, 5), "sabah", "morning", 6),
        w("上午", "shàngwǔ", listOf(4, 3), "öğleden önce", "late morning", 6),
        w("中午", "zhōngwǔ", listOf(1, 3), "öğlen", "noon", 6),
        w("下午", "xiàwǔ", listOf(4, 3), "öğleden sonra", "afternoon", 6),
        w("晚上", "wǎnshang", listOf(3, 5), "akşam / gece", "evening / night", 6),
        w("睡觉", "shuìjiào", listOf(4, 4), "uyumak", "to sleep", 6),
        w("工作", "gōngzuò", listOf(1, 4), "çalışmak / iş", "work / job", 6),
        w("星期", "xīngqī", listOf(1, 1), "hafta", "week", 6),
        w("年", "nián", listOf(2), "yıl", "year", 6),
        w("时候", "shíhou", listOf(2, 5), "zaman / -dığında", "time / moment", 6),

        // Unit 7: Food & Restaurant (13)
        w("吃", "chī", listOf(1), "yemek", "to eat", 7),
        w("米饭", "mǐfàn", listOf(3, 4), "pilav", "rice", 7),
        w("菜", "cài", listOf(4), "yemek / sebze", "dish / vegetable", 7),
        w("饭店", "fàndiàn", listOf(4, 4), "restoran", "restaurant", 7),
        w("好吃", "hǎochī", listOf(3, 1), "lezzetli", "delicious", 7),
        w("苹果", "píngguǒ", listOf(2, 3), "elma", "apple", 7),
        w("水果", "shuǐguǒ", listOf(3, 3), "meyve", "fruit", 7),
        w("面包", "miànbāo", listOf(4, 1), "ekmek", "bread", 7),
        w("鸡蛋", "jīdàn", listOf(1, 4), "yumurta", "egg", 7),
        w("面条", "miàntiáo", listOf(4, 2), "erişte", "noodles", 7),
        w("做", "zuò", listOf(4), "yapmak / pişirmek", "to make / do", 7),
        w("桌子", "zhuōzi", listOf(1, 5), "masa", "table", 7),
        w("椅子", "yǐzi", listOf(3, 5), "sandalye", "chair", 7),

        // Unit 8: Shopping & Prices (13)
        w("买", "mǎi", listOf(3), "satın almak", "to buy", 8),
        w("卖", "mài", listOf(4), "satmak", "to sell", 8),
        w("多少", "duōshao", listOf(1, 5), "ne kadar / kaç", "how much", 8),
        w("钱", "qián", listOf(2), "para", "money", 8),
        w("块", "kuài", listOf(4), "yuan (günlük)", "yuan (spoken)", 8),
        w("个", "gè", listOf(4), "tane (genel sayaç)", "general classifier", 8),
        w("几", "jǐ", listOf(3), "kaç (az)", "how many", 8),
        w("这", "zhè", listOf(4), "bu", "this", 8),
        w("那", "nà", listOf(4), "şu / o", "that", 8),
        w("贵", "guì", listOf(4), "pahalı", "expensive", 8),
        w("便宜", "piányi", listOf(2, 5), "ucuz", "cheap", 8),
        w("衣服", "yīfu", listOf(1, 5), "kıyafet", "clothes", 8),
        w("东西", "dōngxi", listOf(1, 5), "şey / eşya", "thing / stuff", 8),

        // Unit 9: Places & Directions (14)
        w("在", "zài", listOf(4), "-de/-da olmak", "at / in", 9),
        w("哪儿", "nǎr", listOf(3), "neresi", "where", 9),
        w("这儿", "zhèr", listOf(4), "burası", "here", 9),
        w("那儿", "nàr", listOf(4), "orası", "there", 9),
        w("前面", "qiánmiàn", listOf(2, 4), "ön taraf", "in front", 9),
        w("后面", "hòumiàn", listOf(4, 4), "arka taraf", "behind", 9),
        w("里面", "lǐmiàn", listOf(3, 4), "iç taraf", "inside", 9),
        w("学校", "xuéxiào", listOf(2, 4), "okul", "school", 9),
        w("医院", "yīyuàn", listOf(1, 4), "hastane", "hospital", 9),
        w("商店", "shāngdiàn", listOf(1, 4), "mağaza", "shop / store", 9),
        w("北京", "Běijīng", listOf(3, 1), "Pekin", "Beijing", 9),
        w("上", "shàng", listOf(4), "üst / çıkmak", "up / on", 9),
        w("下", "xià", listOf(4), "alt / inmek", "down / under", 9),
        w("住", "zhù", listOf(4), "yaşamak / kalmak", "to live / stay", 9),

        // Unit 10: Transport & Weather (13)
        w("去", "qù", listOf(4), "gitmek", "to go", 10),
        w("来", "lái", listOf(2), "gelmek", "to come", 10),
        w("回", "huí", listOf(2), "dönmek", "to return", 10),
        w("坐", "zuò", listOf(4), "binmek / oturmak", "to sit / take transit", 10),
        w("出租车", "chūzūchē", listOf(1, 1, 1), "taksi", "taxi", 10),
        w("飞机", "fēijī", listOf(1, 1), "uçak", "airplane", 10),
        w("火车站", "huǒchēzhàn", listOf(3, 1, 4), "tren istasyonu", "train station", 10),
        w("地铁", "dìtiě", listOf(4, 3), "metro", "subway", 10),
        w("天气", "tiānqì", listOf(1, 4), "hava durumu", "weather", 10),
        w("下雨", "xiàyǔ", listOf(4, 3), "yağmur yağmak", "to rain", 10),
        w("开", "kāi", listOf(1), "sürmek / açmak", "to drive / open", 10),
        w("走", "zǒu", listOf(3), "yürümek / gitmek", "to walk / go", 10),
        w("到", "dào", listOf(4), "varmak", "to arrive", 10),

        // Unit 11: Hobbies & Friends (13)
        w("朋友", "péngyou", listOf(2, 5), "arkadaş", "friend", 11),
        w("同学", "tóngxué", listOf(2, 2), "sınıf arkadaşı", "classmate", 11),
        w("喜欢", "xǐhuan", listOf(3, 5), "sevmek / hoşlanmak", "to like", 11),
        w("看", "kàn", listOf(4), "bakmak / okumak", "to watch / read", 11),
        w("书", "shū", listOf(1), "kitap", "book", 11),
        w("电影", "diànyǐng", listOf(4, 3), "film", "movie", 11),
        w("听", "tīng", listOf(1), "dinlemek", "to listen", 11),
        w("说", "shuō", listOf(1), "konuşmak / söylemek", "to speak", 11),
        w("读", "dú", listOf(2), "sesli okumak", "to read", 11),
        w("写", "xiě", listOf(3), "yazmak", "to write", 11),
        w("会", "huì", listOf(4), "bilmek (yetenek)", "can / know how", 11),
        w("学习", "xuéxí", listOf(2, 2), "öğrenmek / çalışmak", "to study", 11),
        w("汉语", "Hànyǔ", listOf(4, 3), "Çince", "Chinese language", 11),

        // Unit 12: Feelings, Health & Phone (12)
        w("喂", "wèi", listOf(4), "alo (telefon)", "hello (on phone)", 12),
        w("打电话", "dǎ diànhuà", listOf(3, 4, 4), "telefon etmek", "make a phone call", 12),
        w("电脑", "diànnǎo", listOf(4, 3), "bilgisayar", "computer", 12),
        w("忙", "máng", listOf(2), "meşgul", "busy", 12),
        w("累", "lèi", listOf(4), "yorgun", "tired", 12),
        w("医生", "yīshēng", listOf(1, 1), "doktor", "doctor", 12),
        w("有", "yǒu", listOf(3), "var / sahip olmak", "to have", 12),
        w("没有", "méiyǒu", listOf(2, 3), "yok / değil", "don't have", 12),
        w("能", "néng", listOf(2), "-ebilmek", "can / be able to", 12),
        w("漂亮", "piàoliang", listOf(4, 5), "güzel", "pretty", 12),
        w("爱", "ài", listOf(4), "sevmek / aşık olmak", "to love", 12),
        w("了", "le", listOf(5), "tamamlanma eki", "completed particle", 12)
    )

    private val lookupMap: Map<String, HskVocabItem> = words.associateBy { it.simplified }

    fun lookup(simplified: String): HskVocabItem? = lookupMap[simplified.trim()]

    fun wordsForUnit(unitNumber: Int): List<HskVocabItem> =
        words.filter { it.unitNumber == unitNumber }
}
