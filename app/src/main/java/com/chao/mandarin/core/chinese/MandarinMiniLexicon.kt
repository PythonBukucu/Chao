package com.chao.mandarin.core.chinese

import com.chao.mandarin.domain.model.ChineseSegment

data class LexiconEntry(
    val hanzi: String,
    val pinyin: String,
    val lexicalTones: List<Int>,
    val glossTr: String,
    val glossEn: String
)

/**
 * Lightweight pure-Kotlin Simplified Mandarin (简体) HSK 0–2 mini-lexicon used for
 * < 2 ms offline segmentation, Pinyin/tone lookup, and enriching LLM segments before
 * the full CC-CEDICT database arrives in Phase 3.
 */
object MandarinMiniLexicon {

    private fun e(
        hanzi: String,
        pinyin: String,
        tones: List<Int>,
        tr: String,
        en: String
    ) = hanzi to LexiconEntry(hanzi, pinyin, tones, tr, en)

    private val punctuationChars = setOf(
        '，', '。', '？', '！', '、', '；', '：', '“', '”', '‘', '’', '（', '）', '《', '》',
        ',', '.', '?', '!', ';', ':', '"', '\'', '(', ')', '—', '…', '·'
    )

    private val entries: Map<String, LexiconEntry> = mapOf(
        // Greetings & politeness
        e("你好", "nǐhǎo", listOf(3, 3), "merhaba", "hello"),
        e("您好", "nínhǎo", listOf(2, 3), "merhaba (kibar)", "hello (polite)"),
        e("早上好", "zǎoshang hǎo", listOf(3, 5, 3), "günaydın", "good morning"),
        e("晚上好", "wǎnshang hǎo", listOf(3, 5, 3), "iyi akşamlar", "good evening"),
        e("晚安", "wǎn'ān", listOf(3, 1), "iyi geceler", "good night"),
        e("再见", "zàijiàn", listOf(4, 4), "görüşürüz", "goodbye"),
        e("拜拜", "bàibai", listOf(4, 5), "bay bay", "bye-bye"),
        e("谢谢", "xièxie", listOf(4, 5), "teşekkürler", "thank you"),
        e("谢谢你", "xièxie nǐ", listOf(4, 5, 3), "sana teşekkür ederim", "thank you"),
        e("不客气", "bú kèqi", listOf(4, 4, 5), "rica ederim", "you're welcome"),
        e("不用谢", "búyòng xiè", listOf(4, 4, 4), "teşekküre gerek yok", "no need to thank"),
        e("对不起", "duìbuqǐ", listOf(4, 5, 3), "özür dilerim", "sorry"),
        e("没关系", "méiguānxi", listOf(2, 1, 5), "sorun değil", "it's okay"),
        e("不好意思", "bù hǎoyìsi", listOf(4, 3, 4, 5), "kusura bakma / affedersin", "excuse me / sorry"),
        e("请问", "qǐngwèn", listOf(3, 4), "affedersiniz, sorabilir miyim", "excuse me, may I ask"),
        e("请进", "qǐng jìn", listOf(3, 4), "buyurun girin", "please come in"),
        e("请坐", "qǐng zuò", listOf(3, 4), "buyurun oturun", "please sit down"),
        e("欢迎", "huānyíng", listOf(1, 2), "hoş geldiniz", "welcome"),
        e("慢走", "màn zǒu", listOf(4, 3), "güle güle", "take care / goodbye"),
        e("加油", "jiāyóu", listOf(1, 2), "devam et / başarılar", "keep it up / you got this"),
        e("太好了", "tài hǎo le", listOf(4, 3, 5), "harika", "great / awesome"),
        e("没问题", "méi wèntí", listOf(2, 4, 2), "sorun yok", "no problem"),
        e("麻烦", "máfan", listOf(2, 5), "zahmet vermek / zahmetli", "trouble / bother"),

        // Pronouns & people
        e("我", "wǒ", listOf(3), "ben", "I / me"),
        e("你", "nǐ", listOf(3), "sen", "you"),
        e("您", "nín", listOf(2), "siz (kibar)", "you (polite)"),
        e("他", "tā", listOf(1), "o (erkek)", "he / him"),
        e("她", "tā", listOf(1), "o (kadın)", "she / her"),
        e("它", "tā", listOf(1), "o (nesne/hayvan)", "it"),
        e("我们", "wǒmen", listOf(3, 5), "biz", "we / us"),
        e("你们", "nǐmen", listOf(3, 5), "siz", "you (plural)"),
        e("他们", "tāmen", listOf(1, 5), "onlar", "they"),
        e("大家", "dàjiā", listOf(4, 1), "herkes", "everyone"),
        e("自己", "zìjǐ", listOf(4, 3), "kendi", "self"),
        e("谁", "shéi", listOf(2), "kim", "who"),
        e("爸爸", "bàba", listOf(4, 5), "baba", "father"),
        e("妈妈", "māma", listOf(1, 5), "anne", "mother"),
        e("哥哥", "gēge", listOf(1, 5), "ağabey", "older brother"),
        e("姐姐", "jiějie", listOf(3, 5), "abla", "older sister"),
        e("弟弟", "dìdi", listOf(4, 5), "erkek kardeş", "younger brother"),
        e("妹妹", "mèimei", listOf(4, 5), "kız kardeş", "younger sister"),
        e("儿子", "érzi", listOf(2, 5), "oğul", "son"),
        e("女儿", "nǚ'ér", listOf(3, 2), "kız evlat", "daughter"),
        e("孩子", "háizi", listOf(2, 5), "çocuk", "child"),
        e("朋友", "péngyou", listOf(2, 5), "arkadaş", "friend"),
        e("同学", "tóngxué", listOf(2, 2), "sınıf arkadaşı", "classmate"),
        e("老师", "lǎoshī", listOf(3, 1), "öğretmen", "teacher"),
        e("学生", "xuésheng", listOf(2, 5), "öğrenci", "student"),
        e("医生", "yīshēng", listOf(1, 1), "doktor", "doctor"),
        e("工程师", "gōngchéngshī", listOf(1, 2, 1), "mühendis", "engineer"),
        e("服务员", "fúwùyuán", listOf(2, 4, 2), "garson", "waiter / server"),
        e("老板", "lǎobǎn", listOf(3, 3), "patron / dükkan sahibi", "boss / shop owner"),
        e("顾客", "gùkè", listOf(4, 4), "müşteri", "customer"),
        e("咖啡师", "kāfēishī", listOf(1, 1, 1), "barista", "barista"),
        e("司机", "sījī", listOf(1, 1), "şoför", "driver"),
        e("乘客", "chéngkè", listOf(2, 4), "yolcu", "passenger"),
        e("游客", "yóukè", listOf(2, 4), "turist", "tourist"),
        e("行人", "xíngrén", listOf(2, 2), "yaya", "pedestrian"),
        e("先生", "xiānsheng", listOf(1, 5), "bey / beyefendi", "Mr. / sir"),
        e("小姐", "xiǎojiě", listOf(3, 3), "hanım / hanımefendi", "Miss / lady"),
        e("人", "rén", listOf(2), "insan / kişi", "person"),
        e("名字", "míngzi", listOf(2, 5), "isim", "name"),
        e("丽丽", "Lìlì", listOf(4, 4), "Lili (isim)", "Lili (name)"),
        e("小明", "Xiǎomíng", listOf(3, 2), "Xiaoming (isim)", "Xiaoming (name)"),

        // Countries & languages
        e("中国", "Zhōngguó", listOf(1, 2), "Çin", "China"),
        e("中国人", "Zhōngguórén", listOf(1, 2, 2), "Çinli", "Chinese person"),
        e("美国", "Měiguó", listOf(3, 2), "ABD", "USA"),
        e("土耳其", "Tǔ'ěrqí", listOf(3, 3, 2), "Türkiye", "Turkey"),
        e("北京", "Běijīng", listOf(3, 1), "Pekin", "Beijing"),
        e("上海", "Shànghǎi", listOf(4, 3), "Şanghay", "Shanghai"),
        e("伊斯坦布尔", "Yīsītǎnbù'ěr", listOf(1, 1, 3, 4, 3), "İstanbul", "Istanbul"),
        e("汉语", "Hànyǔ", listOf(4, 3), "Çince", "Chinese language"),
        e("中文", "Zhōngwén", listOf(1, 2), "Çince", "Chinese"),
        e("英语", "Yīngyǔ", listOf(1, 3), "İngilizce", "English"),
        e("土耳其语", "Tǔ'ěrqíyǔ", listOf(3, 3, 2, 3), "Türkçe", "Turkish"),
        e("国", "guó", listOf(2), "ülke", "country"),

        // Travel, directions & tickets (screenshots #5 & #6)
        e("问路", "wènlù", listOf(4, 4), "yol sormak", "ask for directions"),
        e("火车票", "huǒchēpiào", listOf(3, 1, 4), "tren bileti", "train ticket"),
        e("火车站", "huǒchēzhàn", listOf(3, 1, 4), "tren istasyonu", "train station"),
        e("火车", "huǒchē", listOf(3, 1), "tren", "train"),
        e("地铁站", "dìtiězhàn", listOf(4, 3, 4), "metro istasyonu", "subway station"),
        e("地铁", "dìtiě", listOf(4, 3), "metro", "subway"),
        e("公交车", "gōngjiāochē", listOf(1, 1, 1), "otobüs", "bus"),
        e("出租车", "chūzūchē", listOf(1, 1, 1), "taksi", "taxi"),
        e("打车", "dǎchē", listOf(3, 1), "taksi tutmak", "take a taxi"),
        e("飞机", "fēijī", listOf(1, 1), "uçak", "airplane"),
        e("机场", "jīchǎng", listOf(1, 3), "havalimanı", "airport"),
        e("酒店", "jiǔdiàn", listOf(3, 4), "otel", "hotel"),
        e("饭店", "fàndiàn", listOf(4, 4), "restoran / otel", "restaurant / hotel"),
        e("医院", "yīyuàn", listOf(1, 4), "hastane", "hospital"),
        e("学校", "xuéxiào", listOf(2, 4), "okul", "school"),
        e("商店", "shāngdiàn", listOf(1, 4), "mağaza", "shop / store"),
        e("超市", "chāoshì", listOf(1, 4), "süpermarket", "supermarket"),
        e("银行", "yínháng", listOf(2, 2), "banka", "bank"),
        e("厕所", "cèsuǒ", listOf(4, 3), "tuvalet", "restroom"),
        e("洗手间", "xǐshǒujiān", listOf(3, 3, 1), "lavabo (kibar)", "restroom (polite)"),
        e("公园", "gōngyuán", listOf(1, 2), "park", "park"),
        e("家", "jiā", listOf(1), "ev / aile", "home / family"),
        e("票", "piào", listOf(4), "bilet", "ticket"),
        e("车票", "chēpiào", listOf(1, 4), "taşıt bileti", "ticket"),
        e("路", "lù", listOf(4), "yol", "road / way"),
        e("街", "jiē", listOf(1), "cadde", "street"),
        e("这里", "zhèlǐ", listOf(4, 3), "burası", "here"),
        e("这儿", "zhèr", listOf(4), "burası", "here"),
        e("那里", "nàlǐ", listOf(4, 3), "orası", "there"),
        e("那儿", "nàr", listOf(4), "orası", "there"),
        e("哪里", "nǎlǐ", listOf(3, 3), "neresi", "where"),
        e("哪儿", "nǎr", listOf(3), "neresi", "where"),
        e("前面", "qiánmiàn", listOf(2, 4), "ön taraf", "front / ahead"),
        e("后面", "hòumiàn", listOf(4, 4), "arka taraf", "behind / back"),
        e("左边", "zuǒbiān", listOf(3, 1), "sol taraf", "left side"),
        e("右边", "yòubiān", listOf(4, 1), "sağ taraf", "right side"),
        e("旁边", "pángbiān", listOf(2, 1), "yan taraf", "beside / next to"),
        e("里面", "lǐmiàn", listOf(3, 4), "iç taraf", "inside"),
        e("外面", "wàimiàn", listOf(4, 4), "dış taraf", "outside"),
        e("附近", "fùjìn", listOf(4, 4), "yakınlarda", "nearby"),
        e("往左", "wǎng zuǒ", listOf(3, 3), "sola doğru", "to the left"),
        e("往右", "wǎng yòu", listOf(3, 4), "sağa doğru", "to the right"),
        e("一直走", "yìzhí zǒu", listOf(1, 2, 3), "dümdüz git", "go straight"),
        e("左转", "zuǒ zhuǎn", listOf(3, 3), "sola dön", "turn left"),
        e("右转", "yòu zhuǎn", listOf(4, 3), "sağa dön", "turn right"),
        e("直走", "zhí zǒu", listOf(2, 3), "düz git", "walk straight"),
        e("一直", "yìzhí", listOf(1, 2), "sürekli / dümdüz", "straight / continuously"),
        e("远", "yuǎn", listOf(3), "uzak", "far"),
        e("近", "jìn", listOf(4), "yakın", "near"),
        e("走路", "zǒulù", listOf(3, 4), "yürümek", "walk"),
        e("分钟", "fēnzhōng", listOf(1, 1), "dakika", "minute"),
        e("小时", "xiǎoshí", listOf(3, 2), "saat (süre)", "hour"),
        e("地方", "dìfang", listOf(4, 5), "yer", "place"),
        e("地址", "dìzhǐ", listOf(4, 3), "adres", "address"),
        e("到", "dào", listOf(4), "varmak / -e kadar", "to arrive / to"),
        e("到了", "dào le", listOf(4, 5), "geldik / vardık", "arrived"),
        e("走", "zǒu", listOf(3), "yürümek / gitmek", "walk / go"),
        e("坐", "zuò", listOf(4), "oturmak / binmek", "sit / take (transit)"),
        e("下车", "xiàchē", listOf(4, 1), "araçtan inmek", "get off"),
        e("上车", "shàngchē", listOf(4, 1), "araca binmek", "get on"),
        e("开", "kāi", listOf(1), "açmak / sürmek", "open / drive"),
        e("快", "kuài", listOf(4), "hızlı / yakında", "fast / soon"),
        e("慢", "màn", listOf(4), "yavaş", "slow"),

        // Café, food, drinks & shopping
        e("点咖啡", "diǎn kāfēi", listOf(3, 1, 1), "kahve sipariş etmek", "order coffee"),
        e("咖啡", "kāfēi", listOf(1, 1), "kahve", "coffee"),
        e("拿铁", "nátiě", listOf(2, 3), "latte", "latte"),
        e("美式", "měishì", listOf(3, 4), "americano", "americano"),
        e("茶", "chá", listOf(2), "çay", "tea"),
        e("绿茶", "lǜchá", listOf(4, 2), "yeşil çay", "green tea"),
        e("红茶", "hóngchá", listOf(2, 2), "siyah çay", "black tea"),
        e("水", "shuǐ", listOf(3), "su", "water"),
        e("牛奶", "niúnǎi", listOf(2, 3), "süt", "milk"),
        e("果汁", "guǒzhī", listOf(3, 1), "meyve suyu", "juice"),
        e("冰的", "bīng de", listOf(1, 5), "buzlu / soğuk", "iced"),
        e("热的", "rè de", listOf(4, 5), "sıcak", "hot"),
        e("冰", "bīng", listOf(1), "buz", "ice"),
        e("热", "rè", listOf(4), "sıcak", "hot"),
        e("冷", "lěng", listOf(3), "soğuk", "cold"),
        e("糖", "táng", listOf(2), "şeker", "sugar"),
        e("大杯", "dàbēi", listOf(4, 1), "büyük boy", "large cup"),
        e("中杯", "zhōngbēi", listOf(1, 1), "orta boy", "medium cup"),
        e("小杯", "xiǎobēi", listOf(3, 1), "küçük boy", "small cup"),
        e("一杯", "yìbēi", listOf(1, 1), "bir fincan/bardak", "one cup of"),
        e("杯", "bēi", listOf(1), "fincan / bardak", "cup / glass"),
        e("带走", "dàizǒu", listOf(4, 3), "al götür / paket", "take away"),
        e("在这里喝", "zài zhèlǐ hē", listOf(4, 4, 3, 1), "burada içmek", "drink here"),
        e("买水果", "mǎi shuǐguǒ", listOf(3, 3, 3), "meyve almak", "buy fruit"),
        e("水果", "shuǐguǒ", listOf(3, 3), "meyve", "fruit"),
        e("苹果", "píngguǒ", listOf(2, 3), "elma", "apple"),
        e("香蕉", "xiāngjiāo", listOf(1, 1), "muz", "banana"),
        e("西瓜", "xīguā", listOf(1, 1), "karpuz", "watermelon"),
        e("米饭", "mǐfàn", listOf(3, 4), "pilav", "rice"),
        e("面条", "miàntiáo", listOf(4, 2), "erişte", "noodles"),
        e("面包", "miànbāo", listOf(4, 1), "ekmek", "bread"),
        e("鸡蛋", "jīdàn", listOf(1, 4), "yumurta", "egg"),
        e("菜", "cài", listOf(4), "yemek / sebze", "dish / vegetable"),
        e("饭", "fàn", listOf(4), "yemek / pilav", "meal / rice"),
        e("好吃", "hǎochī", listOf(3, 1), "lezzetli", "delicious"),
        e("好喝", "hǎohē", listOf(3, 1), "içimi güzel", "tasty (drink)"),
        e("多少钱", "duōshao qián", listOf(1, 5, 2), "ne kadar?", "how much money?"),
        e("多少", "duōshao", listOf(1, 5), "ne kadar / kaç", "how much / how many"),
        e("钱", "qián", listOf(2), "para", "money"),
        e("块", "kuài", listOf(4), "yuan (günlük)", "yuan (spoken)"),
        e("元", "yuán", listOf(2), "yuan (resmî)", "yuan (formal)"),
        e("斤", "jīn", listOf(1), "yarım kilo (500 g)", "jin (500g)"),
        e("贵", "guì", listOf(4), "pahalı", "expensive"),
        e("太贵了", "tài guì le", listOf(4, 4, 5), "çok pahalı", "too expensive"),
        e("便宜", "piányi", listOf(2, 5), "ucuz", "cheap"),
        e("微信", "Wēixìn", listOf(1, 4), "WeChat", "WeChat"),
        e("支付宝", "Zhīfùbǎo", listOf(1, 4, 3), "Alipay", "Alipay"),
        e("现金", "xiànjīn", listOf(4, 1), "nakit", "cash"),
        e("买单", "mǎidān", listOf(3, 1), "hesap istemek", "ask for the bill"),

        // Time & dates
        e("今天", "jīntiān", listOf(1, 1), "bugün", "today"),
        e("明天", "míngtiān", listOf(2, 1), "yarın", "tomorrow"),
        e("昨天", "zuótiān", listOf(2, 1), "dün", "yesterday"),
        e("现在", "xiànzài", listOf(4, 4), "şimdi", "now"),
        e("时候", "shíhou", listOf(2, 5), "zaman / -dığında", "time / when"),
        e("早上", "zǎoshang", listOf(3, 5), "sabah", "morning"),
        e("上午", "shàngwǔ", listOf(4, 3), "öğleden önce", "late morning"),
        e("中午", "zhōngwǔ", listOf(1, 3), "öğlen", "noon"),
        e("下午", "xiàwǔ", listOf(4, 3), "öğleden sonra", "afternoon"),
        e("晚上", "wǎnshang", listOf(3, 5), "akşam", "evening / night"),
        e("点", "diǎn", listOf(3), "saat / sipariş etmek", "o'clock / order"),
        e("星期", "xīngqī", listOf(1, 1), "hafta", "week"),
        e("年", "nián", listOf(2), "yıl", "year"),
        e("月", "yuè", listOf(4), "ay", "month"),
        e("号", "hào", listOf(4), "gün (tarih) / numara", "date / number"),
        e("还没", "hái méi", listOf(2, 2), "henüz değil", "not yet"),
        e("还没买", "hái méi mǎi", listOf(2, 2, 3), "henüz almadım", "haven't bought yet"),
        e("已经", "yǐjīng", listOf(3, 1), "zaten / çoktan", "already"),
        e("马上", "mǎshàng", listOf(3, 4), "hemen", "right away"),
        e("先", "xiān", listOf(1), "önce", "first"),
        e("然后", "ránhòu", listOf(2, 4), "sonra", "then"),
        e("准备", "zhǔnbèi", listOf(3, 4), "hazırlanmak / planlamak", "prepare / plan to"),

        // Numbers & classifiers
        e("零", "líng", listOf(2), "sıfır", "zero"),
        e("一", "yī", listOf(1), "bir", "one"),
        e("二", "èr", listOf(4), "iki", "two"),
        e("两", "liǎng", listOf(3), "iki (miktar)", "two (with measure)"),
        e("三", "sān", listOf(1), "üç", "three"),
        e("四", "sì", listOf(4), "dört", "four"),
        e("五", "wǔ", listOf(3), "beş", "five"),
        e("六", "liù", listOf(4), "altı", "six"),
        e("七", "qī", listOf(1), "yedi", "seven"),
        e("八", "bā", listOf(1), "sekiz", "eight"),
        e("九", "jiǔ", listOf(3), "dokuz", "nine"),
        e("十", "shí", listOf(2), "on", "ten"),
        e("百", "bǎi", listOf(3), "yüz", "hundred"),
        e("个", "gè", listOf(4), "tane (genel sayaç)", "general measure word"),
        e("张", "zhāng", listOf(1), "düz nesne sayacı (bilet)", "sheet/ticket classifier"),
        e("瓶", "píng", listOf(2), "şişe", "bottle"),
        e("件", "jiàn", listOf(4), "kıyafet/olay sayacı", "piece/item classifier"),
        e("一些", "yìxiē", listOf(1, 1), "biraz / bazı", "some"),
        e("一点", "yìdiǎn", listOf(1, 3), "biraz", "a little"),
        e("什么", "shénme", listOf(2, 5), "ne", "what"),
        e("怎么", "zěnme", listOf(3, 5), "nasıl", "how"),
        e("为什么", "wèishénme", listOf(4, 2, 5), "neden", "why"),
        e("几", "jǐ", listOf(3), "kaç (az)", "how many / a few"),
        e("哪", "nǎ", listOf(3), "hangi", "which"),
        e("这", "zhè", listOf(4), "bu", "this"),
        e("那", "nà", listOf(4), "şu / o", "that"),
        e("这个", "zhège", listOf(4, 5), "bu (tane)", "this one"),
        e("那个", "nàge", listOf(4, 5), "şu (tane)", "that one"),

        // Core verbs, adjectives & particles
        e("是", "shì", listOf(4), "olmak", "to be"),
        e("不是", "búshì", listOf(4, 4), "değil", "is not"),
        e("有", "yǒu", listOf(3), "sahip olmak / var", "have / there is"),
        e("没有", "méiyǒu", listOf(2, 3), "yok / yapmadım", "don't have / didn't"),
        e("没", "méi", listOf(2), "değil (geçmiş/yok)", "not (have/past)"),
        e("不", "bù", listOf(4), "değil / olumsuz", "not"),
        e("叫", "jiào", listOf(4), "adı ... olmak", "be called"),
        e("想", "xiǎng", listOf(3), "istemek / düşünmek", "would like / think"),
        e("要", "yào", listOf(4), "istemek / lazım", "want / need"),
        e("去", "qù", listOf(4), "gitmek", "go"),
        e("来", "lái", listOf(2), "gelmek", "come"),
        e("回", "huí", listOf(2), "dönmek", "return"),
        e("在", "zài", listOf(4), "-de/-da olmak", "at / in"),
        e("买", "mǎi", listOf(3), "satın almak", "buy"),
        e("卖", "mài", listOf(4), "satmak", "sell"),
        e("吃", "chī", listOf(1), "yemek", "eat"),
        e("喝", "hē", listOf(1), "içmek", "drink"),
        e("看", "kàn", listOf(4), "bakmak / izlemek", "look / watch"),
        e("听", "tīng", listOf(1), "dinlemek", "listen"),
        e("说", "shuō", listOf(1), "söylemek / konuşmak", "speak / say"),
        e("说话", "shuōhuà", listOf(1, 4), "konuşmak", "talk"),
        e("读", "dú", listOf(2), "okumak", "read"),
        e("写", "xiě", listOf(3), "yazmak", "write"),
        e("学", "xué", listOf(2), "öğrenmek", "learn"),
        e("学习", "xuéxí", listOf(2, 2), "çalışmak / öğrenmek", "study"),
        e("工作", "gōngzuò", listOf(1, 4), "çalışmak / iş", "work / job"),
        e("认识", "rènshi", listOf(4, 5), "tanımak", "know / meet"),
        e("知道", "zhīdào", listOf(1, 4), "bilmek", "know (fact)"),
        e("明白", "míngbai", listOf(2, 5), "anlamak", "understand"),
        e("喜欢", "xǐhuan", listOf(3, 5), "sevmek / hoşlanmak", "like"),
        e("爱", "ài", listOf(4), "sevmek", "love"),
        e("可以", "kěyǐ", listOf(3, 3), "yapabilir / olur", "can / may"),
        e("能", "néng", listOf(2), "-ebilmek", "can / be able to"),
        e("会", "huì", listOf(4), "bilmek / -ecek", "know how / will"),
        e("帮", "bāng", listOf(1), "yardım etmek", "help"),
        e("帮忙", "bāngmáng", listOf(1, 2), "yardım etmek", "help out"),
        e("等", "děng", listOf(3), "beklemek", "wait"),
        e("找", "zhǎo", listOf(3), "aramak", "look for"),
        e("给", "gěi", listOf(3), "vermek", "give"),
        e("问", "wèn", listOf(4), "sormak", "ask"),
        e("住", "zhù", listOf(4), "yaşamak / kalmak", "live / stay"),
        e("玩", "wán", listOf(2), "oynamak / gezmek", "play / hang out"),
        e("睡觉", "shuìjiào", listOf(4, 4), "uyumak", "sleep"),
        e("起床", "qǐchuáng", listOf(3, 2), "uyanmak / kalkmak", "get up"),
        e("打电话", "dǎ diànhuà", listOf(3, 4, 4), "telefon etmek", "make a phone call"),
        e("好", "hǎo", listOf(3), "iyi", "good"),
        e("好的", "hǎo de", listOf(3, 5), "tamam", "okay / alright"),
        e("行", "xíng", listOf(2), "olur / tamam", "fine / works"),
        e("对", "duì", listOf(4), "doğru", "correct / right"),
        e("错", "cuò", listOf(4), "yanlış", "wrong"),
        e("大", "dà", listOf(4), "büyük", "big"),
        e("小", "xiǎo", listOf(3), "küçük", "small"),
        e("多", "duō", listOf(1), "çok", "many / much"),
        e("少", "shǎo", listOf(3), "az", "few / little"),
        e("高", "gāo", listOf(1), "yüksek / uzun", "tall / high"),
        e("新", "xīn", listOf(1), "yeni", "new"),
        e("老", "lǎo", listOf(3), "eski / yaşlı", "old"),
        e("忙", "máng", listOf(2), "meşgul", "busy"),
        e("累", "lèi", listOf(4), "yorgun", "tired"),
        e("饿", "è", listOf(4), "aç", "hungry"),
        e("渴", "kě", listOf(3), "susamış", "thirsty"),
        e("开心", "kāixīn", listOf(1, 1), "mutlu", "happy"),
        e("高兴", "gāoxìng", listOf(1, 4), "memnun / mutlu", "glad / happy"),
        e("漂亮", "piàoliang", listOf(4, 5), "güzel", "pretty"),
        e("很", "hěn", listOf(3), "çok", "very"),
        e("非常", "fēicháng", listOf(1, 2), "son derece", "extremely"),
        e("太", "tài", listOf(4), "fazla / aşırı", "too / very"),
        e("真", "zhēn", listOf(1), "gerçekten", "really"),
        e("也", "yě", listOf(3), "de / da", "also"),
        e("都", "dōu", listOf(1), "hepsi", "all / both"),
        e("还", "hái", listOf(2), "hâlâ / ayrıca", "still / also"),
        e("再", "zài", listOf(4), "tekrar / bir daha", "again"),
        e("和", "hé", listOf(2), "ve", "and"),
        e("跟", "gēn", listOf(1), "ile / takip etmek", "with / follow"),
        e("但是", "dànshì", listOf(4, 4), "ama", "but"),
        e("因为", "yīnwèi", listOf(1, 4), "çünkü", "because"),
        e("所以", "suǒyǐ", listOf(3, 3), "bu yüzden", "so / therefore"),
        e("如果", "rúguǒ", listOf(2, 3), "eğer", "if"),
        e("还是", "háishì", listOf(2, 4), "yoksa / hâlâ", "or (question) / still"),
        e("或者", "huòzhě", listOf(4, 3), "veya", "or"),
        e("请", "qǐng", listOf(3), "lütfen", "please"),
        e("吧", "ba", listOf(5), "öneri/rica eki", "suggestion particle"),
        e("吗", "ma", listOf(5), "soru eki (mi/mı)", "yes/no question particle"),
        e("呢", "ne", listOf(5), "ya sen? / sürüyor eki", "topic/ongoing particle"),
        e("啊", "a", listOf(5), "ünlem/vurgu eki", "emphasis particle"),
        e("了", "le", listOf(5), "tamamlanma/değişim eki", "completed/change particle"),
        e("的", "de", listOf(5), "iyelik/sıfat eki", "possessive/modifier particle"),
        e("得", "de", listOf(5), "durum eki", "complement particle"),
        e("地", "de", listOf(5), "zarf eki", "adverb particle"),
        e("过", "guo", listOf(5), "deneyim eki", "experience particle"),
        e("着", "zhe", listOf(5), "devamlılık eki", "continuous state particle"),
        e("就", "jiù", listOf(4), "hemen / işte", "then / right away"),
        e("才", "cái", listOf(2), "ancak / yeni", "only then / just"),
        e("只", "zhǐ", listOf(3), "sadece", "only"),
        e("最", "zuì", listOf(4), "en", "most"),
        e("比", "bǐ", listOf(3), "-den daha (karşılaştırma)", "than (comparison)"),
        e("从", "cóng", listOf(2), "-den itibaren", "from"),
        e("离", "lí", listOf(2), "-den uzaklık", "distance from"),
        e("自我介绍", "zìwǒ jièshào", listOf(4, 3, 4, 4), "kendini tanıtmak", "self-introduction"),
        e("介绍", "jièshào", listOf(4, 4), "tanıtmak", "introduce"),
        e("需要", "xūyào", listOf(1, 4), "ihtiyaç duymak", "need"),
        e("觉得", "juéde", listOf(2, 5), "hissetmek / düşünmek", "feel / think"),
        e("东西", "dōngxi", listOf(1, 5), "şey / eşya", "thing / stuff"),
        e("问题", "wèntí", listOf(4, 2), "soru / problem", "question / problem"),
        e("意思", "yìsi", listOf(4, 5), "anlam", "meaning"),
        e("手机", "shǒujī", listOf(3, 1), "cep telefonu", "mobile phone"),
        e("电脑", "diànnǎo", listOf(4, 3), "bilgisayar", "computer"),
        e("天气", "tiānqì", listOf(1, 4), "hava durumu", "weather"),
        e("下雨", "xiàyǔ", listOf(4, 3), "yağmur yağmak", "rain"),
        e("衣服", "yīfu", listOf(1, 5), "kıyafet", "clothes"),
        e("书", "shū", listOf(1), "kitap", "book"),
        e("杯子", "bēizi", listOf(1, 5), "bardak / fincan", "cup"),
        e("桌子", "zhuōzi", listOf(1, 5), "masa", "table"),
        e("椅子", "yǐzi", listOf(3, 5), "sandalye", "chair")
    )

    fun isPunctuation(ch: Char): Boolean = ch in punctuationChars

    fun lookup(hanzi: String): LexiconEntry? = entries[hanzi]

    fun segmentOffline(text: String): List<ChineseSegment> {
        val clean = text.trim()
        if (clean.isEmpty()) return emptyList()

        val result = mutableListOf<ChineseSegment>()
        var i = 0
        while (i < clean.length) {
            val ch = clean[i]
            if (ch.isWhitespace()) {
                i++
                continue
            }
            if (isPunctuation(ch)) {
                result.add(ChineseSegment(hanzi = ch.toString(), pinyin = "", isPunctuation = true))
                i++
                continue
            }

            var matched: LexiconEntry? = null
            var matchLen = 0
            val maxTry = minOf(4, clean.length - i)
            for (len in maxTry downTo 1) {
                val candidate = clean.substring(i, i + len)
                val entry = entries[candidate]
                if (entry != null) {
                    matched = entry
                    matchLen = len
                    break
                }
            }

            if (matched != null) {
                result.add(
                    ChineseSegment(
                        hanzi = matched.hanzi,
                        pinyin = matched.pinyin,
                        lexicalTones = matched.lexicalTones,
                        glossTr = matched.glossTr,
                        glossEn = matched.glossEn
                    )
                )
                i += matchLen
            } else {
                result.add(
                    ChineseSegment(
                        hanzi = ch.toString(),
                        pinyin = "",
                        lexicalTones = listOf(5)
                    )
                )
                i++
            }
        }
        return result
    }
}
