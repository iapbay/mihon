package eu.kanade.presentation.reader.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.theme.TachiyomiPreviewTheme
import kotlin.math.roundToInt

private enum class SliderState {
    Previous, Neutral, Next
}

/**
 * A dynamic spring-loaded scrubbing slider for continuous single-handed page turning.
 *
 * Sliding left/right changes state and triggers page turns with haptic feedback.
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
    var dragOffset by remember { mutableFloatStateOf(0f) }
    var currentState by remember { mutableStateOf(SliderState.Neutral) }

    val animatedOffset by animateFloatAsState(
        targetValue = if (isDragging) dragOffset else 0f,
        animationSpec = if (isDragging) {
            snap()
        } else {
            spring(
                dampingRatio = 0.7f,
                stiffness = Spring.StiffnessMedium,
            )
        },
        label = "SliderOffset",
    )

    val thresholdPx = with(density) { 32.dp.toPx() }
    val maxDragPx = with(density) { 72.dp.toPx() }

    // Keep physical left/right positions consistent even in RTL locales
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .height(56.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceContainer)
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        down.consume()
                        
                        isDragging = true
                        dragOffset = 0f
                        currentState = SliderState.Neutral

                        try {
                            do {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id }
                                // Consume all pointer events so touches never leak through to the reader viewer
                                event.changes.forEach { it.consume() }
                                if (change == null || !change.pressed) break

                                val rawOffset = change.position.x - down.position.x
                                dragOffset = rawOffset.coerceIn(-maxDragPx, maxDragPx)

                                when {
                                    dragOffset > thresholdPx -> {
                                        if (currentState != SliderState.Next) {
                                            currentState = SliderState.Next
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            currentOnNextPage()
                                        }
                                    }
                                    dragOffset < -thresholdPx -> {
                                        if (currentState != SliderState.Previous) {
                                            currentState = SliderState.Previous
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            currentOnPreviousPage()
                                        }
                                    }
                                    else -> {
                                        currentState = SliderState.Neutral
                                    }
                                }
                            } while (event.changes.any { it.pressed })
                        } finally {
                            isDragging = false
                            dragOffset = 0f
                            currentState = SliderState.Neutral
                        }
                    }
                },
        ) {
            AnimatedContent(
                targetState = currentState,
                modifier = Modifier.offset { IntOffset(animatedOffset.roundToInt(), 0) },
                transitionSpec = {
                    fadeIn(animationSpec = spring(stiffness = Spring.StiffnessMedium)) togetherWith
                        fadeOut(animationSpec = spring(stiffness = Spring.StiffnessMedium))
                },
                label = "SliderContent",
            ) { state ->
                val text = when (state) {
                    SliderState.Previous -> "<<"
                    SliderState.Neutral -> "<  0  >"
                    SliderState.Next -> ">>"
                }
                val color = when (state) {
                    SliderState.Previous, SliderState.Next -> MaterialTheme.colorScheme.primary
                    SliderState.Neutral -> MaterialTheme.colorScheme.onSurface
                }
                Text(
                    text = text,
                    color = color,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium,
                )
            }
        }
    }
}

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

