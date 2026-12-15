package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.ui.RouterUiState
import com.example.ui.theme.CyanTelemetry
import com.example.ui.theme.MonoDataStyle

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

  Box(
    modifier =
      Modifier.fillMaxSize()
        .background(MaterialTheme.colorScheme.background)
        .windowInsetsPadding(WindowInsets.safeDrawing),
    contentAlignment = Alignment.Center,
  ) {
    when {
      showAutoConnectingSplash -> {
        Column(
          modifier = Modifier.padding(24.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.primaryContainer,
            modifier = Modifier.size(60.dp),
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(
                imageVector = Icons.Filled.Router,
                contentDescription = "Connecting to router",
                tint = CyanTelemetry,
                modifier = Modifier.size(30.dp),
              )
            }
          }
          Text(
            text = "HikRouter",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
          )
          CircularProgressIndicator(
            modifier = Modifier.size(26.dp),
            strokeWidth = 2.5.dp,
            color = CyanTelemetry,
          )
          Text(
            text = "Connecting to ${uiState.userPrefs.gatewayUrl}...",
            style = MonoDataStyle.copy(fontSize = MaterialTheme.typography.bodySmall.fontSize),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      showUnreachableRetry -> {
        Surface(
          shape = MaterialTheme.shapes.large,
          color = MaterialTheme.colorScheme.surface,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
          modifier = Modifier.widthIn(max = 460.dp).fillMaxWidth().padding(20.dp),
        ) {
          Column(
            modifier = Modifier.padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.WifiOff,
              contentDescription = "Router unreachable",
              tint = MaterialTheme.colorScheme.error,
              modifier = Modifier.size(36.dp),
            )
            Text(
              text = "Router Unreachable",
              style = MaterialTheme.typography.titleLarge,
            )
            Text(
              text = uiState.unreachableError.orEmpty(),
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              textAlign = TextAlign.Center,
            )
            Button(
              onClick = onRetryAutoConnect,
              modifier = Modifier.fillMaxWidth().height(48.dp).testTag("retry_auto_connect_button"),
              shape = RoundedCornerShape(14.dp),
            ) {
              Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(8.dp))
              Text("Retry Connection")
            }
            TextButton(
              onClick = onOpenManualSetup,
              modifier = Modifier.testTag("switch_to_password_setup_button"),
            ) {
              Text("Change Gateway or Password")
            }
          }
        }
      }

      else -> {
        FirstTimeSetupCard(
          uiState = uiState,
          onLogin = onLogin,
        )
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
