<p align="center">
  <img src="docs/icon.png" width="112" alt="Icône de l’application Advanced TTS Remote">
</p>

<h1 align="center">Advanced TTS Remote</h1>

<p align="center">
  <b>Transformer des documents en livres audio sur le PC – envoyés, pilotés et écoutés depuis votre téléphone Android</b><br>
  envoyer fichiers et textes · piloter la conversion · écouter ou télécharger · Wi-Fi et Tailscale · 11 langues · sans cloud
</p>

<p align="center">
  <a href="LICENSE"><img alt="License: Apache-2.0" src="https://img.shields.io/badge/License-Apache--2.0-blue"></a>
  <img alt="Android 10+" src="https://img.shields.io/badge/Android-10%2B-3DDC84">
  <a href="../../releases/latest"><img alt="Version 2.0" src="https://img.shields.io/badge/Version-2.0-success"></a>
  <img alt="Internet: your own PC only" src="https://img.shields.io/badge/Internet-your%20own%20PC%20only-lightgrey">
</p>

<p align="center">
  <a href="README.md">English</a> ·
  <b>Français</b> ·
  <a href="README.de.md">Deutsch</a> ·
  <a href="README.ru.md">Русский</a> ·
  <a href="README.zh.md">中文</a> ·
  <a href="README.hi.md">हिन्दी</a>
</p>

---

Cette application est la télécommande d’[Advanced TTS](https://github.com/MolNi1993/Advanced-TTS), le programme de synthèse vocale pour Windows. Le PC effectue le calcul avec
un modèle vocal d’IA sur sa propre carte graphique ; le téléphone envoie les documents, affiche la progression et lit les fichiers MP3
terminés. Ni cloud ni compte : le téléphone communique directement avec votre PC.

**Téléchargement :** l’APK se trouve sur la [page Releases](../../releases/latest). Nécessite Android 10 ou version ultérieure et [Advanced TTS 3.0 ou version ultérieure](https://github.com/MolNi1993/Advanced-TTS/releases/latest) sur un PC Windows.

## Captures d’écran

| Association par code QR | Conversion en cours | Partager un fichier depuis une autre application |
|---|---|---|
| ![Association par code QR](docs/screenshots/fr/01-pair.png) | ![Conversion en cours](docs/screenshots/fr/02-convert.png) | ![Partager un fichier depuis une autre application](docs/screenshots/fr/03-share.png) |

| Convertir du texte | Bibliothèque | Paramètres |
|---|---|---|
| ![Convertir du texte](docs/screenshots/fr/04-text.png) | ![Bibliothèque](docs/screenshots/fr/05-library.png) | ![Paramètres](docs/screenshots/fr/06-settings.png) |

## Fonctions

- **Envoyer :** choisir des fichiers ou les partager depuis n’importe quelle application (TXT, PDF, DOC, DOCX, Samsung Notes), saisir ou
  coller du texte
- **Piloter :** démarrer, mettre en pause, reprendre et annuler ; progression en segments de texte réels et temps restant, aussi dans une
  notification
- **Mettre en file d’attente à distance :** ce qui arrive pendant une conversion démarre juste après ; si le PC est éteint, l’application
  attend et envoie plus tard
- **Lecture en 11 langues :** langue détectée automatiquement ou fixée, avec une voix pour chacune (à partir d’Advanced TTS 4.0)
- **Voix et sortie :** langue du texte, voix, vitesse, qualité MP3 et découpage, sans se déplacer jusqu’au PC
- **Écouter :** lire les fichiers MP3 directement depuis le PC, même en arrière-plan, avec position mémorisée et vitesse jusqu’à 2×
- **Télécharger :** enregistrer les MP3 dans `Music/Advanced TTS` et les écouter sans connexion
- **Application en 11 langues :** anglais, allemand, mandarin (chinois), hindi, espagnol, français, arabe, bengali, portugais, russe et ourdou, à choisir au
  premier lancement ; thème clair et sombre

## Connexion

| Voie | Quand | Condition |
|---|---|---|
| Wi-Fi | téléphone et PC sur le même réseau | aucune |
| Tailscale | en déplacement, sans ouvrir de port sur le routeur | [Tailscale](https://tailscale.com) sur le téléphone et le PC, même compte |

1. Sur le PC, dans Advanced TTS, ouvrez *Outils → Accès à distance (Android)*, activez l’accès à distance et choisissez *Afficher le code QR*.
2. Si le pare-feu Windows bloque l’accès, utilisez le bouton d’autorisation du pare-feu dans la même fenêtre.
3. Dans l’application, touchez *Scanner le code QR*. Une seule fois suffit.

L’application teste toutes les adresses connues en même temps, préfère le Wi-Fi et change de voie d’elle-même quand le réseau change.

## Confidentialité et sécurité

- L’application ne contacte que le PC associé. Pas de publicité, pas d’analyse, pas de services tiers.
- La connexion est chiffrée (TLS). L’application n’accepte que le certificat dont l’empreinte figurait dans le code QR.
- Le code à usage unique est valable cinq minutes et pour une seule association. Chaque téléphone reçoit sa propre clé d’accès, qui peut être
  supprimée à tout moment sur le PC.
- L’appareil photo ne sert qu’à scanner le code QR ; il est aussi possible de coller le code.

Détails techniques de l’interface (en anglais) : [Remote access](https://github.com/MolNi1993/Advanced-TTS/blob/main/docs/REMOTE-ACCESS.md) dans le dépôt d’Advanced TTS.

## Compiler à partir du code source

Nécessite JDK 17 ou version ultérieure et le SDK Android (plateforme 37).

```
./gradlew :app:assembleGithubRelease
```

Sans le fichier `signing/signing.properties`, l’APK n’est pas signé. Les tests pilotent toute l’application face au vrai serveur
d’Advanced TTS avec une voix factice ; ils nécessitent Python 3.12 avec les paquets de son fichier `requirements.txt` :

```
ADVANCED_TTS_DIR=../Advanced-TTS ./gradlew :app:testGithubDebugUnitTest
```

## Structure du projet

```
app/src/main/java/app/advancedttsremote/
  data/      association, état du PC, réglages enregistrés
  net/       connexion chiffrée, choix de la voie, transferts
  service/   notification pendant la conversion, lecture audio
  ui/        interface (Jetpack Compose)
app/src/main/res/values*/   textes en 11 langues
app/src/test/               tests face au vrai serveur
tests/device_test.py        test de l’APK final sur appareil ou émulateur
```

## Licence

[Licence Apache 2.0](LICENSE). Les bibliothèques utilisées sont énumérées dans [`THIRD_PARTY_LICENSES.md`](THIRD_PARTY_LICENSES.md) ; toutes ont la
même licence.

## Limites connues

- Le PC doit être allumé et Advanced TTS lancé ; l’application ne peut pas le réveiller.
- Un autre VPN sur le téléphone ou le PC peut bloquer la connexion. Android n’autorise qu’un seul VPN actif à la fois.
- Avec Advanced TTS 3 sur le PC, la voix de synthèse se limite à l’allemand et à l’anglais.
