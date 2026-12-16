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

data class RouterUserPrefs(
  val gatewayUrl: String = "http://192.168.0.1",
  val darkTheme: Boolean = true,
  val pollingIntervalSec: Int = 3,
  val throughputAnimation: ThroughputAnimationStyle = ThroughputAnimationStyle.BEZIER_WAVE,
  val hasSavedPassword: Boolean = false,
  val isLoaded: Boolean = false,
)

class RouterPreferences(private val context: Context) {

  private val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
  private val seenListType = Types.newParameterizedType(List::class.java, SeenDeviceRecord::class.java)
  private val seenListAdapter = moshi.adapter<List<SeenDeviceRecord>>(seenListType)

  private object Keys {
    val GATEWAY_URL = stringPreferencesKey("gateway_url")
    val DARK_THEME = booleanPreferencesKey("dark_theme")
    val POLLING_INTERVAL_SEC = intPreferencesKey("polling_interval_sec")
    val THROUGHPUT_ANIMATION = stringPreferencesKey("throughput_animation")
    val ENCRYPTED_PASSWORD = stringPreferencesKey("encrypted_password")
    val SEEN_DEVICES_JSON = stringPreferencesKey("seen_devices_json")
  }

  val prefsFlow: Flow<RouterUserPrefs> =
    context.routerDataStore.data.map { prefs ->
      val encPwd = prefs[Keys.ENCRYPTED_PASSWORD].orEmpty()
      RouterUserPrefs(
        gatewayUrl = prefs[Keys.GATEWAY_URL] ?: "http://192.168.0.1",
        darkTheme = prefs[Keys.DARK_THEME] ?: true,
        pollingIntervalSec = (prefs[Keys.POLLING_INTERVAL_SEC] ?: 3).coerceIn(2, 15),
        throughputAnimation = ThroughputAnimationStyle.fromKey(prefs[Keys.THROUGHPUT_ANIMATION]),
        hasSavedPassword = encPwd.isNotBlank(),
        isLoaded = true,
      )
    }

  val seenDevicesFlow: Flow<List<SeenDeviceRecord>> =
    context.routerDataStore.data.map { prefs ->
      parseSeenDevices(prefs[Keys.SEEN_DEVICES_JSON].orEmpty())
    }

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
            )
        }
      }

      val sorted = byMac.values.sortedByDescending { it.lastSeenMs }.take(120)
      prefs[Keys.SEEN_DEVICES_JSON] = seenListAdapter.toJson(sorted)
    }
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

  private fun parseSeenDevices(rawJson: String): List<SeenDeviceRecord> {
    if (rawJson.isBlank()) return emptyList()
    return runCatching { seenListAdapter.fromJson(rawJson).orEmpty() }.getOrDefault(emptyList())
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
