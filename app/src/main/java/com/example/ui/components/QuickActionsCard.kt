package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.CyanTelemetry
import com.example.ui.theme.MonoDataStyle

@Composable
fun QuickActionsCard(
  isLedOn: Boolean,
  isLedToggling: Boolean,
  isRebootDisabled: Boolean,
  onToggleLedStatus: () -> Unit,
  onRequestReboot: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier.fillMaxWidth(),
    shape = MaterialTheme.shapes.large,
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(
            imageVector = Icons.Filled.Bolt,
            contentDescription = null,
            tint = CyanTelemetry,
            modifier = Modifier.size(18.dp),
          )
          Spacer(Modifier.width(6.dp))
          Text("Quick Actions", style = MaterialTheme.typography.titleMedium)
        }
        Text(
          text = "One-tap control",
          style = MonoDataStyle.copy(fontSize = MaterialTheme.typography.labelSmall.fontSize),
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        QuickActionTile(
          title = "Router LEDs",
          subtitle = if (isLedOn) "Lights On" else "Stealth Off",
          badgeText = if (isLedOn) "ON" else "OFF",
          icon = if (isLedOn) Icons.Filled.Lightbulb else Icons.Outlined.Lightbulb,
          iconDescription = if (isLedOn) "Turn off router LEDs" else "Turn on router LEDs",
          accentColor = CyanTelemetry,
          isActive = isLedOn,
          isLoading = isLedToggling,
          enabled = !isLedToggling && !isRebootDisabled,
          onClick = onToggleLedStatus,
          modifier = Modifier.weight(1f).testTag("quick_action_led"),
        )

        QuickActionTile(
          title = "Reboot Router",
          subtitle = "~35s restart",
          badgeText = null,
          icon = Icons.Filled.PowerSettingsNew,
          iconDescription = "Reboot router",
          accentColor = CoralAlert,
          isActive = true,
          isLoading = false,
          enabled = !isRebootDisabled,
          onClick = onRequestReboot,
          modifier = Modifier.weight(1f).testTag("quick_action_reboot"),
        )
      }
    }
  }
}

@Composable
private fun QuickActionTile(
  title: String,
  subtitle: String,
  badgeText: String?,
  icon: ImageVector,
  iconDescription: String,
  accentColor: Color,
  isActive: Boolean,
  isLoading: Boolean,
  enabled: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val containerColor =
    if (isActive) {
      accentColor.copy(alpha = 0.12f)
    } else {
      MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f)
    }
  val borderColor =
    if (isActive) {
      accentColor.copy(alpha = 0.42f)
    } else {
      MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
    }
  val iconTint =
    if (isActive) {
      accentColor
    } else {
      MaterialTheme.colorScheme.onSurfaceVariant
    }

  Surface(
    onClick = onClick,
    enabled = enabled,
    shape = RoundedCornerShape(16.dp),
    color = containerColor,
    border = BorderStroke(1.dp, borderColor),
    modifier = modifier.defaultMinSize(minHeight = 96.dp),
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
      verticalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Box(
          modifier =
            Modifier.size(32.dp)
              .clip(CircleShape)
              .background(iconTint.copy(alpha = 0.15f)),
          contentAlignment = Alignment.Center,
        ) {
          if (isLoading) {
            CircularProgressIndicator(
              modifier = Modifier.size(16.dp),
              strokeWidth = 2.dp,
              color = iconTint,
            )
          } else {
            Icon(
              imageVector = icon,
              contentDescription = iconDescription,
              tint = iconTint,
              modifier = Modifier.size(18.dp),
            )
          }
        }

        if (!badgeText.isNullOrBlank()) {
          Surface(
            shape = RoundedCornerShape(50),
            color = iconTint.copy(alpha = 0.18f),
          ) {
            Text(
              text = badgeText,
              style = MonoDataStyle.copy(
                fontSize = MaterialTheme.typography.labelSmall.fontSize,
                fontWeight = FontWeight.Bold,
              ),
              color = iconTint,
              maxLines = 1,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            )
          }
        }
      }

      Spacer(Modifier.height(10.dp))

      Column {
        Text(
          text = title,
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.SemiBold,
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}

@Composable
fun RebootConfirmDialog(
  onDismiss: () -> Unit,
  onConfirm: () -> Unit,
  confirmButtonTag: String = "confirm_reboot_button",
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Reboot DS-3WR12C?") },
    text = {
      Text(
        "All Wi-Fi and wired devices will disconnect for roughly 35 seconds while the router restarts."
      )
    },
    confirmButton = {
      Button(
        onClick = onConfirm,
        colors = ButtonDefaults.buttonColors(containerColor = CoralAlert),
        modifier = Modifier.testTag(confirmButtonTag),
      ) {
        Text("Reboot Now")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Cancel") }
    },
  )
}
