package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.WifiAdvCfgDto
import com.example.data.model.WifiBasicCfgDto
import com.example.data.model.WifiBeamformingDto
import com.example.data.model.WifiGuestDto
import com.example.data.model.WifiPowerDto
import com.example.data.model.WifiWpsDto
import com.example.ui.RouterUiState
import com.example.ui.components.BandConfigCard
import com.example.ui.components.CollapsibleGuestWifiCard
import com.example.ui.components.RadioSignalPowerCard
import com.example.ui.components.UnifiedSecondaryRadioCard
import com.example.ui.components.WifiQrDialog

@Composable
fun WifiScreen(
  uiState: RouterUiState,
  onSaveBasicAndAdv: (WifiBasicCfgDto, WifiAdvCfgDto, WifiPowerDto?) -> Unit,
  onSaveGuest: (WifiGuestDto) -> Unit,
  onSaveHardware: (WifiPowerDto, WifiBeamformingDto, WifiWpsDto) -> Unit,
  onTriggerWpsPbc: () -> Unit,
) {
  val wifi = uiState.wifi
  val baseBasic = wifi?.wifiBasicCfg ?: WifiBasicCfgDto()
  val baseAdv = wifi?.wifiAdvCfg ?: WifiAdvCfgDto()
  val baseGuest = wifi?.wifiGuest ?: WifiGuestDto()
  val basePower = wifi?.wifiPower ?: WifiPowerDto()
  val baseBeam = wifi?.wifiBeamforming ?: WifiBeamformingDto()
  val baseWps = wifi?.wifiWPS ?: WifiWpsDto()

  var qrDialog by remember { mutableStateOf<Triple<String, String, String>?>(null) }

  var dualBandUnity by remember(baseBasic) { mutableStateOf(baseBasic.doubleBandUnityEnable == "true") }

  var en24 by remember(baseBasic) { mutableStateOf(baseBasic.wifiEn == "true") }
  var ssid24 by remember(baseBasic) { mutableStateOf(baseBasic.wifiSSID) }
  var pwd24 by remember(baseBasic) { mutableStateOf(baseBasic.wifiPwd) }
  var hide24 by remember(baseBasic) { mutableStateOf(baseBasic.wifiHideSSID == "true") }
  var sec24 by remember(baseBasic) { mutableStateOf(baseBasic.wifiSecurityMode) }
  var ch24 by remember(baseAdv) { mutableStateOf(baseAdv.wifiChannel) }
  var bw24 by remember(baseAdv) { mutableStateOf(baseAdv.wifiBandwidth) }

  var en5 by remember(baseBasic) { mutableStateOf(baseBasic.wifiEn_5G == "true") }
  var ssid5 by remember(baseBasic) { mutableStateOf(baseBasic.wifiSSID_5G) }
  var pwd5 by remember(baseBasic) { mutableStateOf(baseBasic.wifiPwd_5G) }
  var hide5 by remember(baseBasic) { mutableStateOf(baseBasic.wifiHideSSID_5G == "true") }
  var sec5 by remember(baseBasic) { mutableStateOf(baseBasic.wifiSecurityMode_5G) }
  var ch5 by remember(baseAdv) { mutableStateOf(baseAdv.wifiChannel_5G) }
  var bw5 by remember(baseAdv) { mutableStateOf(baseAdv.wifiBandwidth_5G) }

  var guestEnabled by remember(baseGuest) {
    mutableStateOf(baseGuest.guestEn == "true" || baseGuest.guestEn_5G == "true")
  }
  var guestUnified by remember(baseGuest) {
    mutableStateOf(
      baseGuest.guestSSID.isNotBlank() &&
        baseGuest.guestSSID == baseGuest.guestSSID_5G &&
        baseGuest.guestPwd == baseGuest.guestPwd_5G
    )
  }
  var guestSsid24 by remember(baseGuest) { mutableStateOf(baseGuest.guestSSID) }
  var guestPwd24 by remember(baseGuest) { mutableStateOf(baseGuest.guestPwd) }
  var guestSsid5 by remember(baseGuest) { mutableStateOf(baseGuest.guestSSID_5G) }
  var guestPwd5 by remember(baseGuest) { mutableStateOf(baseGuest.guestPwd_5G) }
  var guestValidTime by remember(baseGuest) {
    mutableStateOf(baseGuest.guestValidTime.ifBlank { "always" })
  }
  var guestShareSpeed by remember(baseGuest) {
    mutableStateOf(baseGuest.guestShareSpeed.ifBlank { "0" })
  }

  var power24 by remember(basePower) { mutableStateOf(basePower.wifiPower) }
  var power5 by remember(basePower) { mutableStateOf(basePower.wifiPower_5G) }
  var beamformingEn by remember(baseBeam) { mutableStateOf(baseBeam.wifiBeamformingEn == "true") }
  var wpsEn by remember(baseWps) { mutableStateOf(baseWps.wpsEn == "true") }

  val channels24 = remember(baseAdv) { baseAdv.channels24G() }
  val channels5 = remember(baseAdv, bw5) { baseAdv.channels5G(bw5) }
  val power5Options =
    remember(basePower) {
      if (basePower.wifiPowerGear_5G.equals("hide_normal", ignoreCase = true)) {
        listOf("high", "low")
      } else {
        listOf("high", "medium", "low")
      }
    }

  val onChangeBw5: (String) -> Unit = { newBw ->
    bw5 = newBw
    val allowed = baseAdv.channels5G(newBw)
    if (ch5 !in allowed) {
      ch5 = "auto"
    }
  }

  qrDialog?.let { (title, ssid, pwd) ->
    WifiQrDialog(
      title = title,
      ssid = ssid,
      password = pwd,
      securityMode = when {
        title.contains("Guest") -> if (pwd.isBlank()) "NONE" else "WPA2/AES"
        title.contains("5 GHz") -> sec5
        else -> sec24
      },
      onDismiss = { qrDialog = null },
    )
  }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      Text("Wi-Fi Settings", style = MaterialTheme.typography.headlineMedium)
    }

    item {
      Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(14.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text("Unify 2.4 GHz & 5 GHz", style = MaterialTheme.typography.titleSmall)
            Text(
              "Merge 2.4 GHz & 5 GHz under one SSID & password",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          Switch(
            checked = dualBandUnity,
            onCheckedChange = { enable ->
              dualBandUnity = enable
              if (enable) {
                ssid5 = ssid24
                pwd5 = pwd24
                hide5 = hide24
                sec5 = sec24
                en24 = true
                en5 = true
              }
            },
            modifier = Modifier.testTag("wifi_unity_switch"),
          )
        }
      }
    }

    if (dualBandUnity) {
      item {
        BandConfigCard(
          tagPrefix = "24g",
          bandTitle = "2.4 GHz & 5 GHz Unified Wi-Fi",
          subtitle = "Single name & password synced to both bands",
          enabled = en24,
          onEnabledChange = {
            en24 = it
            en5 = it
          },
          ssid = ssid24,
          onSsidChange = {
            ssid24 = it
            ssid5 = it
          },
          password = pwd24,
          onPasswordChange = {
            pwd24 = it
            pwd5 = it
          },
          hideSsid = hide24,
          onHideSsidChange = {
            hide24 = it
            hide5 = it
          },
          securityMode = sec24,
          onSecurityChange = {
            sec24 = it
            sec5 = it
          },
          channel = ch24,
          channelOptions = channels24,
          onChannelChange = { ch24 = it },
          bandwidth = bw24,
          bandwidthOptions = listOf("20", "40", "auto"),
          bandwidthAutoLabel = "20/40",
          onBandwidthChange = { bw24 = it },
          currentChannel = baseAdv.wifiChannelCurrent,
          signalPower = power24,
          signalPowerOptions = listOf("high", "medium", "low"),
          onSignalPowerChange = { power24 = it },
          onShareQr = { qrDialog = Triple("Unified Wi-Fi QR", ssid24, pwd24) },
        )
      }

      item {
        UnifiedSecondaryRadioCard(
          bandTitle = "5 GHz Radio Channel & Width",
          subtitle = "SSID & password synced with 2.4 GHz",
          channel = ch5,
          channelOptions = channels5,
          onChannelChange = { ch5 = it },
          bandwidth = bw5,
          bandwidthOptions = listOf("20", "40", "80", "auto"),
          bandwidthAutoLabel = "20/40/80",
          onBandwidthChange = onChangeBw5,
          currentChannel = baseAdv.wifiChannelCurrent_5G,
          signalPower = power5,
          signalPowerOptions = power5Options,
          onSignalPowerChange = { power5 = it },
        )
      }
    } else {
      item {
        BandConfigCard(
          tagPrefix = "24g",
          bandTitle = "2.4 GHz Wireless Network",
          enabled = en24,
          onEnabledChange = { en24 = it },
          ssid = ssid24,
          onSsidChange = { ssid24 = it },
          password = pwd24,
          onPasswordChange = { pwd24 = it },
          hideSsid = hide24,
          onHideSsidChange = { hide24 = it },
          securityMode = sec24,
          onSecurityChange = { sec24 = it },
          channel = ch24,
          channelOptions = channels24,
          onChannelChange = { ch24 = it },
          bandwidth = bw24,
          bandwidthOptions = listOf("20", "40", "auto"),
          bandwidthAutoLabel = "20/40",
          onBandwidthChange = { bw24 = it },
          currentChannel = baseAdv.wifiChannelCurrent,
          signalPower = power24,
          signalPowerOptions = listOf("high", "medium", "low"),
          onSignalPowerChange = { power24 = it },
          onShareQr = { qrDialog = Triple("2.4 GHz Wi-Fi QR", ssid24, pwd24) },
        )
      }

      item {
        BandConfigCard(
          tagPrefix = "5g",
          bandTitle = "5 GHz Wireless Network",
          enabled = en5,
          onEnabledChange = { en5 = it },
          ssid = ssid5,
          onSsidChange = { ssid5 = it },
          password = pwd5,
          onPasswordChange = { pwd5 = it },
          hideSsid = hide5,
          onHideSsidChange = { hide5 = it },
          securityMode = sec5,
          onSecurityChange = { sec5 = it },
          channel = ch5,
          channelOptions = channels5,
          onChannelChange = { ch5 = it },
          bandwidth = bw5,
          bandwidthOptions = listOf("20", "40", "80", "auto"),
          bandwidthAutoLabel = "20/40/80",
          onBandwidthChange = onChangeBw5,
          currentChannel = baseAdv.wifiChannelCurrent_5G,
          signalPower = power5,
          signalPowerOptions = power5Options,
          onSignalPowerChange = { power5 = it },
          onShareQr = { qrDialog = Triple("5 GHz Wi-Fi QR", ssid5, pwd5) },
        )
      }
    }

    item {
      Button(
        onClick = {
          val finalSsid5 = if (dualBandUnity) ssid24 else ssid5
          val finalPwd5 = if (dualBandUnity) pwd24 else pwd5
          val finalHide5 = if (dualBandUnity) hide24 else hide5
          val finalSec5 = if (dualBandUnity) sec24 else sec5
          val finalEn5 = if (dualBandUnity) en24 else en5
          val updatedBasic =
            baseBasic.copy(
              doubleBandUnityEnable = dualBandUnity.toString(),
              wifiEn = en24.toString(),
              wifiSSID = ssid24,
              wifiPwd = pwd24,
              wifiHideSSID = hide24.toString(),
              wifiSecurityMode = sec24,
              wifiEn_5G = finalEn5.toString(),
              wifiSSID_5G = finalSsid5,
              wifiPwd_5G = finalPwd5,
              wifiHideSSID_5G = finalHide5.toString(),
              wifiSecurityMode_5G = finalSec5,
            )
          val updatedAdv =
            baseAdv.copy(
              wifiChannel = ch24,
              wifiBandwidth = bw24,
              wifiChannel_5G = ch5,
              wifiBandwidth_5G = bw5,
            )
          val updatedPower =
            if (power24 != basePower.wifiPower || power5 != basePower.wifiPower_5G) {
              basePower.copy(wifiPower = power24, wifiPower_5G = power5)
            } else {
              null
            }
          onSaveBasicAndAdv(updatedBasic, updatedAdv, updatedPower)
        },
        enabled = !uiState.isSaving,
        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("wifi_save_button"),
        shape = RoundedCornerShape(14.dp),
      ) {
        Text(if (uiState.isSaving) "Saving..." else "Save Wi-Fi Settings", maxLines = 1)
      }
    }

    item {
      CollapsibleGuestWifiCard(
        guestEnabled = guestEnabled,
        onGuestEnabledChange = { guestEnabled = it },
        guestUnified = guestUnified,
        onGuestUnifiedChange = { enable ->
          guestUnified = enable
          if (enable) {
            guestSsid5 = guestSsid24
            guestPwd5 = guestPwd24
          }
        },
        guestSsid24 = guestSsid24,
        onGuestSsid24Change = { guestSsid24 = it },
        guestPwd24 = guestPwd24,
        onGuestPwd24Change = { guestPwd24 = it },
        guestSsid5 = guestSsid5,
        onGuestSsid5Change = { guestSsid5 = it },
        guestPwd5 = guestPwd5,
        onGuestPwd5Change = { guestPwd5 = it },
        guestValidTime = guestValidTime,
        onGuestValidTimeChange = { guestValidTime = it },
        guestShareSpeed = guestShareSpeed,
        onGuestShareSpeedChange = { guestShareSpeed = it },
        onUnifiedSsidChange = { value ->
          guestSsid24 = value
          guestSsid5 = value
        },
        onUnifiedPwdChange = { value ->
          guestPwd24 = value
          guestPwd5 = value
        },
        isSaving = uiState.isSaving,
        onShowGuestQr = { qrDialog = Triple("Guest Wi-Fi QR", guestSsid24, guestPwd24) },
        onSaveGuest = {
          val effectiveSsid5 = if (guestUnified) guestSsid24 else guestSsid5
          val effectivePwd5 = if (guestUnified) guestPwd24 else guestPwd5
          onSaveGuest(
            baseGuest.copy(
              guestEn = guestEnabled.toString(),
              guestSSID = guestSsid24,
              guestPwd = guestPwd24,
              guestEn_5G = guestEnabled.toString(),
              guestSSID_5G = effectiveSsid5,
              guestPwd_5G = effectivePwd5,
              guestValidTime = guestValidTime,
              guestShareSpeed = guestShareSpeed,
            )
          )
        },
      )
    }

    item {
      RadioSignalPowerCard(
        beamformingEn = beamformingEn,
        onBeamformingChange = { beamformingEn = it },
        wpsEn = wpsEn,
        onWpsEnChange = { wpsEn = it },
        wpsSavedEnabled = baseWps.wpsEn.equals("true", ignoreCase = true),
        wpsPin = baseWps.wpsPIN,
        isSaving = uiState.isSaving,
        onSaveHardware = {
          onSaveHardware(
            basePower.copy(wifiPower = power24, wifiPower_5G = power5),
            baseBeam.copy(wifiBeamformingEn = beamformingEn.toString()),
            baseWps.copy(wpsEn = wpsEn.toString()),
          )
        },
        onTriggerWpsPbc = onTriggerWpsPbc,
      )
    }
  }
}
