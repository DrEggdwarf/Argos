# Argos

Android application for WiFi security auditing and penetration testing. Built for authorized security assessments, CTF challenges, and educational contexts in cybersecurity.

> **Legal notice** — Use only on networks you own or have explicit written permission to test. Unauthorized interception of network traffic is illegal.

---

## Overview

Argos combines WiFi scanning, GPS triangulation, script execution, and AI-assisted phishing page generation into a single mobile platform. It is designed to work in conjunction with a Raspberry Pi running Kali Linux and an external WiFi adapter for full radio-layer capabilities.

---

## Features

| Module | Description |
|--------|-------------|
| **Network scan** | Real-time WiFi scanner with security classification (OPEN / WEP / WPA / WPA2 / WPA3) |
| **Lab** | Send networks to analysis queue, run Python scripts against targets |
| **Tracker** | GPS trilateration to estimate physical position of an access point |
| **Scripts** | Manage and execute custom Python scripts via Termux or Raspberry Pi |
| **Evil Twin** | Configure and deploy rogue access point attacks with captive portal (Raspberry Pi required) |
| **AI generation** | Generate realistic captive portal pages from a target URL using Claude AI |

---

## Architecture

```
Android app (Argos)
├── Jetpack Compose UI
├── ViewModel + Room database
├── WiFi scanner (Android API)
├── GPS + gyroscope (trilateration)
├── Termux integration (local script execution)
└── SSH over Termux → Raspberry Pi
        ├── hostapd (Evil Twin AP)
        ├── dnsmasq (DHCP + DNS spoofing)
        ├── Flask capture server
        └── Scapy / aircrack-ng / reaver
```

---

## Stack

- **Language** — Kotlin
- **UI** — Jetpack Compose + Material 3
- **Navigation** — Navigation Compose
- **Database** — Room
- **Maps** — Google Maps Compose
- **HTTP** — OkHttp
- **AI** — Anthropic Claude API (claude-haiku-4-5)
- **Script execution** — Termux RUN_COMMAND intent
- **Remote execution** — SSH via sshpass (Termux) → Raspberry Pi 4 (Kali Linux)
- **WiFi radio** — ALFA AWUS036ACHM (monitor mode + packet injection)

---

## Project structure

```
app/src/main/java/com/example/argos/
├── api/            Claude API client
├── data/           Room entities and DAOs
├── executor/       Script execution engines (Termux, SSH, manual)
├── manager/        Script file system manager
├── network/        WiFi connection monitor
├── repository/     Script repository
├── sensors/        GPS tracker, orientation sensor
├── service/        Web scraper, WiFi background service
├── ssh/            SSH service, HTML template service
├── ui/             Screens and composable components
├── utils/          Permission helpers
└── viewmodel/      ViewModels for each screen
```

---

## Setup

### Prerequisites

- Android 7.0+ (API 24), targeting API 36
- [Termux](https://f-droid.org/packages/com.termux/) installed from F-Droid (not Google Play)
- Termux configured with `allow-external-apps=true`
- (Optional) Raspberry Pi 4 running Kali Linux for full radio capabilities

### Android permissions required

```xml
ACCESS_FINE_LOCATION
ACCESS_COARSE_LOCATION
ACCESS_WIFI_STATE
CHANGE_WIFI_STATE
READ_EXTERNAL_STORAGE
WRITE_EXTERNAL_STORAGE
MANAGE_EXTERNAL_STORAGE
com.termux.permission.RUN_COMMAND
```

### Termux configuration

```bash
# Install Python
pkg update && pkg install python sshpass

# Allow shared storage
termux-setup-storage

# Enable external app intents
echo "allow-external-apps=true" >> ~/.termux/termux.properties
```

Restart Termux fully after this change.

### API key

The app uses the Anthropic Claude API for the AI phishing page generation feature. Add your key to `local.properties` (this file is excluded from git):

```
ANTHROPIC_API_KEY=sk-ant-...
```

The key is injected at build time via `BuildConfig.ANTHROPIC_API_KEY`.

### Raspberry Pi setup

See the detailed [DOCUMENTATION.md](./DOCUMENTATION.md) for:
- Kali Linux installation on Raspberry Pi 4
- ALFA AWUS036ACHM driver configuration
- Evil Twin scripts deployment
- Flask capture server setup

---

## Trilateration algorithm

The tracker screen estimates the physical position of a WiFi access point using weighted centroid trilateration.

**RSSI to distance formula:**
```
distance (m) = 10 ^ ((RSSI_at_1m - measured_RSSI) / (10 * n))

RSSI_at_1m ≈ -30 dBm
n = 2.5 (mixed indoor/outdoor attenuation factor)
```

A minimum of 3 measurement points is required before a position estimate is displayed.

---

## Script system

Scripts are stored as pairs of files:

```
scripts/<id>/
├── metadata.json   { id, name, description, targetTypes, isAutoEnabled }
└── script.py       Python code executed on device or remote Pi
```

Default scripts are bundled in `app/src/main/assets/scripts/`. User scripts are stored in the app's internal files directory and persist across sessions.

---

## Roadmap

- [x] WiFi scanner with security classification
- [x] Lab + script execution via Termux
- [x] GPS trilateration tracker
- [x] Raspberry Pi SSH integration
- [x] Evil Twin configuration UI
- [x] AI-assisted captive portal generation
- [ ] Automated Evil Twin deployment
- [ ] WPA2 handshake capture + hashcat export
- [ ] PDF report generation
- [ ] Vulnerability database integration
- [ ] Metasploit integration

---

## Legal

This tool is intended for:
- Authorized penetration testing engagements
- CTF (Capture The Flag) competitions
- Personal lab environments and owned hardware
- Cybersecurity education and research

The author assumes no liability for misuse. Always obtain written authorization before testing any network you do not own.
