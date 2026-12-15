package com.example.data.network

import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import okio.BufferedSink

enum class SpeedTestPhase {
  IDLE,
  PING,
  DOWNLOAD,
  UPLOAD,
  COMPLETE,
  ERROR,
}

data class SpeedTestState(
  val phase: SpeedTestPhase = SpeedTestPhase.IDLE,
  val progress: Float = 0f,
  val pingMs: Int? = null,
  val downloadMbps: Double = 0.0,
  val uploadMbps: Double = 0.0,
  val errorMessage: String? = null,
) {
  val isRunning: Boolean
    get() =
      phase == SpeedTestPhase.PING ||
        phase == SpeedTestPhase.DOWNLOAD ||
        phase == SpeedTestPhase.UPLOAD
}

class SpeedTestEngine {

  private val httpClient: OkHttpClient =
    OkHttpClient.Builder()
      .connectTimeout(10, TimeUnit.SECONDS)
      .readTimeout(15, TimeUnit.SECONDS)
      .writeTimeout(15, TimeUnit.SECONDS)
      .retryOnConnectionFailure(true)
      .build()

  suspend fun runTest(
    onUpdate: (SpeedTestState) -> Unit,
  ) = withContext(Dispatchers.IO) {
    var current = SpeedTestState(phase = SpeedTestPhase.PING, progress = 0.05f)
    onUpdate(current)

    try {
      // 1. Ping latency
      val pingMs = measurePingMs()
      currentCoroutineContext().ensureActive()
      current = current.copy(pingMs = pingMs, phase = SpeedTestPhase.DOWNLOAD, progress = 0.15f)
      onUpdate(current)

      // 2. Download throughput
      val finalDown =
        measureDownloadMbps { liveMbps, dlFraction ->
          current =
            current.copy(
              downloadMbps = liveMbps,
              progress = 0.15f + (dlFraction * 0.42f),
            )
          onUpdate(current)
        }
      currentCoroutineContext().ensureActive()
      current =
        current.copy(
          downloadMbps = finalDown,
          phase = SpeedTestPhase.UPLOAD,
          progress = 0.58f,
        )
      onUpdate(current)

      // 3. Upload throughput
      val finalUp =
        measureUploadMbps { liveMbps, ulFraction ->
          current =
            current.copy(
              uploadMbps = liveMbps,
              progress = 0.58f + (ulFraction * 0.42f),
            )
          onUpdate(current)
        }
      currentCoroutineContext().ensureActive()
      onUpdate(
        current.copy(
          uploadMbps = finalUp,
          phase = SpeedTestPhase.COMPLETE,
          progress = 1f,
          errorMessage = null,
        )
      )
    } catch (e: kotlinx.coroutines.CancellationException) {
      throw e
    } catch (e: Exception) {
      onUpdate(
        current.copy(
          phase = SpeedTestPhase.ERROR,
          progress = 0f,
          errorMessage = e.localizedMessage ?: "Speed test failed. Check internet connection.",
        )
      )
    }
  }

  private fun measurePingMs(): Int {
    val urls =
      listOf(
        "https://speed.cloudflare.com/__down?bytes=0",
        "https://www.google.com/generate_204",
      )
    val samples = mutableListOf<Int>()
    for (url in urls) {
      repeat(2) {
        val req = Request.Builder().url(url).get().header("Cache-Control", "no-store").build()
        val t0 = System.nanoTime()
        runCatching {
          httpClient.newCall(req).execute().use { resp ->
            resp.body?.close()
            if (resp.isSuccessful || resp.code == 204) {
              val ms = ((System.nanoTime() - t0) / 1_000_000L).toInt().coerceAtLeast(1)
              samples.add(ms)
            }
          }
        }
      }
      if (samples.isNotEmpty()) break
    }
    if (samples.isEmpty()) {
      throw IOException("Internet unreachable. Ensure WAN is connected.")
    }
    return samples.min()
  }

  private suspend fun measureDownloadMbps(
    onProgress: (mbps: Double, fraction: Float) -> Unit,
  ): Double {
    val endpoints =
      listOf(
        "https://speed.cloudflare.com/__down?bytes=15000000",
        "https://proof.ovh.net/files/10Mb.dat",
      )
    var lastError: Exception? = null
    for (url in endpoints) {
      try {
        val req = Request.Builder().url(url).get().header("Cache-Control", "no-store").build()
        httpClient.newCall(req).execute().use { resp ->
          if (!resp.isSuccessful) throw IOException("HTTP ${resp.code}")
          val body = resp.body ?: throw IOException("Empty download stream")
          val stream = body.byteStream()
          val buffer = ByteArray(64 * 1024)
          val startNs = System.nanoTime()
          val maxDurationNs = 7_000_000_000L
          var totalBytes = 0L
          var lastReportNs = startNs

          while (true) {
            currentCoroutineContext().ensureActive()
            val read = stream.read(buffer)
            if (read <= 0) break
            totalBytes += read
            val nowNs = System.nanoTime()
            val elapsedNs = (nowNs - startNs).coerceAtLeast(1L)
            if (nowNs - lastReportNs >= 140_000_000L) {
              val mbps = (totalBytes * 8.0) / (elapsedNs / 1_000_000_000.0) / 1_000_000.0
              val frac = (elapsedNs.toFloat() / maxDurationNs.toFloat()).coerceIn(0.05f, 1f)
              onProgress(mbps, frac)
              lastReportNs = nowNs
            }
            if (elapsedNs >= maxDurationNs) break
          }
          val totalSec = ((System.nanoTime() - startNs).coerceAtLeast(1_000_000L)) / 1_000_000_000.0
          val mbps = (totalBytes * 8.0) / totalSec / 1_000_000.0
          onProgress(mbps, 1f)
          return mbps
        }
      } catch (e: kotlinx.coroutines.CancellationException) {
        throw e
      } catch (e: Exception) {
        lastError = e
      }
    }
    throw lastError ?: IOException("Download server unreachable")
  }

  private suspend fun measureUploadMbps(
    onProgress: (mbps: Double, fraction: Float) -> Unit,
  ): Double {
    val chunk = ByteArray(32 * 1024) { 0x55 }
    val targetBytes = 6L * 1024L * 1024L
    val maxDurationNs = 6_000_000_000L
    val startNs = System.nanoTime()
    var uploadedBytes = 0L

    val uploadBody =
      object : RequestBody() {
        override fun contentType() = "application/octet-stream".toMediaType()

        override fun writeTo(sink: BufferedSink) {
          var lastReportNs = startNs
          while (uploadedBytes < targetBytes) {
            val elapsedNs = System.nanoTime() - startNs
            if (elapsedNs >= maxDurationNs) break
            val remaining = (targetBytes - uploadedBytes).toInt().coerceAtMost(chunk.size)
            sink.write(chunk, 0, remaining)
            sink.flush()
            uploadedBytes += remaining
            val nowNs = System.nanoTime()
            if (nowNs - lastReportNs >= 140_000_000L) {
              val sec = ((nowNs - startNs).coerceAtLeast(1_000_000L)) / 1_000_000_000.0
              val mbps = (uploadedBytes * 8.0) / sec / 1_000_000.0
              val frac = ((nowNs - startNs).toFloat() / maxDurationNs.toFloat()).coerceIn(0.05f, 1f)
              onProgress(mbps, frac)
              lastReportNs = nowNs
            }
          }
        }
      }

    val req =
      Request.Builder()
        .url("https://speed.cloudflare.com/__up")
        .post(uploadBody)
        .header("Cache-Control", "no-store")
        .build()

    httpClient.newCall(req).execute().use { resp ->
      resp.body?.close()
      if (!resp.isSuccessful && uploadedBytes == 0L) {
        throw IOException("Upload endpoint returned HTTP ${resp.code}")
      }
    }

    val totalSec = ((System.nanoTime() - startNs).coerceAtLeast(1_000_000L)) / 1_000_000_000.0
    val finalMbps = (uploadedBytes * 8.0) / totalSec / 1_000_000.0
    onProgress(finalMbps, 1f)
    return finalMbps
  }

  suspend fun runDemoSimulation(onUpdate: (SpeedTestState) -> Unit) {
    onUpdate(SpeedTestState(phase = SpeedTestPhase.PING, progress = 0.1f))
    delay(300L)
    onUpdate(SpeedTestState(phase = SpeedTestPhase.DOWNLOAD, progress = 0.25f, pingMs = 14, downloadMbps = 24.2))
    delay(350L)
    onUpdate(SpeedTestState(phase = SpeedTestPhase.DOWNLOAD, progress = 0.5f, pingMs = 14, downloadMbps = 48.6))
    delay(350L)
    onUpdate(SpeedTestState(phase = SpeedTestPhase.UPLOAD, progress = 0.75f, pingMs = 14, downloadMbps = 48.6, uploadMbps = 18.4))
    delay(350L)
    onUpdate(SpeedTestState(phase = SpeedTestPhase.COMPLETE, progress = 1f, pingMs = 14, downloadMbps = 48.6, uploadMbps = 22.8))
  }
}
