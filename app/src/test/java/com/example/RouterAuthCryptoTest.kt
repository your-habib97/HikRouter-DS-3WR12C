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
import com.example.data.network.RouterApiClient
import com.example.data.network.computeAdaptiveUploadChunkBytes
import com.example.data.network.computeThroughputMbps
import com.example.data.network.medianInt
import com.example.data.network.trimExtremeSamples
import com.example.data.prefs.DeviceIconType
import com.example.data.prefs.ThroughputAnimationStyle
import com.example.data.repository.NatPayloadCodec
import com.example.data.repository.OnlineQosPayloadCodec
import com.example.data.repository.RouterConfigBackupCodec
import com.example.data.repository.SysToolsPayloadCodec
import com.example.data.repository.WifiPayloadCodec
import com.example.util.RouterFormatters
import com.example.util.SpeedCapUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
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
    assertEquals("8.67 Mbps", RouterFormatters.formatSpeedKbps("1110"))
    assertEquals("32.0 Kbps", RouterFormatters.formatSpeedKbps("4"))
    assertEquals("10 Mbps", RouterFormatters.formatLimitLabel("1280"))
    assertEquals("512 Kbps", RouterFormatters.formatLimitLabel("64"))
    assertEquals(
      "PPPoE Auth / Dial Error",
      RouterFormatters.decodeWanStatusLabel("12003030", "false", ""),
    )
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
    assertEquals("192", RouterFormatters.parseSpeedCapToKbps("1.5", SpeedCapUnit.MB))
    assertEquals("256", RouterFormatters.parseSpeedCapToKbps("2", SpeedCapUnit.MB))
    assertEquals("64", RouterFormatters.parseSpeedCapToKbps("512", SpeedCapUnit.KB))
    assertEquals("38528.00", RouterFormatters.parseSpeedCapToKbps("", SpeedCapUnit.MB))
    assertEquals("1.5", RouterFormatters.formatSpeedCapForInput("192", SpeedCapUnit.MB))
    assertEquals("1024", RouterFormatters.convertSpeedCapInput("1", SpeedCapUnit.MB, SpeedCapUnit.KB))
    assertEquals("2", RouterFormatters.convertSpeedCapInput("2048", SpeedCapUnit.KB, SpeedCapUnit.MB))
    assertEquals("Kbps", SpeedCapUnit.KB.label)
    assertEquals("Mbps", SpeedCapUnit.MB.label)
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
          qosListMac = "fa:d4:63:70:63:07",
          qosListDownLimit = "38528.00",
          qosListUpLimit = "38528.00",
          qosListAccess = "true",
        ),
      )

    val existingMacFilter =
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

    // 1. Update speed limit on online device -> stays in onlineList, macFilterList stays empty (keeps pass entries untouched)
    val updateSpeedParams =
      OnlineQosPayloadCodec.buildSetQosFormParams(
        currentDevices = devices,
        currentMacFilter = existingMacFilter,
        targetMac = "96:94:db:17:58:61",
        targetRemark = "Habib 5",
        targetDownLimitKbps = "1024",
        targetUpLimitKbps = "512",
        targetAllowAccess = true,
      )
    assertEquals("onlineList", updateSpeedParams["module1"])
    assertEquals("macFilter", updateSpeedParams["module2"])
    assertEquals("", updateSpeedParams["macFilterList"])
    val speedLines = updateSpeedParams["onlineList"].orEmpty().split("\n")
    assertEquals(2, speedLines.size)
    assertEquals("realme-10-Pro-5G\tHabib 5\t96:94:db:17:58:61\t1024\t512\ttrue", speedLines[0])
    assertEquals("Unknown\t\tfa:d4:63:70:63:07\t38528.00\t38528.00\ttrue", speedLines[1])

    // 2. Block target device in Blacklist mode -> removed from onlineList and appended to module2=macFilter
    val blockParams =
      OnlineQosPayloadCodec.buildSetQosFormParams(
        currentDevices = devices,
        currentMacFilter = existingMacFilter,
        targetMac = "fa:d4:63:70:63:07",
        targetRemark = "",
        targetDownLimitKbps = "38528.00",
        targetUpLimitKbps = "38528.00",
        targetAllowAccess = false,
      )
    assertEquals(
      "realme-10-Pro-5G\tHabib\t96:94:db:17:58:61\t38528.00\t38528.00\ttrue",
      blockParams["onlineList"],
    )
    assertEquals("Unknown\t\tfa:d4:63:70:63:07\t0\t0\tfalse", blockParams["macFilterList"])

    // 3. Unblock previously blacklisted offline device -> onlineList unchanged, macFilterList removes target
    val afterBlockFilter =
      existingMacFilter.copy(
        macFilterList =
          existingMacFilter.macFilterList +
            MacFilterItemDto(
              hostname = "Unknown",
              remark = "",
              mac = "fa:d4:63:70:63:07",
              filterMode = "deny",
            )
      )
    val unblockParams =
      OnlineQosPayloadCodec.buildSetQosFormParams(
        currentDevices = listOf(devices.first()),
        currentMacFilter = afterBlockFilter,
        targetMac = "fa:d4:63:70:63:07",
        targetRemark = "",
        targetDownLimitKbps = "38528.00",
        targetUpLimitKbps = "38528.00",
        targetAllowAccess = true,
      )
    assertEquals(
      "realme-10-Pro-5G\tHabib\t96:94:db:17:58:61\t38528.00\t38528.00\ttrue",
      unblockParams["onlineList"],
    )
    assertEquals("", unblockParams["macFilterList"])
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
        staticIPList =
          listOf(
            StaticIpBindingDto(
              staticIP = "192.168.0.195",
              staticMac = "e4:b5:03:09:0a:d3",
              staticRemark = "Ma",
            )
          ),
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
                ),
                MacFilterItemDto(
                  hostname = "",
                  remark = "Me",
                  mac = "A6:CF:73:1C:24:2E",
                  filterMode = "deny",
                ),
              ),
          ),
      )

    val populated =
      NatPayloadCodec.buildSetNatFormParams(
        currentNat = currentNat,
        updatedStaticList = currentNat.staticIPList,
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
    assertEquals("\tMe\tA6:CF:73:1C:24:2E\n", populated["macFilterList"])
    assertEquals("192.168.0.195\tE4:B5:03:09:0A:D3\tMa\n", populated["staticList"])
    assertEquals("true", populated["upnpEn"])
    assertEquals("true", populated["pingEn"])

    val cleared =
      NatPayloadCodec.buildSetNatFormParams(
        currentNat = currentNat,
        updatedStaticList = emptyList(),
        updatedBlacklistItems = emptyList(),
      )
    assertEquals("", cleared["staticList"])
    assertEquals("", cleared["macFilterList"])
  }

  @Test
  fun natPayloadCodecSupportsWhitelistWithLiteralUnknownAndModeSwitch() {
    val currentNat =
      NatResponse(
        staticIPList =
          listOf(
            StaticIpBindingDto(
              staticIP = "192.168.0.195",
              staticMac = "e4:b5:03:09:0a:d3",
              staticRemark = "Ma",
            )
          ),
        macFilter =
          MacFilterDto(
            curFilterMode = "pass",
            macFilterList =
              listOf(
                MacFilterItemDto(
                  hostname = "Infinix-SMART-10",
                  remark = "",
                  mac = "2a:25:03:5a:4c:ab",
                  filterMode = "deny",
                ),
                MacFilterItemDto(
                  hostname = "Unknown",
                  remark = "Habib 5G",
                  mac = "96:94:db:17:58:61",
                  filterMode = "pass",
                ),
                MacFilterItemDto(
                  hostname = "realme-C25s",
                  remark = "Ma",
                  mac = "e4:b5:03:09:0a:d3",
                  filterMode = "pass",
                ),
              ),
          ),
      )

    val addedPass =
      currentNat.macFilter!!.macFilterList.filter { it.isWhitelist } +
        MacFilterItemDto(
          hostname = "",
          remark = "Test",
          mac = "AA:BB:CC:DD:EE:11",
          filterMode = "pass",
        )

    val whitelistPayload =
      NatPayloadCodec.buildSetNatFormParams(
        currentNat = currentNat,
        overrideFilterMode = "pass",
        updatedFilterItems = addedPass,
      )

    assertEquals("pass", whitelistPayload["filterMode"])
    assertEquals(
      "Unknown\tHabib 5G\t96:94:db:17:58:61\n" +
        "realme-C25s\tMa\te4:b5:03:09:0a:d3\n" +
        "\tTest\tAA:BB:CC:DD:EE:11\n",
      whitelistPayload["macFilterList"],
    )

    val switchedToDeny =
      NatPayloadCodec.buildSetNatFormParams(
        currentNat = currentNat,
        overrideFilterMode = "deny",
      )
    assertEquals("deny", switchedToDeny["filterMode"])
    assertEquals("Infinix-SMART-10\t\t2a:25:03:5a:4c:ab\n", switchedToDeny["macFilterList"])
  }

  @Test
  fun throughputAnimationStyleCyclesWaveAndFlowAndScalesSpeed() {
    val all = ThroughputAnimationStyle.entries
    assertEquals(2, all.size)
    assertEquals(listOf(ThroughputAnimationStyle.BEZIER_WAVE, ThroughputAnimationStyle.DATA_FLOW), all)
    var current = ThroughputAnimationStyle.BEZIER_WAVE
    current = current.next()
    assertEquals(ThroughputAnimationStyle.DATA_FLOW, current)
    current = current.next()
    assertEquals(ThroughputAnimationStyle.BEZIER_WAVE, current)
    assertEquals(ThroughputAnimationStyle.DATA_FLOW, ThroughputAnimationStyle.fromKey("data_flow"))
    assertEquals(ThroughputAnimationStyle.BEZIER_WAVE, ThroughputAnimationStyle.fromKey("radar_pulse"))
    assertEquals(ThroughputAnimationStyle.BEZIER_WAVE, ThroughputAnimationStyle.fromKey("unknown"))

    val idleRate = com.example.ui.components.computeFlowCycleRatePerSec(0f)
    val slowRate = com.example.ui.components.computeFlowCycleRatePerSec(128f)
    val fastRate = com.example.ui.components.computeFlowCycleRatePerSec(5120f)
    assertTrue(idleRate < slowRate)
    assertTrue(slowRate < fastRate)
  }

  @Test
  fun deviceIconTypeMapsAllKeysAndFallsBackToAuto() {
    assertEquals(38, DeviceIconType.entries.size)
    assertEquals(DeviceIconType.AUTO, DeviceIconType.fromKey("auto"))
    assertEquals(DeviceIconType.REALME, DeviceIconType.fromKey("realme"))
    assertEquals(DeviceIconType.OPPO, DeviceIconType.fromKey("oppo"))
    assertEquals(DeviceIconType.XIAOMI, DeviceIconType.fromKey("xiaomi"))
    assertEquals(DeviceIconType.ITEL, DeviceIconType.fromKey("itel"))
    assertEquals(DeviceIconType.APPLE, DeviceIconType.fromKey("apple"))
    assertEquals(DeviceIconType.HP, DeviceIconType.fromKey("hp"))
    assertEquals(DeviceIconType.DELL, DeviceIconType.fromKey("dell"))
    assertEquals(DeviceIconType.MSI, DeviceIconType.fromKey("msi"))
    assertEquals(DeviceIconType.LG, DeviceIconType.fromKey("lg"))
    assertEquals(DeviceIconType.TPLINK, DeviceIconType.fromKey("tp_link"))
    assertEquals(DeviceIconType.TOTOLINK, DeviceIconType.fromKey("totolink"))
    assertEquals(DeviceIconType.TENDA, DeviceIconType.fromKey("tenda"))
    assertEquals(DeviceIconType.CUDY, DeviceIconType.fromKey("cudy"))
    assertEquals(DeviceIconType.ESP32, DeviceIconType.fromKey("esp32"))
    assertEquals(DeviceIconType.ESP8266, DeviceIconType.fromKey("esp8266"))
    assertEquals(DeviceIconType.PHONE, DeviceIconType.fromKey("phone"))
    assertEquals(DeviceIconType.LAPTOP, DeviceIconType.fromKey("laptop"))
    assertEquals(DeviceIconType.TV, DeviceIconType.fromKey("tv"))
    assertEquals(DeviceIconType.CAMERA, DeviceIconType.fromKey("camera"))
    assertEquals(DeviceIconType.TABLET, DeviceIconType.fromKey("tablet"))
    assertEquals(DeviceIconType.DESKTOP, DeviceIconType.fromKey("desktop"))
    assertEquals(DeviceIconType.CONSOLE, DeviceIconType.fromKey("console"))
    assertEquals(DeviceIconType.ROUTER, DeviceIconType.fromKey("router"))
    assertEquals(DeviceIconType.AUTO, DeviceIconType.fromKey(null))
    assertEquals(DeviceIconType.AUTO, DeviceIconType.fromKey("unknown_icon"))
  }

  @Test
  fun deviceBrandDetectorMatchesHostnamesOuisAndSearch() {
    val detector = com.example.ui.components.DeviceBrandDetector
    assertEquals(
      DeviceIconType.REALME,
      detector.resolveBrandOrDevice(DeviceIconType.AUTO, "realme-C25s", "", "00:11:22:33:44:55"),
    )
    assertEquals(
      DeviceIconType.OPPO,
      detector.resolveBrandOrDevice(DeviceIconType.AUTO, "OPPO-A54", "", "00:11:22:33:44:55"),
    )
    assertEquals(
      DeviceIconType.XIAOMI,
      detector.resolveBrandOrDevice(DeviceIconType.AUTO, "Redmi-Note-11", "", "00:11:22:33:44:55"),
    )
    assertEquals(
      DeviceIconType.ITEL,
      detector.resolveBrandOrDevice(DeviceIconType.AUTO, "itel-A60", "", "00:11:22:33:44:55"),
    )
    assertEquals(
      DeviceIconType.ESP8266,
      detector.resolveBrandOrDevice(DeviceIconType.AUTO, "ESP_4A2B1C", "", "00:11:22:33:44:55"),
    )
    assertEquals(
      DeviceIconType.ESP32,
      detector.resolveBrandOrDevice(DeviceIconType.AUTO, "unknown", "", "24:6F:28:11:22:33"),
    )
    assertEquals(
      DeviceIconType.CUDY,
      detector.resolveBrandOrDevice(DeviceIconType.AUTO, "WR1300", "Cudy Mesh", "00:11:22:33:44:55"),
    )
    assertEquals(
      DeviceIconType.HP,
      detector.resolveBrandOrDevice(DeviceIconType.AUTO, "HP-Pavilion", "", "00:11:22:33:44:55"),
    )
    // Manual selection overrides auto-detection
    assertEquals(
      DeviceIconType.TENDA,
      detector.resolveBrandOrDevice(DeviceIconType.TENDA, "realme-C25s", "", "24:6F:28:11:22:33"),
    )
    // Search aliases match cleanly
    assertTrue(detector.filterIconTypes("redmi").contains(DeviceIconType.XIAOMI))
    assertTrue(detector.filterIconTypes("tplink").contains(DeviceIconType.TPLINK))
    assertTrue(detector.filterIconTypes("mac").contains(DeviceIconType.APPLE))
    assertEquals(
      listOf(DeviceIconType.ESP32, DeviceIconType.ESP8266),
      detector.filterIconTypes("esp"),
    )
  }

  @Test
  fun speedTestMathHelpersWorkCorrectly() {
    assertEquals(42, medianInt(listOf(120, 40, 42, 45, 38)))
    assertEquals(42, medianInt(listOf(38, 40, 44, 90)))
    assertEquals(40.0, computeThroughputMbps(5_000_000L, 1_000_000_000L), 0.01)
    assertEquals(0.0, computeThroughputMbps(0L, 1_000_000_000L), 0.001)
    assertEquals(256 * 1024, computeAdaptiveUploadChunkBytes(100_000.0))
    assertEquals(4 * 1024 * 1024, computeAdaptiveUploadChunkBytes(20_000_000.0))
    val trimmed = trimExtremeSamples(listOf(1.0, 20.0, 22.0, 24.0, 250.0))
    assertEquals(listOf(20.0, 22.0, 24.0), trimmed)
    assertEquals(22.0, trimmed.average(), 0.001)
  }

  @Test
  fun routerConfigBackupCodecRoundTripAndValidation() {
    val backup =
      RouterConfigBackupCodec.buildBackup(
        appVersion = "v57",
        gatewayUrl = "http://192.168.0.1",
        status = null,
        wifi = null,
        wan = null,
        nat =
          NatResponse(
            staticIPList =
              listOf(StaticIpBindingDto("192.168.0.195", "e4:b5:03:09:0a:d3", "Ma")),
            macFilter =
              MacFilterDto(
                curFilterMode = "pass",
                macFilterList =
                  listOf(MacFilterItemDto("realme-C25s", "Ma", "e4:b5:03:09:0a:d3", "pass")),
              ),
          ),
        sysTools = null,
        powerSave = null,
        deviceIcons = mapOf("E4:B5:03:09:0A:D3" to DeviceIconType.PHONE),
      )

    val encoded = RouterConfigBackupCodec.encode(backup)
    assertTrue(encoded.contains("hikrouter-cfg"))
    val decoded = RouterConfigBackupCodec.decode(encoded).getOrThrow()
    assertEquals("v57", decoded.appVersion)
    assertEquals(1, decoded.nat?.staticIPList?.size)
    assertEquals(mapOf("e4:b5:03:09:0a:d3" to "phone"), decoded.deviceIcons)

    val summary = RouterConfigBackupCodec.summarize(decoded, currentLocalhostMac = "AA:BB:CC:DD:EE:FF")
    assertTrue(summary.includesLocalhostWarning)
    assertEquals("Whitelist (1)", summary.macFilterSummary)
    assertEquals(1, summary.customIconCount)

    assertTrue(RouterConfigBackupCodec.decode("").isFailure)
    assertTrue(RouterConfigBackupCodec.decode("{\"format\":\"other\",\"schemaVersion\":1}").isFailure)
  }

  @Test
  fun nativeCfgHelpersParseErrCodeAndRejectHtml() {
    assertEquals(100, RouterApiClient.parseErrCodeValue("{\"errCode\":\"100\"}"))
    assertEquals(100, RouterApiClient.parseErrCodeValue("{\"errCode\":100}"))
    assertEquals(101, RouterApiClient.parseErrCodeValue("{\"errCode\":\"101\"}"))
    assertEquals(0, RouterApiClient.parseErrCodeValue("{\"errCode\":0}"))
    assertTrue(RouterConfigBackupCodec.looksLikeHtml("<!DOCTYPE html><html></html>".toByteArray()))
    assertFalse(RouterConfigBackupCodec.looksLikeHtml(byteArrayOf(0x01, 0x02, 0x03, 0x04)))
    assertTrue(RouterConfigBackupCodec.defaultFileName(0L).startsWith("RouterCfm-"))
    assertTrue(RouterConfigBackupCodec.defaultFileName(0L).endsWith(".cfg"))
    assertEquals(
      "http://192.168.0.1/cgi-bin/DownloadCfg/RouterCfm.cfg",
      RouterApiClient.buildDownloadCfgUrl("http://192.168.0.1/"),
    )
    assertEquals(
      "bLanguage=en-US; ecos_pw=abc123",
      RouterApiClient.formatCookieHeader(
        listOf("bLanguage" to "en-US", "ecos_pw" to "old", "ecos_pw" to "abc123", "" to "skip")
      ),
    )
  }

  @Test
  fun wanPayloadCodecMatchesDs3wr12cSetWifiRelayCaptures() {
    val pppoe =
      com.example.data.repository.WanPayloadCodec.buildSetWifiRelayFormParams(
        com.example.data.model.WanBasicCfgDto(
          wanType = "pppoe",
          wanPPPoEUser = "user@07",
          wanPPPoEPwd = "secret",
        )
      )
    assertEquals(
      mapOf(
        "module1" to "wifiRelay",
        "module2" to "wanBasicCfg",
        "wifiRelayType" to "disabled",
        "wanType" to "pppoe",
        "wanPPPoEUser" to "user@07",
        "wanPPPoEPwd" to "secret",
      ),
      pppoe,
    )

    val dhcp =
      com.example.data.repository.WanPayloadCodec.buildSetWifiRelayFormParams(
        com.example.data.model.WanBasicCfgDto(wanType = "dhcp")
      )
    assertEquals(
      mapOf(
        "module1" to "wifiRelay",
        "module2" to "wanBasicCfg",
        "wifiRelayType" to "disabled",
        "wanType" to "dhcp",
      ),
      dhcp,
    )

    val staticCfg =
      com.example.data.repository.WanPayloadCodec.buildSetWifiRelayFormParams(
        com.example.data.model.WanBasicCfgDto(
          wanType = "static",
          wanIP = "10.10.10.2",
          wanMask = "255.255.255.0",
          wanGateway = "10.10.10.1",
          wanDns1 = "8.8.8.8",
          wanDns2 = "1.1.1.1",
        )
      )
    assertEquals(
      mapOf(
        "module1" to "wifiRelay",
        "module2" to "wanBasicCfg",
        "wifiRelayType" to "disabled",
        "wanType" to "static",
        "wanIP" to "10.10.10.2",
        "wanMask" to "255.255.255.0",
        "wanGateway" to "10.10.10.1",
        "wanDns1" to "8.8.8.8",
        "wanDns2" to "1.1.1.1",
      ),
      staticCfg,
    )
  }

  @Test
  fun rebootPayloadMatchesDs3wr12cCapture() {
    assertEquals("/goform/sysReboot", com.example.data.repository.RouterRepository.REBOOT_ENDPOINT)
    val params = com.example.data.repository.RouterRepository.buildRebootFormParams()
    assertEquals(listOf("module1" to "sysOperate", "action" to "reboot"), params.entries.map { it.key to it.value })
    val encoded = params.entries.joinToString("&") { (k, v) -> "$k=$v" }
    assertEquals("module1=sysOperate&action=reboot", encoded)
    assertEquals(32, encoded.length)
  }

  @Test
  fun qosJsonSanitizationExpiryAndFallbackParserWork() {
    assertTrue(RouterApiClient.isSessionExpiredResponse("{\"errCode\":\"101\"}"))
    assertTrue(RouterApiClient.isSessionExpiredResponse("{\"errCode\":101}"))
    assertTrue(RouterApiClient.isSessionExpiredResponse("<script>top.location='login.html'</script>"))
    assertTrue(
      RouterApiClient.isSessionExpiredResponse(
        "<!DOCTYPE html> <html lang=\"en\"> <head> <meta charset=\"UTF-8\"> <meta name=\"renderer\">"
      )
    )
    assertFalse(RouterApiClient.isSessionExpiredResponse("{\"onlineList\":[]}"))

    val messyJson =
      "\uFEFF{\"onlineList\":[{\"qosListHostname\":\"Shila\u0007\",\"qosListRemark\":null,\"qosListIP\":\"192.168.0.198\",\"qosListMac\":\"30:6d:f9:b1:60:a7\",\"qoslistConnetTime\":\"180\",\"qosListAccess\":\"true\"}],\"macFilter\":{\"curFilterMode\":\"pass\",\"macFilterList\":[{\"hostname\":null,\"remark\":\"Home\",\"mac\":\"30:6d:f9:b1:60:a7\",\"filterMode\":\"pass\"}]}}"
    val parsed = RouterApiClient.parseQosFallback(messyJson)
    assertNotNull(parsed)
    assertEquals(1, parsed!!.onlineList.size)
    assertEquals("Shila", parsed.onlineList[0].qosListHostname)
    assertEquals(180L, parsed.onlineList[0].qoslistConnectTime)
    assertEquals("pass", parsed.macFilter?.curFilterMode)
    assertEquals(1, parsed.macFilter?.macFilterList?.size)
  }

  @Test
  fun tapTabIconDurationIsAtLeastDoubleSwipeDuration() {
    val routes =
      listOf(
        com.example.ui.RouterRoutes.DASHBOARD,
        com.example.ui.RouterRoutes.DEVICES,
        com.example.ui.RouterRoutes.WIFI,
        com.example.ui.RouterRoutes.INTERNET,
        com.example.ui.RouterRoutes.TOOLS,
      )
    for (route in routes) {
      val swipeMs = com.example.ui.components.defaultTabIconDurationMs(route)
      val tapMs = com.example.ui.components.tapTabIconDurationMs(route)
      assertTrue(tapMs >= swipeMs * 2)
      assertTrue(tapMs >= com.example.ui.components.SCRUB_PREVIEW_ICON_DURATION_MS * 2)
    }
  }

  @Test
  fun apModePayloadMatchesDs3wr12cCapture() {
    assertEquals("/goform/setWifiRelay", com.example.data.repository.WanPayloadCodec.SET_WIFI_RELAY_ENDPOINT)
    assertEquals("http://hikvisionwifi.local", com.example.data.repository.WanPayloadCodec.AP_MODE_HOST_URL)
    assertEquals("http://192.168.0.1", com.example.data.repository.WanPayloadCodec.DEFAULT_ROUTER_HOST_URL)
    val params = com.example.data.repository.WanPayloadCodec.buildApModeFormParams()
    assertEquals(
      listOf("module1" to "wifiRelay", "wifiRelayType" to "ap"),
      params.entries.map { it.key to it.value },
    )
    val encoded = params.entries.joinToString("&") { (k, v) -> "$k=$v" }
    assertEquals("module1=wifiRelay&wifiRelayType=ap", encoded)
    assertEquals(34, encoded.length)
  }

  @Test
  fun apModeOffPayloadMatchesDs3wr12cCapture() {
    val params =
      com.example.data.repository.WanPayloadCodec.buildSetWifiRelayFormParams(
        com.example.data.model.WanBasicCfgDto(
          wanType = "pppoe",
          wanPPPoEUser = "user@01",
          wanPPPoEPwd = "1234",
        )
      )
    assertEquals(
      listOf(
        "module1" to "wifiRelay",
        "module2" to "wanBasicCfg",
        "wifiRelayType" to "disabled",
        "wanType" to "pppoe",
        "wanPPPoEUser" to "user@01",
        "wanPPPoEPwd" to "1234",
      ),
      params.entries.map { it.key to it.value },
    )
  }

  @Test
  fun wifiScanParsesUtf8BengaliEmojiAndPreservesTrailingSpace() {
    val raw =
      """{"wifiScan":[{"wifiScanSSID":"ফ্রী হবে না ","wifiScanMAC":"80:AF:CA:BA:FC:86","wifiScanChannel":"7","wifiScanSecurityMode":"WPAWPA2/AES","wifiScanSignalStrength":"-54","wifiScanChkHz":"24G"},{"wifiScanSSID":"not connected   🤪","wifiScanMAC":"80:AF:CA:BA:FC:88","wifiScanChannel":"157","wifiScanSecurityMode":"WPAWPA2/AES","wifiScanSignalStrength":"-58","wifiScanChkHz":"5G"}]}"""
    val sanitized = RouterApiClient.sanitizeRouterJson(raw)
    val moshi =
      com.squareup.moshi.Moshi.Builder()
        .addLast(com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory())
        .build()
    val parsed =
      moshi.adapter(com.example.data.model.WifiRelayScanResponse::class.java).fromJson(sanitized)
    assertNotNull(parsed)
    assertEquals(2, parsed!!.wifiScan.size)
    assertEquals("ফ্রী হবে না ", parsed.wifiScan[0].wifiScanSSID)
    assertFalse(parsed.wifiScan[0].is5G)
    assertEquals("not connected   🤪", parsed.wifiScan[1].wifiScanSSID)
    assertTrue(parsed.wifiScan[1].is5G)
    assertTrue(parsed.wifiScan[0].signalPercent > parsed.wifiScan[1].signalPercent)
  }

  @Test
  fun wispModePayloadMatchesDs3wr12cCapture() {
    assertEquals("/goform/setWAN", com.example.data.repository.WanPayloadCodec.SET_WAN_ENDPOINT)
    assertEquals("http://hikvisionwifi.local", com.example.data.repository.WanPayloadCodec.RELAY_MODE_HOST_URL)
    val target =
      com.example.data.model.WifiScanItemDto(
        wifiScanSSID = "TestWiFi",
        wifiScanMAC = "B2:2E:73:A9:C3:4F",
        wifiScanChannel = "10",
        wifiScanSecurityMode = "WPA2/AES",
        wifiScanSignalStrength = "-58",
        wifiScanChkHz = "24G",
      )
    val params = com.example.data.repository.WanPayloadCodec.buildWispModeFormParams(target, "12345678")
    assertEquals(
      listOf(
        "module1" to "wifiRelay",
        "wifiRelayType" to "wisp",
        "wifiRelayPwd" to "12345678",
        "wifiRelaySSID" to "TestWiFi",
        "wifiRelayMAC" to "B2:2E:73:A9:C3:4F",
        "wifiRelayChannel" to "10",
        "wifiRelaySecurityMode" to "WPA2/AES",
        "wifiRelaySignalStrength" to "-58",
        "wifiRelayChkHz" to "24G",
      ),
      params.entries.map { it.key to it.value },
    )
    val encoded =
      params.entries.joinToString("&") { (k, v) ->
        "${java.net.URLEncoder.encode(k, "UTF-8")}=${java.net.URLEncoder.encode(v, "UTF-8")}"
      }
    assertEquals(
      "module1=wifiRelay&wifiRelayType=wisp&wifiRelayPwd=12345678&wifiRelaySSID=TestWiFi&wifiRelayMAC=B2%3A2E%3A73%3AA9%3AC3%3A4F&wifiRelayChannel=10&wifiRelaySecurityMode=WPA2%2FAES&wifiRelaySignalStrength=-58&wifiRelayChkHz=24G",
      encoded,
    )
    assertEquals(222, encoded.length)
  }

  @Test
  fun gatewayFallbackCandidatesOrderCorrectly() {
    val codec = com.example.data.repository.WanPayloadCodec
    assertEquals(
      listOf("http://192.168.0.1", "http://hikvisionwifi.local"),
      codec.buildGatewayCandidates("http://192.168.0.1/"),
    )
    assertEquals(
      listOf("http://hikvisionwifi.local", "http://192.168.0.1"),
      codec.buildGatewayCandidates("http://hikvisionwifi.local/"),
    )
    assertEquals(
      listOf("http://192.168.1.1", "http://192.168.0.1", "http://hikvisionwifi.local"),
      codec.buildGatewayCandidates("http://192.168.1.1"),
    )
    assertEquals(
      listOf("http://192.168.0.1", "http://hikvisionwifi.local"),
      codec.buildGatewayCandidates("   "),
    )
  }

  @Test
  fun statusBadgeResolvesOperatingModesAndTransition() {
    assertEquals(
      com.example.ui.components.StatusBadgeKind.TRANSITIONING,
      com.example.ui.components.resolveStatusBadgeKind(
        isOnline = true,
        operatingMode = "ap",
        isTransitioning = true,
      ),
    )
    assertEquals(
      com.example.ui.components.StatusBadgeKind.TRANSITIONING,
      com.example.ui.components.resolveStatusBadgeKind(
        isOnline = false,
        operatingMode = "disabled",
        isTransitioning = true,
      ),
    )
    assertEquals(
      com.example.ui.components.StatusBadgeKind.AP_MODE,
      com.example.ui.components.resolveStatusBadgeKind(
        isOnline = false,
        operatingMode = "ap",
        isTransitioning = false,
      ),
    )
    assertEquals(
      com.example.ui.components.StatusBadgeKind.WISP_MODE,
      com.example.ui.components.resolveStatusBadgeKind(
        isOnline = true,
        operatingMode = "WISP",
        isTransitioning = false,
      ),
    )
    assertEquals(
      com.example.ui.components.StatusBadgeKind.OFFLINE,
      com.example.ui.components.resolveStatusBadgeKind(
        isOnline = false,
        operatingMode = "wisp",
        isTransitioning = false,
      ),
    )
    assertEquals(
      com.example.ui.components.StatusBadgeKind.ONLINE,
      com.example.ui.components.resolveStatusBadgeKind(
        isOnline = true,
        operatingMode = "disabled",
        isTransitioning = false,
      ),
    )
    assertEquals(
      com.example.ui.components.StatusBadgeKind.OFFLINE,
      com.example.ui.components.resolveStatusBadgeKind(
        isOnline = false,
        operatingMode = "disabled",
        isTransitioning = false,
      ),
    )
    assertEquals("ap", com.example.ui.components.normalizeOperatingModeKey(" AP "))
    assertEquals("wisp", com.example.ui.components.normalizeOperatingModeKey("wisp"))
    assertEquals("client+ap", com.example.ui.components.normalizeOperatingModeKey("client+ap"))
    assertEquals("router", com.example.ui.components.normalizeOperatingModeKey("disabled"))
    assertEquals("router", com.example.ui.components.normalizeOperatingModeKey(""))
    assertTrue(com.example.ui.components.MODE_SWITCH_PULSE_DURATION_MS >= 2_000L)
  }

  @Test
  fun qosGuestListParsesRealDs3wr12cCapture() {
    val raw =
      """{"onlineList":[{"qosListHostname":"OPPO-A3","qosListRemark":"Shila","qosListIP":"192.168.0.199","qosListConnectType":"wifi","qosListAccessType":"wifi_2G","qosListMac":"30:6d:f9:b1:60:a7","qosListManufacturer":"other","qosListDownSpeed":"0.00","qosListUpSpeed":"0.00","qosListDownLimit":"38528.00","qosListUpLimit":"38528.00","qosListAccess":"true","qoslistConnetTime":287}],"guestList":[{"qosListHostname":"realme-C21","qosListIP":"192.168.10.199","qosListMac":"d6:5c:57:97:03:46","qosListManufacturer":"other","qosListDownSpeed":"0.00","qosListUpSpeed":"0.00","qosListConnectType":"wifi","qosListAccessType":"wifi_guest_2G","qoslistConnetTime":543},{"qosListHostname":"android-44e764a839e85716","qosListIP":"192.168.10.200","qosListMac":"9a:d1:a8:75:e3:74","qosListManufacturer":"other","qosListDownSpeed":"701.00","qosListUpSpeed":"21.00","qosListConnectType":"wifi","qosListAccessType":"wifi_guest_2G","qoslistConnetTime":257}]}"""

    val fallback = RouterApiClient.parseQosFallback(raw)
    assertNotNull(fallback)
    assertEquals(1, fallback!!.onlineList.size)
    assertFalse(fallback.onlineList[0].isGuest)
    assertEquals(2, fallback.guestList.size)
    assertTrue(fallback.guestList[0].isGuest)
    assertEquals("realme-C21", fallback.guestList[0].displayName)
    assertEquals("192.168.10.199", fallback.guestList[0].qosListIP)
    assertEquals(543L, fallback.guestList[0].qoslistConnectTime)
    assertEquals("701.00", fallback.guestList[1].qosListDownSpeed)
    assertEquals("Unlimited", RouterFormatters.formatLimitLabel(fallback.guestList[0].qosListDownLimit))

    val moshi =
      com.squareup.moshi.Moshi.Builder()
        .addLast(com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory())
        .build()
    val parsed =
      moshi.adapter(com.example.data.model.QosResponse::class.java).fromJson(raw)
    assertNotNull(parsed)
    assertEquals(2, parsed!!.guestList.size)
    assertTrue(parsed.guestList.all { it.isGuest })
  }

  @Test
  fun formatLastSeenLabelHandlesOnlineAndRelativeAges() {
    val now = 1_700_000_000_000L
    assertEquals("Active now", RouterFormatters.formatLastSeenLabel(now - 300_000L, isOnline = true, nowMs = now))
    assertEquals("Seen earlier", RouterFormatters.formatLastSeenLabel(0L, isOnline = false, nowMs = now))
    assertEquals("Just now", RouterFormatters.formatLastSeenLabel(now - 15_000L, isOnline = false, nowMs = now))
    assertEquals("12m ago", RouterFormatters.formatLastSeenLabel(now - 12 * 60_000L, isOnline = false, nowMs = now))
    assertEquals("3h ago", RouterFormatters.formatLastSeenLabel(now - 3 * 3_600_000L, isOnline = false, nowMs = now))
    assertEquals("2d ago", RouterFormatters.formatLastSeenLabel(now - 2 * 86_400_000L, isOnline = false, nowMs = now))
  }
}
