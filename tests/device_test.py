"""Prüft die installierte APK auf einem Gerät oder Emulator gegen Advanced TTS mit Sprach-Attrappe.

Aufruf: python tests/device_test.py <adb> <gerät> <apk> <ordner von Advanced TTS> <ausgabeordner> [--lang en]
Mit --old <apk> wird zuerst diese ältere Version installiert und gekoppelt und dann aktualisiert.
"""
import argparse
import re
import subprocess
import sys
import time
import traceback
import xml.etree.ElementTree as ET
from pathlib import Path

ap = argparse.ArgumentParser()
for name in ("adb", "serial", "apk", "project", "out"):
    ap.add_argument(name)
ap.add_argument("--lang", default="en")
ap.add_argument("--package", default="app.advancedttsremote")
ap.add_argument("--pc-app", default="Advanced TTS")
ap.add_argument("--no-language-screen", action="store_true")
ap.add_argument("--old", help="ältere APK, von der aktualisiert wird")
ap.add_argument("--old-class", help="Startklasse der älteren APK (Symbol auf dem Startbildschirm)")
A = ap.parse_args()
ADB, SERIAL, APK, PROJECT, OUT, PKG = A.adb, A.serial, A.apk, A.project, Path(A.out), A.package
OUT.mkdir(parents=True, exist_ok=True)
CLS = "app.advancedttsremote"  # Klassen behalten ihren Namen, auch wenn eine Ausgabe eine andere Paketkennung hat
PORT = 48777
RES = Path(__file__).resolve().parents[1] / "app/src/main/res"
TEXTS = {n.get("name"): n.text.replace("\\'", "'").replace('\\"', '"') for n in ET.parse(RES / ("values" if A.lang == "en" else f"values-{A.lang}") / "strings.xml").getroot()}
NATIVE = dict(re.findall(r'"(\w\w)" to "([^"]+)"', (RES.parent / "java/app/advancedttsremote/Language.kt").read_text(encoding="utf-8")))
t_num = "1,5" if A.lang in ("de", "es", "fr", "pt", "ru") else "1.5"


def t(name, *args):
    """Text der App in der geprüften Sprache."""
    s = TEXTS[name]
    for i, a in enumerate(args, 1):
        s = s.replace(f"%{i}$s", str(a)).replace(f"%{i}$d", str(a))
    return s


results = []


def adb(*a, raw=False, timeout=60, check=False):
    r = subprocess.run([ADB, "-s", SERIAL, *a], capture_output=True, timeout=timeout)
    if check and r.returncode:
        raise RuntimeError(r.stderr.decode("utf-8", "replace"))
    return r.stdout if raw else r.stdout.decode("utf-8", "replace") + r.stderr.decode("utf-8", "replace")


def sh(cmd, **k):
    return adb("shell", cmd, **k)


def ok(name, cond, info=""):
    results.append((name, bool(cond)))
    print(("ok     " if cond else "FEHLER ") + name + ("" if cond else f"  {str(info)[:600]}"), flush=True)
    if not cond:
        shot("fehler-" + re.sub(r"\W+", "-", name)[:40])


def shot(name):
    (OUT / f"{name}.png").write_bytes(adb("exec-out", "screencap", "-p", raw=True))


def nodes():
    for _ in range(4):
        sh("uiautomator dump /sdcard/ui.xml")
        data = adb("exec-out", "cat", "/sdcard/ui.xml", raw=True)
        try:
            return [n.attrib for n in ET.fromstring(data.decode("utf-8")).iter("node")]
        except (ET.ParseError, UnicodeDecodeError):
            time.sleep(0.5)
    return []


def find(text, exact=True, last=False):
    hits = [n for n in nodes() if any((v == text) if exact else (text in v) for v in (n["text"], n["content-desc"]))]
    return (hits[-1] if last else hits[0]) if hits else None


def wait(text, timeout=25, exact=False):
    end = time.time() + timeout
    while time.time() < end:
        n = find(text, exact)
        if n:
            return n
        time.sleep(0.4)
    raise AssertionError(f"„{text}“ erscheint nicht; sichtbar: {[n['text'] for n in nodes() if n['text']]}")


def tap(text, exact=True, last=False, timeout=25):
    wait(text, timeout, exact)
    n = find(text, exact, last)
    x1, y1, x2, y2 = map(int, re.findall(r"\d+", n["bounds"]))
    sh(f"input tap {(x1 + x2) // 2} {(y1 + y2) // 2}")
    time.sleep(0.8)


def until(name, fn, timeout=30):
    end = time.time() + timeout
    v = None
    while time.time() < end:
        v = fn()
        if v:
            ok(name, True)
            return v
        time.sleep(0.5)
    ok(name, False, v)
    return None


class Pc:
    def __init__(self):
        self.p = subprocess.Popen([sys.executable, "tests/remote_demo.py", str(OUT / "pc"), "8", str(PORT)], cwd=PROJECT, stdin=subprocess.PIPE,
                                  stdout=subprocess.PIPE, stderr=open(OUT / "pc.err", "wb"))
        while b"READY" not in self.p.stdout.readline():
            if self.p.poll() is not None:
                raise RuntimeError("Advanced TTS startet nicht")

    def cmd(self, c):
        self.p.stdin.write((c + "\n").encode())
        self.p.stdin.flush()
        return self.p.stdout.readline().decode().strip()


def share(name, content, mime="text/plain", start_wait=None):
    f = OUT / "share.tmp"
    f.write_bytes(content)
    adb("push", str(f), f"/sdcard/Download/{name}")
    sh(f"content call --uri content://media --method scan_volume --arg external_primary")
    q = ""
    for _ in range(20):
        q = sh(f"content query --uri content://media/external/file --projection _id:_display_name --where \"_display_name='{name}'\"")
        if "_id=" in q:
            break
        time.sleep(0.5)
    fid = re.search(r"_id=(\d+)", q).group(1)
    sh(f"am start -n {PKG}/{CLS}.ShareActivity -a android.intent.action.SEND -d content://media/external/file/{fid} -t {mime} --eu android.intent.extra.STREAM content://media/external/file/{fid} --grant-read-uri-permission")
    wait(start_wait or t("send_title"))


def run():
    print("Android", sh("getprop ro.build.version.release").strip(), "API", sh("getprop ro.build.version.sdk").strip())
    adb("uninstall", PKG)
    ok("Installation", "Success" in adb("install", "-r", A.old or APK, timeout=180))
    start = f"{PKG}/{A.old_class or CLS + '.MainActivity'}"  # Eintrag, auf den das Symbol zeigt
    adb("reverse", f"tcp:{PORT}", f"tcp:{PORT}")
    pc = Pc()
    try:
        sh("logcat -c")
        for _ in range(20):  # kurz nach dem Hochfahren kennt Android die neue App noch nicht
            if "Error" not in sh(f"am start -W -n {start}"):
                break
            time.sleep(3)
        if not A.no_language_screen:
            wait(NATIVE["en"])
            shot("00-sprache")
            tap(NATIVE[A.lang])
        wait(t("pair_title"))
        shot("01-koppeln")
        ok("App startet", True)

        # Scanner öffnen
        sh(f"pm grant {PKG} android.permission.CAMERA")
        tap(t("scan"))
        time.sleep(3)
        ok("Scanner öffnet", "CaptureActivity" in sh("dumpsys activity activities | grep -i ResumedActivity"), sh("dumpsys activity activities | grep -i ResumedActivity"))
        shot("02-scanner")
        sh("input keyevent BACK")
        time.sleep(1)

        # Code eintippen (Textfeld im Dialog)
        link = pc.cmd("pair")
        tap(t("paste"))
        wait(t("paste_label"))
        tap(t("paste_label"), exact=False)
        sh(f"input text '{link}'")
        time.sleep(1)
        shot("03-code")
        tap(t("connect"))
        until("Kopplung per eingegebenem Code", lambda: find(t("empty_title")), 20)
        shot("04-leer")
        if A.old:
            before = sh(f"dumpsys package {PKG} | grep versionName").strip()
            ok("Update", "Success" in adb("install", "-r", APK, timeout=180))
            print("       ", before, "→", sh(f"dumpsys package {PKG} | grep versionName").strip())
            time.sleep(2)
            ok("bisheriges Symbol startet die neue Version", "Error" not in sh(f"am start -W -n {start}"))
            until("Kopplung bleibt nach dem Update erhalten", lambda: find(t("empty_title")) and not find(t("scan")), 25)

        # Text
        tap(t("add_text"))
        wait(t("text_title"))
        n = [x for x in nodes() if x["class"].endswith("EditText")]
        x1, y1, x2, y2 = map(int, re.findall(r"\d+", n[0]["bounds"]))
        sh(f"input tap {(x1 + x2) // 2} {(y1 + y2) // 2}")
        time.sleep(1)
        for _ in range(12):
            sh("input text 'Das%sist%sein%sTest%smit%seinem%slangen%sSatz%sfuer%sdas%sHoerbuch.%sEr%shat%smehrere%sAbschnitte.%s'")
        shot("05-text")
        cpu0 = sh(f"cat /proc/$(pidof {PKG})/stat").split()
        time.sleep(5)
        cpu1 = sh(f"cat /proc/$(pidof {PKG})/stat").split()
        load = (int(cpu1[13]) + int(cpu1[14]) - int(cpu0[13]) - int(cpu0[14])) / 100 / 5
        ok("Textfenster ruht (keine Dauerlast)", load < 0.25, f"CPU {load:.2f}")
        tap(t("send"))  # trotz offener Tastatur erreichbar
        for _ in range(12):
            hit = next((n for n in nodes() if n["text"].lower() in ("zulassen", "allow")), None)
            if hit:
                shot("06-erlaubnis")
                tap(hit["text"])
                break
            time.sleep(0.5)
        until("Umwandlung läuft", lambda: find(t("file_of", 1, 1)), 20)
        until("Vordergrunddienst läuft", lambda: "isForeground=true" in sh(f"dumpsys activity services {PKG}/{CLS}.service.LinkService"), 10)
        ok("Benachrichtigungen erlaubt", "granted=true" in sh(f"dumpsys package {PKG} | grep POST_NOTIFICATIONS"))

        # Teilen während der Umwandlung
        share("Zweites-Kapitel.txt", ("Ein zweiter Text mit einem weiteren Satz. " * 45).encode())
        shot("07-teilen")
        tap(t("send"))
        sh(f"am start -n {PKG}/{CLS}.MainActivity")
        until("geteilte Datei eingereiht", lambda: find(t("queued")), 20)
        shot("08-laeuft")
        share("bild.xyz", b"nichts", "application/octet-stream")
        tap(t("send"))
        time.sleep(1)
        sh(f"am start -n {PKG}/{CLS}.MainActivity")

        # Im Hintergrund fertig werden
        sh("input keyevent HOME")
        time.sleep(2)
        note = sh("dumpsys notification --noredact")
        ok("Fortschritt als Benachrichtigung", t("converting_title", 1, 1)[:-6] in note, re.findall(r"android.title=.*", note)[:6])
        until("Meldung „Umwandlung fertig“ im Hintergrund", lambda: t("done_title") in sh("dumpsys notification --noredact | grep android.title"), 200)
        sh("cmd statusbar expand-notifications")
        time.sleep(1.5)
        shot("09-benachrichtigung")
        sh("cmd statusbar collapse")
        until("Dienst beendet sich danach", lambda: "isForeground=true" not in sh(f"dumpsys activity services {PKG}/{CLS}.service.LinkService"), 40)

        # Bibliothek: vom PC abspielen
        sh(f"am start -n {PKG}/{CLS}.MainActivity")
        tap(t("tab_library"))
        wait("Zweites-Kapitel")
        shot("10-bibliothek")
        tap(t("play"))
        playing = lambda: re.search(r"state=PlaybackState \{state=(PLAYING\(3\)|3)", sh("dumpsys media_session"))  # noqa: E731
        until("Wiedergabe direkt vom PC", playing, 20)
        time.sleep(2)
        shot("11-mini-player")
        sh("input keyevent HOME")
        time.sleep(3)
        ok("Wiedergabe läuft im Hintergrund weiter", playing(), sh("dumpsys media_session | grep -i state="))
        sh(f"am start -n {PKG}/{CLS}.MainActivity")
        time.sleep(1)
        tap(" / 0:", exact=False)  # Zeitanzeige des kleinen Players
        time.sleep(1.5)
        shot("12-player")
        ok("Player-Fenster", find(t("back15")) and find(t_num + "×"))
        tap(t_num + "×")
        ok("Hörtempo", "speed=1.5" in sh("dumpsys media_session"), sh("dumpsys media_session | grep -i speed"))
        sh("input keyevent BACK")
        time.sleep(1)
        tap(t("close"))

        # Herunterladen
        tap(t("download"))
        until("Download in den Musikordner", lambda: ".mp3" in sh(f"ls -la '/sdcard/Music/{A.pc_app}/'"), 25)
        time.sleep(1.5)
        shot("13-geladen")
        name = re.search(r"(\S+\.mp3)", sh(f"ls '/sdcard/Music/{A.pc_app}/'")).group(1)
        local = sh(f"stat -c %s '/sdcard/Music/{A.pc_app}/{name}'").strip()
        ok("Download vollständig", local == str((OUT / "pc/mp3" / name).stat().st_size), f"{name} {local}")

        # Verbindung weg: heruntergeladene Datei bleibt hörbar, Neues wartet
        adb("reverse", "--remove-all")
        pc.cmd("stop")
        until("Ausfall wird gemeldet", lambda: find(t("off_unreachable")), 25)
        tap(t("play"))
        until("Heruntergeladenes ohne PC hörbar", playing, 15)
        shot("14-offline-hoeren")
        tap(t("close"))
        share("Spaeter.txt", b"Kommt spaeter an.")
        shot("15-teilen-offline")
        tap(t("send"))
        sh(f"am start -n {PKG}/{CLS}.MainActivity")
        tap(t("tab_queue"))
        ok("Sendung wartet", wait(t("transfer_waiting")))
        sh(f"am force-stop {PKG}")
        sh(f"am start -W -n {PKG}/{CLS}.MainActivity")
        ok("wartende Sendung übersteht App-Neustart", wait("Spaeter.txt"))
        shot("16-wartet")
        tap(t("tab_library"))
        ok("Heruntergeladenes nach Neustart ohne PC sichtbar", wait("Zweites-Kapitel", 10))
        shot("16b-bibliothek-offline")
        tap(t("play"))
        until("… und hörbar", playing, 15)
        tap(t("close"))
        pc.cmd("start")
        adb("reverse", f"tcp:{PORT}", f"tcp:{PORT}")
        until("Sendung wird nachgeholt und umgewandelt", lambda: (OUT / "pc/mp3/Spaeter.mp3").exists(), 60)

        # Einstellungen, Drehen, dunkles Design
        tap(t("tab_settings"))
        wait(t("voice_for"))
        tap(t("voice_for"))
        tap("Hindi", last=True)  # heißt auf Deutsch und Englisch gleich
        tap("Nina")
        tap("Omar", last=True)
        time.sleep(1.5)
        ok("Stimme für Hindi gewählt", find("Omar") and find("Hindi"))
        ok("… und am PC gespeichert", "libra/omar" in (OUT / "pc/home/settings.json").read_text(encoding="utf-8"))
        shot("17-einstellungen")
        sh("cmd uimode night yes")
        time.sleep(2)
        tap(t("tab_queue"))
        time.sleep(1)
        shot("18-dunkel")
        sh("settings put system accelerometer_rotation 0; settings put system user_rotation 1")
        time.sleep(3)
        shot("19-quer")
        ok("Drehen ohne Absturz", find(t("tab_queue")))
        sh("settings put system user_rotation 0; cmd uimode night no")
        sh("settings put system font_scale 1.5")
        time.sleep(3)
        shot("20-grosse-schrift")
        sh("settings put system font_scale 1.0")
    finally:
        log = adb("logcat", "-d", "-v", "brief", timeout=90)
        (OUT / "logcat.txt").write_text(log, encoding="utf-8")
        crash = [ln for ln in log.splitlines() if "FATAL EXCEPTION" in ln or f"ANR in {PKG}" in ln]
        ok("keine Abstürze im Systemprotokoll", not crash, crash[:3])
        pc.p.kill()


try:
    run()
except Exception as e:  # noqa: BLE001
    traceback.print_exc(file=sys.stdout)
    ok("Ablauf vollständig", False, e)
bad = [n for n, g in results if not g]
print(f"{len(results) - len(bad)}/{len(results)} bestanden", bad or "")
sys.exit(1 if bad else 0)
