# Luma Dock

![Luma Dock](branding/banner.png)

Ein anpassbarer, nativer Launcher für **Android TV und Google TV**: Glas-Dock, App-Sortierung, Live-Hintergründe, Widgets, Bildschirmschoner und Updates direkt über GitHub. Java, Android 8.0 / API 26 oder neuer.

## Einblicke

Echte TV-Screenshots mit unterschiedlichen Beispielkonfigurationen. Dock, Farben, Schriften, Widgets und Hintergründe lassen sich individuell einstellen.

**Startseite mit Glas-Dock, Wetter und Widgets**

![Luma Dock: Startseite mit Glas-Dock, Wetter und Widgets](docs/screenshots/home.png)

| Design und Schriftvorschau | Live-Hintergründe und Favoriten |
| --- | --- |
| ![Schriftarten mit direkter Vorschau in den Design-Einstellungen](docs/screenshots/design-fonts.png) | ![Live-Hintergründe mit Bildvorschauen und Favoriten](docs/screenshots/live-wallpapers.png) |
| **Widgets und helles Theme** | **Bildschirmschoner** |
| ![Helles Theme mit kombinierter CPU-, RAM- und Speicherübersicht](docs/screenshots/widgets-light.png) | ![Bildschirmschoner mit Uhr und NASA-ISS-Aufnahme](docs/screenshots/screensaver-iss.png) |

Die gezeigten App-Logos und externen Hintergrundinhalte gehören ihren jeweiligen Rechteinhabern; sie illustrieren die Darstellung im Launcher. Quellenhinweise stehen unter [Lizenzen und Herkunft](THIRD_PARTY_NOTICES.md).

## Funktionen

- Dock und Raster mit wählbaren Spalten, Paging/Pivot, Sortierung, App-Namen und Icon-Packs.
- Dock-Ordner mit Glasvorschau, Popup oder senkrechter Liste in Dock-Größe. Bei automatischer Vorschau wählt ↑ die erste App über dem Ordner.
- Fokusrahmen, Abstand, Stärke, Glanz, Farbverläufe, Glow und Zoom getrennt anpassbar.
- Glas- und Farb-Themes für Dock, Buttons und Widgets; direkte Vorschau in der Einstellungen-Liste.
- Fotos, Verläufe und stumme Live-Hintergründe, Favoriten per langem OK und kombinierbare Wechselregeln.
- YouTube-Suche mit Vorschau, gemeinsame Live-Favoriten mit Herkunftsanzeige und mehrere Zufallsquellen per Checkbox. Hintergrund-Einstellungen bleiben in einer Ansicht mit animierten Pivot-Tabs.
- Frei platzierbare Uhr, Datum und Wetter. Eigene Widgets mit Vorschaukacheln, vier Digitaluhr-Stilen, Monats- und Wochenkalender sowie Android-Widgets.
- Designprofile mit Sicherung und verschlüsselter Übertragung des aktiven Layouts im Heimnetz.
- Echo-Wiedergabe über Home Assistant mit Geräteauswahl, Titel, Cover und Fortschritt.
- Eigener Begrüßungstext als frei gestaltbares Textwidget; Uhrzeit/Datum wahlweise zweizeilig.
- Systeminformationen mit wählbaren Messwerten, Ring-Themes und getrennten Deckkraft-Reglern für Linie und Leuchten.
- Geöffnete Apps per langem Zurück, große App-Kacheln und einzelnes/gesammeltes Schließen über autorisierte lokale ADB.
- Spruch-Widget als Text/Bild, Schriftvorschau und Pixel-Ein-/Ausflug mit Ebenen vor/hinter dem Dock.
- PIN-Schutz einzelner App-Starts im Launcher, Ausblenden und Verschieben per langem OK.
- Bildschirmschoner, Sleeptimer mit Countdown und optionale Lautstärkeanzeige über HDMI-CEC oder ein ausgewähltes Sonos-Gerät im Heimnetz.
- **Info** mit Version, täglicher Update-Prüfung, optionalem Download und geprüftem Android-Installer.

## Neuerungen in 1.3.3

Unter **Design & Apps → Uhr & Wetter → Minimale Kopfzeile** kannst du oben eine kompakte Leiste mit Uhrzeit, Wetter und runden Symbolen einschalten. **Datum in kompakter Leiste** ergänzt ein Kurzdatum. Mit **OK** auf der Wetterleiste öffnest du die Wetterdetails.

Beim Wechsel nach oben blendet der Fokusrahmen im Dock aus. Die Kopfzeile zeigt den Fokus direkt am gewählten Element. **Runter** führt zurück zur zuvor ausgewählten App.

## Neuerungen in 1.3.2

Im **Weihnachtsmodus** fährt der Weihnachtsmann mit zwei Rentieren in einer Schleife über die Schneekante. Den Schalter findest du unter **Dock & Layout → Material**.

## Neuerungen in 1.3.1

Das neue **Kontrollzentrum** bündelt die Einstellungen und bietet Schnellzugriffe auf Quellen, Netzwerk und Systemfunktionen.

Unter **Dock & Layout** siehst du die Änderungen direkt in einer Vorschau deiner Startseite. Wähle rechteckige, quadratische oder runde App-Kacheln und passe Icon-Größe, Eckenrundung, Abstand und **4–8 Dock-Plätze** an. Layout, Navigation, Material und Position bleiben in vier flachen Tabs; beim Ändern bleibt die Einstellung geöffnet.

Die **Hintergrund-Galerie** zeigt Bilder, Verläufe, Live-Hintergründe und Favoriten in Vorschauzeilen mit Anzahl, Herkunft und aktiver Auswahl. **OK** übernimmt den Hintergrund und lässt die Galerie offen; **langes OK** fügt einen Live-Hintergrund zu den Favoriten hinzu oder entfernt ihn. Über **Alle anzeigen** erreichst du jede Sammlung vollständig. Wechsel und Bildschirmschoner haben eigene Einstiege.

Unter **Live-Hintergründe → MotionBGs · Weihnachten** stehen 70 stumme HD-Motive der beiden verlinkten Weihnachtsseiten bereit, einschließlich **Christmas in Night City**. Sie lassen sich fest auswählen, favorisieren und unter **Wechsel → Live-Quellen** mit anderen Zufallsquellen kombinieren. Kleine Bildvorschauen werden beim Öffnen geladen und begrenzt zwischengespeichert; das gewählte Video läuft als native Schleife. Bilder und Videos kommen direkt von [MotionBGs](https://motionbgs.com/tag:christmas/) und sind nicht in der APK enthalten. Die zusätzliche Sammlung erscheint auch bei einem vorhandenen eigenen `live_wallpaper.json`; dessen Inhalt bleibt erhalten. Medien können vom Anbieter geändert oder entfernt werden.

Unter **Dock & Layout → Material → Weihnachtsmodus** lässt sich die Schneekante mit dem Winterdorf oberhalb des Docks einschalten. Das Profil speichert die Auswahl.

## Download

[Luma Dock herunterladen](https://github.com/einfall/lumadock/releases/latest). Die signierte APK kann ab Android 8.0 installiert werden. Bestehende Installationen mit derselben Signatur können über **Info** aktualisiert werden.

## Hintergrundbild und MediaSession per ADB

Ab 1.3.1 meldet Luma Dock den sichtbaren Hintergrund oder den eigenen Bildschirmschoner als MediaSession **Luma Dock** mit Artwork. Das Cover wird bei einem Hintergrundwechsel aktualisiert. Bei YouTube verwendet Luma Dock das Vorschaubild des Videos. Beim Bildschirmschoner enthält das Bild die sichtbare Uhr und Szene.

```powershell
adb shell dumpsys media_session | Select-String LumaDockWallpaper -Context 0,18
adb pull /sdcard/Android/data/com.gathin.tvhome/files/wallpaper-media/cover.jpg Luma-Dock.jpg
```

Die Session ist sichtbar, solange Home oder der Luma-Bildschirmschoner aktiv ist. Nach dem Verlassen bleibt das zuletzt gespeicherte JPEG verfügbar. Bei einer eigenen Paket-ID steht deren Name anstelle von `com.gathin.tvhome` im Pfad.

## Einrichtung auf einen zweiten TV übertragen

1. Öffne am Quellgerät **Design & Apps → Profile & Sicherung → Im Heimnetz übertragen → Dieses Gerät freigeben**.
2. Öffne am Zielgerät **Geräte suchen**, wähle die Quelle und gib den einmaligen Freigabecode ein.
3. Bestätige **Einrichtung übernehmen**. Unter **Profile & Sicherung** kannst du die letzte Übernahme rückgängig machen.

Übertragen werden die Einstellungen des aktiven Luma-Dock-Profils, einschließlich Dock, App-Reihenfolge, Ordnern, Luma-Widgets, Schriften und Hintergrundauswahl. Apps und Icon-Packs werden auf jedem TV installiert. PINs, Zugangsdaten, Berechtigungen, Android-Widget-Verknüpfungen und die Sonos-Zuordnung bleiben gerätegebunden.
