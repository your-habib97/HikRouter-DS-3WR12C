package com.example

import com.example.data.crypto.RouterAuthCrypto
import com.example.data.model.LanCfgDto
import com.example.data.model.LedControlDto
import com.example.data.model.MacFilterDto
import com.example.data.model.MacFilterItemDto
import com.example.data.model.NatResponse
import com.example.data.model.OnlineDeviceDto
import com.example.data.model.PowerSaveDto
import com.example.data.model.PowerSaveResponse
import com.example.data.model.StaticIpBindingDto
import com.example.data.model.WanAdvCfgDto
import com.example.data.model.WifiAdvCfgDto
import com.example.data.model.WifiBasicCfgDto
import com.example.data.model.WifiBeamformingDto
import com.example.data.model.WifiGuestDto
import com.example.data.model.WifiPowerDto
import com.example.data.model.WifiWpsDto
import com.example.data.repository.NatPayloadCodec
import com.example.data.repository.OnlineQosPayloadCodec
import com.example.data.repository.SysToolsPayloadCodec
import com.example.data.repository.WifiPayloadCodec
import com.example.util.RouterFormatters
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RouterAuthCryptoTest {

  @Test
  fun base64AndMd5MatchModule89And194() {
    assertEquals("YWRtaW4=", RouterAuthCrypto.base64Utf8("admin"))
    val digest = RouterAuthCrypto.encodeLoginPassword("admin", "123456")
    assertEquals(32, digest.length)
    assertTrue(digest.all { it in '0'..'9' || it in 'a'..'f' })
    // Known MD5 of "YWRtaW4=123456"
    assertEquals(RouterAuthCrypto.md5LowerHex("YWRtaW4=123456"), digest)
  }

  @Test
  fun formattersHandleFirmwareValues() {
    assertTrue(RouterFormatters.isWanOnline("13103060", "true", "10.203.19.166"))
    assertFalse(RouterFormatters.isWanOnline("13103001", "false", ""))
    assertEquals("3h 41m", RouterFormatters.formatUptime(13297L))
    assertEquals("1.08 MB/s", RouterFormatters.formatSpeedKbps("1110"))
    assertEquals(
      "WIFI:T:WPA;S:Home_5G;P:secret;;",
      RouterFormatters.buildWifiQrPayload("Home_5G", "secret", "WPA2/AES"),
    )
  }

  @Test
  fun powerSaveDecodesLedStates() {
    assertTrue(PowerSaveResponse(LEDControl = LedControlDto(LEDStatus = "0")).isLedOn)
    assertFalse(PowerSaveResponse(LEDControl = LedControlDto(LEDStatus = "1")).isLedOn)
    assertTrue(PowerSaveResponse(powerSave = PowerSaveDto(ledEn = "true")).isLedOn)
    assertFalse(PowerSaveResponse(powerSave = PowerSaveDto(ledEn = "false")).isLedOn)
  }

  @Test
  fun cleanTitleAndMacValidationWork() {
    assertEquals("HIKVISION", RouterFormatters.cleanRouterTitle("HIKVISION_repeater"))
    assertEquals("Hikvision", RouterFormatters.cleanRouterTitle(""))
    assertTrue(RouterFormatters.isValidMacAddress("30:6d:f9:b1:60:a7"))
    assertFalse(RouterFormatters.isValidMacAddress("30:6d:f9:b1"))
    assertTrue(RouterFormatters.isValidIpv4("192.168.0.195"))
    assertFalse(RouterFormatters.isValidIpv4("192.168.0.256"))
    assertFalse(RouterFormatters.isValidIpv4("192.168.0"))
    assertEquals("(GMT+06:00) Astana, Dhaka", RouterFormatters.formatTimeZone("51"))
    assertEquals("Zone 99", RouterFormatters.formatTimeZone("99"))
  }

  @Test
  fun onlineQosPayloadCodecBuildsExactSixColumnRows() {
    val devices =
      listOf(
        OnlineDeviceDto(
          qosListHostname = "realme-10-Pro-5G",
          qosListRemark = "Habib",
          qosListMac = "96:94:DB:17:58:61",
          qosListDownLimit = "38528.00",
          qosListUpLimit = "38528.00",
          qosListAccess = "true",
        ),
        OnlineDeviceDto(
          qosListHostname = "Unknown",
          qosListRemark = "",
          qosListMac = "3e:e7:e4:a1:e5:72",
          qosListDownLimit = "38528.00",
          qosListUpLimit = "38528.00",
          qosListAccess = "true",
        ),
      )

    val params =
      OnlineQosPayloadCodec.buildSetQosFormParams(
        currentDevices = devices,
        targetMac = "96:94:db:17:58:61",
        targetRemark = "Habib 5",
        targetDownLimitKbps = "64",
        targetUpLimitKbps = "512",
        targetAllowAccess = false,
      )

    assertEquals("onlineList", params["module1"])
    assertFalse(params.containsKey("module2"))
    assertFalse(params.containsKey("macFilterList"))
    val lines = params["onlineList"].orEmpty().split("\n")
    assertEquals(2, lines.size)
    assertEquals("realme-10-Pro-5G\tHabib 5\t96:94:db:17:58:61\t64\t512\tfalse", lines[0])
    assertEquals("Unknown\t\t3e:e7:e4:a1:e5:72\t38528.00\t38528.00\ttrue", lines[1])
  }

  @Test
  fun wifiPayloadCodecMatchesExactRouterModulesAndGuestOff() {
    val adv =
      WifiAdvCfgDto(
        wifiChannelList_5G =
          mapOf(
            "20" to listOf(36, 40, 44, 48, 149, 153, 157, 161, 165),
            "40" to listOf(36, 40, 44, 48, 149, 153, 157, 161),
            "80" to listOf(36, 40, 44, 48, 149, 153, 157, 161),
          ),
      )
    assertTrue("165" in adv.channels5G("20"))
    assertFalse("165" in adv.channels5G("40"))
    assertFalse("165" in adv.channels5G("auto"))

    val guestOff =
      WifiPayloadCodec.buildSetWifiFormParams(
        basic = WifiBasicCfgDto(wifiSSID = "2.4G", wifiSSID_5G = "5G", wifiPwd = "Password", wifiPwd_5G = "Password"),
        guest = WifiGuestDto(guestEn = "false", guestEn_5G = "false", guestSSID = "G1", guestPwd = "12345678"),
        power = WifiPowerDto(wifiPower = "high", wifiPower_5G = "high"),
        adv = adv,
        beamforming = WifiBeamformingDto(wifiBeamformingEn = "true"),
        wps = WifiWpsDto(wpsEn = "false"),
      )
    assertEquals(
      listOf("module1", "wifiEn", "wifiSSID", "wifiHideSSID", "wifiSecurityMode", "wifiPwd", "wifiEn_5G", "wifiSSID_5G", "wifiHideSSID_5G", "wifiSecurityMode_5G", "wifiPwd_5G", "doubleBandUnityEnable", "module2", "guestEn", "guestEn_5G", "module3", "wifiPower", "wifiPower_5G", "module5", "wifiMode", "wifiChannel", "wifiBandwidth", "wifiMode_5G", "wifiChannel_5G", "wifiBandwidth_5G", "module6", "wifiBeaformingEn", "module7", "wpsEn"),
      guestOff.keys.toList(),
    )
    assertFalse(guestOff.containsKey("wifiTotalEn"))
    assertFalse(guestOff.containsKey("guestSSID"))
    assertFalse(guestOff.containsKey("guestSecurityMode"))

    val guestOn =
      WifiPayloadCodec.buildSetWifiFormParams(
        basic = WifiBasicCfgDto(wifiSSID = "2.4G", wifiSSID_5G = "5G", wifiPwd = "Password", wifiPwd_5G = "Password"),
        guest = WifiGuestDto(
          guestEn = "true",
          guestEn_5G = "true",
          guestSSID = "HIKVISION_Guest 1",
          guestSSID_5G = "HIKVISION_Guest_2",
          guestPwd = "12345678",
          guestPwd_5G = "12345678",
          guestValidTime = "4",
          guestShareSpeed = "256",
        ),
        power = WifiPowerDto(wifiPower = "high", wifiPower_5G = "high"),
        adv = adv,
        beamforming = WifiBeamformingDto(wifiBeamformingEn = "true"),
        wps = WifiWpsDto(wpsEn = "true"),
      )
    assertEquals("4", guestOn["guestValidTime"])
    assertEquals("256", guestOn["guestShareSpeed"])
    assertEquals("true", guestOn["wpsEn"])
  }

  @Test
  fun sysToolsPayloadCodecMatchesExactRouterModules() {
    val params =
      SysToolsPayloadCodec.buildSetSysToolsFormParams(
        wanAdv =
          WanAdvCfgDto(
            wanServerName = "",
            wanServiceName = "",
            wanMTU = "1480",
            wanSpeed = "Auto",
            macClone = "default",
            macRouter = "74:3F:C2:0C:1A:C0",
            macCurrentWan = "74:3F:C2:0C:1A:C0",
          ),
        lan =
          LanCfgDto(
            lanIP = "192.168.0.1",
            lanMask = "255.255.255.0",
            dhcpEn = "true",
            lanDhcpStartIP = "192.168.0.100",
            lanDhcpEndIP = "192.168.0.200",
            lanDns1 = "192.168.0.1",
            lanDns2 = "",
          ),
        sysTimeZone = "51",
        autoMaintenanceEn = false,
      )
    assertEquals(
      listOf(
        "module1", "newPwd", "oldPwd",
        "module2", "wanServer", "wanService", "wanMTU", "macClone", "wanSpeed", "wanMAC",
        "module3", "lanIP", "lanMask", "dhcpEn", "lanDhcpStartIP", "lanDhcpEndIP", "lanDns1", "lanDns2",
        "module4", "remoteWebEn",
        "module5", "sysTimeZone",
        "module6", "autoMaintenanceEn",
      ),
      params.keys.toList(),
    )
    assertEquals("default", params["wanServer"])
    assertEquals("default", params["wanService"])
    assertEquals("false", params["remoteWebEn"])
    assertEquals("51", params["sysTimeZone"])
    assertEquals("false", params["autoMaintenanceEn"])
  }

  @Test
  fun natPayloadCodecMatchesExactRouterModules() {
    val currentNat =
      NatResponse(
        macFilter =
          MacFilterDto(
            curFilterMode = "deny",
            macFilterList =
              listOf(
                MacFilterItemDto(
                  hostname = "realme-C25s",
                  remark = "Ma",
                  mac = "e4:b5:03:09:0a:d3",
                  filterMode = "pass",
                )
              ),
          )
      )

    val populated =
      NatPayloadCodec.buildSetNatFormParams(
        currentNat = currentNat,
        updatedStaticList =
          listOf(
            StaticIpBindingDto(
              staticIP = "192.168.0.195",
              staticMac = "e4:b5:03:09:0a:d3",
              staticRemark = "Ma",
            )
          ),
      )

    assertEquals(
      listOf(
        "module6", "filterMode", "macFilterList",
        "module8", "pingEn",
        "module1", "staticList",
        "module2", "portList",
        "module3", "dmzEn",
        "module4", "ddnsEn",
        "module5", "upnpEn",
        "module7", "IPTVEn", "VLANArea", "VLANID", "VLANSelect",
      ),
      populated.keys.toList(),
    )
    assertEquals("deny", populated["filterMode"])
    assertEquals("", populated["macFilterList"])
    assertEquals("192.168.0.195\tE4:B5:03:09:0A:D3\tMa\n", populated["staticList"])
    assertEquals("true", populated["upnpEn"])
    assertEquals("true", populated["pingEn"])

    val cleared =
      NatPayloadCodec.buildSetNatFormParams(
        currentNat = currentNat,
        updatedStaticList = emptyList(),
      )
    assertEquals("", cleared["staticList"])
  }
}
