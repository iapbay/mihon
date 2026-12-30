package eu.kanade.presentation.reader.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.theme.TachiyomiPreviewTheme
import kotlin.math.roundToInt

/**
 * A 5-position spring-loaded scrubbing slider for continuous single-handed page turning.
 *
 * Positions: [0, 1] turn to the previous page, [2] is neutral, [3, 4] turn to the next page.
 */
@Composable
fun SpringLoadedPageSlider(
    onPreviousPage: () -> Unit,
    onNextPage: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val currentOnPreviousPage by rememberUpdatedState(onPreviousPage)
    val currentOnNextPage by rememberUpdatedState(onNextPage)

    var isDragging by remember { mutableStateOf(false) }
    var dragPosition by remember { mutableFloatStateOf(NEUTRAL_POSITION) }
    var currentDetent by remember { mutableIntStateOf(NEUTRAL_INDEX) }

    val animatedPosition by animateFloatAsState(
        targetValue = if (isDragging) dragPosition else NEUTRAL_POSITION,
        animationSpec = if (isDragging) {
            snap()
        } else {
            spring(
                dampingRatio = 0.7f,
                stiffness = Spring.StiffnessMedium,
            )
        },
        label = "SpringLoadedPageSliderPosition",
    )
    val currentAnimatedPosition by rememberUpdatedState(animatedPosition)

    val stepPx = with(density) { ((CAPSULE_WIDTH - TRACK_HORIZONTAL_PADDING * 2) / MAX_INDEX).toPx() }
    val thumbWidthPx = with(density) { THUMB_WIDTH.toPx() }

    val triggerForDetent: (Int) -> Unit = { detent ->
        when {
            detent < NEUTRAL_INDEX -> {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                currentOnPreviousPage()
            }
            detent > NEUTRAL_INDEX -> {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                currentOnNextPage()
            }
        }
    }

    // Keep physical left/right positions consistent even in RTL locales
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = modifier
                .width(CAPSULE_WIDTH)
                .height(CAPSULE_HEIGHT)
                .clip(CircleShape)
                .background(CAPSULE_BACKGROUND_COLOR)
                .border(width = 1.dp, color = CAPSULE_BORDER_COLOR, shape = CircleShape)
                .pointerInput(stepPx) {
                    if (stepPx <= 0f) return@pointerInput
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        down.consume()

                        val startPos = currentAnimatedPosition.coerceIn(MIN_POSITION, MAX_POSITION)
                        var activeDetent = startPos.roundToInt().coerceIn(MIN_INDEX, MAX_INDEX)
                        dragPosition = startPos
                        currentDetent = activeDetent
                        isDragging = true

                        try {
                            do {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id }
                                // Consume all pointer events so touches never leak through to the reader viewer
                                event.changes.forEach { it.consume() }
                                if (change == null || !change.pressed) break

                                val newPos = (startPos + (change.position.x - down.position.x) / stepPx)
                                    .coerceIn(MIN_POSITION, MAX_POSITION)
                                dragPosition = newPos

                                while (activeDetent > MIN_INDEX && newPos < activeDetent - 0.5f - DETENT_HYSTERESIS) {
                                    activeDetent--
                                    currentDetent = activeDetent
                                    triggerForDetent(activeDetent)
                                }
                                while (activeDetent < MAX_INDEX && newPos > activeDetent + 0.5f + DETENT_HYSTERESIS) {
                                    activeDetent++
                                    currentDetent = activeDetent
                                    triggerForDetent(activeDetent)
                                }
                            } while (event.changes.any { it.pressed })
                        } finally {
                            dragPosition = NEUTRAL_POSITION
                            currentDetent = NEUTRAL_INDEX
                            isDragging = false
                        }
                    }
                },
        ) {
            Box(
                contentAlignment = Alignment.CenterStart,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = TRACK_HORIZONTAL_PADDING),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(TRACK_HEIGHT)
                        .clip(CircleShape)
                        .background(TRACK_COLOR),
                )

                for (index in MIN_INDEX..MAX_INDEX) {
                    val isCenter = index == NEUTRAL_INDEX
                    val isActive = isDragging && index == currentDetent
                    val nodeSize = if (isCenter) CENTER_NODE_SIZE else SIDE_NODE_SIZE
                    val nodeSizePx = with(density) { nodeSize.toPx() }
                    val nodeColor = when {
                        isActive -> ACTIVE_NODE_COLOR
                        isCenter -> CENTER_NODE_COLOR
                        else -> SIDE_NODE_COLOR
                    }
                    Box(
                        modifier = Modifier
                            .offset {
                                IntOffset(
                                    x = (index * stepPx - nodeSizePx / 2f).roundToInt(),
                                    y = 0,
                                )
                            }
                            .size(nodeSize)
                            .clip(CircleShape)
                            .background(nodeColor),
                    )
                }

                Box(
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                x = (animatedPosition * stepPx - thumbWidthPx / 2f).roundToInt(),
                                y = 0,
                            )
                        }
                        .width(THUMB_WIDTH)
                        .height(THUMB_HEIGHT)
                        .clip(CircleShape)
                        .background(THUMB_COLOR),
                )
            }
        }
    }
}

private const val MIN_INDEX = 0
private const val NEUTRAL_INDEX = 2
private const val MAX_INDEX = 4
private const val MIN_POSITION = 0f
private const val NEUTRAL_POSITION = 2f
private const val MAX_POSITION = 4f
private const val DETENT_HYSTERESIS = 0.15f

private val CAPSULE_WIDTH = 220.dp
private val CAPSULE_HEIGHT = 44.dp
private val TRACK_HORIZONTAL_PADDING = 24.dp
private val TRACK_HEIGHT = 4.dp
private val CENTER_NODE_SIZE = 8.dp
private val SIDE_NODE_SIZE = 6.dp
private val THUMB_WIDTH = 32.dp
private val THUMB_HEIGHT = 22.dp

private val CAPSULE_BACKGROUND_COLOR = Color(0xB3121212)
private val CAPSULE_BORDER_COLOR = Color(0x24FFFFFF)
private val TRACK_COLOR = Color(0x38FFFFFF)
private val SIDE_NODE_COLOR = Color(0x66FFFFFF)
private val CENTER_NODE_COLOR = Color(0xA6FFFFFF)
private val ACTIVE_NODE_COLOR = Color.White
private val THUMB_COLOR = Color(0xEBFFFFFF)

@PreviewLightDark
@Composable
private fun SpringLoadedPageSliderPreview() {
    TachiyomiPreviewTheme {
        Surface {
            SpringLoadedPageSlider(
                onPreviousPage = {},
                onNextPage = {},
                modifier = Modifier.padding(16.dp),
            )
        }
    }
}
