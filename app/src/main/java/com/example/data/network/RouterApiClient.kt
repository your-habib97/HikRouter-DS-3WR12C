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
import com.example.data.model.WifiRelayScanResponse
import com.example.data.model.WifiResponse
import com.example.data.model.MacFilterDto
import com.example.data.model.MacFilterItemDto
import com.example.data.model.OnlineDeviceDto
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicLong
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.ConnectionPool
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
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

  // Dedicated non-pooled client for CGI backup/restore endpoints: embedded eCos httpd servers
  // frequently hang or time out on reused keep-alive sockets or compressed responses.
  private val cfgClient: OkHttpClient =
    OkHttpClient.Builder()
      .cookieJar(cookieJar)
      .connectionPool(ConnectionPool(0, 1, TimeUnit.MILLISECONDS))
      .connectTimeout(8, TimeUnit.SECONDS)
      .readTimeout(18, TimeUnit.SECONDS)
      .writeTimeout(20, TimeUnit.SECONDS)
      .callTimeout(25, TimeUnit.SECONDS)
      .retryOnConnectionFailure(false)
      .followRedirects(true)
      .build()

  private val getMutex = Mutex()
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

  suspend fun getWifiScan(): WifiRelayScanResponse =
    getJson(
      endpoint = "/goform/getWifiRelay",
      query = "modules=wifiScan",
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
      val cleanUrl = buildDownloadCfgUrl(baseUrl)
      // Attempt 1: Clean URL via dedicated fresh-socket OkHttp client (no keep-alive, no gzip).
      try {
        return@withContext downloadCfgViaOkHttp(cleanUrl)
      } catch (e: SessionExpiredException) {
        throw e
      } catch (e: RouterHttpException) {
        // Retry with HttpURLConnection only on HTTP quirks that may be header-sensitive.
        if (e.errCode !in listOf(400, 404, 406, 502, 503)) throw e
      } catch (_: Exception) {
        // Fall through to raw HttpURLConnection fallback.
      }

      // Attempt 2: Raw HttpURLConnection fallback (browser-like GET with Connection: close).
      return@withContext downloadCfgViaHttpUrlConnection(cleanUrl)
    }

  private fun downloadCfgViaOkHttp(url: String): ByteArray {
    val start = System.currentTimeMillis()
    val request =
      Request.Builder()
        .url(url)
        .get()
        .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
        .header("Accept-Encoding", "identity")
        .header("Cache-Control", "no-cache")
        .header("Pragma", "no-cache")
        .header("Connection", "close")
        .header("Origin", baseUrl)
        .header("Referer", "$baseUrl/index.html")
        .build()

    cfgClient.newCall(request).execute().use { response ->
      val contentType = response.header("Content-Type").orEmpty()
      val bytes = readStreamBytes(response.body?.byteStream())
      recordLog(
        method = "GET",
        endpoint = url.removePrefix(baseUrl),
        statusCode = response.code,
        durationMs = System.currentTimeMillis() - start,
        requestPreview = "fresh-socket",
        responsePreview = "[$contentType] ${bytes.size} bytes (config masked)",
      )
      return validateDownloadedCfgBytes(response.code, response.isSuccessful, contentType, bytes)
    }
  }

  private fun downloadCfgViaHttpUrlConnection(url: String): ByteArray {
    val start = System.currentTimeMillis()
    val connection = (URL(url).openConnection() as HttpURLConnection)
    try {
      connection.requestMethod = "GET"
      connection.useCaches = false
      connection.defaultUseCaches = false
      connection.connectTimeout = 8_000
      connection.readTimeout = 20_000
      connection.instanceFollowRedirects = true
      connection.setRequestProperty("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
      connection.setRequestProperty("Accept-Encoding", "identity")
      connection.setRequestProperty("Cache-Control", "no-cache")
      connection.setRequestProperty("Pragma", "no-cache")
      connection.setRequestProperty("Connection", "close")
      connection.setRequestProperty("Referer", "$baseUrl/index.html")
      val cookieHeader = buildCookieHeaderForUrl(url)
      if (cookieHeader.isNotBlank()) {
        connection.setRequestProperty("Cookie", cookieHeader)
      }

      val statusCode = connection.responseCode
      val contentType = connection.contentType.orEmpty()
      val stream = if (statusCode in 200..299) connection.inputStream else connection.errorStream
      val bytes = readStreamBytes(stream)
      recordLog(
        method = "GET",
        endpoint = url.removePrefix(baseUrl),
        statusCode = statusCode,
        durationMs = System.currentTimeMillis() - start,
        requestPreview = "http-fallback",
        responsePreview = "[$contentType] ${bytes.size} bytes (config masked)",
      )
      return validateDownloadedCfgBytes(statusCode, statusCode in 200..299, contentType, bytes)
    } finally {
      connection.disconnect()
    }
  }

  private fun readStreamBytes(stream: java.io.InputStream?): ByteArray {
    if (stream == null) return ByteArray(0)
    stream.use { input ->
      val out = ByteArrayOutputStream()
      val buffer = ByteArray(8 * 1024)
      while (true) {
        val read = input.read(buffer)
        if (read <= 0) break
        out.write(buffer, 0, read)
      }
      return out.toByteArray()
    }
  }

  private fun validateDownloadedCfgBytes(
    statusCode: Int,
    isSuccessful: Boolean,
    contentType: String,
    bytes: ByteArray,
  ): ByteArray {
    if (!isSuccessful) {
      throw RouterHttpException(statusCode, "Backup download failed (HTTP $statusCode)")
    }
    val headText = bytes.copyOfRange(0, minOf(bytes.size, 512)).toString(Charsets.UTF_8)
    if (contentType.contains("text/html", ignoreCase = true) || isSessionExpiredBody(headText)) {
      throw SessionExpiredException()
    }
    if (bytes.isEmpty()) {
      throw IOException("Router returned an empty configuration file.")
    }
    return bytes
  }

  private fun buildCookieHeaderForUrl(url: String): String {
    val parsed = url.toHttpUrlOrNull() ?: return ""
    val cookies = cookieJar.loadForRequest(parsed)
    return formatCookieHeader(cookies.map { it.name to it.value })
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
          .header("Accept-Encoding", "identity")
          .header("Connection", "close")
          .header("Origin", baseUrl)
          .header("Referer", "$baseUrl/index.html")
          .build()

      cfgClient.newCall(request).execute().use { response ->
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
    getMutex.withLock {
      withContext(Dispatchers.IO) {
        var lastError: String? = null
        repeat(2) { attempt ->
          val forceFreshConnection = attempt > 0
          val url = "$baseUrl$endpoint?${System.currentTimeMillis()}&$query"
          val raw = executeGet(url, forceClose = forceFreshConnection)
          if (isSessionExpiredResponse(raw)) {
            throw SessionExpiredException()
          }
          val sanitized = sanitizeRouterJson(raw)
          if (sanitized.isBlank()) {
            lastError = "Empty response from $endpoint"
          } else {
            val strictParsed = parseJson<T>(sanitized)
            if (strictParsed != null) {
              return@withContext strictParsed
            }
            if (T::class == QosResponse::class) {
              val fallback = parseQosFallback(sanitized, moshi)
              if (fallback != null) {
                @Suppress("UNCHECKED_CAST")
                return@withContext fallback as T
              }
            }
            val snippet =
              sanitized
                .replace(Regex("\\s+"), " ")
                .take(80)
            lastError = "Unexpected response from $endpoint ($snippet)"
          }
          if (attempt == 0) {
            delay(220L)
          }
        }
        throw RouterHttpException(-1, lastError ?: "Unexpected response from $endpoint")
      }
    }

  private fun executeGet(url: String, forceClose: Boolean = false): String {
    val start = System.currentTimeMillis()
    val requestBuilder =
      Request.Builder()
        .url(url)
        .get()
        .header("Accept", "application/json, text/plain, */*")
        .header("Referer", "$baseUrl/index.html")
    if (forceClose) {
      requestBuilder.header("Connection", "close")
      requestBuilder.header("Accept-Encoding", "identity")
    }
    val request = requestBuilder.build()

    val httpClient = if (forceClose) cfgClient else client
    httpClient.newCall(request).execute().use { response ->
      val body = response.body?.string().orEmpty()
      val finalPath = response.request.url.encodedPath
      val redirectedToLogin =
        !url.contains("login", ignoreCase = true) &&
          !url.contains("getstok", ignoreCase = true) &&
          finalPath.contains("login", ignoreCase = true)
      recordLog(
        method = "GET",
        endpoint = url.removePrefix(baseUrl),
        statusCode = response.code,
        durationMs = System.currentTimeMillis() - start,
        requestPreview = if (forceClose) "retry:close" else "",
        responsePreview = if (redirectedToLogin) "[redirect:$finalPath] ${body.take(300)}" else body.take(1500),
      )
      if (redirectedToLogin) {
        throw SessionExpiredException()
      }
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

  private fun isSessionExpiredBody(raw: String): Boolean = isSessionExpiredResponse(raw)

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

    internal fun buildDownloadCfgUrl(baseUrl: String): String {
      return "${baseUrl.trimEnd('/')}/cgi-bin/DownloadCfg/RouterCfm.cfg"
    }

    internal fun sanitizeRouterJson(raw: String): String {
      if (raw.isEmpty()) return ""
      val sb = StringBuilder(raw.length)
      for (ch in raw) {
        when {
          ch == '\uFEFF' || ch == '\u0000' -> continue
          ch.code in 0x01..0x08 || ch.code == 0x0B || ch.code == 0x0C || ch.code in 0x0E..0x1F -> continue
          else -> sb.append(ch)
        }
      }
      return sb.toString().trim()
    }

    internal fun isSessionExpiredResponse(raw: String): Boolean {
      val trimmed = sanitizeRouterJson(raw)
      if (trimmed.isBlank()) return false
      if (trimmed.startsWith("<!DOCTYPE html", ignoreCase = true) ||
        trimmed.startsWith("<html", ignoreCase = true)
      ) {
        return true
      }
      if (trimmed.contains("login.html", ignoreCase = true) &&
        (trimmed.contains("<!DOCTYPE html", ignoreCase = true) ||
          trimmed.contains("<html", ignoreCase = true) ||
          trimmed.contains("<script", ignoreCase = true) ||
          trimmed.contains("location", ignoreCase = true))
      ) {
        return true
      }
      return parseErrCodeValue(trimmed) == 101
    }

    @Suppress("UNCHECKED_CAST")
    internal fun parseQosFallback(raw: String, moshi: Moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()): QosResponse? {
      val sanitized = sanitizeRouterJson(raw)
      if (!sanitized.startsWith("{")) return null
      val mapType = Types.newParameterizedType(Map::class.java, String::class.java, Any::class.java)
      val root =
        try {
          moshi.adapter<Map<String, Any?>>(mapType).lenient().fromJson(sanitized)
        } catch (_: Exception) {
          null
        } ?: return null

      // Must look like a QoS payload rather than an unrelated error object.
      if (!root.containsKey("onlineList") && !root.containsKey("guestList") && !root.containsKey("macFilter")) {
        return null
      }

      fun Any?.asText(default: String = ""): String =
        when (this) {
          null -> default
          is String -> this
          is Double -> {
            if (this % 1.0 == 0.0) this.toLong().toString() else this.toString()
          }
          else -> this.toString()
        }

      fun Any?.asLongOrZero(): Long =
        when (this) {
          is Number -> this.toLong()
          is String -> this.trim().toLongOrNull() ?: this.trim().toDoubleOrNull()?.toLong() ?: 0L
          else -> 0L
        }

      fun parseDeviceList(raw: Any?, defaultAccessType: String): List<OnlineDeviceDto> =
        (raw as? List<*>)
          ?.mapNotNull { item ->
            val map = item as? Map<*, *> ?: return@mapNotNull null
            OnlineDeviceDto(
              qosListHostname = map["qosListHostname"].asText("Unknown"),
              qosListRemark = map["qosListRemark"].asText(""),
              qosListIP = map["qosListIP"].asText(""),
              qosListConnectType = map["qosListConnectType"].asText("wifi"),
              qosListAccessType = map["qosListAccessType"].asText(defaultAccessType),
              qosListMac = map["qosListMac"].asText(""),
              qosListManufacturer = map["qosListManufacturer"].asText("other"),
              qosListDownSpeed = map["qosListDownSpeed"].asText("0.00"),
              qosListUpSpeed = map["qosListUpSpeed"].asText("0.00"),
              qosListDownLimit = map["qosListDownLimit"].asText("0.00"),
              qosListUpLimit = map["qosListUpLimit"].asText("0.00"),
              qosListAccess = map["qosListAccess"].asText("true"),
              qoslistConnectTime = map["qoslistConnetTime"].asLongOrZero(),
            )
          }
          .orEmpty()

      val onlineList = parseDeviceList(root["onlineList"], defaultAccessType = "wifi_2G")
      val guestList = parseDeviceList(root["guestList"], defaultAccessType = "wifi_guest_2G")

      val macFilterMap = root["macFilter"] as? Map<*, *>
      val macFilter =
        macFilterMap?.let { mf ->
          val items =
            (mf["macFilterList"] as? List<*>)
              ?.mapNotNull { entry ->
                val e = entry as? Map<*, *> ?: return@mapNotNull null
                MacFilterItemDto(
                  hostname = e["hostname"].asText(""),
                  remark = e["remark"].asText(""),
                  mac = e["mac"].asText(""),
                  filterMode = e["filterMode"].asText("pass"),
                )
              }
              .orEmpty()
          MacFilterDto(
            curFilterMode = mf["curFilterMode"].asText("deny"),
            macFilterList = items,
          )
        }

      val errCode =
        when (val rawErr = root["errCode"]) {
          is Number -> rawErr.toInt()
          is String -> rawErr.trim().toIntOrNull()
          else -> null
        }

      return QosResponse(
        onlineList = onlineList,
        guestList = guestList,
        macFilter = macFilter,
        errCode = errCode,
      )
    }

    internal fun formatCookieHeader(cookies: List<Pair<String, String>>): String {
      val deduped = linkedMapOf<String, String>()
      for ((name, value) in cookies) {
        if (name.isNotBlank() && value.isNotBlank()) {
          deduped[name] = value
        }
      }
      return deduped.entries.joinToString("; ") { (k, v) -> "$k=$v" }
    }
  }
}
