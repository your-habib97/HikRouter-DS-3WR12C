package com.example.data.repository

import com.example.data.model.DdnsDto
import com.example.data.model.DmzDto
import com.example.data.model.IptvDto
import com.example.data.model.LanCfgDto
import com.example.data.model.MacFilterDto
import com.example.data.model.NatResponse
import com.example.data.model.PingDto
import com.example.data.model.PowerSaveResponse
import com.example.data.model.StaticIpBindingDto
import com.example.data.model.StatusResponse
import com.example.data.model.SysToolsResponse
import com.example.data.model.UpnpDto
import com.example.data.model.WanAdvCfgDto
import com.example.data.model.WanBasicCfgDto
import com.example.data.model.WanResponse
import com.example.data.model.WifiAdvCfgDto
import com.example.data.model.WifiBasicCfgDto
import com.example.data.model.WifiBeamformingDto
import com.example.data.model.WifiGuestDto
import com.example.data.model.WifiPowerDto
import com.example.data.model.WifiResponse
import com.example.data.model.WifiWpsDto
import com.example.data.prefs.DeviceIconType
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@JsonClass(generateAdapter = true)
data class WifiBackupSection(
  val basic: WifiBasicCfgDto? = null,
  val adv: WifiAdvCfgDto? = null,
  val power: WifiPowerDto? = null,
  val guest: WifiGuestDto? = null,
  val beamforming: WifiBeamformingDto? = null,
  val wps: WifiWpsDto? = null,
)

@JsonClass(generateAdapter = true)
data class WanBackupSection(
  val basic: WanBasicCfgDto? = null,
  val adv: WanAdvCfgDto? = null,
)

@JsonClass(generateAdapter = true)
data class NatBackupSection(
  val staticIPList: List<StaticIpBindingDto> = emptyList(),
  val macFilter: MacFilterDto? = null,
  val dmz: DmzDto? = null,
  val ddns: DdnsDto? = null,
  val upnp: UpnpDto? = null,
  val ping: PingDto? = null,
  val iptv: IptvDto? = null,
)

@JsonClass(generateAdapter = true)
data class SystemBackupSection(
  val sysTimeZone: String? = null,
  val autoMaintenanceEn: Boolean? = null,
  val ledEnabled: Boolean? = null,
  val wifiTimeEn: String? = null,
)

@JsonClass(generateAdapter = true)
data class RouterConfigBackup(
  val format: String = RouterConfigBackupCodec.FORMAT_ID,
  val schemaVersion: Int = RouterConfigBackupCodec.SCHEMA_VERSION,
  val appVersion: String = "",
  val exportedAt: String = "",
  val gatewayUrl: String = "",
  val routerName: String = "",
  val firmwareVersion: String = "",
  val wifi: WifiBackupSection? = null,
  val wan: WanBackupSection? = null,
  val lan: LanCfgDto? = null,
  val nat: NatBackupSection? = null,
  val system: SystemBackupSection? = null,
  val deviceIcons: Map<String, String> = emptyMap(),
)

data class RestoreBackupSummary(
  val routerLabel: String,
  val firmwareLabel: String,
  val exportedAt: String,
  val wifiSsidSummary: String,
  val wanTypeLabel: String,
  val lanSubnetLabel: String,
  val macFilterSummary: String,
  val staticBindingCount: Int,
  val customIconCount: Int,
  val includesLocalhostWarning: Boolean,
)

data class PendingNativeCfgRestore(
  val fileName: String,
  val bytes: ByteArray,
) {
  val sizeLabel: String
    get() =
      if (bytes.size >= 1024) {
        String.format(Locale.US, "%.1f KB", bytes.size / 1024.0)
      } else {
        "${bytes.size} bytes"
      }
}

object RouterConfigBackupCodec {
  const val FORMAT_ID = "hikrouter-cfg"
  const val SCHEMA_VERSION = 1
  const val MAX_BACKUP_BYTES = 2 * 1024 * 1024
  const val MAX_NATIVE_CFG_BYTES = 4 * 1024 * 1024

  private val moshi: Moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
  private val adapter = moshi.adapter(RouterConfigBackup::class.java).indent("  ")

  fun defaultFileName(nowMs: Long = System.currentTimeMillis()): String {
    val stamp = SimpleDateFormat("yyyy-MM-dd-HHmm", Locale.US).format(Date(nowMs))
    return "RouterCfm-$stamp.cfg"
  }

  fun looksLikeHtml(bytes: ByteArray): Boolean {
    if (bytes.isEmpty()) return false
    val head = bytes.copyOfRange(0, minOf(bytes.size, 512)).toString(Charsets.UTF_8).lowercase(Locale.US)
    return head.contains("<!doctype html") || head.contains("<html") || head.contains("login.html")
  }

  fun buildBackup(
    appVersion: String,
    gatewayUrl: String,
    status: StatusResponse?,
    wifi: WifiResponse?,
    wan: WanResponse?,
    nat: NatResponse?,
    sysTools: SysToolsResponse?,
    powerSave: PowerSaveResponse?,
    deviceIcons: Map<String, DeviceIconType>,
    nowMs: Long = System.currentTimeMillis(),
  ): RouterConfigBackup {
    val exportedAt = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date(nowMs))
    val routerName = status?.statistics?.routerName?.trim().orEmpty().ifBlank { "Hikvision Router" }
    val firmwareVersion =
      sysTools?.softWare?.softVersion?.ifBlank { status?.systemInfo?.softVersion.orEmpty() }
        ?: status?.systemInfo?.softVersion.orEmpty()
    val tz = sysTools?.sysTime?.sysTimeZone ?: status?.sysTime?.sysTimeZone
    val autoMaint = sysTools?.softWare?.autoMaintenanceEn?.equals("true", ignoreCase = true)

    val wifiSection =
      wifi?.let {
        WifiBackupSection(
          basic = it.wifiBasicCfg,
          adv = it.wifiAdvCfg,
          power = it.wifiPower,
          guest = it.wifiGuest,
          beamforming = it.wifiBeamforming,
          wps = it.wifiWPS,
        )
      }

    val wanSection =
      if (wan?.wanBasicCfg != null || wan?.wanAdvCfg != null || status?.wanAdvCfg != null) {
        WanBackupSection(
          basic = wan?.wanBasicCfg,
          adv = wan?.wanAdvCfg ?: status?.wanAdvCfg,
        )
      } else {
        null
      }

    val natSection =
      nat?.let {
        NatBackupSection(
          staticIPList = it.staticIPList,
          macFilter = it.macFilter,
          dmz = it.dmz,
          ddns = it.ddns,
          upnp = it.upnp,
          ping = it.ping,
          iptv = it.IPTV,
        )
      }

    val systemSection =
      SystemBackupSection(
        sysTimeZone = tz,
        autoMaintenanceEn = autoMaint,
        ledEnabled = powerSave?.isLedOn,
        wifiTimeEn = powerSave?.wifiTime?.wifiTimeEn,
      )

    val encodedIcons =
      deviceIcons
        .filter { (mac, icon) -> mac.isNotBlank() && icon != DeviceIconType.AUTO }
        .entries
        .associate { (mac, icon) -> mac.trim().lowercase() to icon.storageKey }

    return RouterConfigBackup(
      format = FORMAT_ID,
      schemaVersion = SCHEMA_VERSION,
      appVersion = appVersion,
      exportedAt = exportedAt,
      gatewayUrl = gatewayUrl,
      routerName = routerName,
      firmwareVersion = firmwareVersion,
      wifi = wifiSection,
      wan = wanSection,
      lan = wan?.lanCfg,
      nat = natSection,
      system = systemSection,
      deviceIcons = encodedIcons,
    )
  }

  fun encode(backup: RouterConfigBackup): String {
    return adapter.toJson(backup)
  }

  fun decode(rawContent: String): Result<RouterConfigBackup> {
    if (rawContent.isBlank()) {
      return Result.failure(IllegalArgumentException("The selected .cfg file is empty."))
    }
    if (rawContent.toByteArray(Charsets.UTF_8).size > MAX_BACKUP_BYTES) {
      return Result.failure(IllegalArgumentException("The selected .cfg file is too large."))
    }
    return runCatching {
      val parsed =
        adapter.fromJson(rawContent.trim())
          ?: throw IllegalArgumentException("Could not read backup file format.")
      if (parsed.format != FORMAT_ID) {
        throw IllegalArgumentException(
          "Unsupported .cfg format. Select a backup exported by HikRouter."
        )
      }
      if (parsed.schemaVersion != SCHEMA_VERSION) {
        throw IllegalArgumentException(
          "Unsupported backup schema version (${parsed.schemaVersion})."
        )
      }
      parsed
    }
  }

  fun summarize(
    backup: RouterConfigBackup,
    currentLocalhostMac: String = "",
  ): RestoreBackupSummary {
    val wifiBasic = backup.wifi?.basic
    val ssidSummary =
      when {
        wifiBasic == null -> "Not included"
        wifiBasic.doubleBandUnityEnable.equals("true", ignoreCase = true) ->
          wifiBasic.wifiSSID.ifBlank { "Unnamed" } + " (Unified)"
        else -> {
          val s24 = wifiBasic.wifiSSID.ifBlank { "—" }
          val s5 = wifiBasic.wifiSSID_5G.ifBlank { "—" }
          "$s24 / $s5"
        }
      }

    val wanType = backup.wan?.basic?.wanType?.uppercase(Locale.US)?.ifBlank { "—" } ?: "Not included"
    val lanLabel = backup.lan?.lanIP?.ifBlank { "—" } ?: "Not included"
    val macFilter = backup.nat?.macFilter
    val macSummary =
      if (macFilter == null) {
        "Not included"
      } else {
        val modeLabel = if (macFilter.isWhitelistMode) "Whitelist" else "Blacklist"
        "$modeLabel (${macFilter.macFilterList.size})"
      }

    val normalizedLocal = currentLocalhostMac.trim().lowercase()
    val whitelistWarning =
      normalizedLocal.isNotBlank() &&
        macFilter != null &&
        macFilter.isWhitelistMode &&
        macFilter.macFilterList.none { it.isWhitelist && it.normalizedMac == normalizedLocal }

    return RestoreBackupSummary(
      routerLabel = backup.routerName.ifBlank { "Hikvision Router" },
      firmwareLabel = backup.firmwareVersion.ifBlank { "Unknown" },
      exportedAt = backup.exportedAt.ifBlank { "Unknown date" },
      wifiSsidSummary = ssidSummary,
      wanTypeLabel = wanType,
      lanSubnetLabel = lanLabel,
      macFilterSummary = macSummary,
      staticBindingCount = backup.nat?.staticIPList?.size ?: 0,
      customIconCount = backup.deviceIcons.size,
      includesLocalhostWarning = whitelistWarning,
    )
  }

  fun decodeDeviceIcons(rawMap: Map<String, String>): Map<String, DeviceIconType> {
    return rawMap
      .mapNotNull { (mac, key) ->
        val norm = mac.trim().lowercase()
        val type = DeviceIconType.fromKey(key)
        if (norm.isBlank() || type == DeviceIconType.AUTO) null else norm to type
      }
      .toMap()
  }
}
