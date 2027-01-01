package com.chao.mandarin.data.repository

/**
 * 10 original copyright-free HSK 1 graded reading books, 10 pages each (100 pages total).
 * All Mandarin text is Simplified Chinese (简体) written with beginner-friendly high-frequency structures.
 */
object Hsk1StoriesData {
    val books: List<GradedBook> = listOf(
        GradedBook(
            id = "hsk1_b01",
            hskLevel = 1,
            titleHanzi = "你好，新朋友",
            titlePinyin = "Nǐ hǎo, xīn péngyou",
            titleTr = "Merhaba, Yeni Arkadaş",
            titleEn = "Hello, New Friend",
            summaryTr = "İlk tanışma, isim sorma ve okulda yeni bir arkadaş edinme hikâyesi.",
            summaryEn = "A simple story about first greetings, names, and making a friend at school.",
            illustrationTheme = BookIllustrationTheme.FOX_GREETING,
            pages = listOf(
                RawBookPage(1, "你好！我叫小明。我是学生。", "Merhaba! Benim adım Xiaoming. Ben öğrenciyim.", "Hello! My name is Xiaoming. I am a student."),
                RawBookPage(2, "今天是星期一，我去学校。", "Bugün pazartesi, okula gidiyorum.", "Today is Monday, and I go to school."),
                RawBookPage(3, "我在学校看见一个新同学。", "Okulda yeni bir sınıf arkadaşı görüyorum.", "At school I see a new classmate."),
                RawBookPage(4, "她说：你好！我叫丽丽。", "O şöyle diyor: Merhaba! Benim adım Lili.", "She says: Hello! My name is Lili."),
                RawBookPage(5, "我问她：你是哪国人？", "Ona soruyorum: Sen hangi ülkedensin?", "I ask her: What country are you from?"),
                RawBookPage(6, "她说：我是土耳其人，我学中文。", "Diyor ki: Ben Türküm, Çince öğreniyorum.", "She says: I am Turkish, and I study Chinese."),
                RawBookPage(7, "我说：太好了！我也喜欢中文。", "Diyorum ki: Harika! Ben de Çinceyi seviyorum.", "I say: Great! I also like Chinese."),
                RawBookPage(8, "我们一起去喝水，一起说话。", "Birlikte su içmeye gidiyoruz, birlikte konuşuyoruz.", "We go drink water together and talk together."),
                RawBookPage(9, "丽丽说：认识你很高兴！", "Lili diyor ki: Tanıştığımıza çok memnun oldum!", "Lili says: Nice to meet you!"),
                RawBookPage(10, "现在我们是好朋友，再见！", "Artık iyi arkadaşız, görüşürüz!", "Now we are good friends. Goodbye!")
            )
        ),
        GradedBook(
            id = "hsk1_b02",
            hskLevel = 1,
            titleHanzi = "我的一家人",
            titlePinyin = "Wǒ de yì jiā rén",
            titleTr = "Benim Ailem",
            titleEn = "My Family",
            summaryTr = "Anne, baba ve kardeşle evde sıcak bir akşam yemeği.",
            summaryEn = "A warm dinner at home with mom, dad, and little sister.",
            illustrationTheme = BookIllustrationTheme.FAMILY_DINNER,
            pages = listOf(
                RawBookPage(1, "我家有四口人。", "Ailemde dört kişi var.", "There are four people in my family."),
                RawBookPage(2, "爸爸是老师，他喜欢看书。", "Babam öğretmen, kitap okumayı sever.", "My dad is a teacher; he likes reading books."),
                RawBookPage(3, "妈妈是医生，她在医院工作。", "Annem doktor, hastanede çalışıyor.", "My mom is a doctor; she works at a hospital."),
                RawBookPage(4, "我有一个妹妹，她今年六岁。", "Bir kız kardeşim var, bu yıl altı yaşında.", "I have a younger sister; she is six years old."),
                RawBookPage(5, "今天晚上，我们都在家。", "Bu akşam hepimiz evdeyiz.", "Tonight, we are all at home."),
                RawBookPage(6, "妈妈做米饭和热菜。", "Annem pilav ve sıcak yemek yapıyor.", "Mom makes rice and hot dishes."),
                RawBookPage(7, "爸爸说：饭好了，大家来吃！", "Babam diyor ki: Yemek hazır, herkes gelsin!", "Dad says: Dinner is ready, everyone come eat!"),
                RawBookPage(8, "妹妹说：妈妈做的菜很好吃。", "Kardeşim diyor ki: Annemin yemeği çok lezzetli.", "My sister says: Mom's food is very delicious."),
                RawBookPage(9, "吃完饭，我们一起看电视。", "Yemekten sonra birlikte televizyon izliyoruz.", "After dinner, we watch TV together."),
                RawBookPage(10, "我爱爸爸、妈妈和妹妹。", "Babamı, annemi ve kız kardeşimi seviyorum.", "I love my dad, mom, and little sister.")
            )
        ),
        GradedBook(
            id = "hsk1_b03",
            hskLevel = 1,
            titleHanzi = "去商店买水果",
            titlePinyin = "Qù shāngdiàn mǎi shuǐguǒ",
            titleTr = "Markete Meyve Almaya",
            titleEn = "Buying Fruit at the Store",
            summaryTr = "Dükkânda elma, fiyat sorma ve nazikçe ödeme yapma.",
            summaryEn = "Buying apples at a small shop, asking prices, and paying politely.",
            illustrationTheme = BookIllustrationTheme.FRUIT_MARKET,
            pages = listOf(
                RawBookPage(1, "今天下午，我去商店。", "Bu öğleden sonra dükkâna gidiyorum.", "This afternoon, I go to the store."),
                RawBookPage(2, "我想买一点儿水果。", "Biraz meyve almak istiyorum.", "I want to buy some fruit."),
                RawBookPage(3, "商店里有很多苹果。", "Dükkânda çok elma var.", "There are many apples in the store."),
                RawBookPage(4, "我问：这个苹果多少钱？", "Soruyorum: Bu elma ne kadar?", "I ask: How much is this apple?"),
                RawBookPage(5, "小姐说：五块钱一个。", "Görevli kadın diyor ki: Tanesi beş yuan.", "The clerk says: Five yuan each."),
                RawBookPage(6, "我说：我要三个苹果。", "Diyorum ki: Üç elma istiyorum.", "I say: I would like three apples."),
                RawBookPage(7, "她问：你还要别的吗？", "Soruyor: Başka bir şey ister misin?", "She asks: Do you want anything else?"),
                RawBookPage(8, "我说：我还要一杯果汁。", "Diyorum ki: Bir bardak da meyve suyu istiyorum.", "I say: I also want a cup of juice."),
                RawBookPage(9, "一共二十块钱，我付钱了。", "Toplam yirmi yuan, parayı ödedim.", "That is twenty yuan total, and I paid."),
                RawBookPage(10, "我说：谢谢！她笑着说：不客气。", "Teşekkürler diyorum, o gülümseyerek rica ederim diyor.", "I say: Thank you! She smiles and says: You are welcome.")
            )
        ),
        GradedBook(
            id = "hsk1_b04",
            hskLevel = 1,
            titleHanzi = "今天天气真好",
            titlePinyin = "Jīntiān tiānqì zhēn hǎo",
            titleTr = "Bugün Hava Çok Güzel",
            titleEn = "The Weather Is So Nice Today",
            summaryTr = "Güneşli bir günde arkadaşla parkta buluşma ve yürüyüş.",
            summaryEn = "Meeting a friend in the park on a sunny day.",
            illustrationTheme = BookIllustrationTheme.SUNNY_PARK,
            pages = listOf(
                RawBookPage(1, "早上好！今天天气很好。", "Günaydın! Bugün hava çok güzel.", "Good morning! The weather is very nice today."),
                RawBookPage(2, "不冷，也不热，有一点儿风。", "Ne soğuk ne sıcak, biraz rüzgâr var.", "It is not cold and not hot, with a light breeze."),
                RawBookPage(3, "我打电话给朋友大卫。", "Arkadaşım David'i arıyorum.", "I call my friend David."),
                RawBookPage(4, "我问他：你今天有时间吗？", "Ona soruyorum: Bugün vaktin var mı?", "I ask him: Do you have time today?"),
                RawBookPage(5, "大卫说：我有时间，去哪儿？", "David diyor ki: Vaktim var, nereye gidelim?", "David says: I have time; where should we go?"),
                RawBookPage(6, "我说：我们去公园走走吧。", "Diyorum ki: Parka yürümeye gidelim.", "I say: Let us go walk in the park."),
                RawBookPage(7, "十点我们在公园门口见。", "Saat onda parkın kapısında buluşuyoruz.", "At ten o'clock we meet at the park gate."),
                RawBookPage(8, "公园里有花，也有大树。", "Parkta çiçekler ve büyük ağaçlar var.", "In the park there are flowers and big trees."),
                RawBookPage(9, "很多人在那里坐着说话。", "Birçok insan orada oturup sohbet ediyor.", "Many people are sitting and talking there."),
                RawBookPage(10, "今天我们都很开心！", "Bugün ikimiz de çok mutluyuz!", "Today we are both very happy!")
            )
        ),
        GradedBook(
            id = "hsk1_b05",
            hskLevel = 1,
            titleHanzi = "喝茶和喝咖啡",
            titlePinyin = "Hē chá hé hē kāfēi",
            titleTr = "Çay ve Kahve İçmek",
            titleEn = "Drinking Tea and Coffee",
            summaryTr = "Bir restoranda çay mı kahve mi seçimi ve keyifli mola.",
            summaryEn = "Choosing between hot tea and coffee at a cozy cafe.",
            illustrationTheme = BookIllustrationTheme.TEA_HOUSE,
            pages = listOf(
                RawBookPage(1, "下午三点，我有点儿累。", "Öğleden sonra saat üç, biraz yorgunum.", "It is three in the afternoon, and I feel a little tired."),
                RawBookPage(2, "我和朋友去一个饭馆。", "Arkadaşımla bir restorana gidiyoruz.", "My friend and I go to a restaurant."),
                RawBookPage(3, "服务员问：你们想喝什么？", "Garson soruyor: Ne içmek istersiniz?", "The waiter asks: What would you like to drink?"),
                RawBookPage(4, "我朋友喜欢喝热咖啡。", "Arkadaşım sıcak kahve içmeyi sever.", "My friend likes drinking hot coffee."),
                RawBookPage(5, "她说：我要一杯咖啡。", "Diyor ki: Bir fincan kahve istiyorum.", "She says: I want one cup of coffee."),
                RawBookPage(6, "我喜欢喝中国茶。", "Ben Çin çayı içmeyi severim.", "I like drinking Chinese tea."),
                RawBookPage(7, "我说：我要一杯热茶，谢谢。", "Diyorum ki: Bir fincan sıcak çay istiyorum, teşekkürler.", "I say: I want a cup of hot tea, thank you."),
                RawBookPage(8, "茶来了，闻起来很香。", "Çay geldi, çok güzel kokuyor.", "The tea arrives, and it smells wonderful."),
                RawBookPage(9, "我们喝茶，吃一点儿点心。", "Çay içiyoruz ve biraz atıştırmalık yiyoruz.", "We drink tea and eat some light snacks."),
                RawBookPage(10, "休息一下，我觉得好多了。", "Biraz dinlenince kendimi çok daha iyi hissediyorum.", "After resting a bit, I feel much better.")
            )
        ),
        GradedBook(
            id = "hsk1_b06",
            hskLevel = 1,
            titleHanzi = "我的小猫叫米米",
            titlePinyin = "Wǒ de xiǎomāo jiào Mǐmi",
            titleTr = "Kedim Mimi",
            titleEn = "My Kitten Mimi",
            summaryTr = "Evdeki sevimli küçük kedi Mimi'nin bir günü.",
            summaryEn = "A day in the life of a cute little cat named Mimi.",
            illustrationTheme = BookIllustrationTheme.CAT_HOME,
            pages = listOf(
                RawBookPage(1, "我家有一只小猫。", "Evimde küçük bir kedi var.", "There is a little cat at my home."),
                RawBookPage(2, "她的名字叫米米。", "Onun adı Mimi.", "Her name is Mimi."),
                RawBookPage(3, "米米很小，也很漂亮。", "Mimi çok küçük ve çok tatlı.", "Mimi is very small and very cute."),
                RawBookPage(4, "早上，她在椅子上面睡觉。", "Sabahleyin sandalyenin üzerinde uyuyor.", "In the morning, she sleeps on top of the chair."),
                RawBookPage(5, "中午，米米喝一点儿水。", "Öğleyin Mimi biraz su içiyor.", "At noon, Mimi drinks a little water."),
                RawBookPage(6, "她喜欢在桌子下面玩。", "Masanın altında oynamayı seviyor.", "She likes to play under the table."),
                RawBookPage(7, "我回来的时候，她跑过来。", "Ben eve dönünce yanıma koşuyor.", "When I come back home, she runs over to me."),
                RawBookPage(8, "我说：米米，你饿了吗？", "Diyorum ki: Mimi, acıktın mı?", "I say: Mimi, are you hungry?"),
                RawBookPage(9, "我给她吃一点儿小鱼。", "Ona biraz küçük balık veriyorum.", "I give her a little fish to eat."),
                RawBookPage(10, "我非常喜欢我的小猫。", "Küçük kedimi çok seviyorum.", "I like my little cat very much.")
            )
        ),
        GradedBook(
            id = "hsk1_b07",
            hskLevel = 1,
            titleHanzi = "我喜欢学中文",
            titlePinyin = "Wǒ xǐhuan xué Zhōngwén",
            titleTr = "Çince Öğrenmeyi Seviyorum",
            titleEn = "I Like Learning Chinese",
            summaryTr = "Her gün biraz Hanzi yazma ve yüksek sesle konuşma alışkanlığı.",
            summaryEn = "Building a daily habit of reading Hanzi and speaking aloud.",
            illustrationTheme = BookIllustrationTheme.STUDY_DESK,
            pages = listOf(
                RawBookPage(1, "每天晚上，我在家学习。", "Her akşam evde ders çalışıyorum.", "Every evening, I study at home."),
                RawBookPage(2, "我的桌子上有一本中文书。", "Masamın üzerinde bir Çince kitap var.", "There is a Chinese book on my desk."),
                RawBookPage(3, "我先听老师读生词。", "Önce öğretmenin yeni kelimeleri okumasını dinliyorum.", "First I listen to the teacher read new words."),
                RawBookPage(4, "然后，我大声读一遍。", "Sonra yüksek sesle bir kez okuyorum.", "Then I read them aloud once."),
                RawBookPage(5, "我觉得汉字很有意思。", "Bence Çince karakterler çok ilginç.", "I think Chinese characters are very interesting."),
                RawBookPage(6, "有时候，汉语有一点儿难。", "Bazen Çince biraz zor geliyor.", "Sometimes Chinese feels a little difficult."),
                RawBookPage(7, "但是我每天都练习说话。", "Ama her gün konuşma pratiği yapıyorum.", "However, I practice speaking every day."),
                RawBookPage(8, "我今天学会了十个新词。", "Bugün on yeni kelime öğrendim.", "Today I learned ten new words."),
                RawBookPage(9, "我用中文给朋友写短信。", "Arkadaşıma Çince kısa mesaj yazıyorum.", "I write a text message to my friend in Chinese."),
                RawBookPage(10, "明天我还要继续学中文！", "Yarın da Çince öğrenmeye devam edeceğim!", "Tomorrow I will keep learning Chinese!")
            )
        ),
        GradedBook(
            id = "hsk1_b08",
            hskLevel = 1,
            titleHanzi = "去北京旅游",
            titlePinyin = "Qù Běijīng lǚyóu",
            titleTr = "Pekin Gezisi",
            titleEn = "A Trip to Beijing",
            summaryTr = "Uçakla Pekin'e gitme, taksiye binme ve fotoğraf çekme.",
            summaryEn = "Flying to Beijing, taking a taxi, and taking photos.",
            illustrationTheme = BookIllustrationTheme.TRAIN_CITY,
            pages = listOf(
                RawBookPage(1, "下个星期，我去北京。", "Gelecek hafta Pekin'e gidiyorum.", "Next week, I am going to Beijing."),
                RawBookPage(2, "我坐飞机去北京。", "Pekin'e uçakla gidiyorum.", "I take an airplane to Beijing."),
                RawBookPage(3, "北京很大，人也很多。", "Pekin çok büyük ve çok kalabalık.", "Beijing is very big and has many people."),
                RawBookPage(4, "到了以后，我坐出租车去酒店。", "Vardıktan sonra otele taksiyle gidiyorum.", "After arriving, I take a taxi to the hotel."),
                RawBookPage(5, "第一天，我去吃北京烤鸭。", "İlk gün Pekin ördeği yemeye gidiyorum.", "On the first day, I go eat Beijing roast duck."),
                RawBookPage(6, "我说：北京烤鸭太好吃了！", "Diyorum ki: Pekin ördeği çok lezzetli!", "I say: Beijing roast duck is so delicious!"),
                RawBookPage(7, "第二天，我和朋友去看长城。", "İkinci gün arkadaşımla Çin Seddi'ni görmeye gidiyoruz.", "On the second day, my friend and I visit the Great Wall."),
                RawBookPage(8, "我们拍了很多照片。", "Birçok fotoğraf çekiyoruz.", "We take lots of photos."),
                RawBookPage(9, "我给家人买了一点儿茶。", "Ailem için biraz çay alıyorum.", "I buy some tea for my family."),
                RawBookPage(10, "北京真漂亮，我还会再来。", "Pekin gerçekten çok güzel, tekrar geleceğim.", "Beijing is truly beautiful; I will come again.")
            )
        ),
        GradedBook(
            id = "hsk1_b09",
            hskLevel = 1,
            titleHanzi = "生日快乐！",
            titlePinyin = "Shēngrì kuàilè!",
            titleTr = "Mutlu Yıllar!",
            titleEn = "Happy Birthday!",
            summaryTr = "Arkadaşların doğum günü pastası ve hediyelerle sürprizi.",
            summaryEn = "Friends celebrating a birthday with cake and gifts.",
            illustrationTheme = BookIllustrationTheme.BIRTHDAY_CAKE,
            pages = listOf(
                RawBookPage(1, "今天是十月八号。", "Bugün sekiz Ekim.", "Today is October eighth."),
                RawBookPage(2, "今天是我的生日！", "Bugün benim doğum günüm!", "Today is my birthday!"),
                RawBookPage(3, "早上妈妈说：生日快乐！", "Sabah annem diyor ki: Doğum günün kutlu olsun!", "In the morning mom says: Happy birthday!"),
                RawBookPage(4, "爸爸给我买了一件新衣服。", "Babam bana yeni bir kıyafet aldı.", "Dad bought me a new piece of clothing."),
                RawBookPage(5, "下午，三个好朋友来我家。", "Öğleden sonra üç iyi arkadaşım evime geliyor.", "In the afternoon, three good friends come to my home."),
                RawBookPage(6, "他们说：祝你生日快乐！", "Şöyle diyorlar: Mutlu yıllar dileriz!", "They say: Wishing you a happy birthday!"),
                RawBookPage(7, "桌子上有一个大蛋糕。", "Masanın üzerinde büyük bir pasta var.", "There is a big cake on the table."),
                RawBookPage(8, "我们一起唱歌，一起吃蛋糕。", "Birlikte şarkı söyleyip pasta yiyoruz.", "We sing songs and eat cake together."),
                RawBookPage(9, "大家笑着说：蛋糕真甜！", "Herkes gülerek diyor ki: Pasta çok tatlı!", "Everyone smiles and says: The cake is so sweet!"),
                RawBookPage(10, "谢谢你们，我今天最开心。", "Teşekkür ederim, bugün en mutlu günüm.", "Thank you all; today I am the happiest.")
            )
        ),
        GradedBook(
            id = "hsk1_b10",
            hskLevel = 1,
            titleHanzi = "下雨天回家",
            titlePinyin = "Xiàyǔ tiān huí jiā",
            titleTr = "Yağmurlu Günde Eve Dönüş",
            titleEn = "Going Home on a Rainy Day",
            summaryTr = "Yağmur yağarken şemsiye paylaşmak ve eve sıcakça ulaşmak.",
            summaryEn = "Sharing an umbrella in the rain and getting home warm and dry.",
            illustrationTheme = BookIllustrationTheme.RAINY_BUS,
            pages = listOf(
                RawBookPage(1, "下午五点，我下班了。", "Öğleden sonra saat beş, işten çıktım.", "At five in the afternoon, I finish work."),
                RawBookPage(2, "我走出门口，下雨了！", "Kapıdan dışarı çıkıyorum, yağmur yağıyor!", "I walk out the door, and it is raining!"),
                RawBookPage(3, "今天我没有带雨伞。", "Bugün şemsiye getirmedim.", "Today I did not bring an umbrella."),
                RawBookPage(4, "天气有一点儿冷。", "Hava biraz soğuk.", "The weather is a little cold."),
                RawBookPage(5, "我站在门口等公共汽车。", "Otobüs beklemek için kapıda duruyorum.", "I stand by the door waiting for the bus."),
                RawBookPage(6, "一位同学看见了我。", "Bir sınıf arkadaşım beni gördü.", "A classmate sees me."),
                RawBookPage(7, "他说：我有伞，我们一起走吧。", "Diyor ki: Şemsiyem var, birlikte yürüyelim.", "He says: I have an umbrella; let us walk together."),
                RawBookPage(8, "十分钟后，公共汽车来了。", "On dakika sonra otobüs geldi.", "Ten minutes later, the bus arrives."),
                RawBookPage(9, "我很快回到了家里。", "Kısa sürede eve vardım.", "I soon arrive back home."),
                RawBookPage(10, "我喝一杯热茶，真舒服！", "Bir fincan sıcak çay içiyorum, çok rahatlatıcı!", "I drink a cup of hot tea—so cozy!")
            )
        )
    )
}
