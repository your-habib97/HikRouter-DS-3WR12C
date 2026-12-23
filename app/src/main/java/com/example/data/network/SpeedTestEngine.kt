package com.example.data.network

import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt
import kotlin.random.Random
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.Callback
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import okhttp3.Response
import okio.BufferedSink
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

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
  val statusDetail: String? = null,
  val errorMessage: String? = null,
) {
  val isRunning: Boolean
    get() =
      phase == SpeedTestPhase.PING ||
        phase == SpeedTestPhase.DOWNLOAD ||
        phase == SpeedTestPhase.UPLOAD
}

internal fun medianInt(values: List<Int>): Int {
  require(values.isNotEmpty()) { "values must not be empty" }
  val sorted = values.sorted()
  val mid = sorted.size / 2
  return if (sorted.size % 2 == 1) {
    sorted[mid]
  } else {
    ((sorted[mid - 1] + sorted[mid]) / 2.0).roundToInt()
  }
}

internal fun computeThroughputMbps(bytes: Long, durationNs: Long): Double {
  if (bytes <= 0L) return 0.0
  val seconds = durationNs.coerceAtLeast(1_000_000L) / 1_000_000_000.0
  return (bytes * 8.0) / seconds / 1_000_000.0
}

internal fun computeAdaptiveUploadChunkBytes(
  bytesPerSecond: Double,
  minBytes: Int = 256 * 1024,
  maxBytes: Int = 4 * 1024 * 1024,
): Int {
  val targetBytes = (bytesPerSecond * 0.6).toLong()
  val aligned = ((targetBytes / (64 * 1024)) * (64 * 1024)).toInt()
  return aligned.coerceIn(minBytes, maxBytes)
}

internal fun trimExtremeSamples(samples: List<Double>): List<Double> {
  if (samples.size < 5) return samples
  return samples.sorted().subList(1, samples.size - 1)
}

class SpeedTestEngine {

  private val httpClient: OkHttpClient =
    OkHttpClient.Builder()
      .connectTimeout(12, TimeUnit.SECONDS)
      .readTimeout(25, TimeUnit.SECONDS)
      .writeTimeout(25, TimeUnit.SECONDS)
      .retryOnConnectionFailure(true)
      .build()

  suspend fun runTest(
    onUpdate: (SpeedTestState) -> Unit,
  ) = withContext(Dispatchers.IO) {
    var current =
      SpeedTestState(
        phase = SpeedTestPhase.PING,
        progress = 0.03f,
        statusDetail = "Ping 0/$PING_SAMPLES_TOTAL",
      )
    onUpdate(current)

    try {
      // 1. Ping latency (warm-up + 6 spaced samples, median result)
      val pingMs =
        measurePingMs { liveMedian, done, total ->
          current =
            current.copy(
              pingMs = liveMedian,
              progress = (done.toFloat() / total.toFloat()) * 0.16f,
              statusDetail = "Ping $done/$total",
            )
          onUpdate(current)
        }
      currentCoroutineContext().ensureActive()
      current =
        current.copy(
          pingMs = pingMs,
          phase = SpeedTestPhase.DOWNLOAD,
          progress = 0.16f,
          statusDetail = "Download...",
        )
      onUpdate(current)

      // 2. Download throughput (warm-up + 6.5s sustained steady-state measurement)
      val finalDown =
        measureDownloadMbps { liveMbps, dlFraction, elapsedSec, totalSec ->
          current =
            current.copy(
              downloadMbps = liveMbps,
              progress = 0.16f + (dlFraction * 0.42f),
              statusDetail =
                if (elapsedSec == 0) "Download warm-up"
                else "Download ${elapsedSec.coerceAtMost(totalSec)}/${totalSec}s",
            )
          onUpdate(current)
        }
      currentCoroutineContext().ensureActive()
      current =
        current.copy(
          downloadMbps = finalDown,
          phase = SpeedTestPhase.UPLOAD,
          progress = 0.58f,
          statusDetail = "Upload warm-up",
        )
      onUpdate(current)

      // 3. Upload throughput (warm-up POST + 6.5s sustained server-confirmed POST chunks)
      val finalUp =
        measureUploadMbps { liveMbps, ulFraction, elapsedSec, totalSec ->
          current =
            current.copy(
              uploadMbps = liveMbps,
              progress = 0.58f + (ulFraction * 0.42f),
              statusDetail =
                if (elapsedSec == 0) "Upload warm-up"
                else "Upload ${elapsedSec.coerceAtMost(totalSec)}/${totalSec}s",
            )
          onUpdate(current)
        }
      currentCoroutineContext().ensureActive()
      onUpdate(
        current.copy(
          uploadMbps = finalUp,
          phase = SpeedTestPhase.COMPLETE,
          progress = 1f,
          statusDetail = null,
          errorMessage = null,
        )
      )
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      onUpdate(
        current.copy(
          phase = SpeedTestPhase.ERROR,
          progress = 0f,
          statusDetail = null,
          errorMessage = e.localizedMessage ?: "Speed test failed. Check internet connection.",
        )
      )
    }
  }

  private suspend fun measurePingMs(
    onSample: (medianMs: Int, done: Int, total: Int) -> Unit,
  ): Int {
    val urls =
      listOf(
        "https://speed.cloudflare.com/__down?bytes=0",
        "https://www.google.com/generate_204",
      )
    for (url in urls) {
      val warmupOk = runCatching {
        val warmupReq =
          Request.Builder().url(url).get().header("Cache-Control", "no-store").build()
        httpClient.executeCancellable(warmupReq).use { resp ->
          resp.body?.close()
          resp.isSuccessful || resp.code == 204
        }
      }.getOrDefault(false)
      if (!warmupOk) continue

      val samples = mutableListOf<Int>()
      for (i in 1..PING_SAMPLES_TOTAL) {
        currentCoroutineContext().ensureActive()
        val req = Request.Builder().url(url).get().header("Cache-Control", "no-store").build()
        val t0 = System.nanoTime()
        runCatching {
          httpClient.executeCancellable(req).use { resp ->
            resp.body?.close()
            if (resp.isSuccessful || resp.code == 204) {
              val ms = ((System.nanoTime() - t0) / 1_000_000L).toInt().coerceAtLeast(1)
              samples.add(ms)
            }
          }
        }
        if (samples.isNotEmpty()) {
          onSample(medianInt(samples), i, PING_SAMPLES_TOTAL)
        }
        if (i < PING_SAMPLES_TOTAL) {
          delay(PING_SAMPLE_INTERVAL_MS)
        }
      }
      if (samples.isNotEmpty()) {
        return medianInt(samples)
      }
    }
    throw IOException("Internet unreachable. Ensure WAN is connected.")
  }

  private suspend fun measureDownloadMbps(
    onProgress: (mbps: Double, fraction: Float, elapsedSec: Int, totalSec: Int) -> Unit,
  ): Double {
    val endpoints =
      listOf(
        "https://speed.cloudflare.com/__down?bytes=25000000",
        "https://proof.ovh.net/files/10Mb.dat",
      )
    val totalTargetSec = ((DOWNLOAD_WARMUP_NS + DOWNLOAD_MEASURE_NS) / 1_000_000_000L).toInt()
    val totalTargetNs = DOWNLOAD_WARMUP_NS + DOWNLOAD_MEASURE_NS
    var lastError: Exception? = null

    for (url in endpoints) {
      try {
        val buffer = ByteArray(64 * 1024)
        val overallStartNs = System.nanoTime()
        var measureStartNs = 0L
        var measuredBytes = 0L
        var windowBytes = 0L
        var windowStartNs = overallStartNs
        var lastReportNs = overallStartNs
        var smoothedMbps = 0.0
        var warmupComplete = false

        while (true) {
          currentCoroutineContext().ensureActive()
          val elapsedSinceStart = System.nanoTime() - overallStartNs
          if (warmupComplete && (System.nanoTime() - measureStartNs) >= DOWNLOAD_MEASURE_NS) break
          if (elapsedSinceStart >= DOWNLOAD_MAX_TOTAL_NS) break

          val req = Request.Builder().url(url).get().header("Cache-Control", "no-store").build()
          httpClient.executeCancellable(req).use { resp ->
            if (!resp.isSuccessful) throw IOException("HTTP ${resp.code}")
            val body = resp.body ?: throw IOException("Empty download stream")
            val stream = body.byteStream()

            while (true) {
              currentCoroutineContext().ensureActive()
              val read = stream.read(buffer)
              if (read <= 0) break

              val nowNs = System.nanoTime()
              val totalElapsedNs = nowNs - overallStartNs

              if (!warmupComplete) {
                if (totalElapsedNs >= DOWNLOAD_WARMUP_NS) {
                  warmupComplete = true
                  measureStartNs = nowNs
                  windowStartNs = nowNs
                  windowBytes = 0L
                  lastReportNs = nowNs
                } else if (nowNs - lastReportNs >= REPORT_INTERVAL_NS) {
                  val frac = (totalElapsedNs.toFloat() / totalTargetNs.toFloat()).coerceIn(0.02f, 0.99f)
                  onProgress(0.0, frac, 0, totalTargetSec)
                  lastReportNs = nowNs
                }
                continue
              }

              measuredBytes += read
              windowBytes += read

              val measuredElapsedNs = nowNs - measureStartNs
              if (nowNs - lastReportNs >= REPORT_INTERVAL_NS) {
                val intervalNs = (nowNs - windowStartNs).coerceAtLeast(1_000_000L)
                val intervalMbps = computeThroughputMbps(windowBytes, intervalNs)
                smoothedMbps =
                  if (smoothedMbps <= 0.0) intervalMbps
                  else (smoothedMbps * 0.55) + (intervalMbps * 0.45)
                windowBytes = 0L
                windowStartNs = nowNs

                val frac = (totalElapsedNs.toFloat() / totalTargetNs.toFloat()).coerceIn(0.1f, 0.99f)
                val sec = ((totalElapsedNs / 1_000_000_000L).toInt()).coerceAtLeast(1)
                onProgress(smoothedMbps, frac, sec, totalTargetSec)
                lastReportNs = nowNs
              }

              if (measuredElapsedNs >= DOWNLOAD_MEASURE_NS || totalElapsedNs >= DOWNLOAD_MAX_TOTAL_NS) {
                break
              }
            }
          }
        }

        if (measuredBytes <= 0L) {
          throw IOException("No download data received")
        }
        val totalMeasuredNs = (System.nanoTime() - measureStartNs).coerceAtLeast(1_000_000L)
        val finalMbps = computeThroughputMbps(measuredBytes, totalMeasuredNs)
        onProgress(finalMbps, 1f, totalTargetSec, totalTargetSec)
        return finalMbps
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        lastError = e
      }
    }
    throw lastError ?: IOException("Download server unreachable")
  }

  private suspend fun measureUploadMbps(
    onProgress: (mbps: Double, fraction: Float, elapsedSec: Int, totalSec: Int) -> Unit,
  ): Double = coroutineScope {
    val payloadPool = ByteArray(MAX_UPLOAD_CHUNK_BYTES)
    Random(42L).nextBytes(payloadPool)

    val totalTargetSec = ((UPLOAD_WARMUP_EST_NS + UPLOAD_MEASURE_NS) / 1_000_000_000L).toInt()
    val overallStartNs = System.nanoTime()

    // Warm-up POST with fixed Content-Length to prime TCP/TLS and estimate safe chunk size
    val warmupBytes = WARMUP_UPLOAD_BYTES
    val warmupStartNs = System.nanoTime()
    executeUploadChunk(payloadPool, warmupBytes)
    val warmupDurationNs = (System.nanoTime() - warmupStartNs).coerceAtLeast(1_000_000L)
    val warmupBytesPerSec = warmupBytes.toDouble() / (warmupDurationNs / 1_000_000_000.0)
    var chunkSize =
      if (warmupDurationNs > 2_500_000_000L) {
        MIN_UPLOAD_CHUNK_BYTES
      } else {
        computeAdaptiveUploadChunkBytes(
          bytesPerSecond = warmupBytesPerSec,
          minBytes = MIN_UPLOAD_CHUNK_BYTES,
          maxBytes = MAX_UPLOAD_CHUNK_BYTES,
        )
      }

    // Real measurement window: only server-confirmed (HTTP 2xx) POST bytes are counted
    val measureStartNs = System.nanoTime()
    var confirmedBytes = 0L
    var confirmedElapsedNs = 0L
    var smoothedMbps = 0.0
    val chunkSamples = mutableListOf<Double>()

    val tickerJob = launch {
      while (isActive) {
        val nowNs = System.nanoTime()
        val elapsedMeasureNs = (nowNs - measureStartNs).coerceAtLeast(0L)
        val totalElapsedNs = (nowNs - overallStartNs).coerceAtLeast(0L)
        val frac =
          (0.10f + (elapsedMeasureNs.toFloat() / UPLOAD_MEASURE_NS.toFloat()) * 0.89f)
            .coerceIn(0.10f, 0.99f)
        val elapsedSec = ((totalElapsedNs / 1_000_000_000L).toInt()).coerceAtLeast(1)
        onProgress(smoothedMbps, frac, elapsedSec, totalTargetSec)
        delay(150L)
      }
    }

    try {
      while (true) {
        currentCoroutineContext().ensureActive()
        val nowNs = System.nanoTime()
        if ((nowNs - measureStartNs) >= UPLOAD_MEASURE_NS && confirmedBytes > 0L) break
        if ((nowNs - overallStartNs) >= UPLOAD_MAX_TOTAL_NS) break

        val chunkStartNs = System.nanoTime()
        executeUploadChunk(payloadPool, chunkSize)
        val chunkDurationNs = (System.nanoTime() - chunkStartNs).coerceAtLeast(1_000_000L)

        confirmedBytes += chunkSize
        confirmedElapsedNs += chunkDurationNs

        val chunkMbps = computeThroughputMbps(chunkSize.toLong(), chunkDurationNs)
        chunkSamples.add(chunkMbps)
        smoothedMbps =
          if (smoothedMbps <= 0.0) chunkMbps
          else (smoothedMbps * 0.50) + (chunkMbps * 0.50)

        // Dynamically scale chunk size so each POST finishes in ~0.4s-1.2s for smooth live updates
        chunkSize =
          when {
            chunkDurationNs < 350_000_000L -> (chunkSize * 2).coerceAtMost(MAX_UPLOAD_CHUNK_BYTES)
            chunkDurationNs > 1_500_000_000L -> (chunkSize / 2).coerceAtLeast(MIN_UPLOAD_CHUNK_BYTES)
            else -> chunkSize
          }
      }
    } finally {
      tickerJob.cancel()
    }

    if (confirmedBytes <= 0L) {
      throw IOException("Upload test failed to confirm any data.")
    }

    val trimmed = trimExtremeSamples(chunkSamples)
    val finalMbps =
      if (trimmed.isNotEmpty() && chunkSamples.size >= 5) {
        trimmed.average()
      } else {
        computeThroughputMbps(confirmedBytes, confirmedElapsedNs)
      }
    onProgress(finalMbps, 1f, totalTargetSec, totalTargetSec)
    finalMbps
  }

  private suspend fun executeUploadChunk(payloadPool: ByteArray, sizeBytes: Int) {
    val body =
      object : RequestBody() {
        override fun contentType() = "application/octet-stream".toMediaType()
        override fun contentLength(): Long = sizeBytes.toLong()
        override fun writeTo(sink: BufferedSink) {
          var offset = 0
          val step = 64 * 1024
          while (offset < sizeBytes) {
            val count = (sizeBytes - offset).coerceAtMost(step)
            sink.write(payloadPool, offset, count)
            offset += count
          }
        }
      }

    val req =
      Request.Builder()
        .url("https://speed.cloudflare.com/__up")
        .post(body)
        .header("Cache-Control", "no-store")
        .build()

    httpClient.executeCancellable(req).use { resp ->
      resp.body?.close()
      if (!resp.isSuccessful) {
        throw IOException("Upload endpoint returned HTTP ${resp.code}")
      }
    }
  }

  private suspend fun OkHttpClient.executeCancellable(request: Request): Response {
    return suspendCancellableCoroutine { cont ->
      val call = newCall(request)
      cont.invokeOnCancellation { call.cancel() }
      call.enqueue(
        object : Callback {
          override fun onFailure(call: Call, e: IOException) {
            if (cont.isActive) {
              cont.resumeWithException(e)
            }
          }

          override fun onResponse(call: Call, response: Response) {
            if (cont.isActive) {
              cont.resume(response)
            } else {
              response.close()
            }
          }
        }
      )
    }
  }

  suspend fun runDemoSimulation(onUpdate: (SpeedTestState) -> Unit) {
    val pingSteps = listOf(18, 15, 14, 15, 14, 14)
    pingSteps.forEachIndexed { idx, ms ->
      val step = idx + 1
      onUpdate(
        SpeedTestState(
          phase = SpeedTestPhase.PING,
          progress = (step.toFloat() / pingSteps.size) * 0.16f,
          pingMs = ms,
          statusDetail = "Ping $step/${pingSteps.size}",
        )
      )
      delay(320L)
    }

    val downSteps = listOf(22.4, 35.8, 44.1, 47.9, 49.2, 48.6)
    downSteps.forEachIndexed { idx, mbps ->
      val step = idx + 1
      onUpdate(
        SpeedTestState(
          phase = SpeedTestPhase.DOWNLOAD,
          progress = 0.16f + (step.toFloat() / downSteps.size) * 0.42f,
          pingMs = 14,
          downloadMbps = mbps,
          statusDetail = "Download $step/${downSteps.size}s",
        )
      )
      delay(420L)
    }

    val upSteps = listOf(12.6, 17.8, 20.5, 21.9, 22.4, 22.8)
    upSteps.forEachIndexed { idx, mbps ->
      val step = idx + 1
      onUpdate(
        SpeedTestState(
          phase = SpeedTestPhase.UPLOAD,
          progress = 0.58f + (step.toFloat() / upSteps.size) * 0.42f,
          pingMs = 14,
          downloadMbps = 48.6,
          uploadMbps = mbps,
          statusDetail = "Upload $step/${upSteps.size}s",
        )
      )
      delay(420L)
    }

    onUpdate(
      SpeedTestState(
        phase = SpeedTestPhase.COMPLETE,
        progress = 1f,
        pingMs = 14,
        downloadMbps = 48.6,
        uploadMbps = 22.8,
        statusDetail = null,
      )
    )
  }

  private companion object {
    const val PING_SAMPLES_TOTAL = 6
    const val PING_SAMPLE_INTERVAL_MS = 320L

    const val DOWNLOAD_WARMUP_NS = 800_000_000L
    const val DOWNLOAD_MEASURE_NS = 6_500_000_000L
    const val DOWNLOAD_MAX_TOTAL_NS = 9_500_000_000L

    const val WARMUP_UPLOAD_BYTES = 256 * 1024
    const val MIN_UPLOAD_CHUNK_BYTES = 128 * 1024
    const val MAX_UPLOAD_CHUNK_BYTES = 4 * 1024 * 1024
    const val UPLOAD_WARMUP_EST_NS = 800_000_000L
    const val UPLOAD_MEASURE_NS = 6_500_000_000L
    const val UPLOAD_MAX_TOTAL_NS = 11_000_000_000L

    const val REPORT_INTERVAL_NS = 150_000_000L
  }
}

