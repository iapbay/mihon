package eu.kanade.presentation.reader.components

import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.theme.TachiyomiPreviewTheme
import eu.kanade.tachiyomi.ui.reader.setting.ReaderPreferences
import eu.kanade.tachiyomi.ui.reader.setting.ReaderPreferences.SpringLoadedSliderPosition
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.roundedfilled.PlayArrow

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

data class SpringLoadedSliderBounds(
    val maxBottomOffsetDp: Float,
    val maxSideOffsetDp: Float,
)

fun computeSpringLoadedSliderBounds(
    position: SpringLoadedSliderPosition,
    buttonSpacingDp: Int,
    buttonSizeDp: Int = ReaderPreferences.SpringLoadedSliderSize.MEDIUM.buttonSizeDp,
    iconSizeDp: Int = ReaderPreferences.SpringLoadedSliderSize.MEDIUM.iconSizeDp,
    containerWidthDp: Float,
    containerHeightDp: Float,
    topSafeInsetDp: Float,
    bottomSafeInsetDp: Float,
): SpringLoadedSliderBounds {
    val isVertical = position != SpringLoadedSliderPosition.BOTTOM
    val clampedSpacing = buttonSpacingDp.coerceIn(ReaderPreferences.SLIDER_BUTTON_SPACING_RANGE)
    val effectiveSpacing = clampedSpacing.coerceAtLeast(0).toFloat()
    val mainAxisBtnSize = (buttonSizeDp + clampedSpacing.coerceAtMost(0)).coerceAtLeast(iconSizeDp / 2).toFloat()
    val sliderWidthDp = if (isVertical) buttonSizeDp.toFloat() else mainAxisBtnSize * 2f + effectiveSpacing
    val sliderHeightDp = if (isVertical) mainAxisBtnSize * 2f + effectiveSpacing else buttonSizeDp.toFloat()

    val maxBottomOffsetDp = (containerHeightDp - topSafeInsetDp - bottomSafeInsetDp - sliderHeightDp)
        .coerceAtLeast(0f)
    val maxSideOffsetDp = if (isVertical) {
        (containerWidthDp / 2f - sliderWidthDp).coerceAtLeast(0f)
    } else {
        (containerWidthDp - sliderWidthDp).coerceAtLeast(0f)
    }

    return SpringLoadedSliderBounds(
        maxBottomOffsetDp = maxBottomOffsetDp,
        maxSideOffsetDp = maxSideOffsetDp,
    )
}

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

private const val CAPSULE_ALPHA = 0.04f
private const val HIGHLIGHTED_CAPSULE_ALPHA = 0.16f
private const val LOCKED_ALPHA = 0.15f

@Composable
fun SpringLoadedPageSlider(
    onPreviousPage: () -> Unit,
    onNextPage: () -> Unit,
    modifier: Modifier = Modifier,
    position: SpringLoadedSliderPosition = SpringLoadedSliderPosition.BOTTOM,
    bottomOffsetPercent: Int = 10,
    sideOffsetPercent: Int = 50,
    leftOffsetXDp: Int = ReaderPreferences.SLIDER_LEFT_OFFSET_X_DEFAULT,
    rightOffsetXDp: Int = ReaderPreferences.SLIDER_RIGHT_OFFSET_X_DEFAULT,
    buttonSpacingDp: Int = ReaderPreferences.SLIDER_BUTTON_SPACING_DEFAULT,
    buttonSizeDp: Int = ReaderPreferences.SpringLoadedSliderSize.MEDIUM.buttonSizeDp,
    iconSizeDp: Int = ReaderPreferences.SpringLoadedSliderSize.MEDIUM.iconSizeDp,
    opacityPercent: Int = 100,
    previewState: SliderPreviewState = SliderPreviewState.NONE,
    highlighted: Boolean = false,
    interactive: Boolean = true,
    inverted: Boolean = false,
    containerWidthDp: Float = 0f,
    containerHeightDp: Float = 0f,
    topSafeInsetDp: Float = 0f,
    bottomSafeInsetDp: Float = 0f,
) {
    val haptic = LocalHapticFeedback.current
    val currentOnPreviousPage by rememberUpdatedState(onPreviousPage)
    val currentOnNextPage by rememberUpdatedState(onNextPage)
    val currentPosition by rememberUpdatedState(position)
    val currentPreviewState by rememberUpdatedState(previewState)
    val currentInteractive by rememberUpdatedState(interactive)
    val currentInverted by rememberUpdatedState(inverted)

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

    val isVertical = position != SpringLoadedSliderPosition.BOTTOM
    val clampedSpacing = buttonSpacingDp.coerceIn(ReaderPreferences.SLIDER_BUTTON_SPACING_RANGE)
    val effectiveSpacing = clampedSpacing.coerceAtLeast(0)
    val mainAxisBtnSizeDp = (buttonSizeDp + clampedSpacing.coerceAtMost(0)).coerceAtLeast(iconSizeDp / 2)
    val buttonWidthDp = if (isVertical) buttonSizeDp else mainAxisBtnSizeDp
    val buttonHeightDp = if (isVertical) mainAxisBtnSizeDp else buttonSizeDp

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

    val opacityScale = (opacityPercent.coerceIn(10, 100) / 100f)
    val primaryColor = MaterialTheme.colorScheme.primary.copy(alpha = opacityScale)
    val baseCapsuleAlpha = if (highlighted) HIGHLIGHTED_CAPSULE_ALPHA else CAPSULE_ALPHA
    val capsuleColor = MaterialTheme.colorScheme.onSurface.copy(alpha = baseCapsuleAlpha * opacityScale)

    val bounds = computeSpringLoadedSliderBounds(
        position = position,
        buttonSpacingDp = buttonSpacingDp,
        buttonSizeDp = buttonSizeDp,
        iconSizeDp = iconSizeDp,
        containerWidthDp = containerWidthDp,
        containerHeightDp = containerHeightDp,
        topSafeInsetDp = topSafeInsetDp,
        bottomSafeInsetDp = bottomSafeInsetDp,
    )

    val actualBottomOffsetDp = bounds.maxBottomOffsetDp * (bottomOffsetPercent.coerceIn(0, 100) / 100f)
    val actualSideOffsetDp = bounds.maxSideOffsetDp * (sideOffsetPercent.coerceIn(0, 100) / 100f)
    val bottomBaseOffsetX = ((sideOffsetPercent.coerceIn(0, 100) / 100f) - 0.5f) * bounds.maxSideOffsetDp

    val offsetX = when (position) {
        SpringLoadedSliderPosition.BOTTOM -> when (effectiveMode) {
            SliderMode.Static -> bottomBaseOffsetX.dp
            SliderMode.PrevActive -> (bottomBaseOffsetX + leftOffsetXDp).dp
            SliderMode.NextActive -> (bottomBaseOffsetX + rightOffsetXDp).dp
        }
        SpringLoadedSliderPosition.LEFT -> actualSideOffsetDp.dp
        SpringLoadedSliderPosition.RIGHT -> (-actualSideOffsetDp).dp
    }
    val offsetY = when (position) {
        SpringLoadedSliderPosition.BOTTOM -> (-actualBottomOffsetDp).dp
        SpringLoadedSliderPosition.LEFT, SpringLoadedSliderPosition.RIGHT -> when (effectiveMode) {
            SliderMode.Static -> (-actualBottomOffsetDp).dp
            SliderMode.PrevActive -> (-actualBottomOffsetDp + leftOffsetXDp).dp
            SliderMode.NextActive -> (-actualBottomOffsetDp + rightOffsetXDp).dp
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
        val currentBounds = currentButtonBounds
        val rootPoint = coords.localToRoot(localPosition)

        val hitSlot = when {
            currentBounds.start != Rect.Zero && currentBounds.start.contains(rootPoint) -> ButtonSlot.Start
            currentBounds.end != Rect.Zero && currentBounds.end.contains(rootPoint) -> ButtonSlot.End
            else -> null
        } ?: return

        when (mode) {
            SliderMode.Static -> {
                currentBounds.clear()
                lockedSlot = hitSlot
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                when (hitSlot) {
                    ButtonSlot.Start -> {
                        mode = SliderMode.PrevActive
                        if (currentInverted) currentOnNextPage() else currentOnPreviousPage()
                    }
                    ButtonSlot.End -> {
                        mode = SliderMode.NextActive
                        if (currentInverted) currentOnPreviousPage() else currentOnNextPage()
                    }
                }
            }
            SliderMode.PrevActive -> {
                if (hitSlot != lockedSlot) {
                    lockedSlot = hitSlot
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    if (currentInverted) currentOnNextPage() else currentOnPreviousPage()
                }
            }
            SliderMode.NextActive -> {
                if (hitSlot != lockedSlot) {
                    lockedSlot = hitSlot
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    if (currentInverted) currentOnPreviousPage() else currentOnNextPage()
                }
            }
        }
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        val gestureExclusionModifier = if (isVertical) Modifier.systemGestureExclusion() else Modifier
        val highlightBorderModifier = if (highlighted) {
            Modifier.border(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.7f), CircleShape)
        } else {
            Modifier
        }
        val touchModifier = if (interactive) {
            Modifier.pointerInput(position) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    if (!currentInteractive || currentPreviewState != SliderPreviewState.NONE) return@awaitEachGesture
                    down.consume()

                    try {
                        handlePointerAt(down.position, isDown = true)
                        do {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id }
                            event.changes.forEach { it.consume() }
                            if (change == null || !change.pressed) break

                            handlePointerAt(change.position)
                        } while (event.changes.any { it.pressed })
                    } finally {
                        if (mode != SliderMode.Static) {
                            currentButtonBounds.clear()
                            mode = SliderMode.Static
                        }
                        lockedSlot = null
                    }
                }
            }
        } else {
            Modifier
        }

        Box(
            contentAlignment = Alignment.Center,
            modifier = modifier
                .offset(x = offsetX, y = offsetY)
                .then(gestureExclusionModifier)
                .clip(CircleShape)
                .background(capsuleColor)
                .then(highlightBorderModifier)
                .onGloballyPositioned { containerCoords = it }
                .then(touchModifier),
        ) {
            val startDirection = if (isVertical) TriangleDirection.Up else TriangleDirection.Left
            val endDirection = if (isVertical) TriangleDirection.Down else TriangleDirection.Right

            when (effectiveMode) {
                SliderMode.Static -> {
                    val staticContent: @Composable () -> Unit = {
                        TriangleButton(
                            direction = startDirection,
                            color = primaryColor,
                            buttonWidthDp = buttonWidthDp,
                            buttonHeightDp = buttonHeightDp,
                            iconSizeDp = iconSizeDp,
                            onBoundsChanged = { buttonBounds.start = it },
                        )
                        TriangleButton(
                            direction = endDirection,
                            color = primaryColor,
                            buttonWidthDp = buttonWidthDp,
                            buttonHeightDp = buttonHeightDp,
                            iconSizeDp = iconSizeDp,
                            onBoundsChanged = { buttonBounds.end = it },
                        )
                    }
                    if (isVertical) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(effectiveSpacing.dp),
                        ) {
                            staticContent()
                        }
                    } else {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(effectiveSpacing.dp),
                        ) {
                            staticContent()
                        }
                    }
                }
                SliderMode.PrevActive, SliderMode.NextActive -> {
                    val activeDirection = if (effectiveMode == SliderMode.PrevActive) startDirection else endDirection
                    val lockedColor = primaryColor.copy(alpha = primaryColor.alpha * LOCKED_ALPHA)
                    val startColor = if (effectiveLockedSlot == ButtonSlot.Start) lockedColor else primaryColor
                    val endColor = if (effectiveLockedSlot == ButtonSlot.End) lockedColor else primaryColor
                    val activeContent: @Composable () -> Unit = {
                        TriangleButton(
                            direction = activeDirection,
                            color = startColor,
                            buttonWidthDp = buttonWidthDp,
                            buttonHeightDp = buttonHeightDp,
                            iconSizeDp = iconSizeDp,
                            onBoundsChanged = { buttonBounds.start = it },
                        )
                        TriangleButton(
                            direction = activeDirection,
                            color = endColor,
                            buttonWidthDp = buttonWidthDp,
                            buttonHeightDp = buttonHeightDp,
                            iconSizeDp = iconSizeDp,
                            onBoundsChanged = { buttonBounds.end = it },
                        )
                    }
                    if (isVertical) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(effectiveSpacing.dp),
                        ) {
                            activeContent()
                        }
                    } else {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(effectiveSpacing.dp),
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
fun SpringLoadedSliderHalfScreenGuide(
    position: SpringLoadedSliderPosition,
    text: String,
    modifier: Modifier = Modifier,
) {
    if (position == SpringLoadedSliderPosition.BOTTOM) return
    val alignment = if (position == SpringLoadedSliderPosition.LEFT) {
        Alignment.CenterStart
    } else {
        Alignment.CenterEnd
    }
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Box(modifier = modifier.fillMaxSize()) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .align(alignment)
                    .fillMaxWidth(0.5f)
                    .fillMaxHeight()
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.08f))
                    .border(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                    ),
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.9f),
                ) {
                    Text(
                        text = text,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    )
                }
            }
        }
    }
}

@Composable
fun SpringLoadedSliderDragOverlay(
    position: SpringLoadedSliderPosition,
    doneText: String,
    bottomHintText: String,
    onDragDeltaDp: (dxDp: Float, dyDp: Float) -> Unit,
    onDragFinished: () -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val currentOnDragDeltaDp by rememberUpdatedState(onDragDeltaDp)
    val currentOnDragFinished by rememberUpdatedState(onDragFinished)

    Box(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(position) {
                detectDragGestures(
                    onDragEnd = { currentOnDragFinished() },
                    onDragCancel = { currentOnDragFinished() },
                ) { change, dragAmount ->
                    change.consume()
                    val dxDp = with(density) { dragAmount.x.toDp().value }
                    val dyDp = with(density) { dragAmount.y.toDp().value }
                    currentOnDragDeltaDp(dxDp, dyDp)
                }
            },
    ) {
        if (position == SpringLoadedSliderPosition.BOTTOM) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.9f),
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 16.dp),
            ) {
                Text(
                    text = bottomHintText,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                )
            }
        }

        Button(
            onClick = onDone,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(top = 16.dp),
        ) {
            Text(text = doneText)
        }
    }
}

@Composable
private fun TriangleButton(
    direction: TriangleDirection,
    color: Color,
    buttonWidthDp: Int,
    buttonHeightDp: Int,
    iconSizeDp: Int,
    onBoundsChanged: (Rect) -> Unit,
) {
    val rotation = when (direction) {
        TriangleDirection.Right -> 0f
        TriangleDirection.Down -> 90f
        TriangleDirection.Left -> 180f
        TriangleDirection.Up -> -90f
    }
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(width = buttonWidthDp.dp, height = buttonHeightDp.dp)
            .onGloballyPositioned { onBoundsChanged(it.boundsInRoot()) },
    ) {
        Icon(
            imageVector = MaterialSymbols.RoundedFilled.PlayArrow,
            contentDescription = null,
            tint = color,
            modifier = Modifier
                .size(iconSizeDp.dp)
                .rotate(rotation),
        )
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
