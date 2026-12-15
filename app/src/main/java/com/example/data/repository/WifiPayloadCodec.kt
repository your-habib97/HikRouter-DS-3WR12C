package com.example.data.repository

import com.example.data.model.WifiAdvCfgDto
import com.example.data.model.WifiBasicCfgDto
import com.example.data.model.WifiBeamformingDto
import com.example.data.model.WifiGuestDto
import com.example.data.model.WifiPowerDto
import com.example.data.model.WifiWpsDto

/**
 * Exact GoAhead /goform/setwifi serialization captured from Hikvision DS-3WR12C web UI:
 *
 * module1=wifiBasicCfg -> module2=wifiGuest -> module3=wifiPower
 * -> module5=wifiAdvCfg -> module6=wifiBeamforming -> module7=wifiWPS
 */
object WifiPayloadCodec {

  fun buildSetWifiFormParams(
    basic: WifiBasicCfgDto,
    guest: WifiGuestDto,
    power: WifiPowerDto,
    adv: WifiAdvCfgDto,
    beamforming: WifiBeamformingDto,
    wps: WifiWpsDto,
  ): Map<String, String> {
    val params = linkedMapOf<String, String>()

    params["module1"] = "wifiBasicCfg"
    params["wifiEn"] = basic.wifiEn
    params["wifiSSID"] = basic.wifiSSID
    params["wifiHideSSID"] = basic.wifiHideSSID
    params["wifiSecurityMode"] = basic.wifiSecurityMode
    params["wifiPwd"] = basic.wifiPwd
    params["wifiEn_5G"] = basic.wifiEn_5G
    params["wifiSSID_5G"] = basic.wifiSSID_5G
    params["wifiHideSSID_5G"] = basic.wifiHideSSID_5G
    params["wifiSecurityMode_5G"] = basic.wifiSecurityMode_5G
    params["wifiPwd_5G"] = basic.wifiPwd_5G
    params["doubleBandUnityEnable"] = basic.doubleBandUnityEnable

    params["module2"] = "wifiGuest"
    val isGuestEnabled =
      guest.guestEn.equals("true", ignoreCase = true) ||
        guest.guestEn_5G.equals("true", ignoreCase = true)
    if (isGuestEnabled) {
      params["guestEn"] = "true"
      params["guestSSID"] = guest.guestSSID
      params["guestSSID_5G"] = guest.guestSSID_5G
      params["guestPwd"] = guest.guestPwd
      params["guestValidTime"] = guest.guestValidTime.ifBlank { "always" }
      params["guestShareSpeed"] = guest.guestShareSpeed.ifBlank { "0" }
      params["guestEn_5G"] = "true"
      params["guestPwd_5G"] = guest.guestPwd_5G
    } else {
      params["guestEn"] = "false"
      params["guestEn_5G"] = "false"
    }

    params["module3"] = "wifiPower"
    params["wifiPower"] = power.wifiPower
    params["wifiPower_5G"] = power.wifiPower_5G

    params["module5"] = "wifiAdvCfg"
    params["wifiMode"] = adv.wifiMode
    params["wifiChannel"] = adv.wifiChannel
    params["wifiBandwidth"] = adv.wifiBandwidth
    params["wifiMode_5G"] = adv.wifiMode_5G
    params["wifiChannel_5G"] = adv.wifiChannel_5G
    params["wifiBandwidth_5G"] = adv.wifiBandwidth_5G

    params["module6"] = "wifiBeamforming"
    params["wifiBeaformingEn"] = beamforming.wifiBeamformingEn

    params["module7"] = "wifiWPS"
    params["wpsEn"] = wps.wpsEn

    return params
  }
}
