package com.example.ui.components

import com.example.data.prefs.DeviceIconType

/**
 * Resolves device brand logos automatically from hostname, remark, and common MAC OUI prefixes,
 * and filters the picker catalog by user search queries.
 */
object DeviceBrandDetector {

  // Compact, well-known IEEE OUI prefixes (6 uppercase hex chars) for reliable offline hints.
  private val ouiBrandMap: Map<String, DeviceIconType> =
    mapOf(
      // Espressif (ESP32 / ESP8266)
      "240AC4" to DeviceIconType.ESP32,
      "2462AB" to DeviceIconType.ESP32,
      "246F28" to DeviceIconType.ESP32,
      "30AEA4" to DeviceIconType.ESP32,
      "3C71BF" to DeviceIconType.ESP32,
      "807D3A" to DeviceIconType.ESP32,
      "840D8E" to DeviceIconType.ESP32,
      "84CCA8" to DeviceIconType.ESP32,
      "A4CF12" to DeviceIconType.ESP32,
      "B4E62D" to DeviceIconType.ESP32,
      "C44F33" to DeviceIconType.ESP32,
      "CC50E3" to DeviceIconType.ESP32,
      "DC4F22" to DeviceIconType.ESP32,
      "ECFABC" to DeviceIconType.ESP32,
      // TP-Link
      "14CC20" to DeviceIconType.TPLINK,
      "50C7BF" to DeviceIconType.TPLINK,
      "60E327" to DeviceIconType.TPLINK,
      "98DAC4" to DeviceIconType.TPLINK,
      "A42BB0" to DeviceIconType.TPLINK,
      "C025E9" to DeviceIconType.TPLINK,
      "D80D17" to DeviceIconType.TPLINK,
      "E4C32A" to DeviceIconType.TPLINK,
      // Tenda
      "0495E6" to DeviceIconType.TENDA,
      "502B73" to DeviceIconType.TENDA,
      "B40F3B" to DeviceIconType.TENDA,
      "C83A35" to DeviceIconType.TENDA,
      // Totolink
      "08107B" to DeviceIconType.TOTOLINK,
      "784476" to DeviceIconType.TOTOLINK,
      "F42853" to DeviceIconType.TOTOLINK,
      // Cudy
      "80AFCA" to DeviceIconType.CUDY,
      "D43538" to DeviceIconType.CUDY,
    )

  /**
   * Returns a specific brand or device [DeviceIconType] when manually set or auto-detected.
   * Returns `null` only when [customIcon] is [DeviceIconType.AUTO] and no rule matched
   * (so callers can fall back to blocked/wired/phone generic icon semantics).
   */
  fun resolveBrandOrDevice(
    customIcon: DeviceIconType,
    hostname: String,
    remark: String,
    mac: String,
  ): DeviceIconType? {
    if (customIcon != DeviceIconType.AUTO) return customIcon

    val combined = "$remark $hostname".trim().lowercase()
    if (combined.isNotEmpty()) {
      val tokens = combined.split(Regex("[^a-z0-9+]+")).filter { it.isNotEmpty() }
      detectFromText(combined, tokens)?.let { return it }
    }

    val oui = mac.replace(Regex("[^0-9A-Fa-f]"), "").uppercase().take(6)
    if (oui.length == 6) {
      ouiBrandMap[oui]?.let { return it }
    }

    return null
  }

  private fun detectFromText(combined: String, tokens: List<String>): DeviceIconType? {
    // 1. ESP microcontrollers (specific names before generic camera/router keywords)
    if (
      combined.contains("esp8266") ||
        combined.contains("esp-8266") ||
        combined.contains("esp_8266") ||
        combined.contains("nodemcu") ||
        combined.contains("wemos") ||
        combined.contains("d1mini") ||
        combined.contains("d1-mini") ||
        combined.startsWith("esp_") ||
        tokens.any { it == "esp8266" }
    ) {
      return DeviceIconType.ESP8266
    }
    if (
      combined.contains("esp32") ||
        combined.contains("esp-32") ||
        combined.contains("esp_32") ||
        combined.contains("espressif") ||
        combined.contains("wroom") ||
        combined.contains("wrover") ||
        tokens.any { it == "esp32" || it == "esp" }
    ) {
      return DeviceIconType.ESP32
    }

    // 2. Routers requested by user
    if (
      combined.contains("tp-link") ||
        combined.contains("tplink") ||
        combined.contains("tl-wr") ||
        combined.contains("tapo") ||
        tokens.any { it == "archer" || it == "deco" }
    ) {
      return DeviceIconType.TPLINK
    }
    if (combined.contains("totolink") || combined.contains("toto-link")) {
      return DeviceIconType.TOTOLINK
    }
    if (combined.contains("tenda")) {
      return DeviceIconType.TENDA
    }
    if (combined.contains("cudy")) {
      return DeviceIconType.CUDY
    }

    // 3. Phone brands
    if (combined.contains("realme") || tokens.any { it.startsWith("rmx") || it == "narzo" }) {
      return DeviceIconType.REALME
    }
    if (combined.contains("oppo") || tokens.any { it.startsWith("cph") || it == "reno" }) {
      return DeviceIconType.OPPO
    }
    if (
      combined.contains("xiaomi") ||
        combined.contains("redmi") ||
        combined.contains("poco") ||
        tokens.any { it == "mi" || it == "miui" }
    ) {
      return DeviceIconType.XIAOMI
    }
    if (combined.contains("vivo") || combined.contains("iqoo")) {
      return DeviceIconType.VIVO
    }
    if (
      combined.contains("huawei") ||
        combined.contains("honor") ||
        tokens.any { it == "nova" }
    ) {
      return DeviceIconType.HUAWEI
    }
    if (
      combined.contains("samsung") ||
        combined.contains("galaxy") ||
        combined.contains("sm-")
    ) {
      return DeviceIconType.SAMSUNG
    }
    if (combined.contains("oneplus") || combined.contains("1+") || tokens.any { it == "nord" }) {
      return DeviceIconType.ONEPLUS
    }
    if (combined.contains("infinix")) {
      return DeviceIconType.INFINIX
    }
    if (
      combined.contains("tecno") ||
        tokens.any { it == "spark" || it == "camon" || it == "pova" }
    ) {
      return DeviceIconType.TECNO
    }
    if (tokens.any { it == "itel" } || combined.contains("itel-") || combined.contains("itel_")) {
      return DeviceIconType.ITEL
    }
    if (combined.contains("motorola") || tokens.any { it == "moto" }) {
      return DeviceIconType.MOTOROLA
    }
    if (combined.contains("nokia")) {
      return DeviceIconType.NOKIA
    }
    if (combined.contains("alcatel")) {
      return DeviceIconType.ALCATEL
    }
    if (combined.contains("zte") || combined.contains("nubia")) {
      return DeviceIconType.ZTE
    }
    if (tokens.any { it == "htc" }) {
      return DeviceIconType.HTC
    }

    // 4. Popular PC / laptop / multi-category brands
    if (
      combined.contains("iphone") ||
        combined.contains("ipad") ||
        combined.contains("macbook") ||
        combined.contains("imac") ||
        combined.contains("airpods") ||
        combined.contains("apple") ||
        tokens.any { it == "mac" }
    ) {
      return DeviceIconType.APPLE
    }
    if (
      tokens.any { it == "hp" } ||
        combined.contains("pavilion") ||
        combined.contains("elitebook") ||
        combined.contains("probook") ||
        combined.contains("hewlett")
    ) {
      return DeviceIconType.HP
    }
    if (
      combined.contains("dell") ||
        combined.contains("inspiron") ||
        combined.contains("latitude") ||
        combined.contains("vostro") ||
        combined.contains("alienware") ||
        tokens.any { it == "xps" }
    ) {
      return DeviceIconType.DELL
    }
    if (tokens.any { it == "msi" } || combined.contains("micro-star")) {
      return DeviceIconType.MSI
    }
    if (tokens.any { it == "lg" || it == "webos" } || combined.contains("lg-")) {
      return DeviceIconType.LG
    }
    if (
      combined.contains("lenovo") ||
        combined.contains("thinkpad") ||
        combined.contains("ideapad") ||
        combined.contains("legion")
    ) {
      return DeviceIconType.LENOVO
    }
    if (
      combined.contains("asus") ||
        combined.contains("zenfone") ||
        combined.contains("vivobook") ||
        combined.contains("zenbook")
    ) {
      return DeviceIconType.ASUS
    }
    if (
      combined.contains("acer") ||
        combined.contains("aspire") ||
        combined.contains("predator")
    ) {
      return DeviceIconType.ACER
    }

    // 5. Generic device categories
    if (
      combined.contains("cam") ||
        combined.contains("ipc") ||
        combined.contains("cctv") ||
        combined.contains("ezviz") ||
        combined.contains("hikvision") ||
        combined.contains("dahua")
    ) {
      return DeviceIconType.CAMERA
    }
    if (
      combined.contains("laptop") ||
        combined.contains("notebook") ||
        combined.contains("ultrabook")
    ) {
      return DeviceIconType.LAPTOP
    }
    if (combined.contains("tablet") || tokens.any { it == "tab" }) {
      return DeviceIconType.TABLET
    }
    if (
      tokens.any { it == "tv" } ||
        combined.contains("smarttv") ||
        combined.contains("roku") ||
        combined.contains("bravia") ||
        combined.contains("chromecast")
    ) {
      return DeviceIconType.TV
    }
    if (
      combined.contains("ps4") ||
        combined.contains("ps5") ||
        combined.contains("playstation") ||
        combined.contains("xbox") ||
        combined.contains("nintendo")
    ) {
      return DeviceIconType.CONSOLE
    }
    if (
      combined.contains("router") ||
        combined.contains("repeater") ||
        combined.contains("extender") ||
        combined.contains("gateway")
    ) {
      return DeviceIconType.ROUTER
    }
    if (combined.contains("desktop") || combined.contains("workstation")) {
      return DeviceIconType.DESKTOP
    }
    return null
  }

  /**
   * Filters [DeviceIconType.entries] by label, storage key, or search aliases.
   */
  fun filterIconTypes(query: String): List<DeviceIconType> {
    val q = query.trim().lowercase()
    if (q.isEmpty()) return DeviceIconType.entries
    val compactQ = q.replace("-", "").replace("_", "").replace(" ", "")
    return DeviceIconType.entries.filter { type ->
      val labelLower = type.label.lowercase()
      val keyLower = type.storageKey.lowercase()
      labelLower.contains(q) ||
        labelLower.replace("-", "").replace(" ", "").contains(compactQ) ||
        keyLower.contains(q) ||
        type.searchAliases.any { alias ->
          alias.contains(q) || alias.replace("-", "").contains(compactQ)
        }
    }
  }
}
