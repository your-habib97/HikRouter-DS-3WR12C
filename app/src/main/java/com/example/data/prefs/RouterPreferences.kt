package com.example.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.crypto.SecureCredentialStore
import com.example.data.model.IntruderAlertRecord
import com.example.data.model.IntruderAlertStatus
import com.example.data.model.MacFilterItemDto
import com.example.data.model.OnlineDeviceDto
import com.example.data.model.SeenDeviceRecord
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.routerDataStore: DataStore<Preferences> by preferencesDataStore(name = "hikrouter_prefs")

enum class ThroughputAnimationStyle(
  val storageKey: String,
  val shortLabel: String,
  val displayName: String,
) {
  BEZIER_WAVE("bezier_wave", "Wave", "Bezier Wave"),
  EQUALIZER_BARS("equalizer_bars", "Bars", "Equalizer Bars"),
  DUAL_GAUGES("dual_gauges", "Gauges", "Dual Speed Gauges"),
  RADAR_PULSE("radar_pulse", "Radar", "Radar Pulse"),
  DATA_FLOW("data_flow", "Flow", "Data Flow Stream");

  fun next(): ThroughputAnimationStyle {
    val items = entries
    return items[(ordinal + 1) % items.size]
  }

  companion object {
    fun fromKey(raw: String?): ThroughputAnimationStyle {
      return entries.firstOrNull { it.storageKey == raw } ?: BEZIER_WAVE
    }
  }
}

enum class DeviceIconType(
  val storageKey: String,
  val label: String,
  val searchAliases: List<String> = emptyList(),
) {
  AUTO("auto", "Auto", listOf("default", "smart", "detect", "reset")),

  // Phone brands
  REALME("realme", "Realme", listOf("rmx", "narzo", "phone", "mobile")),
  OPPO("oppo", "Oppo", listOf("cph", "reno", "findx", "phone", "mobile")),
  XIAOMI("xiaomi", "Xiaomi", listOf("mi", "redmi", "poco", "phone", "mobile")),
  VIVO("vivo", "Vivo", listOf("iqoo", "phone", "mobile")),
  HUAWEI("huawei", "Huawei", listOf("honor", "mate", "nova", "phone", "mobile")),
  SAMSUNG("samsung", "Samsung", listOf("galaxy", "sm-", "phone", "mobile", "tv")),
  ONEPLUS("oneplus", "OnePlus", listOf("nord", "1+", "phone", "mobile")),
  INFINIX("infinix", "Infinix", listOf("hot", "phone", "mobile")),
  TECNO("tecno", "Tecno", listOf("spark", "camon", "pova", "phone", "mobile")),
  ITEL("itel", "itel", listOf("itel", "vision", "power", "phone", "mobile")),
  LENOVO("lenovo", "Lenovo", listOf("thinkpad", "ideapad", "legion", "laptop", "phone")),
  ASUS("asus", "ASUS", listOf("zenfone", "rog", "vivobook", "zenbook", "laptop", "router")),
  ACER("acer", "Acer", listOf("aspire", "predator", "nitro", "laptop")),
  ALCATEL("alcatel", "Alcatel", listOf("tcl", "phone", "mobile")),
  ZTE("zte", "ZTE", listOf("nubia", "blade", "phone", "router")),
  HTC("htc", "HTC", listOf("desire", "phone", "mobile")),
  MOTOROLA("motorola", "Motorola", listOf("moto", "phone", "mobile")),
  NOKIA("nokia", "Nokia", listOf("hmd", "phone", "mobile")),

  // Popular PC & laptop brands
  APPLE("apple", "Apple", listOf("iphone", "ipad", "macbook", "imac", "mac", "airpods", "ios")),
  HP("hp", "HP", listOf("hewlett", "pavilion", "envy", "elitebook", "probook", "omen", "laptop", "pc")),
  DELL("dell", "Dell", listOf("inspiron", "xps", "latitude", "vostro", "alienware", "laptop", "pc")),
  MSI("msi", "MSI", listOf("microstar", "katana", "stealth", "gaming", "laptop", "pc")),
  LG("lg", "LG", listOf("gram", "webos", "tv", "monitor", "laptop")),

  // Routers
  TPLINK("tp_link", "TP-Link", listOf("tplink", "tp-link", "archer", "deco", "tapo", "router")),
  TOTOLINK("totolink", "Totolink", listOf("toto", "link", "router", "ap", "repeater")),
  TENDA("tenda", "Tenda", listOf("nova", "router", "ap", "repeater")),
  CUDY("cudy", "Cudy", listOf("router", "mesh", "wr1200", "wr1300", "wr3000")),

  // IoT & microcontrollers
  ESP32("esp32", "ESP32", listOf("esp", "esp-32", "espressif", "wroom", "wrover", "iot", "mcu")),
  ESP8266("esp8266", "ESP8266", listOf("esp", "esp-8266", "nodemcu", "wemos", "d1mini", "iot", "mcu")),

  // Generic device types (legacy keys preserved)
  PHONE("phone", "Phone", listOf("mobile", "android", "smartphone")),
  LAPTOP("laptop", "Laptop", listOf("notebook", "ultrabook", "pc", "computer")),
  TV("tv", "TV", listOf("smarttv", "roku", "bravia", "chromecast", "androidtv")),
  CAMERA("camera", "Camera", listOf("cam", "ipc", "cctv", "hikvision", "ezviz", "dahua")),
  TABLET("tablet", "Tablet", listOf("tab", "pad", "ipad")),
  DESKTOP("desktop", "Desktop", listOf("pc", "computer", "workstation", "tower")),
  CONSOLE("console", "Console", listOf("ps4", "ps5", "playstation", "xbox", "nintendo", "switch")),
  ROUTER("router", "Router", listOf("gateway", "repeater", "extender", "ap", "mesh", "modem"));

  companion object {
    fun fromKey(raw: String?): DeviceIconType {
      return entries.firstOrNull { it.storageKey == raw } ?: AUTO
    }
  }
}

data class RouterUserPrefs(
  val gatewayUrl: String = "http://192.168.0.1",
  val darkTheme: Boolean = true,
  val pollingIntervalSec: Int = 3,
  val throughputAnimation: ThroughputAnimationStyle = ThroughputAnimationStyle.BEZIER_WAVE,
  val intruderMonitorEnabled: Boolean = false,
  val intruderPollIntervalSec: Int = 45,
  val intruderBaselineInitialized: Boolean = false,
  val hasSavedPassword: Boolean = false,
  val isLoaded: Boolean = false,
)

class RouterPreferences(private val context: Context) {

  private val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
  private val seenListType = Types.newParameterizedType(List::class.java, SeenDeviceRecord::class.java)
  private val seenListAdapter = moshi.adapter<List<SeenDeviceRecord>>(seenListType)
  private val alertListType = Types.newParameterizedType(List::class.java, IntruderAlertRecord::class.java)
  private val alertListAdapter = moshi.adapter<List<IntruderAlertRecord>>(alertListType)
  private val stringMapType = Types.newParameterizedType(Map::class.java, String::class.java, String::class.java)
  private val stringMapAdapter = moshi.adapter<Map<String, String>>(stringMapType)

  private object Keys {
    val GATEWAY_URL = stringPreferencesKey("gateway_url")
    val DARK_THEME = booleanPreferencesKey("dark_theme")
    val POLLING_INTERVAL_SEC = intPreferencesKey("polling_interval_sec")
    val THROUGHPUT_ANIMATION = stringPreferencesKey("throughput_animation")
    val INTRUDER_MONITOR_ENABLED = booleanPreferencesKey("intruder_monitor_enabled")
    val INTRUDER_POLL_INTERVAL_SEC = intPreferencesKey("intruder_poll_interval_sec")
    val INTRUDER_BASELINE_INITIALIZED = booleanPreferencesKey("intruder_baseline_initialized")
    val ENCRYPTED_PASSWORD = stringPreferencesKey("encrypted_password")
    val SEEN_DEVICES_JSON = stringPreferencesKey("seen_devices_json")
    val INTRUDER_ALERTS_JSON = stringPreferencesKey("intruder_alerts_json")
    val DEVICE_ICONS_JSON = stringPreferencesKey("device_icons_json")
  }

  val prefsFlow: Flow<RouterUserPrefs> =
    context.routerDataStore.data.map { prefs ->
      val encPwd = prefs[Keys.ENCRYPTED_PASSWORD].orEmpty()
      RouterUserPrefs(
        gatewayUrl = prefs[Keys.GATEWAY_URL] ?: "http://192.168.0.1",
        darkTheme = prefs[Keys.DARK_THEME] ?: true,
        pollingIntervalSec = (prefs[Keys.POLLING_INTERVAL_SEC] ?: 3).coerceIn(2, 15),
        throughputAnimation = ThroughputAnimationStyle.fromKey(prefs[Keys.THROUGHPUT_ANIMATION]),
        intruderMonitorEnabled = prefs[Keys.INTRUDER_MONITOR_ENABLED] ?: false,
        intruderPollIntervalSec = (prefs[Keys.INTRUDER_POLL_INTERVAL_SEC] ?: 45).coerceIn(30, 60),
        intruderBaselineInitialized = prefs[Keys.INTRUDER_BASELINE_INITIALIZED] ?: false,
        hasSavedPassword = encPwd.isNotBlank(),
        isLoaded = true,
      )
    }

  val seenDevicesFlow: Flow<List<SeenDeviceRecord>> =
    context.routerDataStore.data.map { prefs ->
      parseSeenDevices(prefs[Keys.SEEN_DEVICES_JSON].orEmpty())
    }

  val intruderAlertsFlow: Flow<List<IntruderAlertRecord>> =
    context.routerDataStore.data.map { prefs ->
      parseIntruderAlerts(prefs[Keys.INTRUDER_ALERTS_JSON].orEmpty())
    }

  val deviceIconsFlow: Flow<Map<String, DeviceIconType>> =
    context.routerDataStore.data.map { prefs ->
      parseDeviceIcons(prefs[Keys.DEVICE_ICONS_JSON].orEmpty())
        .mapValues { (_, key) -> DeviceIconType.fromKey(key) }
    }

  suspend fun getCurrentPrefs(): RouterUserPrefs = prefsFlow.first()

  suspend fun getSeenDevicesSnapshot(): List<SeenDeviceRecord> = seenDevicesFlow.first()

  suspend fun getDecryptedPassword(): String? {
    val prefs = context.routerDataStore.data.first()
    val enc = prefs[Keys.ENCRYPTED_PASSWORD].orEmpty()
    if (enc.isBlank()) return null
    return SecureCredentialStore.decrypt(enc)
  }

  suspend fun savePassword(plainPassword: String) {
    val encrypted = SecureCredentialStore.encrypt(plainPassword) ?: return
    context.routerDataStore.edit { prefs ->
      prefs[Keys.ENCRYPTED_PASSWORD] = encrypted
    }
  }

  suspend fun clearSavedPassword() {
    context.routerDataStore.edit { prefs ->
      prefs.remove(Keys.ENCRYPTED_PASSWORD)
    }
  }

  suspend fun mergeSeenDevices(
    onlineList: List<OnlineDeviceDto>,
    filterList: List<MacFilterItemDto>,
    markBaselineInitialized: Boolean = false,
    alertedMacs: Set<String> = emptySet(),
  ) {
    val now = System.currentTimeMillis()
    context.routerDataStore.edit { prefs ->
      val current = parseSeenDevices(prefs[Keys.SEEN_DEVICES_JSON].orEmpty())
      val byMac = LinkedHashMap<String, SeenDeviceRecord>()
      current.forEach { record ->
        if (record.normalizedMac.isNotBlank()) {
          byMac[record.normalizedMac] = record
        }
      }

      onlineList.forEach { device ->
        val norm = device.qosListMac.trim().lowercase()
        if (norm.isNotBlank()) {
          val prev = byMac[norm]
          val alertedNow = if (norm in alertedMacs) now else (prev?.alertedAtMs ?: 0L)
          byMac[norm] =
            SeenDeviceRecord(
              mac = device.qosListMac.trim(),
              hostname = device.qosListHostname.ifBlank { prev?.hostname.orEmpty() },
              remark = device.qosListRemark.ifBlank { prev?.remark.orEmpty() },
              lastIp = device.qosListIP.ifBlank { prev?.lastIp.orEmpty() },
              accessType = device.qosListAccessType.ifBlank { prev?.accessType ?: "wifi_2G" },
              connectType = device.qosListConnectType.ifBlank { prev?.connectType ?: "wifi" },
              firstSeenMs = prev?.firstSeenMs?.takeIf { it > 0L } ?: now,
              lastSeenMs = now,
              isTrusted = prev?.isTrusted ?: false,
              alertedAtMs = alertedNow,
            )
        }
      }

      filterList.forEach { item ->
        val norm = item.normalizedMac
        if (norm.isNotBlank()) {
          val prev = byMac[norm]
          byMac[norm] =
            SeenDeviceRecord(
              mac = item.mac.trim(),
              hostname = item.hostname.ifBlank { prev?.hostname.orEmpty() },
              remark = item.remark.ifBlank { prev?.remark.orEmpty() },
              lastIp = prev?.lastIp.orEmpty(),
              accessType = prev?.accessType ?: "wifi_2G",
              connectType = prev?.connectType ?: "wifi",
              firstSeenMs = prev?.firstSeenMs?.takeIf { it > 0L } ?: now,
              lastSeenMs = prev?.lastSeenMs?.takeIf { it > 0L } ?: now,
              isTrusted = prev?.isTrusted ?: false,
              alertedAtMs = prev?.alertedAtMs ?: 0L,
            )
        }
      }

      val sorted = byMac.values.sortedByDescending { it.lastSeenMs }.take(120)
      prefs[Keys.SEEN_DEVICES_JSON] = seenListAdapter.toJson(sorted)
      if (markBaselineInitialized) {
        prefs[Keys.INTRUDER_BASELINE_INITIALIZED] = true
      }
    }
  }

  suspend fun markDeviceTrusted(mac: String, remark: String = "") {
    val target = mac.trim().lowercase()
    if (target.isBlank()) return
    val now = System.currentTimeMillis()
    context.routerDataStore.edit { prefs ->
      val currentSeen = parseSeenDevices(prefs[Keys.SEEN_DEVICES_JSON].orEmpty()).toMutableList()
      val idx = currentSeen.indexOfFirst { it.normalizedMac == target }
      if (idx >= 0) {
        val prev = currentSeen[idx]
        currentSeen[idx] =
          prev.copy(
            remark = remark.ifBlank { prev.remark },
            lastSeenMs = maxOf(prev.lastSeenMs, now),
            isTrusted = true,
          )
      } else {
        currentSeen.add(
          0,
          SeenDeviceRecord(
            mac = mac.trim(),
            remark = remark,
            firstSeenMs = now,
            lastSeenMs = now,
            isTrusted = true,
          ),
        )
      }
      prefs[Keys.SEEN_DEVICES_JSON] = seenListAdapter.toJson(currentSeen.take(120))

      val currentAlerts = parseIntruderAlerts(prefs[Keys.INTRUDER_ALERTS_JSON].orEmpty())
      val updatedAlerts =
        currentAlerts.map { alert ->
          if (alert.normalizedMac == target) {
            alert.copy(
              remark = remark.ifBlank { alert.remark },
              status = IntruderAlertStatus.TRUSTED,
            )
          } else {
            alert
          }
        }
      prefs[Keys.INTRUDER_ALERTS_JSON] = alertListAdapter.toJson(updatedAlerts)
    }
  }

  suspend fun recordIntruderAlerts(newAlerts: List<IntruderAlertRecord>) {
    if (newAlerts.isEmpty()) return
    context.routerDataStore.edit { prefs ->
      val existing = parseIntruderAlerts(prefs[Keys.INTRUDER_ALERTS_JSON].orEmpty())
      val merged = LinkedHashMap<String, IntruderAlertRecord>()
      newAlerts.forEach { merged[it.normalizedMac] = it }
      existing.forEach { alert ->
        merged.putIfAbsent(alert.normalizedMac, alert)
      }
      val sorted = merged.values.sortedByDescending { it.detectedAtMs }.take(40)
      prefs[Keys.INTRUDER_ALERTS_JSON] = alertListAdapter.toJson(sorted)
    }
  }

  suspend fun updateIntruderAlertStatus(mac: String, status: IntruderAlertStatus) {
    val target = mac.trim().lowercase()
    if (target.isBlank()) return
    context.routerDataStore.edit { prefs ->
      val existing = parseIntruderAlerts(prefs[Keys.INTRUDER_ALERTS_JSON].orEmpty())
      val updated =
        existing.map { alert ->
          if (alert.normalizedMac == target) alert.copy(status = status) else alert
        }
      prefs[Keys.INTRUDER_ALERTS_JSON] = alertListAdapter.toJson(updated)
    }
  }

  suspend fun clearIntruderAlerts() {
    context.routerDataStore.edit { it.remove(Keys.INTRUDER_ALERTS_JSON) }
  }

  suspend fun removeSeenDevice(mac: String) {
    val target = mac.trim().lowercase()
    context.routerDataStore.edit { prefs ->
      val current = parseSeenDevices(prefs[Keys.SEEN_DEVICES_JSON].orEmpty())
      val filtered = current.filterNot { it.normalizedMac == target }
      prefs[Keys.SEEN_DEVICES_JSON] = seenListAdapter.toJson(filtered)
    }
  }

  suspend fun saveGatewayUrl(url: String) {
    val normalized = normalizeGatewayUrl(url)
    context.routerDataStore.edit { it[Keys.GATEWAY_URL] = normalized }
  }

  suspend fun setDarkTheme(enabled: Boolean) {
    context.routerDataStore.edit { it[Keys.DARK_THEME] = enabled }
  }

  suspend fun setPollingIntervalSec(seconds: Int) {
    context.routerDataStore.edit { it[Keys.POLLING_INTERVAL_SEC] = seconds.coerceIn(2, 15) }
  }

  suspend fun setThroughputAnimation(style: ThroughputAnimationStyle) {
    context.routerDataStore.edit { it[Keys.THROUGHPUT_ANIMATION] = style.storageKey }
  }

  suspend fun setIntruderMonitorEnabled(enabled: Boolean) {
    context.routerDataStore.edit { it[Keys.INTRUDER_MONITOR_ENABLED] = enabled }
  }

  suspend fun setIntruderPollIntervalSec(seconds: Int) {
    context.routerDataStore.edit { it[Keys.INTRUDER_POLL_INTERVAL_SEC] = seconds.coerceIn(30, 60) }
  }

  suspend fun setDeviceIcon(mac: String, iconType: DeviceIconType) {
    val normalized = mac.trim().lowercase()
    if (normalized.isBlank()) return
    context.routerDataStore.edit { prefs ->
      val current = parseDeviceIcons(prefs[Keys.DEVICE_ICONS_JSON].orEmpty()).toMutableMap()
      if (iconType == DeviceIconType.AUTO) {
        current.remove(normalized)
      } else {
        current[normalized] = iconType.storageKey
      }
      prefs[Keys.DEVICE_ICONS_JSON] = stringMapAdapter.toJson(current)
    }
  }

  suspend fun replaceDeviceIcons(icons: Map<String, DeviceIconType>) {
    val sanitized =
      icons
        .filter { (mac, icon) -> mac.isNotBlank() && icon != DeviceIconType.AUTO }
        .entries
        .associate { (mac, icon) -> mac.trim().lowercase() to icon.storageKey }
    context.routerDataStore.edit { prefs ->
      prefs[Keys.DEVICE_ICONS_JSON] = stringMapAdapter.toJson(sanitized)
    }
  }

  private fun parseSeenDevices(rawJson: String): List<SeenDeviceRecord> {
    if (rawJson.isBlank()) return emptyList()
    return runCatching { seenListAdapter.fromJson(rawJson).orEmpty() }.getOrDefault(emptyList())
  }

  private fun parseIntruderAlerts(rawJson: String): List<IntruderAlertRecord> {
    if (rawJson.isBlank()) return emptyList()
    return runCatching { alertListAdapter.fromJson(rawJson).orEmpty() }.getOrDefault(emptyList())
  }

  private fun parseDeviceIcons(rawJson: String): Map<String, String> {
    if (rawJson.isBlank()) return emptyMap()
    return runCatching { stringMapAdapter.fromJson(rawJson).orEmpty() }.getOrDefault(emptyMap())
  }

  companion object {
    fun normalizeGatewayUrl(raw: String): String {
      val trimmed = raw.trim().trimEnd('/')
      if (trimmed.isEmpty()) return "http://192.168.0.1"
      return if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
        trimmed
      } else {
        "http://$trimmed"
      }
    }
  }
}
