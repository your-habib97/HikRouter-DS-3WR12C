package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.PlusJakartaSansFontFamily
import kotlin.math.abs
import kotlin.math.roundToInt

@Immutable
data class NavTabItem(
  val route: String,
  val label: String,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
)

/**
 * Full pitch-dark overlay displaying ONLY the large bare animated tab icon centered on screen
 * while the user actively scrubs across the floating dock (matching the reference video).
 */
@Composable
fun FloatingScrubPreviewOverlay(
  visible: Boolean,
  previewTab: NavTabItem?,
  @Suppress("UNUSED_PARAMETER") isDarkTheme: Boolean,
  modifier: Modifier = Modifier,
) {
  AnimatedVisibility(
    visible = visible && previewTab != null,
    enter = fadeIn(animationSpec = tween(durationMillis = 220)),
    exit = fadeOut(animationSpec = tween(durationMillis = 260)),
    modifier = modifier.fillMaxSize(),
  ) {
    // Pure solid black backdrop so only the large center icon and bottom dock remain visible.
    Box(
      modifier = Modifier.fillMaxSize().background(Color(0xFF000000)),
      contentAlignment = Alignment.Center,
    ) {
      if (previewTab != null) {
        AnimatedContent(
          targetState = previewTab,
          transitionSpec = {
            (scaleIn(
              initialScale = 0.78f,
              animationSpec =
                spring(
                  dampingRatio = Spring.DampingRatioLowBouncy,
                  stiffness = Spring.StiffnessLow,
                ),
            ) + fadeIn(tween(200))) togetherWith
              (scaleOut(targetScale = 0.82f, animationSpec = tween(150)) + fadeOut(tween(150)))
          },
          label = "scrub_center_icon",
        ) { tab ->
          // Bare large ash-tinted animated icon — zero circle box or halo behind it.
          AnimatedTabIcon(
            route = tab.route,
            tint = Color(0xFF8C929C),
            isActive = true,
            playTrigger = tab.route.hashCode(),
            iconSize = 86.dp,
            durationOverrideMs = SCRUB_PREVIEW_ICON_DURATION_MS,
          )
        }
      }
    }
  }
}

/**
 * Floating capsule dock matching the clean v34 Material 3 style:
 * - Soft green active pill (secondaryContainer / onSecondaryContainer) with smooth spring slide.
 * - Custom per-tab Canvas animations on tap and scrub (no liquid-glass border or distortion).
 * - Hovering rounded tooltip label directly above the active tab slot during scrub.
 */
@Composable
fun FloatingScrubNavBar(
  tabs: List<NavTabItem>,
  selectedIndex: Int,
  onSelectTab: (String) -> Unit,
  onScrubStateChange: (isScrubbing: Boolean, previewIndex: Int) -> Unit,
  modifier: Modifier = Modifier,
) {
  if (tabs.isEmpty()) return

  val haptic = LocalHapticFeedback.current
  val density = LocalDensity.current
  val viewConfig = LocalViewConfiguration.current

  val lastIdx = (tabs.size - 1).coerceAtLeast(0)
  val clampedSelected = selectedIndex.coerceIn(0, lastIdx)

  var isScrubbing by remember { mutableStateOf(false) }
  var scrubFraction by remember { mutableFloatStateOf(clampedSelected.toFloat()) }
  var scrubIndex by remember { mutableIntStateOf(clampedSelected) }
  var iconPlayTrigger by remember { mutableIntStateOf(0) }
  var isTapPlayback by remember { mutableStateOf(false) }
  var innerWidthPx by remember { mutableFloatStateOf(0f) }
  var tooltipWidthPx by remember { mutableFloatStateOf(0f) }

  val targetPosition = if (isScrubbing) scrubFraction else clampedSelected.toFloat()
  val animatedPosition by
    animateFloatAsState(
      targetValue = targetPosition,
      animationSpec =
        if (isScrubbing) {
          spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessHigh)
        } else {
          spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessLow)
        },
      label = "floating_nav_thumb_pos",
    )

  val activeHighlightIndex = if (isScrubbing) scrubIndex else clampedSelected
  val slotWidthPx = if (tabs.isNotEmpty()) innerWidthPx / tabs.size.toFloat() else 0f
  val thumbHorizontalInsetPx = with(density) { 4.dp.toPx() }
  val dockHorizontalPaddingPx = with(density) { 6.dp.toPx() }

  val dockShape = RoundedCornerShape(31.dp)
  val pillShape = RoundedCornerShape(25.dp)

  Column(
    modifier =
      modifier
        .fillMaxWidth()
        .navigationBarsPadding()
        .padding(start = 20.dp, end = 20.dp, bottom = 12.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    // Floating tooltip pill hovering directly above the scrubbed tab slot.
    Box(
      modifier = Modifier.fillMaxWidth().widthIn(max = 380.dp).height(44.dp),
      contentAlignment = Alignment.BottomStart,
    ) {
      val maxOffsetX =
        (innerWidthPx + dockHorizontalPaddingPx * 2f - tooltipWidthPx).coerceAtLeast(0f)
      val idealCenterX =
        dockHorizontalPaddingPx + (animatedPosition + 0.5f) * slotWidthPx - tooltipWidthPx / 2f
      val tooltipOffsetX = idealCenterX.coerceIn(0f, maxOffsetX).roundToInt()

      androidx.compose.animation.AnimatedVisibility(
        visible = isScrubbing,
        enter =
          fadeIn(tween(190)) +
            scaleIn(
              initialScale = 0.85f,
              animationSpec =
                spring(
                  dampingRatio = Spring.DampingRatioMediumBouncy,
                  stiffness = Spring.StiffnessLow,
                ),
            ) +
            slideInVertically(initialOffsetY = { it / 2 }, animationSpec = tween(210)),
        exit =
          fadeOut(tween(170)) +
            scaleOut(targetScale = 0.88f, animationSpec = tween(170)) +
            slideOutVertically(targetOffsetY = { it / 2 }, animationSpec = tween(170)),
        modifier =
          Modifier
            .offset { IntOffset(tooltipOffsetX, 0) }
            .onSizeChanged { tooltipWidthPx = it.width.toFloat() },
      ) {
        val activeTab = tabs[scrubIndex.coerceIn(0, lastIdx)]
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = MaterialTheme.colorScheme.secondaryContainer,
          contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
          shadowElevation = 6.dp,
        ) {
          AnimatedContent(
            targetState = activeTab.label,
            transitionSpec = {
              (fadeIn(tween(170)) + slideInVertically(tween(170)) { 6 }) togetherWith
                (fadeOut(tween(120)) + slideOutVertically(tween(120)) { -6 })
            },
            label = "floating_nav_tooltip_label",
          ) { label ->
            Text(
              text = label,
              style =
                MaterialTheme.typography.labelLarge.copy(
                  fontFamily = PlusJakartaSansFontFamily,
                  fontWeight = FontWeight.SemiBold,
                  fontSize = 13.sp,
                ),
              maxLines = 1,
              softWrap = false,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
            )
          }
        }
      }
    }

    Spacer(Modifier.height(8.dp))

    // Clean v34 Material 3 floating capsule dock.
    Surface(
      modifier =
        Modifier
          .fillMaxWidth()
          .widthIn(max = 380.dp)
          .height(62.dp)
          .shadow(
            elevation = if (isScrubbing) 14.dp else 8.dp,
            shape = dockShape,
            ambientColor = Color.Black.copy(alpha = 0.22f),
            spotColor = Color.Black.copy(alpha = 0.22f),
          ),
      shape = dockShape,
      color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.96f),
      border =
        BorderStroke(
          width = 1.dp,
          color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
        ),
    ) {
      Box(
        modifier =
          Modifier
            .fillMaxSize()
            .padding(horizontal = 6.dp, vertical = 6.dp)
            .onSizeChanged { innerWidthPx = it.width.toFloat() }
            .pointerInput(tabs, clampedSelected) {
              val touchSlop = viewConfig.touchSlop
              val scrubThreshold = touchSlop * 0.55f

              fun xToFraction(x: Float): Float {
                if (size.width <= 0 || tabs.size <= 1) return 0f
                val slot = size.width.toFloat() / tabs.size.toFloat()
                return ((x / slot) - 0.5f).coerceIn(0f, lastIdx.toFloat())
              }

              fun xToIndex(x: Float): Int {
                if (size.width <= 0 || tabs.isEmpty()) return 0
                val slot = size.width.toFloat() / tabs.size.toFloat()
                return (x / slot).toInt().coerceIn(0, lastIdx)
              }

              awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Main)
                val downX = down.position.x
                var scrubbingNow = false
                var currentIdx = xToIndex(downX)
                var latestX = downX
                var completedNormally = false

                try {
                  while (true) {
                    val event = awaitPointerEvent(pass = PointerEventPass.Main)
                    val change =
                      event.changes.firstOrNull { it.id == down.id } ?: event.changes.firstOrNull()
                    if (change == null) break

                    latestX = change.position.x
                    if (!change.pressed) {
                      change.consume()
                      completedNormally = true
                      break
                    }

                    val dx = abs(latestX - downX)
                    if (!scrubbingNow && dx > scrubThreshold) {
                      scrubbingNow = true
                      isScrubbing = true
                      currentIdx = xToIndex(latestX)
                      scrubIndex = currentIdx
                      scrubFraction = xToFraction(latestX)
                      isTapPlayback = false
                      iconPlayTrigger++
                      haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                      onScrubStateChange(true, currentIdx)
                    }

                    if (scrubbingNow) {
                      change.consume()
                      scrubFraction = xToFraction(latestX)
                      val nextIdx = xToIndex(latestX)
                      if (nextIdx != currentIdx) {
                        currentIdx = nextIdx
                        scrubIndex = nextIdx
                        isTapPlayback = false
                        iconPlayTrigger++
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onScrubStateChange(true, nextIdx)
                      }
                    }
                  }
                } finally {
                  if (scrubbingNow) {
                    val targetRoute = tabs[currentIdx.coerceIn(0, lastIdx)].route
                    isScrubbing = false
                    onScrubStateChange(false, currentIdx)
                    if (completedNormally) {
                      isTapPlayback = false
                      iconPlayTrigger++
                      if (currentIdx != clampedSelected) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                      }
                      onSelectTab(targetRoute)
                    }
                  } else if (completedNormally) {
                    val tappedIdx = xToIndex(latestX)
                    isTapPlayback = true
                    iconPlayTrigger++
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onSelectTab(tabs[tappedIdx.coerceIn(0, lastIdx)].route)
                  }
                }
              }
            },
      ) {
        // Soft light-green sliding indicator pill (v34 style, no glass border or stretch).
        if (slotWidthPx > 0f) {
          val thumbWidthDp =
            with(density) { (slotWidthPx - thumbHorizontalInsetPx * 2f).coerceAtLeast(38f).toDp() }
          val thumbOffsetXPx =
            (animatedPosition * slotWidthPx + thumbHorizontalInsetPx).roundToInt()

          Box(
            modifier =
              Modifier
                .offset { IntOffset(thumbOffsetXPx, 0) }
                .width(thumbWidthDp)
                .fillMaxHeight()
                .clip(pillShape)
                .background(color = MaterialTheme.colorScheme.secondaryContainer),
          )
        }

        // Icon slots (>= 48dp touch height, custom per-tab animations & full accessibility).
        Row(
          modifier = Modifier.fillMaxSize(),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          tabs.forEachIndexed { index, tab ->
            val isHighlighted = index == activeHighlightIndex
            val isCurrent = index == clampedSelected

            val iconScale by
              animateFloatAsState(
                targetValue =
                  when {
                    isScrubbing && isHighlighted -> 1.12f
                    isHighlighted -> 1.05f
                    else -> 1f
                  },
                animationSpec =
                  spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessLow,
                  ),
                label = "floating_nav_icon_scale_${tab.route}",
              )

            val iconTint by
              animateColorAsState(
                targetValue =
                  if (isHighlighted) MaterialTheme.colorScheme.onSecondaryContainer
                  else MaterialTheme.colorScheme.onSurfaceVariant,
                animationSpec =
                  tween(
                    durationMillis = if (isTapPlayback) 460 else 260,
                    easing = FastOutSlowInEasing,
                  ),
                label = "floating_nav_icon_tint_${tab.route}",
              )

            Box(
              modifier =
                Modifier
                  .weight(1f)
                  .fillMaxHeight()
                  .testTag("nav_${tab.route}")
                  .semantics {
                    role = Role.Tab
                    selected = isCurrent
                    contentDescription = tab.label
                    onClick(label = "Switch to ${tab.label}") {
                      isTapPlayback = true
                      iconPlayTrigger++
                      onSelectTab(tab.route)
                      true
                    }
                  },
              contentAlignment = Alignment.Center,
            ) {
              AnimatedTabIcon(
                route = tab.route,
                tint = iconTint,
                isActive = isHighlighted,
                playTrigger = if (isHighlighted) iconPlayTrigger else 0,
                iconSize = 24.dp,
                durationOverrideMs = if (isTapPlayback) tapTabIconDurationMs(tab.route) else null,
                modifier = Modifier.scale(iconScale),
              )
            }
          }
        }
      }
    }
  }
}
