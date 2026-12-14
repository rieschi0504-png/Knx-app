# KNX Zuhause

Eigene Android-App zum Steuern der KNX-Anlage über eine KNX-IP-Schnittstelle
(getestet für MDT SCN-IP000.03, KNXnet/IP Tunneling ohne Secure).

## Funktionen
- Räume mit Kacheln: Licht/Schalter, Dimmer, Rollladen/Jalousie, Heizung, Szenen, Statusanzeigen
- Gruppenadressen frei eintragen (Format wie in der ETS, z. B. `1/2/3`)
- Statuswerte werden beim Verbinden gelesen und live aktualisiert
- Konfiguration exportieren/importieren

## APK bekommen
Jeder Push auf `main` baut die App automatisch (GitHub Actions).
Die fertige `KNX-Zuhause.apk` liegt unter **Releases**.

## Voraussetzungen
- In der ETS beim SCN-IP000.03 **Secure Tunneling aus**
- Handy im selben Netz wie die Schnittstelle, von unterwegs per VPN

## Selbst bauen
Android Studio öffnen → Projekt öffnen → `Build > Build APK`.
