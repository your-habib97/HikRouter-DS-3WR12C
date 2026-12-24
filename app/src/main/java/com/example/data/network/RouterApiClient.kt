package com.example.data.network

import com.example.data.crypto.RouterAuthCrypto
import com.example.data.model.ApiLogEntry
import com.example.data.model.NatResponse
import com.example.data.model.PowerSaveResponse
import com.example.data.model.QosResponse
import com.example.data.model.RouterActionResponse
import com.example.data.model.StatusResponse
import com.example.data.model.StokResponse
import com.example.data.model.SysToolsResponse
import com.example.data.model.WanResponse
import com.example.data.model.WifiResponse
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import java.io.IOException
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicLong
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.HttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody

sealed class AuthResult {
  data object Success : AuthResult()

  data class WrongPassword(val attemptsLeft: Int?) : AuthResult()

  data class LockedOut(val code: Int, val message: String) : AuthResult()

  data class Unreachable(val message: String) : AuthResult()
}

class SessionExpiredException : IOException("Router session expired (errCode 101)")

class RouterHttpException(val errCode: Int, message: String) : IOException(message)

class RouterApiClient {

  private val moshi: Moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()

  private val cookieStore = ConcurrentHashMap<String, MutableList<Cookie>>()

  private val cookieJar =
    object : CookieJar {
      override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
        val host = url.host
        val existing = cookieStore.getOrPut(host) { mutableListOf() }
        synchronized(existing) {
          for (newCookie in cookies) {
            existing.removeAll { it.name == newCookie.name }
            if (newCookie.value.isNotEmpty()) {
              existing.add(newCookie)
            }
          }
        }
      }

      override fun loadForRequest(url: HttpUrl): List<Cookie> {
        val list = cookieStore[url.host]?.toMutableList() ?: mutableListOf()
        if (list.none { it.name == "bLanguage" }) {
          list.add(
            Cookie.Builder()
              .name("bLanguage")
              .value("en-US")
              .domain(url.host)
              .path("/")
              .build()
          )
        }
        return list
      }
    }

  private val client: OkHttpClient =
    OkHttpClient.Builder()
      .cookieJar(cookieJar)
      .connectTimeout(6, TimeUnit.SECONDS)
      .readTimeout(12, TimeUnit.SECONDS)
      .writeTimeout(12, TimeUnit.SECONDS)
      .followRedirects(true)
      .build()

  private val logCounter = AtomicLong(1L)
  private val _apiLogs = MutableStateFlow<List<ApiLogEntry>>(emptyList())
  val apiLogs: StateFlow<List<ApiLogEntry>> = _apiLogs.asStateFlow()

  @Volatile var baseUrl: String = "http://192.168.0.1"

  fun clearSession() {
    cookieStore.clear()
  }

  fun hasSessionCookie(): Boolean {
    return cookieStore.values.any { list -> list.any { it.name == "ecos_pw" && it.value.isNotBlank() } }
  }

  suspend fun login(plainPassword: String): AuthResult =
    withContext(Dispatchers.IO) {
      try {
        clearSession()
        val stokUrl = "$baseUrl/goform/getstok?${System.currentTimeMillis()}"
        val stokRaw = executeGet(stokUrl)
        val stok = parseJson<StokResponse>(stokRaw)
        val randomToken = stok?.random.orEmpty()

        val hashedPassword = RouterAuthCrypto.encodeLoginPassword(plainPassword, randomToken)
        val formPairs = mapOf("password" to hashedPassword)
        val rawAuth =
          executePost(
            url = "$baseUrl/login/Auth",
            params = formPairs,
            referer = "$baseUrl/login.html",
            maskRequestLog = true,
          )

        if (rawAuth.contains("<!DOCTYPE html>", ignoreCase = true) ||
          rawAuth.contains("<html", ignoreCase = true)
        ) {
          return@withContext if (hasSessionCookie() && !rawAuth.contains("login.html", ignoreCase = true)) {
            AuthResult.Success
          } else if (hasSessionCookie()) {
            AuthResult.Success
          } else {
            AuthResult.WrongPassword(null)
          }
        }

        val parsed = parseJson<RouterActionResponse>(rawAuth)
        val code = parsed?.errCode ?: 0
        when (code) {
          0 -> AuthResult.Success
          1 -> AuthResult.WrongPassword(null)
          2 -> AuthResult.LockedOut(2, "Maximum concurrent admin sessions (4) reached on router.")
          3 -> AuthResult.LockedOut(3, "Router login is currently locked.")
          in 10..16 -> {
            val left = code - 10
            if (left > 0) AuthResult.WrongPassword(left)
            else AuthResult.LockedOut(code, "Too many failed password attempts. Router locked.")
          }
          else -> AuthResult.LockedOut(code, "Login failed with router code $code.")
        }
      } catch (e: IOException) {
        AuthResult.Unreachable(e.localizedMessage ?: "Failed to connect to $baseUrl")
      } catch (e: Exception) {
        AuthResult.Unreachable(e.localizedMessage ?: "Unexpected network error")
      }
    }

  suspend fun makeAlive(): Boolean =
    withContext(Dispatchers.IO) {
      try {
        val raw = executeGet("$baseUrl/goform/makeAlive?${System.currentTimeMillis()}")
        !isSessionExpiredBody(raw)
      } catch (_: Exception) {
        false
      }
    }

  suspend fun getStatus(checkNewFirmware: Boolean = false): StatusResponse =
    getJson(
      endpoint = "/goform/getStatus",
      query =
        "sysmanage_get_NewSoftVersion=$checkNewFirmware&modules=internetStatus,deviceStatistics,systemInfo,wanAdvCfg,wifiRelay,wifiBasicCfg,sysTime,isWifiClients",
    )

  suspend fun getQos(): QosResponse =
    getJson(
      endpoint = "/goform/getQos",
      query = "modules=localhost,onlineList,macFilter,guestList,wifiBasicCfg,wifiRelay,wifiGuest,productInfo",
    )

  suspend fun getWifi(): WifiResponse =
    getJson(
      endpoint = "/goform/getWifi",
      query =
        "modules=wifiBasicCfg,wifiAdvCfg,wifiPower,wifiWPS,wifiGuest,wifiBeamforming,wpsModule,wifiRelay",
    )

  suspend fun getWan(): WanResponse =
    getJson(
      endpoint = "/goform/getWAN",
      query = "modules=wifiBasicCfg,wifiRelay,lanCfg,wanBasicCfg,wanAdvCfg,internetStatus,isWifiClients",
    )

  suspend fun getSysTools(): SysToolsResponse =
    getJson(
      endpoint = "/goform/getSysTools",
      query =
        "modules=loginAuth,wanAdvCfg,lanCfg,softWare,wifiRelay,sysTime,isWifiClients,systemInfo,hasNewSoftVersion,productInfo",
    )

  suspend fun getPowerSave(): PowerSaveResponse =
    getJson(
      endpoint = "/goform/getPowerSave",
      query = "modules=LEDControl,wifiTime,wifiBasicCfg",
    )

  suspend fun getNat(): NatResponse =
    getJson(
      endpoint = "/goform/getNAT",
      query = "modules=staticIPList,IPTV,portList,ddns,dmz,upnp,lanCfg,macFilter,localhost,wifiRelay,onlineList,ping",
    )

  suspend fun postForm(endpoint: String, params: Map<String, String>): RouterActionResponse =
    withContext(Dispatchers.IO) {
      val cleanPath = if (endpoint.startsWith("/")) endpoint else "/$endpoint"
      val raw = executePost("$baseUrl$cleanPath", params, referer = "$baseUrl/index.html")
      if (isSessionExpiredBody(raw)) {
        throw SessionExpiredException()
      }
      val parsed = parseRouterActionResponse(raw)
      if (parsed.errCode == 101) {
        throw SessionExpiredException()
      }
      parsed
    }

  suspend fun downloadRouterCfg(): ByteArray =
    withContext(Dispatchers.IO) {
      val start = System.currentTimeMillis()
      val url = "$baseUrl/cgi-bin/DownloadCfg/RouterCfm.cfg?${System.currentTimeMillis()}"
      val request =
        Request.Builder()
          .url(url)
          .get()
          .header("Accept", "*/*")
          .header("Referer", "$baseUrl/index.html")
          .build()

      client.newCall(request).execute().use { response ->
        val contentType = response.header("Content-Type").orEmpty()
        val bytes = response.body?.bytes() ?: ByteArray(0)
        recordLog(
          method = "GET",
          endpoint = url.removePrefix(baseUrl),
          statusCode = response.code,
          durationMs = System.currentTimeMillis() - start,
          requestPreview = "",
          responsePreview = "[$contentType] ${bytes.size} bytes (config masked)",
        )
        if (!response.isSuccessful) {
          throw RouterHttpException(response.code, "Backup download failed (HTTP ${response.code})")
        }
        val headText = bytes.copyOfRange(0, minOf(bytes.size, 512)).toString(Charsets.UTF_8)
        if (contentType.contains("text/html", ignoreCase = true) || isSessionExpiredBody(headText)) {
          throw SessionExpiredException()
        }
        if (bytes.isEmpty()) {
          throw IOException("Router returned an empty configuration file.")
        }
        bytes
      }
    }

  suspend fun uploadRouterCfg(cfgBytes: ByteArray, fileName: String = "RouterCfm.cfg"): RouterActionResponse =
    withContext(Dispatchers.IO) {
      val start = System.currentTimeMillis()
      val safeName = fileName.ifBlank { "RouterCfm.cfg" }
      val url = "$baseUrl/cgi-bin/UploadCfg"
      val multipartBody =
        MultipartBody.Builder()
          .setType(MultipartBody.FORM)
          .addFormDataPart(
            "file",
            safeName,
            cfgBytes.toRequestBody("application/octet-stream".toMediaType()),
          )
          .build()
      val request =
        Request.Builder()
          .url(url)
          .post(multipartBody)
          .header("Accept", "*/*")
          .header("Origin", baseUrl)
          .header("Referer", "$baseUrl/index.html")
          .build()

      client.newCall(request).execute().use { response ->
        val body = response.body?.string().orEmpty()
        recordLog(
          method = "POST",
          endpoint = "/cgi-bin/UploadCfg",
          statusCode = response.code,
          durationMs = System.currentTimeMillis() - start,
          requestPreview = "file=$safeName (${cfgBytes.size} bytes)",
          responsePreview = body.take(500),
        )
        if (!response.isSuccessful) {
          throw RouterHttpException(response.code, "Backup upload failed (HTTP ${response.code})")
        }
        if (isSessionExpiredBody(body)) {
          throw SessionExpiredException()
        }
        val parsed = parseRouterActionResponse(body)
        if (parsed.errCode == 101) {
          throw SessionExpiredException()
        }
        parsed
      }
    }

  private suspend inline fun <reified T> getJson(endpoint: String, query: String): T =
    withContext(Dispatchers.IO) {
      val url = "$baseUrl$endpoint?${System.currentTimeMillis()}&$query"
      val raw = executeGet(url)
      if (isSessionExpiredBody(raw)) {
        throw SessionExpiredException()
      }
      val actionCheck = parseJson<RouterActionResponse>(raw)
      if (actionCheck?.errCode == 101) {
        throw SessionExpiredException()
      }
      parseJson<T>(raw)
        ?: throw RouterHttpException(-1, "Unexpected response from $endpoint")
    }

  private fun executeGet(url: String): String {
    val start = System.currentTimeMillis()
    val request =
      Request.Builder()
        .url(url)
        .get()
        .header("Accept", "application/json, text/plain, */*")
        .header("Referer", "$baseUrl/index.html")
        .build()

    client.newCall(request).execute().use { response ->
      val body = response.body?.string().orEmpty()
      recordLog(
        method = "GET",
        endpoint = url.removePrefix(baseUrl),
        statusCode = response.code,
        durationMs = System.currentTimeMillis() - start,
        requestPreview = "",
        responsePreview = body.take(1500),
      )
      return body
    }
  }

  private fun executePost(
    url: String,
    params: Map<String, String>,
    referer: String,
    maskRequestLog: Boolean = false,
  ): String {
    val start = System.currentTimeMillis()
    val encoded =
      params.entries.joinToString("&") { (k, v) ->
        "${URLEncoder.encode(k, "UTF-8")}=${URLEncoder.encode(v, "UTF-8")}"
      }
    val mediaType = "application/x-www-form-urlencoded; charset=UTF-8".toMediaType()
    val request =
      Request.Builder()
        .url(url)
        .post(encoded.toRequestBody(mediaType))
        .header("Accept", "application/json, text/plain, */*")
        .header("Origin", baseUrl)
        .header("Referer", referer)
        .build()

    client.newCall(request).execute().use { response ->
      val body = response.body?.string().orEmpty()
      val reqPreview =
        if (maskRequestLog) "password=*** (md5(b64+random))"
        else
          params.entries.joinToString("&") { (k, v) ->
            if (k.contains("pwd", ignoreCase = true) || k.contains("pass", ignoreCase = true)) {
              "$k=***"
            } else {
              "$k=$v"
            }
          }
      recordLog(
        method = "POST",
        endpoint = url.removePrefix(baseUrl),
        statusCode = response.code,
        durationMs = System.currentTimeMillis() - start,
        requestPreview = reqPreview.take(800),
        responsePreview = body.take(1500),
      )
      if (!response.isSuccessful) {
        throw RouterHttpException(response.code, "Router returned HTTP ${response.code}")
      }
      return body
    }
  }

  private fun isSessionExpiredBody(raw: String): Boolean {
    return raw.contains("login.html", ignoreCase = true) &&
      raw.contains("<!DOCTYPE html>", ignoreCase = true)
  }

  private inline fun <reified T> parseJson(raw: String): T? {
    return try {
      moshi.adapter(T::class.java).lenient().fromJson(raw)
    } catch (_: Exception) {
      null
    }
  }

  private fun recordLog(
    method: String,
    endpoint: String,
    statusCode: Int,
    durationMs: Long,
    requestPreview: String,
    responsePreview: String,
  ) {
    val formatter = SimpleDateFormat("HH:mm:ss", Locale.US)
    val entry =
      ApiLogEntry(
        id = logCounter.getAndIncrement(),
        timestamp = formatter.format(Date()),
        method = method,
        endpoint = endpoint,
        statusCode = statusCode,
        durationMs = durationMs,
        requestPreview = requestPreview,
        responsePreview = responsePreview,
      )
    val updated = (listOf(entry) + _apiLogs.value).take(50)
    _apiLogs.value = updated
  }

  private fun parseRouterActionResponse(raw: String): RouterActionResponse {
    val errCodeMatch = ACTION_ERR_CODE_REGEX.find(raw)
    val parsedCode = errCodeMatch?.groupValues?.getOrNull(1)?.toIntOrNull()
    if (parsedCode != null) {
      return RouterActionResponse(errCode = parsedCode)
    }
    val trimmed = raw.trim()
    if (trimmed.startsWith("<") || trimmed.contains("not found", ignoreCase = true)) {
      throw RouterHttpException(-1, "Unexpected router response")
    }
    return parseJson<RouterActionResponse>(raw) ?: RouterActionResponse(errCode = 0)
  }

  companion object {
    private val ACTION_ERR_CODE_REGEX = Regex("\"errCode\"\\s*:\\s*\"?(-?\\d+)\"?")

    internal fun parseErrCodeValue(raw: String): Int? {
      return ACTION_ERR_CODE_REGEX.find(raw)?.groupValues?.getOrNull(1)?.toIntOrNull()
    }
  }
}
