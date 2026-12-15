package com.example.data.crypto

import java.security.MessageDigest

/**
 * Implements the exact Hikvision DS-3WR12C / GoAhead login hashing algorithm
 * verified from the router's frontend bundle (modules 89 & 194):
 *
 * passwordPayload = md5LowerHex(base64Utf8(plainPassword) + randomToken)
 */
object RouterAuthCrypto {

  private const val BASE64_ALPHABET =
    "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/"

  fun encodeLoginPassword(plainPassword: String, randomToken: String): String {
    val b64 = base64Utf8(plainPassword)
    return md5LowerHex(b64 + randomToken)
  }

  fun base64Utf8(input: String): String {
    val bytes = input.toByteArray(Charsets.UTF_8)
    if (bytes.isEmpty()) return ""
    val sb = StringBuilder(((bytes.size + 2) / 3) * 4)
    var i = 0
    while (i < bytes.size) {
      val b0 = bytes[i++].toInt() and 0xFF
      if (i == bytes.size) {
        sb.append(BASE64_ALPHABET[b0 ushr 2])
        sb.append(BASE64_ALPHABET[(b0 and 0x03) shl 4])
        sb.append("==")
        break
      }
      val b1 = bytes[i++].toInt() and 0xFF
      if (i == bytes.size) {
        sb.append(BASE64_ALPHABET[b0 ushr 2])
        sb.append(BASE64_ALPHABET[((b0 and 0x03) shl 4) or (b1 ushr 4)])
        sb.append(BASE64_ALPHABET[(b1 and 0x0F) shl 2])
        sb.append('=')
        break
      }
      val b2 = bytes[i++].toInt() and 0xFF
      sb.append(BASE64_ALPHABET[b0 ushr 2])
      sb.append(BASE64_ALPHABET[((b0 and 0x03) shl 4) or (b1 ushr 4)])
      sb.append(BASE64_ALPHABET[((b1 and 0x0F) shl 2) or (b2 ushr 6)])
      sb.append(BASE64_ALPHABET[b2 and 0x3F])
    }
    return sb.toString()
  }

  fun md5LowerHex(input: String): String {
    val digest = MessageDigest.getInstance("MD5").digest(input.toByteArray(Charsets.UTF_8))
    return buildString(digest.size * 2) {
      for (byte in digest) {
        val v = byte.toInt() and 0xFF
        append("0123456789abcdef"[v ushr 4])
        append("0123456789abcdef"[v and 0x0F])
      }
    }
  }
}
