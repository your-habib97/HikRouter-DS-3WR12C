# HikRouter (`v33`)

Native Android (Kotlin + Jetpack Compose + Material 3) router management app for the **Hikvision DS-3WR12C** (`192.168.0.1`), built to give full mobile control without needing Desktop Mode in a browser.

Includes a companion **Manifest V3 Auto-Login Browser Extension** (`browser-extension/`) for Mises Browser and Chromium browsers.

---

## Download & Demo Preview

Download the latest APK and browser extension directly from the **[Releases](../../releases)** page:

- **Android App:** `HikRouter-v33-debug.apk`
- **Browser Extension (Mises / Chrome / Brave / Edge):** `hikrouter-auto-login-v33.zip`

> **No Hikvision router on hand?** Install the APK and tap **Preview UI (Demo Snapshot)** on the login screen to explore all 5 tabs, live throughput charts, speed test simulation, and device management with built-in demo data.

---

## Screenshots (Light Mode)

<table>
  <tr>
    <td align="center"><strong>Home Dashboard</strong><br /><img src="docs/screenshots/01-home-dashboard.jpg" width="210" alt="Home Dashboard" /></td>
    <td align="center"><strong>Devices &amp; Access</strong><br /><img src="docs/screenshots/02-devices-list.jpg" width="210" alt="Devices and Access" /></td>
    <td align="center"><strong>QoS Speed Cap &amp; Block</strong><br /><img src="docs/screenshots/03-device-qos-sheet.jpg" width="210" alt="QoS Speed Limit Sheet" /></td>
    <td align="center"><strong>Wi-Fi &amp; Signal Power</strong><br /><img src="docs/screenshots/04-wifi-settings.jpg" width="210" alt="Wi-Fi Settings" /></td>
  </tr>
  <tr>
    <td align="center"><strong>Speed Test &amp; WAN</strong><br /><img src="docs/screenshots/05-internet-speedtest.jpg" width="210" alt="Internet Speed Test and WAN" /></td>
    <td align="center"><strong>LAN &amp; IP-MAC Binding</strong><br /><img src="docs/screenshots/06-lan-ip-mac-binding.jpg" width="210" alt="LAN and IP-MAC Binding" /></td>
    <td align="center"><strong>Tools &amp; Intruder Watch</strong><br /><img src="docs/screenshots/07-tools-intruder-watch.jpg" width="210" alt="Tools and Intruder Watch" /></td>
    <td align="center"><strong>Built-in Demo Mode</strong><br /><sub>Supports both <b>Light</b> &amp; <b>Dark</b> themes, 5 live speed visualizers, and offline UI preview.</sub></td>
  </tr>
</table>

---

## Features

- **Home Dashboard**
  - Live WAN status, uptime, firmware version, and 5 switchable live throughput animations (Wave, Bars, Gauges, Radar, Flow) with 1-tap cycling and smooth rolling speed transitions.
  - One-tap **Router LED Control** (`ON` / `OFF`) and quick reboot.
- **Connected Devices & QoS**
  - Filter devices by `All`, `5 GHz`, `2.4 GHz`, `Wired`, or `Blocked` / `Whitelist` (dynamic label matching the router's active MAC Filter mode).
  - Switch safely between **Blacklist** (`deny`) and **Whitelist** (`pass`) modes with confirmation dialogs, empty-list protection, and current admin/proxy device (`localhostMAC`) lockout warnings.
  - Add or remove MAC addresses directly in either mode; in **Whitelist** mode, the Client Management access toggle is automatically hidden to match the router firmware.
  - Tap any device card to **expand inline** and edit nicknames, tap the expanded device badge to open a **searchable brand logo picker** (uniform vector badges for phones, popular PC brands, TP-Link/Totolink/Tenda/Cudy routers, ESP32/ESP8266, and generic icons with automatic detection), set symmetric or custom download/upload speed caps in **Kbps or Mbps** (automatically converted to router KB/s units), or manage access right inside the card.
  - Inline pending unknown-device banners with 1-tap **Trust** or **Block** (Whitelist-aware).
- **Wi-Fi Settings**
  - Independent or unified **2.4 GHz & 5 GHz** configuration (SSID, password, scannable Wi-Fi QR code, plus collapsible **Advanced** settings for Hide SSID, security mode, dynamic channels, and bandwidth).
  - **Guest Wi-Fi** with unified/separate band support, validity (`4 hours`, `8 hours`, `Always`), and shared download speed limit (`Unlimited`, `2/4/8 Mbps`, or custom).
  - **Signal Strength** (`High`/`Medium`/`Low` on 2.4 GHz, `High`/`Low` on 5 GHz), **Beamforming**, and **WPS** (`PIN` & `Start PBC`).
- **Internet & Network**
  - Built-in multi-second speed test (warm-up + 6-sample median ping, sustained looping download, and server-confirmed upload measurement), real **WAN Connection** (`POST /goform/setWifiRelay` for PPPoE / Dynamic IP / Static IP with exact `12003030` auth-error detection), **WAN Parameters** (`POST /goform/setSysTools` with MTU presets, `Auto` / `100M` / `10M` port speed, and MAC Clone), and **LAN / DHCP / DNS** configuration.
  - **IP & MAC Binding** (`staticIPList`) to reserve fixed LAN IPs with one-tap connected device quick-fill.
- **Tools & Intruder Watch**
  - Optional foreground **Intruder Watch** (toggled OFF by default, `30s`/`45s`/`60s` check interval, safe over local Wi-Fi or Tailscale VPN) that alerts on newly seen MAC addresses with direct **Trust** and **Block** notification actions.
  - **Native Config Backup & Restore (`RouterCfm.cfg`)** directly compatible with the Hikvision DS-3WR12C web panel (`/cgi-bin/DownloadCfg/RouterCfm.cfg` & `/cgi-bin/UploadCfg`) with automatic reboot countdown and reconnect, using Android's zero-permission document picker.
  - Dedicated **Auto Maintenance** control card, admin password change, and polling interval settings (**Firmware & System Info** opens from the Dashboard **WAN Uptime** card).
- **Mises / Chromium Auto-Login Extension**
  - Locally stores your router password, automatically signs in at `http://192.168.0.1/`, handles slow loads or multi-tab errors gracefully without wiping saved settings, and includes a manual **Login / Retry** popup button.

---

## Browser Extension Installation (Mises Browser)

1. Download `hikrouter-auto-login-v33.zip` from **[Releases](../../releases)**.
2. Open **Mises Browser** -> **Menu** -> **Extensions**.
3. Turn on **Developer mode**, tap **+ (from .zip/.crx/.user.js)**, and pick `hikrouter-auto-login-v33.zip`.
4. Open **HikRouter Auto Login** from Extensions, enter your router admin password once, and tap **Save Password**.

---

## Build from Source

- **Requirements:** Android SDK (compileSdk 36, minSdk 24), JDK 17+
- **Build Debug APK:**
  ```bash
  ./gradlew :app:assembleDebug
  ```
- **Run Unit Tests:**
  ```bash
  ./gradlew :app:testDebugUnitTest --tests "com.example.RouterAuthCryptoTest"
  ```

---

## Privacy & Security

- Communicates directly with your local router (`http://192.168.0.1`) over LAN.
- Saved admin credentials are encrypted on-device with Android Keystore and never leave your local network.
