package com.example.data.repository

import android.content.Context
import com.example.data.network.AuthResult
import com.example.data.network.RouterApiClient
import com.example.data.network.SessionExpiredException
import com.example.data.prefs.RouterPreferences
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Shared singleton session holder so the UI ViewModel reuses a single DS-3WR12C session cookie
 * without consuming extra slots out of the router's 4-session limit.
 */
object RouterSessionHolder {

  private val apiClient = RouterApiClient()
  val repository = RouterRepository(apiClient)
  val sessionMutex = Mutex()

  @Volatile
  private var preferencesInstance: RouterPreferences? = null

  fun preferences(context: Context): RouterPreferences {
    return preferencesInstance ?: synchronized(this) {
      preferencesInstance ?: RouterPreferences(context.applicationContext).also {
        preferencesInstance = it
      }
    }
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
