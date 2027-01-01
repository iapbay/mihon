package eu.kanade.presentation.reader.components

import android.util.Log
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.theme.TachiyomiPreviewTheme
import eu.kanade.tachiyomi.ui.reader.setting.ReaderPreferences
import eu.kanade.tachiyomi.ui.reader.setting.ReaderPreferences.SpringLoadedSliderPosition

private const val TAG = "SpringSlider"

enum class SliderPreviewState {
    NONE,
    STATIC,
    ACTIVE_PREV,
    ACTIVE_NEXT,
}

data class SpringLoadedSliderPreview(
    val position: SpringLoadedSliderPosition,
    val state: SliderPreviewState,
)

private enum class SliderMode {
    Static,
    PrevActive,
    NextActive,
}

private enum class ButtonSlot {
    Start,
    End,
}

private enum class TriangleDirection {
    Left,
    Right,
    Up,
    Down,
}

private class ButtonBounds {
    var start: Rect = Rect.Zero
    var end: Rect = Rect.Zero

    fun clear() {
        start = Rect.Zero
        end = Rect.Zero
    }
}

private val ButtonSize = 44.dp
private val IconSize = 22.dp
private const val CapsuleAlpha = 0.04f
private const val LockedAlpha = 0.15f

@Composable
fun SpringLoadedPageSlider(
    onPreviousPage: () -> Unit,
    onNextPage: () -> Unit,
    modifier: Modifier = Modifier,
    position: SpringLoadedSliderPosition = SpringLoadedSliderPosition.BOTTOM,
    bottomOffsetDp: Int = ReaderPreferences.SLIDER_BOTTOM_OFFSET_DEFAULT,
    sideOffsetDp: Int = ReaderPreferences.SLIDER_BOTTOM_HORIZONTAL_CENTER,
    leftOffsetXDp: Int = ReaderPreferences.SLIDER_LEFT_OFFSET_X_DEFAULT,
    rightOffsetXDp: Int = ReaderPreferences.SLIDER_RIGHT_OFFSET_X_DEFAULT,
    buttonSpacingDp: Int = ReaderPreferences.SLIDER_BUTTON_SPACING_DEFAULT,
    previewState: SliderPreviewState = SliderPreviewState.NONE,
) {
    val haptic = LocalHapticFeedback.current
    val currentOnPreviousPage by rememberUpdatedState(onPreviousPage)
    val currentOnNextPage by rememberUpdatedState(onNextPage)
    val currentPosition by rememberUpdatedState(position)
    val currentPreviewState by rememberUpdatedState(previewState)

    var mode by remember { mutableStateOf(SliderMode.Static) }
    var lockedSlot by remember { mutableStateOf<ButtonSlot?>(null) }
    var containerCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val buttonBounds = remember(position) { ButtonBounds() }
    val currentButtonBounds by rememberUpdatedState(buttonBounds)

    var lastPosition by remember { mutableStateOf(position) }
    LaunchedEffect(position) {
        if (lastPosition != position) {
            Log.d(TAG, "Position changed: $lastPosition -> $position, resetting state")
            lastPosition = position
            mode = SliderMode.Static
            lockedSlot = null
        }
    }

    val buttonSpacing = buttonSpacingDp.coerceIn(ReaderPreferences.SLIDER_BUTTON_SPACING_RANGE).dp
    val effectiveMode = when (previewState) {
        SliderPreviewState.NONE -> mode
        SliderPreviewState.STATIC -> SliderMode.Static
        SliderPreviewState.ACTIVE_PREV -> SliderMode.PrevActive
        SliderPreviewState.ACTIVE_NEXT -> SliderMode.NextActive
    }
    val effectiveLockedSlot = when (previewState) {
        SliderPreviewState.NONE -> lockedSlot
        SliderPreviewState.STATIC -> null
        SliderPreviewState.ACTIVE_PREV -> ButtonSlot.Start
        SliderPreviewState.ACTIVE_NEXT -> ButtonSlot.End
    }

    val isVertical = position != SpringLoadedSliderPosition.BOTTOM
    val primaryColor = MaterialTheme.colorScheme.primary
    val capsuleColor = MaterialTheme.colorScheme.onSurface.copy(alpha = CapsuleAlpha)

    val bottomBaseOffsetX = (sideOffsetDp - ReaderPreferences.SLIDER_BOTTOM_HORIZONTAL_CENTER).dp
    val offsetX = when (position) {
        SpringLoadedSliderPosition.BOTTOM -> when (effectiveMode) {
            SliderMode.Static -> bottomBaseOffsetX
            SliderMode.PrevActive -> bottomBaseOffsetX + leftOffsetXDp.dp
            SliderMode.NextActive -> bottomBaseOffsetX + rightOffsetXDp.dp
        }
        SpringLoadedSliderPosition.LEFT -> sideOffsetDp.dp
        SpringLoadedSliderPosition.RIGHT -> (-sideOffsetDp).dp
    }
    val offsetY = when (position) {
        SpringLoadedSliderPosition.BOTTOM -> (-bottomOffsetDp).dp
        SpringLoadedSliderPosition.LEFT, SpringLoadedSliderPosition.RIGHT -> when (effectiveMode) {
            SliderMode.Static -> (-bottomOffsetDp).dp
            SliderMode.PrevActive -> (-bottomOffsetDp + leftOffsetXDp).dp
            SliderMode.NextActive -> (-bottomOffsetDp + rightOffsetXDp).dp
        }
    }

    fun handlePointerAt(localPosition: Offset, isDown: Boolean = false) {
        val coords = containerCoords ?: run {
            if (isDown) Log.d(TAG, "Down ignored: containerCoords is null")
            return
        }
        if (!coords.isAttached) {
            if (isDown) Log.d(TAG, "Down ignored: containerCoords is detached")
            return
        }
        val bounds = currentButtonBounds
        val rootPoint = coords.localToRoot(localPosition)

        if (isDown) {
            Log.d(
                TAG,
                "Down pos=$currentPosition mode=$mode local=$localPosition root=$rootPoint " +
                    "start=${bounds.start} end=${bounds.end}",
            )
        }

        val hitSlot = when {
            bounds.start != Rect.Zero && bounds.start.contains(rootPoint) -> ButtonSlot.Start
            bounds.end != Rect.Zero && bounds.end.contains(rootPoint) -> ButtonSlot.End
            else -> null
        } ?: return

        Log.d(TAG, "Hit slot=$hitSlot mode=$mode locked=$lockedSlot")

        when (mode) {
            SliderMode.Static -> {
                // Clear stale bounds from Static before the active 2-button layout reports its new rects
                bounds.clear()
                lockedSlot = hitSlot
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                when (hitSlot) {
                    ButtonSlot.Start -> {
                        mode = SliderMode.PrevActive
                        Log.d(TAG, "Trigger previousPage (initial)")
                        currentOnPreviousPage()
                    }
                    ButtonSlot.End -> {
                        mode = SliderMode.NextActive
                        Log.d(TAG, "Trigger nextPage (initial)")
                        currentOnNextPage()
                    }
                }
            }
            SliderMode.PrevActive -> {
                if (hitSlot != lockedSlot) {
                    lockedSlot = hitSlot
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    Log.d(TAG, "Trigger previousPage (repeat)")
                    currentOnPreviousPage()
                }
            }
            SliderMode.NextActive -> {
                if (hitSlot != lockedSlot) {
                    lockedSlot = hitSlot
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    Log.d(TAG, "Trigger nextPage (repeat)")
                    currentOnNextPage()
                }
            }
        }
    }

    // Keep physical left and right positions consistent even in RTL locales
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        val gestureExclusionModifier = if (isVertical) Modifier.systemGestureExclusion() else Modifier
        Box(
            contentAlignment = Alignment.Center,
            modifier = modifier
                .offset(x = offsetX, y = offsetY)
                .then(gestureExclusionModifier)
                .clip(CircleShape)
                .background(capsuleColor)
                .onGloballyPositioned { containerCoords = it }
                .pointerInput(position) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        if (currentPreviewState != SliderPreviewState.NONE) return@awaitEachGesture
                        down.consume()

                        try {
                            handlePointerAt(down.position, isDown = true)
                            do {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id }
                                // Consume all pointer events so touches never leak through to the reader viewer
                                event.changes.forEach { it.consume() }
                                if (change == null || !change.pressed) break

                                handlePointerAt(change.position)
                            } while (event.changes.any { it.pressed })
                        } finally {
                            // Only clear bounds when leaving an active layout so Static keeps its valid rects
                            if (mode != SliderMode.Static) {
                                currentButtonBounds.clear()
                                mode = SliderMode.Static
                            }
                            lockedSlot = null
                        }
                    }
                },
        ) {
            val startDirection = if (isVertical) TriangleDirection.Up else TriangleDirection.Left
            val endDirection = if (isVertical) TriangleDirection.Down else TriangleDirection.Right

            when (effectiveMode) {
                SliderMode.Static -> {
                    val staticContent: @Composable () -> Unit = {
                        TriangleButton(
                            direction = startDirection,
                            color = primaryColor,
                            onBoundsChanged = { buttonBounds.start = it },
                        )
                        TriangleButton(
                            direction = endDirection,
                            color = primaryColor,
                            onBoundsChanged = { buttonBounds.end = it },
                        )
                    }
                    if (isVertical) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(buttonSpacing),
                        ) {
                            staticContent()
                        }
                    } else {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(buttonSpacing),
                        ) {
                            staticContent()
                        }
                    }
                }
                SliderMode.PrevActive, SliderMode.NextActive -> {
                    val activeDirection = if (effectiveMode == SliderMode.PrevActive) startDirection else endDirection
                    val startColor = if (effectiveLockedSlot == ButtonSlot.Start) {
                        primaryColor.copy(alpha = LockedAlpha)
                    } else {
                        primaryColor
                    }
                    val endColor = if (effectiveLockedSlot == ButtonSlot.End) {
                        primaryColor.copy(alpha = LockedAlpha)
                    } else {
                        primaryColor
                    }
                    val activeContent: @Composable () -> Unit = {
                        TriangleButton(
                            direction = activeDirection,
                            color = startColor,
                            onBoundsChanged = { buttonBounds.start = it },
                        )
                        TriangleButton(
                            direction = activeDirection,
                            color = endColor,
                            onBoundsChanged = { buttonBounds.end = it },
                        )
                    }
                    if (isVertical) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(buttonSpacing),
                        ) {
                            activeContent()
                        }
                    } else {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(buttonSpacing),
                        ) {
                            activeContent()
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TriangleButton(
    direction: TriangleDirection,
    color: Color,
    onBoundsChanged: (Rect) -> Unit,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(ButtonSize)
            .onGloballyPositioned { onBoundsChanged(it.boundsInRoot()) },
    ) {
        Canvas(modifier = Modifier.size(IconSize)) {
            val path = Path().apply {
                when (direction) {
                    TriangleDirection.Left -> {
                        moveTo(size.width * 0.15f, size.height * 0.5f)
                        lineTo(size.width * 0.85f, size.height * 0.1f)
                        lineTo(size.width * 0.85f, size.height * 0.9f)
                    }
                    TriangleDirection.Right -> {
                        moveTo(size.width * 0.85f, size.height * 0.5f)
                        lineTo(size.width * 0.15f, size.height * 0.1f)
                        lineTo(size.width * 0.15f, size.height * 0.9f)
                    }
                    TriangleDirection.Up -> {
                        moveTo(size.width * 0.5f, size.height * 0.15f)
                        lineTo(size.width * 0.1f, size.height * 0.85f)
                        lineTo(size.width * 0.9f, size.height * 0.85f)
                    }
                    TriangleDirection.Down -> {
                        moveTo(size.width * 0.5f, size.height * 0.85f)
                        lineTo(size.width * 0.1f, size.height * 0.15f)
                        lineTo(size.width * 0.9f, size.height * 0.15f)
                    }
                }
                close()
            }
            drawPath(path = path, color = color)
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
                modifier = Modifier.padding(top = 80.dp, bottom = 16.dp, start = 16.dp, end = 16.dp),
            )
        }
    }
}
