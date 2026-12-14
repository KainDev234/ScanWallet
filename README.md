# ScanWallet

Schlichtes Android-Wallet für Kundenkarten – komplett offline.

## Funktionen
- **Scannen** von Barcodes und QR-Codes mit der Kamera (ZXing, ohne Google-Dienste).
- **Originalgetreue Wiedergabe**: Der Code wird im selben Format neu erzeugt
  (QR, EAN-13/8, UPC-A/E, Code 128/39/93, Codabar, ITF, PDF417, Data Matrix, Aztec),
  pixelgenau, schwarz auf weiß mit Ruhezone, darunter der Klartext.
- Jede Karte bekommt einen **eigenen Namen**; Liste alphabetisch, Umbenennen und Löschen in der Kartenansicht.
- **Manuelle Anlage** (Menü ⋮) für Karten, deren Nummer man nur abtippen kann. Das Format wird
  aus der Nummer vorgeschlagen (13 Ziffern mit gültiger Prüfziffer → EAN-13 usw.). Die Legende
  „Welches Format hat meine Karte?" zeigt jedes Format mit Musterbild, Aussehen und typischem Einsatz.
- Beim Anzeigen: Bildschirm bleibt an, optional volle Helligkeit.

## Datenhaltung
- Alle Karten stehen in **einer JSON-Datei `kundenkarten.json`**.
- **Ablageort konfigurierbar** (Einstellungen): App-intern oder ein beliebiger Ordner
  (Storage Access Framework, z. B. `Documents/Kundenkarten`, SD-Karte, Nextcloud-Sync-Ordner …).
- Beim Wechsel werden die Karten mitgenommen; liegt am Ziel schon eine Datei, kann man
  zusammenführen oder die vorhandene übernehmen.
- Ist der Ordner nicht erreichbar, wird **nichts überschrieben**.
- Kein Internet-Recht, keine Cloud-Sicherung.

## Bauen
Voraussetzungen: JDK 17 und Android SDK (Plattform 35) – am einfachsten über Android Studio:
Ordner öffnen → *Build › Build APK(s)*.

Kommandozeile (mit installiertem SDK und `local.properties` → `sdk.dir=...`):

```
gradlew assembleRelease
```

APK: `app/build/outputs/apk/release/app-release.apk` (mit Debug-Schlüssel signiert, für privates Sideloading).

## Lizenz
ScanWallet ist freie Software: Copyright (C) 2026 Kaindev234.

Du darfst das Programm unter den Bedingungen der **GNU General Public License Version 3**
(oder einer späteren Version) nutzen, verändern, forken und weitergeben – privat wie gemeinnützig.
Wer eine veränderte Version weitergibt, muss deren Quellcode ebenfalls unter der GPL offenlegen,
damit die App und alle Ableitungen für jeden frei bleiben. Vollständiger Text: [LICENSE](LICENSE) – auch in der App unter *Einstellungen › Über ScanWallet*.

Das Programm wird ohne jede Gewährleistung bereitgestellt.

Verwendete Bibliotheken: [ZXing](https://github.com/zxing/zxing) und
[zxing-android-embedded](https://github.com/journeyapps/zxing-android-embedded) (Apache 2.0),
AndroidX/Jetpack Compose (Apache 2.0) – alle mit der GPL-3.0 vereinbar.