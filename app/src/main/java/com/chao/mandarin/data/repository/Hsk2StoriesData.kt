package com.chao.mandarin.data.repository

/**
 * 10 copyright-free HSK 2 graded reading books, 10 pages each (100 pages total):
 * 5 retold public-domain fables/legends + 5 original everyday Mandarin stories.
 */
object Hsk2StoriesData {
    val books: List<GradedBook> = listOf(
        GradedBook(
            id = "hsk2_b01",
            hskLevel = 2,
            titleHanzi = "小马过河",
            titlePinyin = "Xiǎo mǎ guò hé",
            titleTr = "Küçük Atın Nehri Geçmesi",
            titleEn = "The Little Horse Crosses the River",
            summaryTr = "Kendi başına deneyerek öğrenmenin önemini anlatan klasik masal.",
            summaryEn = "A classic fable about learning by trying things for yourself.",
            illustrationTheme = BookIllustrationTheme.RIVER_PONY,
            isPublicDomainFable = true,
            pages = listOf(
                RawBookPage(1, "有一匹小马和妈妈住在一起。", "Küçük bir at annesiyle birlikte yaşıyordu.", "A little horse lived together with his mother."),
                RawBookPage(2, "一天，妈妈请他送一袋米去对岸。", "Bir gün annesi ondan karşı kıyıya bir çuval pirinç götürmesini istedi.", "One day, his mother asked him to bring a bag of rice across the river."),
                RawBookPage(3, "小马高高兴兴地跑出去了。", "Küçük at neşeyle koşarak yola çıktı.", "The little horse happily trotted out."),
                RawBookPage(4, "一条小河挡住了他的路。", "Küçük bir nehir yolunu kesti.", "A small river blocked his path."),
                RawBookPage(5, "他不知道河水有多深。", "Nehrin suyunun ne kadar derin olduğunu bilmiyordu.", "He did not know how deep the river water was."),
                RawBookPage(6, "大牛说：水很浅，刚到我的腿。", "Büyük öküz dedi ki: Su çok sığ, ancak bacağıma geliyor.", "The big ox said: The water is very shallow, only up to my legs."),
                RawBookPage(7, "小松鼠大声说：别过去！水太深了。", "Küçük sincap bağırdı: Geçme! Su çok derin.", "The little squirrel shouted: Do not cross! The water is too deep."),
                RawBookPage(8, "小马不明白，跑回家问妈妈。", "Küçük at anlamadı ve eve koşup annesine sordu.", "The little horse was confused and ran home to ask his mother."),
                RawBookPage(9, "妈妈笑着说：孩子，你自己去试一试。", "Annesi gülümseyerek dedi ki: Yavrum, kendin gidip bir dene.", "His mother smiled and said: Child, go try it yourself."),
                RawBookPage(10, "小马走过河，发现水不深也不浅。", "Küçük at nehri geçti ve suyun ne derin ne sığ olduğunu gördü.", "The little horse crossed and found the water neither too deep nor too shallow.")
            )
        ),
        GradedBook(
            id = "hsk2_b02",
            hskLevel = 2,
            titleHanzi = "乌鸦喝水",
            titlePinyin = "Wūyā hē shuǐ",
            titleTr = "Karga ve Su Testisi",
            titleEn = "The Crow Drinks Water",
            summaryTr = "Susayan karganın akıl yürüterek suyu yükseltme hikâyesi.",
            summaryEn = "A public-domain fable about a clever crow solving a problem step by step.",
            illustrationTheme = BookIllustrationTheme.CROW_PITCHER,
            isPublicDomainFable = true,
            pages = listOf(
                RawBookPage(1, "夏天到了，天气非常热。", "Yaz geldi, hava çok sıcaktı.", "Summer arrived, and the weather was very hot."),
                RawBookPage(2, "一只乌鸦飞了很久，觉得很渴。", "Bir karga uzun süre uçtu ve çok susadı.", "A crow flew for a long time and felt very thirsty."),
                RawBookPage(3, "他到处找水喝。", "İçmek için her yerde su aradı.", "He looked everywhere for water to drink."),
                RawBookPage(4, "突然，他看见地上有一个瓶子。", "Aniden yerde bir şişe gördü.", "Suddenly, he saw a bottle on the ground."),
                RawBookPage(5, "瓶子里有水，但是水不多。", "Şişede su vardı ama fazla değildi.", "There was water inside the bottle, but not very much."),
                RawBookPage(6, "瓶口很小，乌鸦喝不到水。", "Şişenin ağzı küçüktü, karga suya ulaşamıyordu.", "The bottle neck was narrow, so the crow could not reach the water."),
                RawBookPage(7, "他看见旁边有很多小石头。", "Yanında birçok küçük taş gördü.", "He noticed many small pebbles nearby."),
                RawBookPage(8, "乌鸦把小石头一颗一颗放进瓶子。", "Karga küçük taşları tek tek şişenin içine bıraktı.", "The crow dropped the pebbles into the bottle one by one."),
                RawBookPage(9, "瓶子里的水慢慢升高了。", "Şişedeki su yavaşça yükseldi.", "The water inside the bottle slowly rose higher."),
                RawBookPage(10, "最后，乌鸦开心地喝到了水！", "Sonunda karga mutlulukla suyunu içti!", "At last, the crow happily drank the water!")
            )
        ),
        GradedBook(
            id = "hsk2_b03",
            hskLevel = 2,
            titleHanzi = "龟兔赛跑",
            titlePinyin = "Guītù sàipǎo",
            titleTr = "Kaplumbağa ile Tavşan",
            titleEn = "The Tortoise and the Hare",
            summaryTr = "Acele edip kibirlenmek yerine sabırla devam etmenin zaferi.",
            summaryEn = "A timeless fable showing that steady effort beats overconfidence.",
            illustrationTheme = BookIllustrationTheme.TORTOISE_HARE,
            isPublicDomainFable = true,
            pages = listOf(
                RawBookPage(1, "一只兔子总是觉得自己跑得最快。", "Bir tavşan her zaman en hızlı koşanın kendisi olduğunu sanıyordu.", "A hare always thought he was the fastest runner."),
                RawBookPage(2, "他笑话乌龟走得太慢。", "Kaplumbağanın çok yavaş yürümesiyle alay etti.", "He laughed at the tortoise for walking so slowly."),
                RawBookPage(3, "乌龟说：那我们比赛跑步吧！", "Kaplumbağa dedi ki: O zaman koşu yarışı yapalım!", "The tortoise said: Then let us have a running race!"),
                RawBookPage(4, "比赛开始了，兔子很快跑得很远。", "Yarış başladı, tavşan hemen çok uzağa koştu.", "The race began, and the hare quickly ran far ahead."),
                RawBookPage(5, "他回头看，看不见乌龟。", "Arkasına baktı ama kaplumbağayı göremedi.", "He looked back and could not see the tortoise."),
                RawBookPage(6, "兔子想：我先睡一会儿觉吧。", "Tavşan düşündü: Önce biraz uyuyayım.", "The hare thought: I will take a short nap first."),
                RawBookPage(7, "乌龟一直没有停，慢慢往前走。", "Kaplumbağa hiç durmadan yavaşça ileri yürüdü.", "The tortoise never stopped and walked slowly forward."),
                RawBookPage(8, "不久，乌龟走过了睡着的兔子。", "Kısa süre sonra kaplumbağa uyuyan tavşanı geçti.", "Soon, the tortoise walked right past the sleeping hare."),
                RawBookPage(9, "兔子醒来时，大吃一惊！", "Tavşan uyandığında çok şaşırdı!", "When the hare woke up, he was shocked!"),
                RawBookPage(10, "最后乌龟赢了，大家为他鼓掌。", "Sonunda kaplumbağa kazandı, herkes onu alkışladı.", "In the end the tortoise won, and everyone cheered for him.")
            )
        ),
        GradedBook(
            id = "hsk2_b04",
            hskLevel = 2,
            titleHanzi = "孔融让梨",
            titlePinyin = "Kǒng Róng ràng lí",
            titleTr = "Kong Rong'un Armut Paylaşması",
            titleEn = "Kong Rong Shares the Pears",
            summaryTr = "Saygı ve paylaşmayı anlatan sevilen geleneksel Çin hikâyesi.",
            summaryEn = "A beloved traditional Chinese story about kindness and sharing.",
            illustrationTheme = BookIllustrationTheme.SHARING_PEARS,
            isPublicDomainFable = true,
            pages = listOf(
                RawBookPage(1, "很久以前，有一个孩子叫孔融。", "Çok uzun zaman önce Kong Rong adlı bir çocuk vardı.", "Long ago, there was a child named Kong Rong."),
                RawBookPage(2, "那一年，孔融只有四岁。", "O yıl Kong Rong sadece dört yaşındaydı.", "That year, Kong Rong was only four years old."),
                RawBookPage(3, "一天，爸爸买了许多新鲜的梨。", "Bir gün babası birçok taze armut aldı.", "One day, his father bought many fresh pears."),
                RawBookPage(4, "他叫孩子们自己选一个。", "Çocuklardan kendileri için birer tane seçmelerini istedi.", "He asked the children to each pick one."),
                RawBookPage(5, "孔融先看了一下盘子里的梨。", "Kong Rong önce tabaktaki armutlara baktı.", "Kong Rong first looked at the pears on the plate."),
                RawBookPage(6, "他没有拿大的，拿了一个最小的。", "Büyüğünü almadı, en küçük olanı aldı.", "He did not take a big one; he chose the smallest."),
                RawBookPage(7, "爸爸很好奇，问他为什么。", "Babası meraklandı ve ona nedenini sordu.", "His father was curious and asked him why."),
                RawBookPage(8, "孔融说：我年纪小，应该吃小的。", "Kong Rong dedi ki: Ben küçüğüm, küçük olanı yemeliyim.", "Kong Rong said: I am young, so I should eat the small one."),
                RawBookPage(9, "大的梨应该留给哥哥和弟弟。", "Büyük armutları ağabeylerime ve kardeşime bırakmalıyım.", "The big pears should be saved for my older brothers."),
                RawBookPage(10, "大家听了，都夸孔融是个懂事的孩子。", "Herkes bunu duyunca Kong Rong'u ne kadar nazik diye övdü.", "Everyone heard this and praised Kong Rong for being so thoughtful.")
            )
        ),
        GradedBook(
            id = "hsk2_b05",
            hskLevel = 2,
            titleHanzi = "铁杵成针",
            titlePinyin = "Tiě chǔ chéng zhēn",
            titleTr = "Demir Çubuktan İğneye",
            titleEn = "Grinding Iron into a Needle",
            summaryTr = "Ünlü şair Li Bai'nin azim ve sabır dersi aldığı klasik efsane.",
            summaryEn = "A classic legend of perseverance about the young poet Li Bai.",
            illustrationTheme = BookIllustrationTheme.IRON_NEEDLE,
            isPublicDomainFable = true,
            pages = listOf(
                RawBookPage(1, "李白小的时候，不太喜欢读书。", "Li Bai küçükken ders çalışmayı pek sevmiyordu.", "When Li Bai was young, he did not like studying much."),
                RawBookPage(2, "有一天，他偷偷跑出教室去玩。", "Bir gün gizlice sınıftan çıkıp oynamaya gitti.", "One day, he quietly left the classroom to go play."),
                RawBookPage(3, "他走到一条小河旁边。", "Küçük bir nehrin kenarına kadar yürüdü.", "He walked to the bank of a small stream."),
                RawBookPage(4, "他看见一位老奶奶坐在石头上。", "Bir taşın üzerinde oturan yaşlı bir nine gördü.", "He saw an old grandmother sitting on a stone."),
                RawBookPage(5, "老奶奶正用力磨一根大铁棒。", "Yaşlı nine büyük bir demir çubuğu var gücüyle törpülüyordu.", "The old woman was rubbing a thick iron bar on a stone."),
                RawBookPage(6, "李白问：奶奶，您在做什么呢？", "Li Bai sordu: Nine, ne yapıyorsunuz?", "Li Bai asked: Grandmother, what are you doing?"),
                RawBookPage(7, "老奶奶说：我要把它磨成一根针。", "Yaşlı nine dedi ki: Bunu törpüleyip bir iğne yapacağım.", "The old woman said: I will grind it down into a sewing needle."),
                RawBookPage(8, "李白惊讶地说：这怎么可能呢？", "Li Bai şaşkınlıkla dedi ki: Bu nasıl mümkün olabilir?", "Li Bai asked in surprise: How is that possible?"),
                RawBookPage(9, "她说：只要每天坚持，就一定能成功。", "Nine dedi ki: Her gün sabredersen mutlaka başarırsın.", "She replied: As long as you keep going every day, you will succeed."),
                RawBookPage(10, "李白明白了，从此认真读书学习。", "Li Bai anladı ve o günden sonra azimle çalıştı.", "Li Bai understood and studied diligently from that day on.")
            )
        ),
        GradedBook(
            id = "hsk2_b06",
            hskLevel = 2,
            titleHanzi = "第一次坐高铁",
            titlePinyin = "Dì yī cì zuò gāotiě",
            titleTr = "İlk Hızlı Tren Yolculuğu",
            titleEn = "My First High-Speed Train Ride",
            summaryTr = "Şanghay'dan Hangzhou'ya hızlı trenle konforlu bir gün.",
            summaryEn = "Taking a fast, smooth train ride from Shanghai to Hangzhou.",
            illustrationTheme = BookIllustrationTheme.HIGH_SPEED_RAIL,
            pages = listOf(
                RawBookPage(1, "这个周末，我第一次坐高铁去杭州。", "Bu hafta sonu ilk kez hızlı trenle Hangzhou'ya gidiyorum.", "This weekend, I take a high-speed train to Hangzhou for the first time."),
                RawBookPage(2, "早上八点，我到火车站进站。", "Sabah saat sekizde tren garına giriyorum.", "At eight in the morning, I enter the train station."),
                RawBookPage(3, "车站很大，也很干净明亮。", "İstasyon çok büyük, temiz ve aydınlık.", "The station is very large, clean, and bright."),
                RawBookPage(4, "我在网上买了靠窗的座位。", "İnternetten pencere kenarı bir koltuk aldım.", "I bought a window seat online."),
                RawBookPage(5, "高铁开得非常快，也很安静。", "Hızlı tren çok süratli ve oldukça sessiz gidiyor.", "The high-speed train runs very fast and quietly."),
                RawBookPage(6, "从窗户看出去，风景真美。", "Pencereden dışarı bakınca manzara çok güzel.", "Looking out the window, the scenery is lovely."),
                RawBookPage(7, "不到一个小时，火车就到了。", "Bir saatten kısa sürede tren vardı.", "In less than an hour, the train arrives."),
                RawBookPage(8, "我和朋友一起去西湖散步。", "Arkadaşımla birlikte Batı Gölü'nde yürüyüşe çıkıyoruz.", "My friend and I take a walk around West Lake."),
                RawBookPage(9, "中午我们在湖边吃当地的菜。", "Öğleyin göl kenarında yerel yemekler yiyoruz.", "At noon, we eat local dishes by the lake."),
                RawBookPage(10, "坐高铁旅游真是太方便了！", "Hızlı trenle seyahat etmek gerçekten çok pratik!", "Traveling by high-speed train is truly convenient!")
            )
        ),
        GradedBook(
            id = "hsk2_b07",
            hskLevel = 2,
            titleHanzi = "公园里的太极拳",
            titlePinyin = "Gōngyuán lǐ de tàijíquán",
            titleTr = "Parkta Taiji",
            titleEn = "Tai Chi in the Park",
            summaryTr = "Sabah erken parkta yaşlılardan yavaş ve dengeli Taiji öğrenmek.",
            summaryEn = "Joining morning Tai Chi learners in a quiet Chinese park.",
            illustrationTheme = BookIllustrationTheme.TAIJI_PARK,
            pages = listOf(
                RawBookPage(1, "每天早上六点半，公园里已经很热闹。", "Her sabah altı buçukta park şimdiden çok canlıdır.", "Every morning at six thirty, the park is already lively."),
                RawBookPage(2, "我早早起床，穿好运动鞋出门。", "Erken kalkıp spor ayakkabılarımı giyip dışarı çıkıyorum.", "I wake up early, put on sneakers, and head out."),
                RawBookPage(3, "树下面有很多人在打太极拳。", "Ağaçların altında birçok kişi Taiji yapıyor.", "Under the trees, many people are practicing Tai Chi."),
                RawBookPage(4, "他们的动作很慢，也很美。", "Hareketleri çok yavaş ve çok zarif.", "Their movements are very slow and graceful."),
                RawBookPage(5, "一位爷爷笑着叫我一起练。", "Bir dede gülümseyerek beni de katılmaya çağırıyor.", "A grandfather smiles and invites me to practice together."),
                RawBookPage(6, "他教我怎么放松身体和呼吸。", "Bana vücudu rahatlatmayı ve nefes almayı öğretiyor.", "He teaches me how to relax my body and breathe."),
                RawBookPage(7, "刚开始我觉得有点儿不习惯。", "Başta biraz alışamadığımı hissediyorum.", "At first, it feels a little unfamiliar to me."),
                RawBookPage(8, "练了一会儿以后，身体慢慢热起来。", "Bir süre çalıştıktan sonra vücudum yavaşça ısınıyor.", "After practicing a while, my body gradually warms up."),
                RawBookPage(9, "结束后，我觉得精神好极了。", "Bitince kendimi son derece dinç hissediyorum.", "When we finish, I feel wonderfully refreshed."),
                RawBookPage(10, "我决定以后每个星期都来练习。", "Bundan sonra her hafta buraya gelip çalışmaya karar verdim.", "I decide to come practice every week from now on.")
            )
        ),
        GradedBook(
            id = "hsk2_b08",
            hskLevel = 2,
            titleHanzi = "丢失的红自行车",
            titlePinyin = "Diūshī de hóng zìxíngchē",
            titleTr = "Kayıp Kırmızı Bisiklet",
            titleEn = "The Missing Red Bicycle",
            summaryTr = "Mağaza önünde kaybolan kırmızı bisikleti komşularla aramak.",
            summaryEn = "Searching for a missing red bicycle with help from a kind neighbor.",
            illustrationTheme = BookIllustrationTheme.RED_BICYCLE,
            pages = listOf(
                RawBookPage(1, "我有一辆很喜欢的红色自行车。", "Çok sevdiğim kırmızı bir bisikletim var.", "I have a red bicycle that I like very much."),
                RawBookPage(2, "昨天傍晚，我骑车去买牛奶。", "Dün akşamüstü süt almak için bisikletle gittim.", "Yesterday evening, I rode my bike to buy milk."),
                RawBookPage(3, "从商店出来后，车不见了！", "Dükkândan çıkınca bisiklet yerinde yoktu!", "When I came out of the store, the bike was gone!"),
                RawBookPage(4, "我非常着急，到处找它。", "Çok telaşlandım ve her yerde onu aradım.", "I became very worried and looked everywhere for it."),
                RawBookPage(5, "邻居阿姨看见我脸色不好。", "Komşu teyze yüzümün solduğunu fark etti.", "A kind neighbor saw how worried I looked."),
                RawBookPage(6, "她问我：你是不是在找什么东西？", "Bana sordu: Bir şey mi arıyorsun?", "She asked me: Are you looking for something?"),
                RawBookPage(7, "我告诉她我的红自行车不见了。", "Ona kırmızı bisikletimin kaybolduğunu anlattım.", "I told her my red bicycle was missing."),
                RawBookPage(8, "阿姨笑着指着街角说：在那儿呢！", "Teyze gülerek köşeyi işaret etti: İşte orada!", "She smiled and pointed to the corner: It is right over there!"),
                RawBookPage(9, "原来我刚才停在另一边了。", "Meğer az önce diğer tarafa park etmişim.", "It turned out I had parked it on the other side."),
                RawBookPage(10, "我脸红了，笑着向阿姨说谢谢。", "Yüzüm kızardı, gülerek teyzeye teşekkür ettim.", "I blushed, smiled, and thanked her warmly.")
            )
        ),
        GradedBook(
            id = "hsk2_b09",
            hskLevel = 2,
            titleHanzi = "周末去爬山",
            titlePinyin = "Zhōumò qù páshān",
            titleTr = "Hafta Sonu Dağa Tırmanış",
            titleEn = "Weekend Mountain Hike",
            summaryTr = "Arkadaşlarla sabah yürüyüşü, zirvede manzara ve sıcak çay.",
            summaryEn = "Hiking up a mountain with friends for a view and warm tea.",
            illustrationTheme = BookIllustrationTheme.MOUNTAIN_HIKE,
            pages = listOf(
                RawBookPage(1, "星期天早上，我和三个朋友去爬山。", "Pazar sabahı üç arkadaşımla dağa tırmanmaya gidiyoruz.", "On Sunday morning, I go hiking with three friends."),
                RawBookPage(2, "我们带了水、水果和面包。", "Yanımıza su, meyve ve ekmek aldık.", "We brought water, fruit, and bread."),
                RawBookPage(3, "山脚下的空气非常新鲜。", "Dağın eteğindeki hava çok taze.", "The air at the foot of the mountain is very fresh."),
                RawBookPage(4, "开始爬山时，大家说笑个不停。", "Tırmanmaya başlarken herkes durmadan gülüp sohbet etti.", "When we started climbing, everyone laughed and chatted non-stop."),
                RawBookPage(5, "走了一个小时，我觉得有点儿累。", "Bir saat yürüdükten sonra biraz yoruldum.", "After walking for an hour, I felt a bit tired."),
                RawBookPage(6, "朋友鼓励我：加油，快到山顶了！", "Arkadaşım cesaret verdi: Gayret, zirveye az kaldı!", "My friend encouraged me: Keep going, we are almost at the top!"),
                RawBookPage(7, "我们终于爬到了山顶。", "Sonunda dağın zirvesine tırmandık.", "We finally climbed to the mountain peak."),
                RawBookPage(8, "从上面往下看，城市特别小。", "Yukarıdan aşağı bakınca şehir çok küçük görünüyor.", "Looking down from above, the city looks tiny."),
                RawBookPage(9, "我们坐在石头上吃东西休息。", "Taşların üzerine oturup bir şeyler yedik ve dinlendik.", "We sat on rocks to eat and take a rest."),
                RawBookPage(10, "虽然累，但是这次爬山真难忘。", "Yorucu olsa da bu tırmanış gerçekten unutulmazdı.", "Although tiring, this hike was truly unforgettable.")
            )
        ),
        GradedBook(
            id = "hsk2_b10",
            hskLevel = 2,
            titleHanzi = "除夕夜的饺子",
            titlePinyin = "Chúxīyè de jiǎozi",
            titleTr = "Yılbaşı Gecesi Mantıları",
            titleEn = "Dumplings on New Year's Eve",
            summaryTr = "Çin Yeni Yılı arifesinde ailece mantı açmak ve yeni yılı kutlamak.",
            summaryEn = "Making dumplings together with family on Lunar New Year's Eve.",
            illustrationTheme = BookIllustrationTheme.DUMPLING_EVE,
            pages = listOf(
                RawBookPage(1, "今天是除夕，中国新年马上就到了。", "Bugün Yılbaşı arifesi, Çin Yeni Yılı neredeyse geldi.", "Today is New Year's Eve; Chinese New Year is almost here."),
                RawBookPage(2, "门口挂着红红的灯笼。", "Kapının önünde kıpkırmızı fenerler asılı.", "Bright red lanterns hang by the front door."),
                RawBookPage(3, "全家人回到老家聚在一起。", "Tüm aile memlekette bir araya geldi.", "The whole family returned home to gather together."),
                RawBookPage(4, "下午，我们围着桌子包饺子。", "Öğleden sonra masanın etrafında toplanıp mantı yapıyoruz.", "In the afternoon, we gather around the table to wrap dumplings."),
                RawBookPage(5, "奶奶包的饺子又快又好看。", "Büyükannenin sardığı mantılar hem hızlı hem çok düzgün.", "Grandma wraps dumplings both quickly and neatly."),
                RawBookPage(6, "我包的饺子不太漂亮，但是很有趣。", "Benim sardıklarım pek düzgün değil ama çok eğlenceli.", "Mine are not very pretty, yet making them is so fun."),
                RawBookPage(7, "妈妈说：谁吃到硬币，今年好运！", "Annem diyor ki: Bozuk para kime çıkarsa bu yıl şanslı olacak!", "Mom says: Whoever gets the coin will have good luck this year!"),
                RawBookPage(8, "热腾腾的饺子上桌了。", "Sıcak dumanı tüten mantılar sofraya geldi.", "Steaming hot dumplings arrive on the table."),
                RawBookPage(9, "我们互相祝贺新年快乐。", "Birbirimizin yeni yılını kutluyoruz.", "We wish each other a very happy new year."),
                RawBookPage(10, "外面烟花亮起来，家里非常温暖。", "Dışarıda havai fişekler parlarken ev çok sıcacık.", "Outside fireworks light up the sky, and inside feels warm and bright.")
            )
        )
    )
}
