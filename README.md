# Thor'sToll

Şüşə və su temalı, native Android alət dəsti. Kotlin və Jetpack Compose ilə yazılır, ona görə WebView yoxdur və açılış yüngüldür.

## Nə var

- QR kod: mətn və ya link
- TikTok linkindən su nişansız video (yalnız saxlamağa haqqın olan videolar)
- Şəkil: kəsmə, kiçiltmə, JPG / PNG / WEBP
- Şəbəkə: IP, Wi-Fi, ping, qısa sürət nümunəsi
- Sensor yoxlaması: akselerometr, giroskop, kompas, işıq, yaxınlıq, mikrofon, dinamik, kamera, toxunma
- Dil: Az / Tr / Eng
- Lite mod, işıqlı, qaranlıq və xüsusi rəng
- Hər açılışda təsadüfi alət pəncərəsi və animasiyalı menyu

Profil şəkli: `brand/thorstoll-profile.png`

## GitHub-da APK

1. GitHub-da boş bir repo yarat.
2. Bu qovluğun **içindəkiləri** yüklə. `.github` qovluğu gizlidir, amma mütləq getməlidir. Ən təmiz yol:

```bash
cd ThorsToll
git init
git add .
git commit -m "Thor'sToll"
git branch -M main
git remote add origin https://github.com/ISTIFADECI/REPO.git
git push -u origin main
```

3. Repoda **Actions** bölməsinə keç.
4. **Build APK** işi bitəndə **ThorsToll-apk** faylını endir.
5. Telefonun ayarlarında naməlum mənbəyə icazə verib APK-nı quraşdır.

İlk yığılma bir neçə dəqiqə çəkə bilər. SDK və Gradle o zaman endirilir.
