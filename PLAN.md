# CHAO Kişisel Mandarin AI Sohbet Uygulaması — Nihai Mimari ve Yol Planı (v2)

> **Proje Kapsamı:** Yalnızca kişisel kullanım için (Play Store yayını YOK), **sıfır maliyetli ($0)**, yalnızca **Basitleştirilmiş Mandarin Çincesine (`简体` / 普通话)** odaklı, **sıfırdan başlayan (HSK 0 → HSK 1+)** kullanıcıya özel, native Android (**Kotlin + Jetpack Compose**) AI konuşma ve telaffuz koçu.
> **Hedef Cihaz:** Samsung Galaxy S23 (Snapdragon 8 Gen 2, Android 16 / One UI 8.5).
> **Arayüz / Açıklama Dili:** Uygulama içinden anlık değiştirilebilir **Türkçe (`TR`) / İngilizce (`EN`)**.
> **Bulut Arşivleme:** Gemini Pro (Google AI Pro / Google One) depolama alanına **Google Drive API v3** ile otomatik yedekleme ve telefon hafızası boşaltma (offload).
> **Referans:** SuperChinese CHAO AI kullanıcı deneyimi ve paylaşılan 6 ekran görüntüsü.
> **Güncelleme:** Aralık 2026 (Kullanıcı tercihleri ve donanım/servis araştırmasıyla kesinleştirildi).

---

## 1. SuperChinese CHAO AI Analizi ve Referans Ekran Eşleştirmesi

Paylaşılan 6 CHAO ekran görüntüsü ve 2026 ürün analizi doğrultusunda uygulamada birebir yer alacak temel deneyim katmanları:
1. **Rehberli Konuşma & Boşluk Doldurma Modu (Görsel 1, 2, 3, 4):**
   - Üstte ince yatay mavi ilerleme çubuğu (`LinearProgressIndicator`), araç çubuğu (`||` Duraklat, `View text` dinleme öncelikli metin gizle/göster + kitap ikonu, `中/A` çeviri toggle, `ā` Pinyin toggle, `••` ayarlar).
   - Boşluklu cümle kartı (`他 _ 是 中国 人 吗？`) + altında Pinyin/Hanzi seçilebilir kelime çipleri + tam cümleyi sesli okuma.
   - Okuma sonrası yeşilimsi puan kartında her karakter doğruluk durumuna göre **yeşil / turuncu / kırmızı** renklendirilir ve balonun sağ dışında **0–100 yuvarlak puan rozeti** (ör. `60`) görünür.
2. **Serbest Rol Yapma (`Role play` & `Customize Topics` — Görsel 5, 6):**
   - **`Customize Topics`:** `Scene` (`↻ Random`), `Your role`, `AI's role` (`⇄ Male voice / Female voice`), geçmiş senaryolar (`🕒`), gelişmiş başlangıç destek ayarları ve alt tam genişlik mavi `Start conversation` butonu.
   - **`Role play`:** Üst barda geri oku, başlık, oturum görev kontrol listesi (checklist) ve global `ā` Pinyin toggle. AI balonlarında normal (`🔊`) + **kaplumbağa yavaş (`🐢`, 0.7x)** dinleme, balon içi `中/A` çeviri ve hızlı aksiyonlar. Alt barda `A/中` ana dil (TR/EN) yardım/klavye, ortada büyük mavi `Speak Chinese` mikrofonu ve sağda `💡` **Hızlı Cevap Önerileri**.
3. **Etkileşimli Katmanlar (Görsel 3 & 4):**
   - Her kelimenin üzerinde Ruby/Furigana hizalı **Pinyin**, altında tıklanabilir ince noktalı çizgi.
   - Kelimeye dokununca koyu antrasit (`#1C1C1E`) **Sözlük Popover'ı**: Pinyin, büyük Hanzi, TR/EN anlam, tek kelime `🔊`, yıldızla kaydet (`☆`) ve **`AI Analysis >`** derin analiz butonu.
   - Kullanıcı balonunda (açık mavi `#DCF0FC`) sol dışta turuncu `!` (gerçek hata) veya mavi `✦` (doğru ama daha doğal alternatif) rozeti; balon içinde **`Improvement suggestions`** + açılır **`Detailed explanation ⌄`** akordeonu.

---

## 2. 2026 CHAO Şikâyetleri ve Sıfırdan Başlayan Kullanıcı İçin Çözümlerimiz

2025–2026 `r/ChineseLanguage` ve kullanıcı değerlendirmelerinden çıkan 6 temel CHAO eksikliği ve çözümlerimiz:

| # | CHAO Şikâyeti (2026) | Bizim Çözümümüz |
|---|---|---|
| 1 | **Ton puanlama zayıflığı & "neden kırmızı?" belirsizliği** (Her kelimeyi 1. tonla okusan bile geçer not vermesi, `买/卖` ayrımını kaçırması) | **3 Katmanlı $0 Akustik Ton Motoru:** Azure Speech (`zh-CN`) fonem/hece doğruluk + zaman damgası **+** Cihaz içi **Kotlin pYIN F0 Perde Analizörü** (beklenen vs duyulan ton + 3. ton / `不` / `一` sandhi + canlı **F0 ton eğrisi grafiği**) **+** Gemini Free multimodal ses çapraz kontrolü. |
| 2 | **Hatalı/katı gramer açıklamaları ve seviye üstü kelime zorlaması** | Sıkı pedagojik rubrik: doğru cümle asla `!` hata sayılmaz; açıklamalar TR veya EN olarak yapı formülü + 2 mini örnekle verilir; HSK 0–1 kelime sınırı zorunlu tutulur. |
| 3 | **Hafıza (Memory) eksikliği** | Yerel Room SQLite'ta **3 Katmanlı Hafıza**: aktif görevler, kronik hata/zayıf ton defteri ve HSK 3.0 kelime grafiği + FSRS kartları her oturumda prompta dinamik enjekte edilir. |
| 4 | **Sıfırdan başlayanlar için ani zorluk ve tekrarlayan diyaloglar** | Önce **Pinyin & 4 Ton + Ton Çiftleri Kampı**, ardından 12 ünitelik **HSK 1 Rehberli Konuşma** ve `💡` hazır yanıt destekli başlangıç Rol Yapma + gerçekçi senaryo twist'leri. |
| 5 | **Kitap dili (`书面语`) vs konuşma dili (`口语`) kopukluğu** | Oturum başında stil seçimi (`Günlük 口语` / `Kibar Günlük` / `Resmî`) + `Detailed explanation` içinde "Kitap Dili vs Yerli Kullanım" kutusu + Çinçe doğallığı güçlü modeller (Azure Foundry DeepSeek + Gemini). |
| 6 | **Dil karışması (Çince yerine İngilizce yazması) & kopuk kelime tekrarı** | `Speak Chinese` mikrofonu yalnızca `zh-CN` kilitli; yardım mikrofonu ayrıdır (`tr-TR` / `en-US` seçili arayüz diline göre). Yıldızlanan (`☆`) kelimeler sonraki sohbetlere hedef kelime olarak eklenir. |

---

## 3. $0 (Sıfır Maliyet) En Yüksek Kalite Yapay Zeka ve Ses Yığını

> **Hedef:** Hiçbir abonelik/kart ücreti ödemeden ($0) mümkün olan en yüksek Mandarin doğruluğu ve konuşma doğallığı.

### 3.1. Ses: STT + Telaffuz Değerlendirme + Neural TTS — **Azure AI Speech (`S0` / `F0`)**
- **Varsayılan Öneri — Azure Speech `Standard S0` (`$100/yıl` Azure for Students kredisinden):**
  - Saniyede 30+ istek (sıfır hız limiti / takılma), **Neural HD sesler** dahil en doğal Mandarin tonlaması (`zh-CN-XiaoxiaoNeural`, `zh-CN-XiaoyiNeural`, `zh-CN-YunxiNeural`, `zh-CN-YunjianNeural`, HD varyantları) ve SSML `<prosody rate="-30%">` ile ton bozulmadan **kaplumbağa (`🐢`) yavaş okuma**.
  - Günde max 30 dk pratikle (~8–10 dk aktif kullanıcı sesi) `$100/yıl` öğrenci kredisi yalnızca Azure Speech `S0` için rahatça yeter (LLM tarafı Seçenek B ile `$0` kartsız Gemini Free üzerinde çalışır); kredi bittiğinde otomatik durur, fatura kesmez.
- **Sıfır Kredi Alternatifi — Azure Speech `Free F0` (Her ay yenilenen ücretsiz kota):**
  - **Ayda 5 saat ücretsiz** `zh-CN` STT + **Pronunciation Assessment** (kelime/hece/fonem 0–100 skorları + akıcılık + tamlık + her hecenin milisaniye `Offset`/`Duration` zaman damgası).
  - **Ayda 500.000 karakter ücretsiz** standart Neural TTS (sabit 20 istek/dk hız limiti; Neural HD kapalı).
- **Türkiye İçin En İyi Azure Region Öncelik Sırası:** `swedencentral` > `westeurope` > `germanywestcentral` > `italynorth` > `francecentral` *(öğrenci aboneliğinin izinli 5 bölgesi içinde en üstteki seçilir; `spaincentral` ve `polandcentral` standalone Speech için kullanılmaz).*
- **Tasarruf Katmanı:** Tüm TTS sesleri cihazda yerel LRU önbellekte (maks. 25 MB) tutulur; tekrar dinlemede 0 kota, 0 ms gecikme.

### 3.2. Tona Kadar Doğru 3 Katmanlı Akustik Ton Motoru ($0)
1. **Katman 1 — Azure Speech Pronunciation Assessment (`zh-CN`):** Her hece ve fonem için doğruluk puanı ve kesin milisaniye başlangıç/bitiş zamanları.
2. **Katman 2 — Cihaz İçi Kotlin DSP `pYIN` F0 Perde Analizörü (Snapdragon 8 Gen 2'de < 20 ms):**
   - Azure'un hece zaman damgalarıyla 16 kHz mono PCM ses kaydını hece hece keser.
   - Her hecedeki temel frekans $F_0(t)$ eğrisini çıkarıp konuşmacının kendi ses aralığına göre **Chao 5-seviye ton ölçeğine** (`T1: 55 düz`, `T2: 35 yükselen`, `T3: 214/21 alçalan`, `T4: 51 sert düşen`, `T5: nötr`) normalize eder.
   - **Mandarin Sandhi Kural Motoru:** `3+3 → 2+3` (`你好`), yarım 3. ton (`21` diğer tonların önünde), `不 + T4 → bú` ve `一` değişim kurallarını uygular; doğru sandhi kullanan öğrenciyi asla hatalı saymaz!
   - **"Beklenen Ton vs Duyulan Ton"** tanısı üretir ve **Telaffuz Detay Modalında** kullanıcının gerçek F0 eğrisini ideal referans eğrisinin üzerinde çizerek gösterir.
3. **Katman 3 — Gemini Free Multimodal Ses Çapraz Kontrolü (Opsiyonel/Şüpheli Turlarda):**
   - Kısa ses kaydı doğrudan Gemini API'ye (`gemini-3.5-flash-lite` / `gemini-helium`) gönderilerek eşsesli ton kaymaları (`买 mǎi` vs `卖 mài`) bağlamla doğrulanır.

### 3.3. LLM (Sohbet + Gramer Düzeltme + Kelime Analizi + Özet) — **Seçenek B: Yalnızca Gemini Free ($0, Kartsız)**
1. **Ana ve Varsayılan Motor — Google AI Studio Free Tier (`$0`, kartsız):**
   - **`gemini-3.5-flash-lite`** (`thinkingConfig.thinkingLevel = "MINIMAL"`, ultra hızlı & düşük token maliyeti, sesli ton çapraz kontrolü dahil) varsayılan aktif LLM olarak kullanılır.
   - HTTP `429` / `503` hız sınırında `Retry-After` destekli tekil otomatik bekle-ve-dene (1.5–6 sn) bulunur.
   - Diğer isteğe bağlı Free Tier modelleri: **`gemini-helium`** (`MINIMAL`), **`gemini-3.8-flash`** (`LOW`).
2. **İsteğe Bağlı / Gelişmiş Yedek — Microsoft Foundry (Azure for Students Tier 0):**
   - Ayarlar ekranında katlanabilir opsiyonel kart altında tutulur. `gpt-4.1-mini` (`GlobalStandard`, Direct from Azure, 200K TPM) istenirse ileride eklenebilir; varsayılan akışta **gerekli değildir**.

### 3.3.1. 3 Paralel Hatlı Ultra Düşük Gecikme Mimarisi
- **Hat 1 (~350–550 ms):** Azure Speech `zh-CN` STT + Telaffuz + Cihaz içi Kotlin `pYIN` F0 (~15 ms) → hemen yeşil/turuncu/kırmızı karakter renkleri ve `0–100` rozeti.
- **Hat 2 (~350–650 ms, paralel):** Transkript gelir gelmez `gemini-3.5-flash-lite` (`MINIMAL` thinking) kısa Çince cevap üretir → anında Azure Neural TTS sesli oynatma (**toplam ~0.9–1.2 sn**).
- **Hat 3 (0 ms bloklama, AI konuşurken arka planda):** Gramer/doğallık düzeltme kartı (`!` / `✦` + `Detailed explanation ⌄`) ve `💡` hızlı cevap önerileri sohbeti bekletmeden sessizce eklenir.
- **0 ms Yerel Katman:** Sözlük popover'ı (121K+ Basitleştirilmiş yerel CC-CEDICT), F0 grafiği, önbellekli `AI Analysis`, FSRS kartları ve LRU önbellekli TTS sesleri tamamen cihaz içindedir.

### 3.4. Sıfırdan Başlayanlar İçin AI Kişiselleştirme ("Eğitim") Mimarisi
Statik LoRA fine-tuning yerine **4 Katmanlı Dinamik Adaptasyon**:
- **HSK 0 → 1 Başlangıç Müfredatı:** Pinyin & 4 Ton kampı + 12 kademeli günlük yaşam ünitesi (150+ temel HSK 1 kelimesi, yalnızca Basitleştirilmiş `简体`).
- **HSK Kelime Grafiği (`i+1` Kuralı):** AI'ın cümlelerinin %90'ı bilinen kelimelerden, %10'u hedef 3–5 yeni kelimeden oluşur; sıfırdan başlayan kullanıcı asla boğulmaz.
- **Hata & Zayıf Ton Defteri:** Sık karıştırılan ton çiftleri (ör. T2–T3) ve gramer kalıpları sonraki alıştırma ve sohbetlere otomatik enjekte edilir.
- **Yerel CC-CEDICT (`简体` optimize) + Önbellekli `AI Analysis`:** Kelime popover'ı 0 ms'de çevrimdışı açılır; derin AI analizi yalnızca istendiğinde çekilip yerel DB'ye kaydedilir.

---

## 4. Samsung Galaxy S23 Uyumluluk ve Optimizasyon Analizi

Aralık 2026 itibarıyla Samsung Galaxy S23 (`SM-S911B/U`) donanım ve yazılım özelliklerine göre belirlenen teknik standartlar:
- **İşletim Sistemi Durumu:** Galaxy S23, Mayıs 2026'da **Android 16 QPR2 tabanlı kararlı One UI 8.5** güncellemesini aldı (Android 17 / One UI 9.0 da yolda).
  - **SDK Hedefleri:** `compileSdk = 36`, `targetSdk = 36`, `minSdk = 31` (Android 12+; S23'ün tüm sürümleriyle %100 uyumlu, modern API'ler temiz kullanılır).
- **İşlemci & Mimari:** **Qualcomm Snapdragon 8 Gen 2 for Galaxy** (`arm64-v8a`, 8 GB RAM) — saf `arm64-v8a` derleme, **16 KB sayfa boyutu (Android 15/16) uyumluluğu**, saf Kotlin DSP `pYIN` (harici kırılgan `.so` bağımlılığı yok!).
- **Ekran & Ergonomi:** **6.1" Dynamic AMOLED 2X (1080 × 2340 FHD+, 120 Hz)** — kompakt 6.1" ekrana uygun Ruby Pinyin (`12sp`) + Hanzi (`22sp`) tipografi, 120 Hz akıcı Compose animasyonları, AMOLED pil dostu karanlık tema seçeneği.
- **Android 15/16 & One UI 8.5 Arayüz Uyumluluğu:** `enableEdgeToEdge()`, `WindowInsets.safeDrawing` ve `imePadding()` ile durum/navigasyon çubuğu ve Samsung Klavye açılışında alt mikrofon barı kusursuz hizalanır; Predictive Back jesti desteklenir.
- **Samsung Ses Kayıt Kalitesi:** `AudioRecord` 16 kHz / 16-bit mono PCM; Samsung'un agresif otomatik kazanç (AGC) işlemesinin ton perde eğrisini bozmaması için **`AudioSource.VOICE_RECOGNITION`** (Ayarlarda `UNPROCESSED` seçeneği ile) + doğru `AudioFocus` ve Bluetooth/Galaxy Buds yönlendirme desteği.
- **One UI Pil & Arka Plan:** Yedekleme görevleri `WorkManager` ile yalnızca şarj/Wi-Fi koşulunda çalışır; One UI uyku politikalarıyla çakışmaz.

---

## 5. Google Drive (Gemini Pro / Google One) Yedekleme ve Telefon Hafızası Boşaltma (Offload)

**Sonuç:** Gemini Pro (Google AI Pro) aboneliğiyle gelen **2 TB Google One depolama alanı**, standart Google Drive kotandır ve **Google Drive REST API v3 tamamen ücretsizdir ($0, kredi kartı gerektirmez)**.

### 5.1. "Telefonda Yer Kaplamasın" Akıllı Arşivleme Mimarisi
1. **Telefonda Kalan Sıcak Veri (< 20–30 MB):**
   - Hafif Room SQLite öğrenme profili, HSK kelime grafiği, hata defteri, son 7 günün sohbet metinleri ve üst sınırı 25 MB olan otomatik LRU TTS önbelleği.
2. **Drive'a Otomatik Arşivleme (`ChaoMandarin_Backup/`):**
   - Tamamlanan oturumların tam JSON transkriptleri + telaffuz/F0 analiz verileri + **Opus/AAC sıkıştırılmış ses kayıtları** (ham WAV'ın ~1/10'u boyutunda) Wi-Fi üzerinde `WorkManager` ile Google Drive'daki `ChaoMandarin_Backup/` klasörüne yüklenir.
   - SHA-256 doğrulaması tamamlandıktan sonra eski oturum ses dosyaları ve ham arşiv kayıtları **S23'ten otomatik silinir**; cihazda yalnızca hafif başlık/özet indeksi kalır.
3. **İsteğe Bağlı Anlık Geri Çağırma (On-Demand Restore):**
   - Kullanıcı 3 ay önceki bir sohbeti veya kendi eski ses kaydını açmak istediğinde uygulama ilgili dosyayı anında Drive'dan geçici önbelleğe çeker, dinletir/gösterir ve oturum kapanınca yerel alanı yine temiz tutar.
4. **Güvenli Yetkilendirme (`drive.file`):**
   - `Google Identity Services` (`AuthorizationClient`) kullanılır; yalnızca **`drive.file`** (non-sensitive) izni istenir — uygulama Google Drive'ındaki diğer hiçbir dosyayı göremez, yalnızca kendi oluşturduğu `ChaoMandarin_Backup/` klasörüne erişir.
   - Kurulumda kendi ücretsiz Google Cloud hesabında tek seferlik (2 dakikalık) Android OAuth Client ID açmak için adım adım Türkçe kurulum rehberi (`SETUP.md`) hazırlanır. Ayrıca tek tık **yerel JSON yedekle/içe aktar** her zaman yedek seçenek olarak bulunur.

---

## 6. Uygulama Mimarisi ve Paket Yapısı

- **Mimari:** Clean Architecture + MVI/MVVM (`StateFlow` / `SharedFlow`), Hilt, Room, DataStore, Android Keystore (AES-GCM şifreli anahtar saklama), Ktor/OkHttp, Kotlinx Serialization, Media3 ExoPlayer, WorkManager.
- **Dil Desteği:** Dinamik **TR / EN** kaynak dosyaları (`values-tr/`, `values/`) + Ayarlar ekranından yeniden başlatmadan anlık dil değiştirme (`AppCompatDelegate.setApplicationLocales`). Hem UI metinleri hem LLM çeviri/açıklama dili hem de yardımcı mikrofon (`tr-TR` / `en-US`) bu ayara otomatik uyar.
- **Karakter Seti:** Yalnızca **Basitleştirilmiş Çince (`简体`)** — daha hafif CC-CEDICT veritabanı, daha temiz Pinyin/segmentasyon eşleştirmesi.

```text
app/src/main/java/com/chao/mandarin/
├── core/
│   ├── audio/          # AudioRecorder (S23 VOICE_RECOGNITION), WavEncoder, OpusEncoder, PitchAnalyzer (pYIN F0), AudioPlayer + LRU Cache
│   ├── chinese/        # Pinyin & Ton Sandhi motoru (3+3, 不, 一), Basitleştirilmiş CC-CEDICT parser
│   ├── network/        # OkHttp/Ktor istemcileri, retry, akıllı kota/hata yönetimi
│   └── security/       # Android Keystore şifreli API anahtarı & OAuth token yöneticisi
├── data/
│   ├── local/          # Room DB (Session, Message, SyllableScore, MistakeLog, VocabCard, HskWord, Profile)
│   ├── ai/             # AzureSpeechProvider, GeminiProvider, AzureFoundryProvider, SmartFreeLlmRouter
│   ├── backup/         # GoogleDriveBackupManager (Drive API v3), OffloadWorker (WorkManager), LocalJsonBackup
│   └── repository/     # ChatRepository, GuidedLessonRepository, MemoryRepository, DictionaryRepository
├── domain/
│   ├── model/          # Segment, PronunciationResult, ToneContour, GrammarFeedback, HskLesson, LearnerMemory
│   └── usecase/        # EvaluateSpeechUseCase, SendRolePlayTurnUseCase, BuildAdaptivePromptUseCase, FsrsScheduler
└── ui/
    ├── theme/          # CHAO açık & AMOLED koyu tema, 6.1" S23 tipografi ölçeği
    ├── components/     # RubyChineseText, WordPopover, CorrectionCard, ToneContourChart, MicActionBar
    ├── home/           # Sıfırdan başlangıç yolculuğu, Pinyin kampı, HSK 1 & Rol Yapma merkezi
    ├── tonecamp/       # Pinyin & 4 Ton + Ton Çiftleri (F0 canlı eğri) ekranı
    ├── guided/         # Rehberli boşluk doldurma + sesli cümle pratiği (Görsel 1 & 2)
    ├── customize/      # Customize Topics ekranı (Görsel 6)
    ├── chat/           # Role Play sohbet ekranı (Görsel 3, 4, 5)
    ├── summary/        # Oturum sonu özet raporu
    ├── review/         # Kelime (FSRS) & Hata/Zayıf Ton Defteri
    └── settings/       # TR/EN dil, Azure/Gemini anahtarları, Drive yedekleme & depolama yönetimi
```

---

## 7. Sıfırdan Başlayan Kullanıcı İçin Optimal 5 Fazlı Geliştirme Sırası

> **Neden bu sıra?** Sıfırdan başlayan bir kullanıcı için önce ses/ton motoru, Pinyin-4 Ton kampı ve CHAO'nun rehberli konuşma ekranı (Görsel 1–2) çalışır hale getirilir; böylece ilk çalışan APK'dan itibaren gerçekten sıfırdan Mandarin konuşmaya başlayabilirsin. Hemen ardından Serbest Rol Yapma (Görsel 3–5–6), Yerel Sözlük/AI Analysis (Görsel 4) ve son aşamada Hafıza + Google Drive Offload eklenir.

### Faz 0 — Proje İskeleti, S23 Optimizasyonu, Çift Dil (TR/EN) & Ayarlar
- Gradle (Kotlin DSL + Version Catalog, `compileSdk = 36`, `targetSdk = 36`, `minSdk = 31`, `arm64-v8a`), Hilt, Room, Compose Navigation, Edge-to-Edge + 120 Hz tema (CHAO Açık + AMOLED Koyu).
- Anlık **TR / EN** dil değiştirme altyapısı.
- Android Keystore şifreli **Ayarlar** ekranı (Azure Speech anahtarı/bölgesi, Gemini AI Studio anahtarı, opsiyonel Azure Foundry endpoint'i + "Bağlantıyı Test Et" butonları).
- Çekirdek bileşen: `RubyChineseText` (Basitleştirilmiş `简体` Hanzi + Ruby Pinyin + tıklanabilir noktalı alt çizgi + karakter bazlı renk kodlama).
- **Doğrulama:** `./gradlew assembleDebug testDebugUnitTest` + `RubyChineseText` & Pinyin/Sandhi birim testleri.

### Faz 1 — $0 Ses & 3 Katmanlı Ton Motoru + Pinyin/Ton Kampı + HSK 1 Rehberli Mod (Görsel 1 & 2)
- Galaxy S23 için optimize `AudioRecord` (`VOICE_RECOGNITION`, 16 kHz PCM + canlı dalga formu) ve `Media3 ExoPlayer` (normal `🔊` + kaplumbağa `🐢` 0.7x + LRU disk cache).
- **Azure AI Speech (F0 Ücretsiz)** REST entegrasyonu: `zh-CN` STT, Pronunciation Assessment ve Neural TTS (Erkek/Kadın).
- Cihaz içi **Kotlin pYIN F0 Perde Analizörü** + Sandhi motoru (`3+3`, `不`, `一`) + **Görsel F0 Ton Eğrisi Bileşeni (`ToneContourChart`)**.
- **Pinyin & 4 Ton + Ton Çiftleri Kampı** (sıfırdan başlangıç modülü).
- **Rehberli Konuşma & Boşluk Doldurma Ekranı (Görsel 1 & 2 birebir):** Üst mavi ilerleme çubuğu, `View text` modu, boşluklu cümle + Pinyin/Hanzi çipleri, yeşil/turuncu/kırmızı karakter puanlama, `0–100` rozet ve **Telaffuz/Ton Detay Modalı** (kendi sesin vs model + F0 eğrisi).
- **Doğrulama:** Sentetik T1–T4 + sandhi F0 birim testleri, Azure JSON ayrıştırma testleri, `assembleDebug` APK doğrulaması.

### Faz 2 — Serbest Rol Yapma (`Customize Topics` + `Role play`, Görsel 3, 5, 6) & $0 Hibrit LLM
- **`Customize Topics` Ekranı (Görsel 6 birebir):** `Scene` + `↻ Random`, `Your role`, `AI's role` + `⇄ Male/Female voice`, geçmiş, başlangıç seviye ayarları.
- **`Role play` Sohbet Ekranı (Görsel 3 & 5 birebir):** Görev checklist'i, `ā` Pinyin & `中/A` çeviri toggle'ları, `🔊`/`🐢` oynatma, mavi kullanıcı balonu + turuncu `!` / mavi `✦` düzeltme kartı (`Improvement suggestions` + `Detailed explanation ⌄`), `💡` Hızlı Cevap Önerileri ve `A/中` TR/EN yardım/klavye modu.
- **Akıllı $0 LLM Router:** Google AI Studio Free (`gemini-3.5-flash-lite` / `gemini-helium`) + Azure AI Foundry ($100 öğrenci kredisi — DeepSeek / OpenAI) + opsiyonel Gemini multimodal ses çapraz kontrolü.
- **Doğrulama:** Structured JSON şema + fallback router testleri, uçtan uca rol yapma akışı doğrulaması.

### Faz 3 — Yerel Sözlük Popover (`CC-CEDICT`), `AI Analysis` & HSK 1 Müfredatı (Görsel 4)
- Yalnızca Basitleştirilmiş (`简体`) için sıkıştırılmış yerel **CC-CEDICT** + HSK 1 (150+ kelime, 12 ünite) veritabanı.
- Koyu `#1C1C1E` **Kelime Popover'ı (Görsel 4 birebir):** Pinyin, Hanzi, TR/EN anlam, `🔊`, `☆` yıldızla kaydetme ve önbellekli **`AI Analysis >`** (radikal/bileşen, cümle içi görev, yakın anlamlı farkı, 2 örnek).
- **Doğrulama:** Yerel sözlük sorgu hızı (< 15 ms) ve doğruluk testleri, popover UI doğrulaması.

### Faz 4 — 3 Katmanlı Hafıza, Oturum Sonu Özeti, SRS & Google Drive Otomatik Arşivleme (Offload)
- **Oturum Sonu Özet Ekranı:** Tamamlanan görevler, ortalama telaffuz/ton puanı, tüm gramer/doğallık düzeltmeleri, zayıf ton/karakter tek tık tekrar alıştırması.
- **3 Katmanlı Hafıza & FSRS Defteri:** HSK kelime grafiği, kronik hata/zayıf ton defteri, yıldızlanan kelimelerin yeni sohbetlere otomatik enjeksiyonu.
- **Google Drive API v3 (`drive.file`) Otomatik Yedekleme & Telefon Hafızası Temizliği:** `AuthorizationClient` bağlantısı, ses kayıtlarını Opus/AAC sıkıştırıp `ChaoMandarin_Backup/` klasörüne yükleme, SHA-256 doğrulama sonrası S23'ten otomatik temizleme, isteğe bağlı anlık geri çekme + adım adım Türkçe kurulum rehberi (`SETUP.md`) + yerel JSON yedekleme.
- **Doğrulama:** FSRS + hafıza bağlam testleri, Drive arşivleme/geri yükleme entegrasyon testleri, son tam `assembleDebug` APK kontrolü.
