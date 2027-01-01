# CHAO Mandarin — Kurulum Rehberi (Seçenek B: \$0 Maliyet)

Bu uygulama yalnızca kişisel kullanımın (Samsung Galaxy S23, Android 16 / One UI 8.5, Basitleştirilmiş Çince `简体`) için hazırlanmıştır. **Seçenek B** ile kart/abonelik olmadan yalnızca iki temel API anahtarı ve isteğe bağlı Google Drive yedekleme ile çalışır:

- **Ses (STT + Telaffuz Puanlama + Neural TTS):** Azure AI Speech (`Standard S0` öğrenci kredisinden veya `Free F0` aylık ücretsiz kota)
- **Canlı Sohbet, Gramer & Kelime Analizi (Birincil LLM):** Google AI Studio Free Tier — **`gemini-3.5-flash-lite`** (`thinkingLevel: MINIMAL`, kartsız, \$0)
- **Bulut Arşivleme & Telefon Hafızası Boşaltma:** Google Drive API v3 (`drive.file` kapsamı — 2 TB Google One kotanı kullanır, \$0)

> **Not:** Azure AI Foundry (`gpt-4.1-mini` Tier 0) Ayarlar'da **opsiyonel / katlanabilir** bölüm olarak durur; Seçenek B için kurman **gerekmez**.

---

## 1. Azure AI Speech Anahtarı & Region Kurulumu (Zorunlu)

1. [Azure Portal](https://portal.azure.com) → **Create a resource** → **Speech** arat → **Create**.
2. **Subscription:** `Azure for Students` (veya ücretsiz katman).
3. **Region:** Türkiye'den en düşük gecikme sırası (öğrenci aboneliğinin izinli 5 bölgesi içinde en üsttekini seç):
   `swedencentral` > `westeurope` > `germanywestcentral` > `italynorth` > `francecentral`
4. **Pricing tier:**
   - **Standard S0 (Önerilen):** \$100/yıl öğrenci kredisinden düşer (LLM artık Gemini Free olduğu için kredi yalnızca sese gider); HD sesler ve yüksek hız limiti açık.
   - **Free F0:** Her ay yenilenen 5 saat STT/Telaffuz + 500.000 karakter Neural TTS (\$0 kredi).
5. Kaynak oluştuktan sonra sol menüden **Keys and Endpoint** → **KEY 1** ve **Location/Region** değerini kopyala.
6. Uygulamada **Ayarlar → 1. Azure AI Speech** altına yapıştır → **Bağlantıyı Test Et** → **Değişiklikleri Kaydet**.

---

## 2. Google AI Studio — Gemini Free Anahtarı (Zorunlu · Birincil LLM)

1. [Google AI Studio API Keys](https://aistudio.google.com/apikey) sayfasına kişisel Google hesabınla gir (**kredi kartı gerekmez**).
2. **Create API key** butonuna tıkla ve `AIza…` ile başlayan anahtarı kopyala.
3. Uygulamada **Ayarlar → 2. Google AI Studio — Gemini Free** altına yapıştır.
4. Model seçimi varsayılan olarak **`gemini-3.5-flash-lite`** seçilidir (en hızlı + ücretsiz katmanda yüksek verim). İstersen alternatif olarak `gemini-helium` veya `gemini-3.8-flash` çipini deneyebilirsin.
5. **AI Yönlendirme Modu** varsayılan olarak **`Gemini Free`** gelir.
6. **Bağlantıyı Test Et** → **Değişiklikleri Kaydet**.

---

## 3. Google Drive (`drive.file`) Otomatik Yedekleme Kurulumu (2 Dakika, İsteğe Bağlı)

Uygulama yalnızca kendi oluşturduğu `ChaoMandarin_Backup/` klasörüne erişir (`drive.file` kapsamı — Drive'ındaki diğer dosyaları **göremez**).

### Adım 3.1: Google Cloud Projesi ve Drive API
1. [Google Cloud Console](https://console.cloud.google.com) → yeni proje oluştur (ör. `chao-mandarin-backup`).
2. **APIs & Services → Library** → **Google Drive API** arat → **Enable**.

### Adım 3.2: OAuth Consent Screen (Test Kullanıcısı)
1. **APIs & Services → OAuth consent screen** → **External** seç → **Create**.
2. App name (`CHAO Mandarin`), User support email ve Developer contact email olarak kendi Gmail adresini yaz → kaydet.
3. **Audience / Test users** → **Add users** → **kendi Gmail adresini** ekle (bu sayede Play Store doğrulaması gerekmez).

### Adım 3.3: Debug/Release Keystore SHA-1 Parmak İzini Al
Bilgisayarında (APK'yı derlediğin ortamda) şu komutu çalıştır:
```bash
keytool -list -v -alias androiddebugkey -keystore ~/.android/debug.keystore -storepass android -keypass android | grep SHA1
```
Kendi imzalama anahtarını (release keystore) kullanırsan `-keystore /yol/anahtar.jks -alias <alias>` kullan.

### Adım 3.4: Android OAuth Client ID Oluştur
1. **APIs & Services → Credentials → + Create Credentials → OAuth client ID**.
2. **Application type:** `Android`
3. **Package name:** `com.chao.mandarin`
4. **SHA-1 certificate fingerprint:** Adım 3.3'teki SHA-1 değerini yapıştır → **Create**.
5. Uygulama içinden **Ayarlar → 4. Google Drive Yedekleme → Google Drive'a Bağlan** butonuna bas ve kendi Gmail hesabınla izin ver.
6. **Wi-Fi'da Otomatik Arşivle** anahtarını açtığında `WorkManager` günde bir kez yalnızca Wi-Fi üzerinde tamamlanan oturum seslerini AAC/M4A'ya sıkıştırıp (`~1/10` boyut) `ChaoMandarin_Backup/` klasörüne yükler, **SHA-256 doğruladıktan sonra** S23'teki yerel WAV dosyalarını siler.

> **Yedek Seçenek:** OAuth kurmak istemezsen **Dışa Aktar (JSON)** ve **İçe Aktar (JSON)** butonlarıyla tüm oturum, FSRS kartları ve hata geçmişini her zaman tek tıkla yedekleyebilirsin.

---

## 4. Samsung Galaxy S23'e Kurulum

APK dosyası: `app/build/outputs/apk/debug/app-debug.apk`

- **USB + ADB ile:**
  ```bash
  adb install -r app/build/outputs/apk/debug/app-debug.apk
  ```
- **Manuel:** APK dosyasını S23'e kopyalayıp Dosyalarım üzerinden dokunarak kur (bilinmeyen uygulama yükleme izni isteyebilir).
- **Mikrofon İpucu (One UI 8.5):** Uygulamada mikrofon kaynağı varsayılan `VOICE_RECOGNITION`'dır (Samsung AGC ton bozulmasını azaltır). Gerekirse Ayarlar'dan `UNPROCESSED` seçeneğini deneyebilirsin.

---

## 5. Sorun Giderme

| Belirti | Sebep / Çözüm |
|---|---|
| `Gemini HTTP 429` | Ücretsiz katman anlık hız sınırı doldu. Uygulama `Retry-After` başlığına göre 1,5–6 sn bekleyip otomatik 1 kez tekrar dener; yine aşılırsa ~1 dk bekleyip devam et. |
| Azure Speech `HTTP 401/403` | KEY 1 veya region kodu uyuşmuyor olabilir; Azure Portal'daki Location ile Ayarlar'daki küçük harfli region (`swedencentral`) birebir aynı olmalı. |
| Google Drive bağlantı hatası (`DEVELOPER_ERROR` / `10`) | Cloud Console'daki Android OAuth Client ID'nin paket adı `com.chao.mandarin` olmalı ve SHA-1 parmak izi telefondaki APK'nın imzasıyla birebir eşleşmeli. Gmail'in Test Users listesinde olduğundan emin ol. |
| Eski arşivlenmiş ses oynatılamıyor | Google Drive oturum süren dolmuş olabilir; Ayarlar'dan **Google Drive'a Bağlan** butonuna bir kez dokununca anında tekrar çekilir. |
| Çince yerine farklı dil algılanıyor | `Çince Konuş` mikrofonu `zh-CN` kilitlidir; Türkçe soru sormak için Rol Yapma alt barındaki **`A中`** butonunu kullan. |
