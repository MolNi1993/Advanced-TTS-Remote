<p align="center">
  <img src="docs/icon.png" width="112" alt="Advanced TTS Remote ऐप का आइकन">
</p>

<h1 align="center">Advanced TTS Remote</h1>

<p align="center">
  <b>PC पर दस्तावेज़ों को ऑडियोबुक बनाएँ – Android फ़ोन से भेजें, नियंत्रित करें और सुनें</b><br>
  फ़ाइलें और टेक्स्ट भेजें · रूपांतरण नियंत्रित करें · सुनें या डाउनलोड करें · Wi-Fi और Tailscale · 11 भाषाएँ · कोई क्लाउड नहीं
</p>

<p align="center">
  <a href="LICENSE"><img alt="License: Apache-2.0" src="https://img.shields.io/badge/License-Apache--2.0-blue"></a>
  <img alt="Android 10+" src="https://img.shields.io/badge/Android-10%2B-3DDC84">
  <a href="../../releases/latest"><img alt="Version 2.0" src="https://img.shields.io/badge/Version-2.0-success"></a>
  <img alt="Internet: your own PC only" src="https://img.shields.io/badge/Internet-your%20own%20PC%20only-lightgrey">
</p>

<p align="center">
  <a href="README.md">English</a> ·
  <a href="README.fr.md">Français</a> ·
  <a href="README.de.md">Deutsch</a> ·
  <a href="README.ru.md">Русский</a> ·
  <a href="README.zh.md">中文</a> ·
  <b>हिन्दी</b>
</p>

---

यह ऐप Windows के टेक्स्ट-टू-स्पीच प्रोग्राम [Advanced TTS](https://github.com/MolNi1993/Advanced-TTS) का रिमोट कंट्रोल है। PC अपने ही ग्राफ़िक्स कार्ड पर AI वाक् मॉडल से काम करता है; फ़ोन दस्तावेज़ भेजता है,
प्रगति दिखाता है और तैयार MP3 फ़ाइलें चलाता है। न क्लाउड, न खाता: फ़ोन सीधे आपके PC से बात करता है।

**डाउनलोड:** APK [Releases पेज](../../releases/latest) पर है। Android 10 या नया और Windows PC पर [Advanced TTS 3.0 या नया](https://github.com/MolNi1993/Advanced-TTS/releases/latest) चाहिए।

## स्क्रीनशॉट

| QR कोड से जोड़ना | रूपांतरण जारी | दूसरे ऐप से फ़ाइल साझा करना |
|---|---|---|
| ![QR कोड से जोड़ना](docs/screenshots/hi/01-pair.png) | ![रूपांतरण जारी](docs/screenshots/hi/02-convert.png) | ![दूसरे ऐप से फ़ाइल साझा करना](docs/screenshots/hi/03-share.png) |

| टेक्स्ट बदलना | लाइब्रेरी | सेटिंग्स |
|---|---|---|
| ![टेक्स्ट बदलना](docs/screenshots/hi/04-text.png) | ![लाइब्रेरी](docs/screenshots/hi/05-library.png) | ![सेटिंग्स](docs/screenshots/hi/06-settings.png) |

## सुविधाएँ

- **भेजना:** फ़ाइलें चुनें या किसी भी ऐप से साझा करें (TXT, PDF, DOC, DOCX, Samsung Notes), या टेक्स्ट लिखें और पेस्ट करें
- **नियंत्रण:** शुरू करें, रोकें, जारी रखें और रद्द करें; असली टेक्स्ट खंडों में प्रगति और शेष समय, सूचना में भी
- **कहीं से भी कतार में:** रूपांतरण के दौरान भेजी गई चीज़ें ठीक उसके बाद शुरू होती हैं; PC बंद हो तो ऐप प्रतीक्षा करता है और बाद में भेजता है
- **11 भाषाओं में वाचन:** भाषा की स्वचालित पहचान या एक तय भाषा, हर भाषा के लिए अलग आवाज़ (Advanced TTS 4.0 से)
- **आवाज़ और आउटपुट:** टेक्स्ट की भाषा, आवाज़ें, गति, MP3 गुणवत्ता और विभाजन, PC तक जाए बिना
- **सुनना:** MP3 फ़ाइलें सीधे PC से, पृष्ठभूमि में भी, याद रखी गई स्थिति और 2× तक की गति के साथ
- **डाउनलोड:** MP3 फ़ाइलें `Music/Advanced TTS` में सहेजें और बिना कनेक्शन सुनें
- **11 भाषाओं में ऐप:** अंग्रेज़ी, जर्मन, मंदारिन चीनी, हिन्दी, स्पेनिश, फ़्रेंच, अरबी, बांग्ला, पुर्तगाली, रूसी और उर्दू, पहली शुरुआत पर चुनें; हल्की और गहरी थीम

## कनेक्ट करना

| मार्ग | कब | ज़रूरत |
|---|---|---|
| Wi-Fi | फ़ोन और PC एक ही नेटवर्क में | कुछ नहीं |
| Tailscale | घर से बाहर, राउटर में पोर्ट खोले बिना | फ़ोन और PC पर [Tailscale](https://tailscale.com), एक ही खाता |

1. PC पर Advanced TTS में *टूल्स → रिमोट एक्सेस (Android)* खोलें, रिमोट एक्सेस चालू करें और *QR कोड दिखाएँ* चुनें।
2. अगर Windows फ़ायरवॉल पहुँच रोकता है, तो उसी विंडो के फ़ायरवॉल बटन से अनुमति दें।
3. ऐप में *QR कोड स्कैन करें* दबाएँ। यह केवल एक बार करना होता है।

ऐप सभी ज्ञात पतों को एक साथ जाँचता है, Wi-Fi को प्राथमिकता देता है और नेटवर्क बदलने पर खुद मार्ग बदल लेता है।

## गोपनीयता और सुरक्षा

- ऐप केवल जोड़े गए PC से संपर्क करता है। न विज्ञापन, न विश्लेषण, न तृतीय-पक्ष सेवाएँ।
- कनेक्शन एन्क्रिप्टेड है (TLS)। ऐप केवल वही प्रमाणपत्र स्वीकार करता है जिसका फ़िंगरप्रिंट QR कोड में था।
- QR कोड का एक-बार का कोड पाँच मिनट और एक ही जोड़ के लिए मान्य है। हर फ़ोन को अपनी अलग कुंजी मिलती है, जिसे PC पर कभी भी हटाया जा सकता है।
- कैमरा केवल QR कोड स्कैन करने के लिए है; कोड पेस्ट भी किया जा सकता है।

इंटरफ़ेस का तकनीकी विवरण (अंग्रेज़ी में): Advanced TTS रिपॉज़िटरी में [Remote access](https://github.com/MolNi1993/Advanced-TTS/blob/main/docs/REMOTE-ACCESS.md)।

## सोर्स कोड से बनाना

JDK 17 या नया और Android SDK (प्लेटफ़ॉर्म 37) चाहिए।

```
./gradlew :app:assembleGithubRelease
```

`signing/signing.properties` फ़ाइल के बिना APK पर हस्ताक्षर नहीं होते। परीक्षण पूरे ऐप को नकली आवाज़ वाले असली Advanced TTS सर्वर के साथ चलाते हैं; इसके लिए Python 3.12 और
उसकी `requirements.txt` के पैकेज चाहिए:

```
ADVANCED_TTS_DIR=../Advanced-TTS ./gradlew :app:testGithubDebugUnitTest
```

## प्रोजेक्ट की संरचना

```
app/src/main/java/app/advancedttsremote/
  data/      जोड़ना, PC की स्थिति, सहेजी गई सेटिंग्स
  net/       एन्क्रिप्टेड कनेक्शन, मार्ग का चुनाव, स्थानांतरण
  service/   रूपांतरण के दौरान सूचना, ऑडियो प्लेबैक
  ui/        इंटरफ़ेस (Jetpack Compose)
app/src/main/res/values*/   11 भाषाओं में पाठ
app/src/test/               असली सर्वर के साथ परीक्षण
tests/device_test.py        डिवाइस या एमुलेटर पर तैयार APK का परीक्षण
```

## लाइसेंस

[Apache License 2.0](LICENSE)। उपयोग की गई लाइब्रेरी [`THIRD_PARTY_LICENSES.md`](THIRD_PARTY_LICENSES.md) में सूचीबद्ध हैं; सभी का लाइसेंस यही है।

## ज्ञात सीमाएँ

- PC चालू होना चाहिए और Advanced TTS चल रहा होना चाहिए; ऐप PC को जगा नहीं सकता।
- फ़ोन या PC पर कोई दूसरा VPN कनेक्शन रोक सकता है। Android एक समय में केवल एक सक्रिय VPN की अनुमति देता है।
- PC पर Advanced TTS 3 होने पर वाक् आउटपुट केवल जर्मन और अंग्रेज़ी में मिलता है।
