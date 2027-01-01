package com.chao.mandarin.data.repository

import com.chao.mandarin.core.chinese.MandarinMiniLexicon
import com.chao.mandarin.domain.model.AppLanguage
import com.chao.mandarin.domain.model.ChineseSegment
import com.chao.mandarin.domain.model.ReplySuggestion
import com.chao.mandarin.domain.model.RolePlayScenarioConfig
import com.chao.mandarin.domain.model.ScenarioTask
import com.chao.mandarin.domain.model.VoiceGender
import kotlinx.serialization.Serializable
import javax.inject.Inject
import javax.inject.Singleton

data class RolePlayPreset(
    val id: String,
    val scene: String,
    val sceneTitleTr: String,
    val sceneTitleEn: String,
    val userRole: String,
    val userRoleHintTr: String,
    val userRoleHintEn: String,
    val aiRole: String,
    val aiRoleHintTr: String,
    val aiRoleHintEn: String,
    val defaultVoiceGender: VoiceGender,
    val hskLevel: Int,
    val tasks: List<ScenarioTask>,
    val openingHanzi: String,
    val openingTranslationTr: String,
    val openingTranslationEn: String,
    val starterSuggestions: List<ReplySuggestion>
) {
    fun sceneTitle(language: AppLanguage): String =
        if (language == AppLanguage.TURKISH) sceneTitleTr else sceneTitleEn

    fun userRoleHint(language: AppLanguage): String =
        if (language == AppLanguage.TURKISH) userRoleHintTr else userRoleHintEn

    fun aiRoleHint(language: AppLanguage): String =
        if (language == AppLanguage.TURKISH) aiRoleHintTr else aiRoleHintEn

    val openingSegments: List<ChineseSegment>
        get() = MandarinMiniLexicon.segmentOffline(openingHanzi)
}

@Serializable
data class RolePlaySessionStateJson(
    val config: RolePlayScenarioConfig,
    val tasks: List<ScenarioTask> = emptyList(),
    val latestSuggestions: List<ReplySuggestion> = emptyList()
)

@Singleton
class RolePlayScenarioRepository @Inject constructor() {

    private fun sug(id: String, hanzi: String, tr: String, en: String) = ReplySuggestion(
        id = id,
        hanzi = hanzi,
        segments = MandarinMiniLexicon.segmentOffline(hanzi),
        translationTr = tr,
        translationEn = en
    )

    val presets: List<RolePlayPreset> = listOf(
        // Matches CHAO screenshot #6
        RolePlayPreset(
            id = "ask_directions",
            scene = "问路",
            sceneTitleTr = "Yol Sorma",
            sceneTitleEn = "Ask for Directions",
            userRole = "游客",
            userRoleHintTr = "Turist",
            userRoleHintEn = "Tourist",
            aiRole = "行人",
            aiRoleHintTr = "Yaya",
            aiRoleHintEn = "Pedestrian",
            defaultVoiceGender = VoiceGender.MALE,
            hskLevel = 1,
            tasks = listOf(
                ScenarioTask("dir_1", "Nazikçe soru sor (请问)", "Ask politely with 请问"),
                ScenarioTask("dir_2", "Metro/istasyon yolunu öğren", "Find out how to get to the station"),
                ScenarioTask("dir_3", "Teşekkür et", "Thank the pedestrian")
            ),
            openingHanzi = "你好！请问你要去哪儿？",
            openingTranslationTr = "Merhaba! Affedersiniz, nereye gitmek istiyorsunuz?",
            openingTranslationEn = "Hello! Excuse me, where are you trying to go?",
            starterSuggestions = listOf(
                sug("dir_s1", "请问，地铁站在哪儿？", "Affedersiniz, metro istasyonu nerede?", "Excuse me, where is the subway station?"),
                sug("dir_s2", "火车站远吗？", "Tren istasyonu uzak mı?", "Is the train station far?"),
                sug("dir_s3", "去酒店怎么走？", "Otele nasıl gidilir?", "How do I get to the hotel?")
            )
        ),
        // Matches CHAO screenshot #5
        RolePlayPreset(
            id = "train_ticket",
            scene = "买火车票",
            sceneTitleTr = "Tren Bileti",
            sceneTitleEn = "Train Ticket",
            userRole = "乘客",
            userRoleHintTr = "Yolcu",
            userRoleHintEn = "Passenger",
            aiRole = "朋友",
            aiRoleHintTr = "Arkadaş",
            aiRoleHintEn = "Friend",
            defaultVoiceGender = VoiceGender.FEMALE,
            hskLevel = 1,
            tasks = listOf(
                ScenarioTask("tr_1", "Bilet alıp almadığını söyle", "Say whether you bought the ticket"),
                ScenarioTask("tr_2", "Gideceğin şehri veya zamanı söyle", "Mention the destination or time"),
                ScenarioTask("tr_3", "Bilet fiyatını veya planı sor", "Ask about ticket price or plans")
            ),
            openingHanzi = "火车票买了吗？",
            openingTranslationTr = "Tren biletini aldın mı?",
            openingTranslationEn = "Have you bought the train ticket?",
            starterSuggestions = listOf(
                sug("tr_s1", "还没买呢。", "Henüz almadım.", "I haven't bought it yet."),
                sug("tr_s2", "买了，明天的票。", "Aldım, yarının bileti.", "Yes, I bought tomorrow's ticket."),
                sug("tr_s3", "一张票多少钱？", "Bir bilet ne kadar?", "How much is one ticket?")
            )
        ),
        RolePlayPreset(
            id = "order_coffee",
            scene = "点咖啡",
            sceneTitleTr = "Kahve Siparişi",
            sceneTitleEn = "Order Coffee",
            userRole = "顾客",
            userRoleHintTr = "Müşteri",
            userRoleHintEn = "Customer",
            aiRole = "咖啡师",
            aiRoleHintTr = "Barista",
            aiRoleHintEn = "Barista",
            defaultVoiceGender = VoiceGender.FEMALE,
            hskLevel = 1,
            tasks = listOf(
                ScenarioTask("cf_1", "Bir içecek sipariş et", "Order a drink"),
                ScenarioTask("cf_2", "Sıcak/buzlu veya boy belirt", "Specify hot/iced or size"),
                ScenarioTask("cf_3", "Burada mı paket mi söyle", "Say here or takeaway")
            ),
            openingHanzi = "你好！想喝什么？",
            openingTranslationTr = "Merhaba! Ne içmek istersiniz?",
            openingTranslationEn = "Hello! What would you like to drink?",
            starterSuggestions = listOf(
                sug("cf_s1", "我要一杯冰的拿铁。", "Bir buzlu latte istiyorum.", "I want an iced latte."),
                sug("cf_s2", "我想喝热茶。", "Sıcak çay içmek istiyorum.", "I'd like hot tea."),
                sug("cf_s3", "大杯多少钱？", "Büyük boy ne kadar?", "How much is a large?")
            )
        ),
        RolePlayPreset(
            id = "first_meeting",
            scene = "自我介绍",
            sceneTitleTr = "Tanışma",
            sceneTitleEn = "First Meeting",
            userRole = "新同学",
            userRoleHintTr = "Yeni Öğrenci",
            userRoleHintEn = "New Classmate",
            aiRole = "中国朋友",
            aiRoleHintTr = "Çinli Arkadaş",
            aiRoleHintEn = "Chinese Friend",
            defaultVoiceGender = VoiceGender.FEMALE,
            hskLevel = 1,
            tasks = listOf(
                ScenarioTask("fm_1", "Adını söyle (我叫…)", "Say your name with 我叫…"),
                ScenarioTask("fm_2", "Nereli olduğunu söyle", "Say where you're from"),
                ScenarioTask("fm_3", "Tanıştığına memnun olduğunu söyle", "Say nice to meet you")
            ),
            openingHanzi = "你好！你叫什么名字？",
            openingTranslationTr = "Merhaba! Adın ne?",
            openingTranslationEn = "Hello! What's your name?",
            starterSuggestions = listOf(
                sug("fm_s1", "你好，我是土耳其人。", "Merhaba, ben Türkiyeliyim.", "Hello, I'm Turkish."),
                sug("fm_s2", "很高兴认识你！", "Tanıştığımıza çok memnun oldum!", "Nice to meet you!"),
                sug("fm_s3", "你呢？你叫什么名字？", "Ya sen? Senin adın ne?", "And you? What's your name?")
            )
        ),
        RolePlayPreset(
            id = "buy_fruit",
            scene = "买水果",
            sceneTitleTr = "Meyve Almak",
            sceneTitleEn = "Buy Fruit",
            userRole = "顾客",
            userRoleHintTr = "Müşteri",
            userRoleHintEn = "Customer",
            aiRole = "老板",
            aiRoleHintTr = "Dükkan Sahibi",
            aiRoleHintEn = "Shop Owner",
            defaultVoiceGender = VoiceGender.MALE,
            hskLevel = 1,
            tasks = listOf(
                ScenarioTask("bf_1", "Bir meyvenin fiyatını sor", "Ask the price of a fruit"),
                ScenarioTask("bf_2", "İstediğin miktarı söyle", "Say how much you want"),
                ScenarioTask("bf_3", "Ödeme yöntemini sor/söyle", "Mention payment method")
            ),
            openingHanzi = "你好！想买什么水果？",
            openingTranslationTr = "Merhaba! Hangi meyveden almak istersin?",
            openingTranslationEn = "Hello! What fruit would you like to buy?",
            starterSuggestions = listOf(
                sug("bf_s1", "苹果多少钱一斤？", "Elmanın yarım kilosu ne kadar?", "How much is a jin of apples?"),
                sug("bf_s2", "我要买香蕉。", "Muz almak istiyorum.", "I want to buy bananas."),
                sug("bf_s3", "可以微信支付吗？", "WeChat ile ödeyebilir miyim?", "Can I pay with WeChat?")
            )
        ),
        RolePlayPreset(
            id = "take_taxi",
            scene = "打车去酒店",
            sceneTitleTr = "Taksiyle Otele",
            sceneTitleEn = "Taxi to Hotel",
            userRole = "乘客",
            userRoleHintTr = "Yolcu",
            userRoleHintEn = "Passenger",
            aiRole = "司机",
            aiRoleHintTr = "Şoför",
            aiRoleHintEn = "Driver",
            defaultVoiceGender = VoiceGender.MALE,
            hskLevel = 1,
            tasks = listOf(
                ScenarioTask("tx_1", "Gideceğin yeri söyle", "Tell the driver your destination"),
                ScenarioTask("tx_2", "Ne kadar süreceğini veya uzaklığını sor", "Ask how far or how long"),
                ScenarioTask("tx_3", "Teşekkür edip in", "Thank the driver")
            ),
            openingHanzi = "你好！请问去哪儿？",
            openingTranslationTr = "Merhaba! Nereye gidiyoruz?",
            openingTranslationEn = "Hello! Where are we headed?",
            starterSuggestions = listOf(
                sug("tx_s1", "去北京酒店，谢谢。", "Pekin Oteli'ne lütfen, teşekkürler.", "To Beijing Hotel, thank you."),
                sug("tx_s2", "到机场远吗？", "Havalimanına uzak mı?", "Is it far to the airport?"),
                sug("tx_s3", "到了，谢谢司机！", "Geldik, teşekkürler şoför!", "We're here, thank you!")
            )
        )
    )

    fun defaultTasksForCustomTopic(): List<ScenarioTask> = listOf(
        ScenarioTask("custom_1", "Karşındakini selamla", "Greet your partner"),
        ScenarioTask("custom_2", "Konuyla ilgili bir soru sor", "Ask a question about the scene"),
        ScenarioTask("custom_3", "En az 3 Çince cümle kur", "Speak at least 3 Mandarin turns")
    )

    fun randomPreset(currentScene: String): RolePlayPreset {
        val candidates = presets.filter { it.scene != currentScene.trim() }
        return if (candidates.isNotEmpty()) candidates.random() else presets.first()
    }

    fun findMatchingPreset(scene: String, userRole: String, aiRole: String): RolePlayPreset? {
        val s = scene.trim()
        val u = userRole.trim()
        val a = aiRole.trim()
        return presets.firstOrNull { it.scene == s && it.userRole == u && it.aiRole == a }
    }

    fun findByScene(scene: String): RolePlayPreset? =
        presets.firstOrNull { it.scene == scene.trim() }
}
