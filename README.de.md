<p align="center">
  <img src="docs/icon.png" width="112" alt="App-Symbol von Advanced TTS Remote">
</p>

<h1 align="center">Advanced TTS Remote</h1>

<p align="center">
  <b>Dokumente am PC in Hörbücher verwandeln – vom Android-Handy aus gesendet, gesteuert und gehört</b><br>
  Dateien und Texte senden · Umwandlung steuern · anhören oder herunterladen · WLAN und Tailscale · 11 Sprachen · keine Cloud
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
  <b>Deutsch</b> ·
  <a href="README.ru.md">Русский</a> ·
  <a href="README.zh.md">中文</a> ·
  <a href="README.hi.md">हिन्दी</a>
</p>

---

Diese App ist die Fernbedienung für [Advanced TTS](https://github.com/MolNi1993/Advanced-TTS), das Vorleseprogramm für Windows. Der PC rechnet mit einem KI-Sprachmodell auf
der eigenen Grafikkarte; das Handy sendet die Dokumente, zeigt den Fortschritt und spielt die fertigen MP3-Dateien. Es gibt keine
Cloud und kein Konto: Das Handy spricht direkt mit Ihrem PC.

**Download:** Die APK liegt auf der [Releases-Seite](../../releases/latest). Benötigt Android 10 oder neuer und [Advanced TTS ab Version 3.0](https://github.com/MolNi1993/Advanced-TTS/releases/latest) auf einem Windows-PC.

## Bildschirmfotos

| Koppeln per QR-Code | Laufende Umwandlung | Datei aus einer anderen App teilen |
|---|---|---|
| ![Koppeln per QR-Code](docs/screenshots/de/01-pair.png) | ![Laufende Umwandlung](docs/screenshots/de/02-convert.png) | ![Datei aus einer anderen App teilen](docs/screenshots/de/03-share.png) |

| Text umwandeln | Bibliothek | Einstellungen |
|---|---|---|
| ![Text umwandeln](docs/screenshots/de/04-text.png) | ![Bibliothek](docs/screenshots/de/05-library.png) | ![Einstellungen](docs/screenshots/de/06-settings.png) |

## Funktionen

- **Senden:** Dateien auswählen oder aus jeder anderen App teilen (TXT, PDF, DOC, DOCX, Samsung Notes), Text eintippen oder einfügen
- **Steuern:** starten, pausieren, fortsetzen und abbrechen; Fortschritt in echten Textabschnitten und Restzeit, auch als Benachrichtigung
- **Einreihen von unterwegs:** Was während einer Umwandlung eintrifft, startet direkt danach; ist der PC aus, wartet die App und sendet später
- **Vorlesen in 11 Sprachen:** automatisch erkannt oder fest eingestellt, mit eigener Stimme je Sprache (ab Advanced TTS 4.0)
- **Stimme und Ausgabe:** Textsprache, Stimmen, Tempo, MP3-Qualität und Aufteilung ändern, ohne zum PC zu gehen
- **Anhören:** MP3-Dateien direkt vom PC hören, auch im Hintergrund, mit gemerkter Position und bis zu doppeltem Tempo
- **Herunterladen:** MP3-Dateien nach `Musik/Advanced TTS` speichern und ohne Verbindung hören
- **App in 11 Sprachen:** Englisch, Deutsch, Mandarin (Chinesisch), Hindi, Spanisch, Französisch, Arabisch, Bengalisch, Portugiesisch, Russisch
  und Urdu, Auswahl beim ersten Start; helles und dunkles Design

## Verbinden

| Weg | Wann | Voraussetzung |
|---|---|---|
| WLAN | Handy und PC im selben Netz | keine |
| Tailscale | unterwegs, ohne Portfreigabe im Router | [Tailscale](https://tailscale.com) auf Handy und PC, gleiches Konto |

1. Am PC in Advanced TTS *Extras → Fernzugriff (Android)* öffnen, den Fernzugriff einschalten und *QR-Code anzeigen* wählen.
2. Falls die Windows-Firewall den Zugriff blockiert: Knopf *Windows-Firewall freigeben* im selben Fenster.
3. In der App *QR-Code scannen* antippen. Das ist nur einmal nötig.

Die App prüft alle bekannten Adressen gleichzeitig, bevorzugt das WLAN und wechselt bei Netzänderungen selbst.

## Datenschutz und Sicherheit

- Die App nimmt nur Kontakt zum gekoppelten PC auf. Keine Werbung, keine Auswertung, keine fremden Dienste.
- Die Verbindung ist verschlüsselt (TLS). Die App akzeptiert nur das Zertifikat, dessen Fingerabdruck im QR-Code stand.
- Der Einmalcode im QR-Code gilt fünf Minuten und für eine Kopplung. Jedes Handy bekommt einen eigenen Zugangsschlüssel, der sich am
  PC jederzeit entfernen lässt.
- Die Kamera dient nur zum Scannen des QR-Codes; der Code lässt sich auch einfügen.

Technische Einzelheiten der Schnittstelle: [Fernzugriff](https://github.com/MolNi1993/Advanced-TTS/blob/main/docs/FERNZUGRIFF.md) im Repository von Advanced TTS.

## Aus dem Quellcode bauen

Benötigt JDK 17 oder neuer und das Android SDK (Plattform 37).

```
./gradlew :app:assembleGithubRelease
```

Ohne die Datei `signing/signing.properties` bleibt die APK unsigniert. Die Tests bedienen die ganze App gegen den echten Server von
Advanced TTS mit einer Sprach-Attrappe; dafür wird Python 3.12 mit den Paketen aus dessen `requirements.txt` gebraucht:

```
ADVANCED_TTS_DIR=../Advanced-TTS ./gradlew :app:testGithubDebugUnitTest
```

## Projektstruktur

```
app/src/main/java/app/advancedttsremote/
  data/      Kopplung, Zustand des PCs, gespeicherte Einstellungen
  net/       verschlüsselte Verbindung, Wahl des Wegs, Übertragungen
  service/   Benachrichtigung während der Umwandlung, Wiedergabe
  ui/        Oberfläche (Jetpack Compose)
app/src/main/res/values*/   Texte in 11 Sprachen
app/src/test/               Tests gegen den echten Server
tests/device_test.py        Test der fertigen APK auf Gerät oder Emulator
```

## Lizenz

[Apache License 2.0](LICENSE). Die verwendeten Bibliotheken stehen in [`THIRD_PARTY_LICENSES.md`](THIRD_PARTY_LICENSES.md); alle haben dieselbe
Lizenz.

## Bekannte Grenzen

- Der PC muss eingeschaltet sein und Advanced TTS laufen; die App kann ihn nicht aufwecken.
- Ein weiteres VPN auf Handy oder PC kann die Verbindung blockieren. Android erlaubt nur ein aktives VPN gleichzeitig.
- Mit Advanced TTS 3 auf dem PC gibt es die Sprachausgabe nur auf Deutsch und Englisch.
