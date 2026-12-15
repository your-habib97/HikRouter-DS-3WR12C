package com.example.data.repository

import com.example.data.model.LanCfgDto
import com.example.data.model.WanAdvCfgDto

object SysToolsPayloadCodec {

  fun buildSetSysToolsFormParams(
    oldPwdEncoded: String = "",
    newPwdEncoded: String = "",
    wanAdv: WanAdvCfgDto,
    lan: LanCfgDto,
    sysTimeZone: String,
    autoMaintenanceEn: Boolean,
  ): Map<String, String> {
    val wanMac = wanAdv.macCurrentWan.ifBlank { wanAdv.macRouter }
    return linkedMapOf(
      "module1" to "loginAuth",
      "newPwd" to newPwdEncoded,
      "oldPwd" to oldPwdEncoded,
      "module2" to "wanAdvCfg",
      "wanServer" to wanAdv.wanServerName.ifBlank { "default" },
      "wanService" to wanAdv.wanServiceName.ifBlank { "default" },
      "wanMTU" to wanAdv.wanMTU.ifBlank { "1480" },
      "macClone" to wanAdv.macClone.ifBlank { "default" },
      "wanSpeed" to wanAdv.wanSpeed.ifBlank { "Auto" },
      "wanMAC" to wanMac,
      "module3" to "lanCfg",
      "lanIP" to lan.lanIP.ifBlank { "192.168.0.1" },
      "lanMask" to lan.lanMask.ifBlank { "255.255.255.0" },
      "dhcpEn" to lan.dhcpEn.ifBlank { "true" },
      "lanDhcpStartIP" to lan.lanDhcpStartIP.ifBlank { "192.168.0.100" },
      "lanDhcpEndIP" to lan.lanDhcpEndIP.ifBlank { "192.168.0.200" },
      "lanDns1" to lan.lanDns1.ifBlank { "192.168.0.1" },
      "lanDns2" to lan.lanDns2,
      "module4" to "remoteWeb",
      "remoteWebEn" to "false",
      "module5" to "sysTime",
      "sysTimeZone" to sysTimeZone.ifBlank { "51" },
      "module6" to "softWare",
      "autoMaintenanceEn" to autoMaintenanceEn.toString(),
    )
  }
}
