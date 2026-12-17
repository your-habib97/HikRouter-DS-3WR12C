# HikRouter (`v18`)

Native Android (Kotlin + Jetpack Compose + Material 3) router management app for the **Hikvision DS-3WR12C** (`192.168.0.1`), built to give full mobile control without needing Desktop Mode in a browser.

Includes a companion **Manifest V3 Auto-Login Browser Extension** (`browser-extension/`) for Mises Browser and Chromium browsers.

---

## Download

Download the latest APK and browser extension directly from the **[Releases](../../releases)** page:

- **Android App:** `HikRouter-v18-debug.apk`
- **Browser Extension (Mises / Chrome / Brave / Edge):** `hikrouter-auto-login-v18.zip`

---

## Features

- **Home Dashboard**
  - Live WAN status, uptime, firmware version, and 5 switchable live throughput animations (Wave, Bars, Gauges, Radar, Flow) with 1-tap cycling and smooth rolling speed transitions.
  - One-tap **Router LED Control** (`ON` / `OFF`) and quick reboot.
- **Connected Devices & QoS**
  - Filter devices by `All`, `5 GHz`, `2.4 GHz`, `Wired`, or `Blocked` (showing both internet-blocked clients and router MAC Filter Blacklist status).
  - Search connected clients, edit device nicknames, set download/upload speed caps in either **KB/s or MB/s** (automatically converted to KB/s for the router), or block/unblock internet access safely.
  - Inline pending unknown-device banners with 1-tap **Trust** or **Block**.
- **Wi-Fi Settings**
  - Independent or unified **2.4 GHz & 5 GHz** configuration (SSID, password, scannable Wi-Fi QR code, plus collapsible **Advanced** settings for Hide SSID, security mode, dynamic channels, and bandwidth).
  - **Guest Wi-Fi** with unified/separate band support, validity (`4 hours`, `8 hours`, `Always`), and shared download speed limit (`Unlimited`, `2/4/8 Mbps`, or custom).
  - **Signal Strength** (`High`/`Medium`/`Low` on 2.4 GHz, `High`/`Low` on 5 GHz), **Beamforming**, and **WPS** (`PIN` & `Start PBC`).
- **Internet & Network**
  - Built-in speed test, WAN (PPPoE / DHCP / Static), and LAN / DHCP configuration.
  - **IP & MAC Binding** (`staticIPList`) to reserve fixed LAN IPs with one-tap connected device quick-fill.
- **Tools & Intruder Watch**
  - Optional foreground **Intruder Watch** (toggled OFF by default, `30s`/`45s`/`60s` check interval, safe over local Wi-Fi or Tailscale VPN) that alerts on newly seen MAC addresses with direct **Trust** and **Block** notification actions.
  - Dedicated **Auto Maintenance** control card, read-only **Firmware & System Info** update check, **Router Clock & Time Zone**, admin password change, and polling interval settings.
- **Mises / Chromium Auto-Login Extension**
  - Locally stores your router password, automatically signs in at `http://192.168.0.1/`, handles slow loads or multi-tab errors gracefully without wiping saved settings, and includes a manual **Login / Retry** popup button.

---

## Browser Extension Installation (Mises Browser)

1. Download `hikrouter-auto-login-v18.zip` from **[Releases](../../releases)**.
2. Open **Mises Browser** -> **Menu** -> **Extensions**.
3. Turn on **Developer mode**, tap **+ (from .zip/.crx/.user.js)**, and pick `hikrouter-auto-login-v18.zip`.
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
