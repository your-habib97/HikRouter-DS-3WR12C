package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Lan
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Router
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.example.BuildConfig
import com.example.R
import com.example.ui.RouterUiState
import com.example.ui.theme.MonoDataStyle

private val HikSplashBackground = Color(0xFF1A1E24)
private val HikBrandRed = Color(0xFFD71920)
private val HikSplashTextMuted = Color(0xFF9EA6B2)

@Composable
fun RouterConnectionGateScreen(
  uiState: RouterUiState,
  onLogin: (gatewayUrl: String, password: String) -> Unit,
  onRetryAutoConnect: () -> Unit,
  onOpenManualSetup: () -> Unit,
) {
  val showAutoConnectingSplash =
    !uiState.userPrefs.isLoaded ||
      (uiState.isAutoConnecting && !uiState.requiresPasswordSetup)

  val showUnreachableRetry =
    uiState.userPrefs.isLoaded &&
      !uiState.isAutoConnecting &&
      !uiState.requiresPasswordSetup &&
      uiState.unreachableError != null

  val showUnifiedHikSplash = showAutoConnectingSplash || showUnreachableRetry

  val view = LocalView.current
  val darkTheme = uiState.userPrefs.darkTheme
  DisposableEffect(view, showUnifiedHikSplash, darkTheme) {
    val window = (view.context as? android.app.Activity)?.window
    val controller = window?.let { WindowCompat.getInsetsController(it, view) }
    if (showUnifiedHikSplash) {
      controller?.isAppearanceLightStatusBars = false
      controller?.isAppearanceLightNavigationBars = false
    } else {
      controller?.isAppearanceLightStatusBars = !darkTheme
      controller?.isAppearanceLightNavigationBars = !darkTheme
    }
    onDispose {
      controller?.isAppearanceLightStatusBars = !darkTheme
      controller?.isAppearanceLightNavigationBars = !darkTheme
    }
  }

  if (showUnifiedHikSplash) {
    UnifiedHikSplashScreen(
      isLoading = showAutoConnectingSplash,
      statusMessage =
        uiState.autoConnectStatus.ifBlank {
          "Connecting to ${uiState.userPrefs.gatewayUrl}..."
        },
      errorMessage = uiState.unreachableError,
      onRetry = onRetryAutoConnect,
      onOpenManualSetup = onOpenManualSetup,
    )
  } else {
    Box(
      modifier =
        Modifier.fillMaxSize()
          .background(MaterialTheme.colorScheme.background)
          .windowInsetsPadding(WindowInsets.safeDrawing),
      contentAlignment = Alignment.Center,
    ) {
      FirstTimeSetupCard(
        uiState = uiState,
        onLogin = onLogin,
      )
    }
  }
}

@Composable
private fun UnifiedHikSplashScreen(
  isLoading: Boolean,
  statusMessage: String,
  errorMessage: String?,
  onRetry: () -> Unit,
  onOpenManualSetup: () -> Unit,
) {
  val infiniteTransition = rememberInfiniteTransition(label = "hik_splash_pulse")
  val pulseScale by
    infiniteTransition.animateFloat(
      initialValue = 0.92f,
      targetValue = 1.26f,
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = 1250, easing = FastOutSlowInEasing),
          repeatMode = RepeatMode.Restart,
        ),
      label = "hik_glow_scale",
    )
  val pulseAlpha by
    infiniteTransition.animateFloat(
      initialValue = 0.34f,
      targetValue = 0f,
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = 1250, easing = FastOutSlowInEasing),
          repeatMode = RepeatMode.Restart,
        ),
      label = "hik_glow_alpha",
    )
  val logoBreath by
    infiniteTransition.animateFloat(
      initialValue = 0.97f,
      targetValue = 1.03f,
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = 1250, easing = FastOutSlowInEasing),
          repeatMode = RepeatMode.Reverse,
        ),
      label = "hik_logo_breath",
    )

  Box(
    modifier =
      Modifier.fillMaxSize()
        .background(HikSplashBackground)
        .windowInsetsPadding(WindowInsets.safeDrawing),
    contentAlignment = Alignment.Center,
  ) {
    Column(
      modifier = Modifier.widthIn(max = 360.dp).fillMaxWidth().padding(horizontal = 32.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
      Box(
        modifier = Modifier.size(168.dp),
        contentAlignment = Alignment.Center,
      ) {
        if (isLoading) {
          Box(
            modifier =
              Modifier.size(128.dp)
                .scale(pulseScale)
                .alpha(pulseAlpha)
                .background(
                  brush =
                    Brush.radialGradient(
                      colors = listOf(HikBrandRed.copy(alpha = 0.55f), Color.Transparent),
                    ),
                  shape = CircleShape,
                ),
          )
        }
        Image(
          painter = painterResource(id = R.drawable.ic_hik_logo_fg),
          contentDescription = "HikRouter",
          contentScale = ContentScale.Fit,
          modifier =
            Modifier.size(144.dp)
              .scale(if (isLoading) logoBreath else 1f),
        )
      }

      if (isLoading) {
        LinearProgressIndicator(
          modifier =
            Modifier.width(156.dp)
              .height(3.dp)
              .clip(RoundedCornerShape(50))
              .testTag("hik_splash_progress"),
          color = HikBrandRed,
          trackColor = Color.White.copy(alpha = 0.14f),
          strokeCap = StrokeCap.Round,
        )
        Text(
          text = statusMessage,
          style = MonoDataStyle.copy(fontSize = MaterialTheme.typography.bodySmall.fontSize),
          color = HikSplashTextMuted,
          textAlign = TextAlign.Center,
          modifier = Modifier.testTag("hik_splash_status"),
        )
      } else {
        Column(
          modifier = Modifier.fillMaxWidth(),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Text(
            text = "Router Unreachable",
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
            color = Color.White,
          )
          Text(
            text = errorMessage.orEmpty(),
            style = MaterialTheme.typography.bodyMedium,
            color = HikSplashTextMuted,
            textAlign = TextAlign.Center,
          )
          Spacer(Modifier.height(4.dp))
          Button(
            onClick = onRetry,
            colors =
              ButtonDefaults.buttonColors(
                containerColor = HikBrandRed,
                contentColor = Color.White,
              ),
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("retry_auto_connect_button"),
            shape = RoundedCornerShape(14.dp),
          ) {
            Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Retry Connection")
          }
          TextButton(
            onClick = onOpenManualSetup,
            colors = ButtonDefaults.textButtonColors(contentColor = HikSplashTextMuted),
            modifier = Modifier.height(48.dp).testTag("switch_to_password_setup_button"),
          ) {
            Text("Change Gateway or Password")
          }
        }
      }
    }
  }
}

@Composable
private fun FirstTimeSetupCard(
  uiState: RouterUiState,
  onLogin: (gatewayUrl: String, password: String) -> Unit,
) {
  var gatewayUrl by rememberSaveable(uiState.userPrefs.gatewayUrl) {
    mutableStateOf(uiState.userPrefs.gatewayUrl)
  }
  var password by rememberSaveable { mutableStateOf("") }
  var passwordVisible by rememberSaveable { mutableStateOf(false) }

  Column(
    modifier =
      Modifier.widthIn(max = 500.dp)
        .fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp, vertical = 20.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    Surface(
      shape = MaterialTheme.shapes.large,
      tonalElevation = 4.dp,
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
    ) {
      Box(modifier = Modifier.fillMaxWidth().height(160.dp)) {
        Image(
          painter = painterResource(id = R.drawable.img_router_hero_1797071965351),
          contentDescription = "Hikvision DS-3WR12C router artwork",
          contentScale = ContentScale.Crop,
          modifier = Modifier.fillMaxSize(),
        )
        Box(
          modifier =
            Modifier.fillMaxSize()
              .background(
                Brush.verticalGradient(
                  colors =
                    listOf(
                      Color.Transparent,
                      MaterialTheme.colorScheme.background.copy(alpha = 0.92f),
                    )
                )
              )
        )
        Column(modifier = Modifier.align(Alignment.BottomStart).padding(16.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Surface(
              color = MaterialTheme.colorScheme.primaryContainer,
              shape = RoundedCornerShape(8.dp),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Icon(
                  imageVector = Icons.Filled.Router,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(13.dp),
                )
                Spacer(Modifier.width(4.dp))
                Text(
                  text = "DS-3WR12C",
                  style = MonoDataStyle.copy(fontSize = MaterialTheme.typography.labelSmall.fontSize),
                  color = MaterialTheme.colorScheme.primary,
                )
              }
            }
            Spacer(Modifier.width(8.dp))
            Surface(
              color = MaterialTheme.colorScheme.surfaceVariant,
              shape = RoundedCornerShape(8.dp),
            ) {
              Text(
                text = BuildConfig.VERSION_NAME,
                style = MonoDataStyle.copy(fontSize = MaterialTheme.typography.labelSmall.fontSize),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
              )
            }
          }
          Spacer(Modifier.height(6.dp))
          Text(
            text = "HikRouter Setup",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
          )
          Text(
            text = "Enter admin password once to enable automatic sign-in",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }

    Surface(
      shape = MaterialTheme.shapes.large,
      color = MaterialTheme.colorScheme.surface,
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        OutlinedTextField(
          value = gatewayUrl,
          onValueChange = { gatewayUrl = it },
          label = { Text("Router Gateway URL") },
          leadingIcon = { Icon(Icons.Filled.Lan, contentDescription = "Gateway address") },
          singleLine = true,
          textStyle = MonoDataStyle,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Next),
          modifier = Modifier.fillMaxWidth().testTag("gateway_url_input"),
        )

        OutlinedTextField(
          value = password,
          onValueChange = { if (it.length <= 32) password = it },
          label = { Text("Router Admin Password") },
          leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = "Admin password") },
          trailingIcon = {
            IconButton(
              onClick = { passwordVisible = !passwordVisible },
              modifier = Modifier.testTag("toggle_password_visibility"),
            ) {
              Icon(
                imageVector =
                  if (passwordVisible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                contentDescription = if (passwordVisible) "Hide password" else "Show password",
              )
            }
          },
          singleLine = true,
          visualTransformation =
            if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
          keyboardOptions =
            KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
          keyboardActions =
            KeyboardActions(
              onDone = {
                if (password.isNotEmpty() && !uiState.isLoggingIn && !uiState.loginDisabled) {
                  onLogin(gatewayUrl, password)
                }
              }
            ),
          modifier = Modifier.fillMaxWidth().testTag("admin_password_input"),
        )

        AnimatedVisibility(visible = uiState.loginError != null) {
          Surface(
            color = MaterialTheme.colorScheme.errorContainer,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(12.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(
                imageVector = Icons.Filled.ErrorOutline,
                contentDescription = "Connection error",
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(18.dp),
              )
              Spacer(Modifier.width(8.dp))
              Text(
                text = uiState.loginError.orEmpty(),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer,
              )
            }
          }
        }

        Button(
          onClick = { onLogin(gatewayUrl, password) },
          enabled = password.isNotEmpty() && !uiState.isLoggingIn && !uiState.loginDisabled,
          modifier = Modifier.fillMaxWidth().height(50.dp).testTag("login_connect_button"),
          shape = RoundedCornerShape(14.dp),
        ) {
          if (uiState.isLoggingIn) {
            CircularProgressIndicator(
              modifier = Modifier.size(18.dp),
              strokeWidth = 2.dp,
              color = MaterialTheme.colorScheme.onPrimary,
            )
            Spacer(Modifier.width(8.dp))
            Text("Connecting...")
          } else {
            Text("Connect & Save")
          }
        }
      }
    }
  }
}
