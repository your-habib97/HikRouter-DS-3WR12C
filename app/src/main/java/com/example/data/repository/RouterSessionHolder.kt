package com.example.data.repository

import android.content.Context
import com.example.data.network.AuthResult
import com.example.data.network.RouterApiClient
import com.example.data.network.SessionExpiredException
import com.example.data.prefs.RouterPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

enum class IntruderMonitorState(val label: String) {
  OFF("Off"),
  ACTIVE("Active"),
  PAUSED_NETWORK("Paused (No Wi-Fi / VPN)"),
  PAUSED_SESSION_LIMIT("Paused (Session Limit)"),
  UNREACHABLE("Paused (Router Unreachable)"),
  NEEDS_PASSWORD("Paused (No Saved Password)"),
}

data class IntruderMonitorRuntime(
  val state: IntruderMonitorState = IntruderMonitorState.OFF,
  val lastCheckedMs: Long = 0L,
  val detailMessage: String = "",
)

/**
 * Shared singleton session holder so the UI ViewModel, Foreground Monitor Service,
 * and notification action receiver reuse the exact same DS-3WR12C session cookie
 * without consuming extra slots out of the router's 4-session limit.
 */
object RouterSessionHolder {

  private val apiClient = RouterApiClient()
  val repository = RouterRepository(apiClient)
  val sessionMutex = Mutex()

  private val _monitorRuntime = MutableStateFlow(IntruderMonitorRuntime())
  val monitorRuntime: StateFlow<IntruderMonitorRuntime> = _monitorRuntime.asStateFlow()

  @Volatile
  private var preferencesInstance: RouterPreferences? = null

  fun preferences(context: Context): RouterPreferences {
    return preferencesInstance ?: synchronized(this) {
      preferencesInstance ?: RouterPreferences(context.applicationContext).also {
        preferencesInstance = it
      }
    }
  }

  fun updateMonitorRuntime(
    state: IntruderMonitorState,
    lastCheckedMs: Long = _monitorRuntime.value.lastCheckedMs,
    detailMessage: String = "",
  ) {
    _monitorRuntime.value =
      IntruderMonitorRuntime(
        state = state,
        lastCheckedMs = lastCheckedMs,
        detailMessage = detailMessage,
      )
  }

  suspend fun <T> withAuthenticatedSession(
    prefs: RouterPreferences,
    block: suspend (RouterRepository) -> T,
  ): Result<T> = sessionMutex.withLock {
    val userPrefs = prefs.getCurrentPrefs()
    repository.setGatewayUrl(userPrefs.gatewayUrl)

    if (!apiClient.hasSessionCookie()) {
      val savedPwd = prefs.getDecryptedPassword()
      if (savedPwd.isNullOrEmpty()) {
        return@withLock Result.failure(IllegalStateException("NO_PASSWORD"))
      }
      when (val auth = repository.login(userPrefs.gatewayUrl, savedPwd)) {
        is AuthResult.Success -> Unit
        is AuthResult.WrongPassword -> {
          return@withLock Result.failure(IllegalStateException("WRONG_PASSWORD"))
        }
        is AuthResult.LockedOut -> {
          return@withLock Result.failure(IllegalStateException("SESSION_LIMIT:${auth.code}:${auth.message}"))
        }
        is AuthResult.Unreachable -> {
          return@withLock Result.failure(IllegalStateException("UNREACHABLE:${auth.message}"))
        }
      }
    }

    return@withLock try {
      Result.success(block(repository))
    } catch (_: SessionExpiredException) {
      val savedPwd = prefs.getDecryptedPassword()
      if (savedPwd.isNullOrEmpty()) {
        return@withLock Result.failure(IllegalStateException("NO_PASSWORD"))
      }
      when (val auth = repository.login(userPrefs.gatewayUrl, savedPwd)) {
        is AuthResult.Success -> {
          runCatching { block(repository) }
        }
        is AuthResult.WrongPassword -> {
          Result.failure(IllegalStateException("WRONG_PASSWORD"))
        }
        is AuthResult.LockedOut -> {
          Result.failure(IllegalStateException("SESSION_LIMIT:${auth.code}:${auth.message}"))
        }
        is AuthResult.Unreachable -> {
          Result.failure(IllegalStateException("UNREACHABLE:${auth.message}"))
        }
      }
    } catch (e: Exception) {
      Result.failure(e)
    }
  }
}
