package eu.kanade.tachiyomi.ui.reader.setting

import android.os.Build
import androidx.compose.ui.graphics.BlendMode
import dev.icerock.moko.resources.StringResource
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import eu.kanade.tachiyomi.ui.reader.viewer.webgpu.WebGpuShader
import eu.kanade.tachiyomi.ui.reader.viewer.webgpu.WebGpuShaders
import tachiyomi.core.common.preference.Preference
import tachiyomi.core.common.preference.PreferenceStore
import tachiyomi.core.common.preference.getEnum
import tachiyomi.core.common.preference.getEnumSet
import tachiyomi.i18n.MR

@Inject
@SingleIn(AppScope::class)
class ReaderPreferences(
    preferenceStore: PreferenceStore,
) {

    // region General

    val pageTransitions: Preference<Boolean> = preferenceStore.getBoolean("pref_enable_transitions_key", true)

    val loadAheadOnlyOverWifi: Preference<Boolean> = preferenceStore.getBoolean(
        "pref_reader_load_ahead_only_over_wifi",
        true,
    )

    val flashOnPageChange: Preference<Boolean> = preferenceStore.getBoolean("pref_reader_flash", false)

    val flashDurationMillis: Preference<Int> = preferenceStore.getInt("pref_reader_flash_duration", MILLI_CONVERSION)

    val flashPageInterval: Preference<Int> = preferenceStore.getInt("pref_reader_flash_interval", 1)

    val flashColor: Preference<FlashColor> = preferenceStore.getEnum("pref_reader_flash_mode", FlashColor.BLACK)

    val doubleTapAnimSpeed: Preference<Int> = preferenceStore.getInt("pref_double_tap_anim_speed", 500)

    val showPageNumber: Preference<Boolean> = preferenceStore.getBoolean("pref_show_page_number_key", true)

    val verticalNavigator: Preference<Set<ReadingMode>> = preferenceStore.getEnumSet(
        "pref_vertical_navigator",
        emptySet(),
    )

    val verticalNavigatorOnLeft: Preference<Boolean> = preferenceStore.getBoolean(
        "pref_vertical_navigator_on_left",
        false,
    )

    val verticalNavigatorHeight: Preference<Int> = preferenceStore.getInt(
        "pref_vertical_navigator_height",
        65,
    )

    val showReadingMode: Preference<Boolean> = preferenceStore.getBoolean("pref_show_reading_mode", true)

    val fullscreen: Preference<Boolean> = preferenceStore.getBoolean("fullscreen", true)

    val drawUnderCutout: Preference<Boolean> = preferenceStore.getBoolean("cutout_short", true)

    val keepScreenOn: Preference<Boolean> = preferenceStore.getBoolean("pref_keep_screen_on_key", false)

    val defaultReadingMode: Preference<Int> = preferenceStore.getInt(
        "pref_default_reading_mode_key",
        ReadingMode.RIGHT_TO_LEFT.flagValue,
    )

    val defaultOrientationType: Preference<Int> = preferenceStore.getInt(
        "pref_default_orientation_type_key",
        ReaderOrientation.FREE.flagValue,
    )

    val webtoonDoubleTapZoomEnabled: Preference<Boolean> = preferenceStore.getBoolean(
        "pref_enable_double_tap_zoom_webtoon",
        true,
    )

    val imageScaleType: Preference<Int> = preferenceStore.getInt("pref_image_scale_type_key", 1)

    val zoomStart: Preference<Int> = preferenceStore.getInt("pref_zoom_start_key", 1)

    val readerTheme: Preference<Int> = preferenceStore.getInt("pref_reader_theme_key", 1)

    val alwaysShowChapterTransition: Preference<Boolean> = preferenceStore.getBoolean(
        "always_show_chapter_transition",
        true,
    )

    val cropBorders: Preference<Boolean> = preferenceStore.getBoolean("crop_borders", false)

    val navigateToPan: Preference<Boolean> = preferenceStore.getBoolean("navigate_pan", true)

    val landscapeZoom: Preference<Boolean> = preferenceStore.getBoolean("landscape_zoom", true)

    val cropBordersWebtoon: Preference<Boolean> = preferenceStore.getBoolean("crop_borders_webtoon", false)

    val webtoonSidePadding: Preference<Int> = preferenceStore.getInt("webtoon_side_padding", WEBTOON_PADDING_MIN)

    val readerHideThreshold: Preference<ReaderHideThreshold> = preferenceStore.getEnum(
        "reader_hide_threshold",
        ReaderHideThreshold.LOW,
    )

    val folderPerManga: Preference<Boolean> = preferenceStore.getBoolean("create_folder_per_manga", false)

    val skipRead: Preference<Boolean> = preferenceStore.getBoolean("skip_read", false)

    val skipFiltered: Preference<Boolean> = preferenceStore.getBoolean("skip_filtered", true)

    val skipDupe: Preference<Boolean> = preferenceStore.getBoolean("skip_dupe", false)

    val webtoonDisableZoomOut: Preference<Boolean> = preferenceStore.getBoolean("webtoon_disable_zoom_out", false)

    // endregion

    // region Split two-page spread

    val dualPageSplitPaged: Preference<Boolean> = preferenceStore.getBoolean("pref_dual_page_split", false)

    val dualPageInvertPaged: Preference<Boolean> = preferenceStore.getBoolean("pref_dual_page_invert", false)

    val dualPageSplitWebtoon: Preference<Boolean> = preferenceStore.getBoolean("pref_dual_page_split_webtoon", false)

    val dualPageInvertWebtoon: Preference<Boolean> = preferenceStore.getBoolean("pref_dual_page_invert_webtoon", false)

    val dualPageRotateToFit: Preference<Boolean> = preferenceStore.getBoolean("pref_dual_page_rotate", false)

    val dualPageRotateToFitInvert: Preference<Boolean> = preferenceStore.getBoolean(
        "pref_dual_page_rotate_invert",
        false,
    )

    val dualPageRotateToFitWebtoon: Preference<Boolean> = preferenceStore.getBoolean(
        "pref_dual_page_rotate_webtoon",
        false,
    )

    val dualPageRotateToFitInvertWebtoon: Preference<Boolean> = preferenceStore.getBoolean(
        "pref_dual_page_rotate_invert_webtoon",
        false,
    )

    val dualPageView: Preference<DualPageView> = preferenceStore.getEnum(
        "pref_dual_page_view",
        DualPageView.NEVER,
    )

    // endregion

    // region Color filter

    val customBrightness: Preference<Boolean> = preferenceStore.getBoolean("pref_custom_brightness_key", false)

    val customBrightnessValue: Preference<Int> = preferenceStore.getInt("custom_brightness_value", 0)

    val colorFilter: Preference<Boolean> = preferenceStore.getBoolean("pref_color_filter_key", false)

    val colorFilterValue: Preference<Int> = preferenceStore.getInt("color_filter_value", 0)

    val colorFilterMode: Preference<Int> = preferenceStore.getInt("color_filter_mode", 0)

    val grayscale: Preference<Boolean> = preferenceStore.getBoolean("pref_grayscale", false)

    val invertedColors: Preference<Boolean> = preferenceStore.getBoolean("pref_inverted_colors", false)

    // endregion

    // region Controls

    val readWithLongTap: Preference<Boolean> = preferenceStore.getBoolean("reader_long_tap", true)

    val readWithVolumeKeys: Preference<Boolean> = preferenceStore.getBoolean("reader_volume_keys", false)

    val readWithVolumeKeysInverted: Preference<Boolean> = preferenceStore.getBoolean(
        "reader_volume_keys_inverted",
        false,
    )

    val navigationModePager: Preference<Int> = preferenceStore.getInt("reader_navigation_mode_pager", 0)

    val navigationModeWebtoon: Preference<Int> = preferenceStore.getInt("reader_navigation_mode_webtoon", 0)

    val pagerNavInverted: Preference<TappingInvertMode> = preferenceStore.getEnum(
        "reader_tapping_inverted",
        TappingInvertMode.NONE,
    )

    val webtoonNavInverted: Preference<TappingInvertMode> = preferenceStore.getEnum(
        "reader_tapping_inverted_webtoon",
        TappingInvertMode.NONE,
    )

    val showNavigationOverlayNewUser: Preference<Boolean> = preferenceStore.getBoolean(
        "reader_navigation_overlay_new_user",
        true,
    )

    val showNavigationOverlayOnStart: Preference<Boolean> = preferenceStore.getBoolean(
        "reader_navigation_overlay_on_start",
        false,
    )

    val autoScroll: Preference<Boolean> = preferenceStore.getBoolean("pref_reader_auto_scroll", false)

    val autoScrollInterval: Preference<Int> = preferenceStore.getInt("pref_reader_auto_scroll_interval", 8)

    val springLoadedSlider: Preference<Boolean> = preferenceStore.getBoolean("pref_reader_spring_loaded_slider", false)

    val springLoadedSliderPosition: Preference<SpringLoadedSliderPosition> = preferenceStore.getEnum(
        "pref_reader_spring_loaded_slider_position",
        SpringLoadedSliderPosition.BOTTOM,
    )

    val springLoadedSliderSyncVertical: Preference<Boolean> = preferenceStore.getBoolean(
        "pref_reader_spring_loaded_slider_sync_vertical",
        false,
    )

    val springLoadedSliderInvertMode: Preference<SpringLoadedSliderInvertMode> = preferenceStore.getEnum(
        "pref_reader_spring_loaded_slider_invert_mode",
        SpringLoadedSliderInvertMode.AUTO,
    )

    val springLoadedSliderSize: Preference<SpringLoadedSliderSize> = preferenceStore.getEnum(
        "pref_reader_spring_loaded_slider_size",
        SpringLoadedSliderSize.MEDIUM,
    )

    val springLoadedSliderOpacity: Preference<Int> = preferenceStore.getInt(
        "pref_reader_spring_loaded_slider_opacity",
        100,
    )

    private val springLoadedSliderActivePresetMap: Map<SpringLoadedSliderPosition, Preference<Int>> =
        SpringLoadedSliderPosition.entries.associateWith { position ->
            preferenceStore.getInt("pref_reader_spring_loaded_slider_active_preset_${position.name.lowercase()}", 0)
        }

    fun springLoadedSliderActivePreset(position: SpringLoadedSliderPosition): Preference<Int> =
        springLoadedSliderActivePresetMap.getValue(position)

    private val springLoadedSliderPrefsMap:
        Map<Triple<SpringLoadedSliderPosition, Boolean, Int>, SpringLoadedSliderModePrefs> =
        buildMap {
            SpringLoadedSliderPosition.entries.forEach { position ->
                listOf(false, true).forEach { isLandscape ->
                    (0..2).forEach { presetIndex ->
                        put(
                            Triple(position, isLandscape, presetIndex),
                            SpringLoadedSliderModePrefs(preferenceStore, position, isLandscape, presetIndex),
                        )
                    }
                }
            }
        }

    fun springLoadedSliderPrefs(
        position: SpringLoadedSliderPosition,
        isLandscape: Boolean,
        presetIndex: Int = 0,
    ): SpringLoadedSliderModePrefs {
        return springLoadedSliderPrefsMap.getValue(Triple(position, isLandscape, presetIndex))
    }

    fun setSpringLoadedSliderParam(
        position: SpringLoadedSliderPosition,
        isLandscape: Boolean,
        presetIndex: Int = 0,
        setter: SpringLoadedSliderModePrefs.() -> Unit,
    ) {
        if (springLoadedSliderSyncVertical.get() && position != SpringLoadedSliderPosition.BOTTOM) {
            springLoadedSliderPrefs(SpringLoadedSliderPosition.LEFT, isLandscape, presetIndex).setter()
            springLoadedSliderPrefs(SpringLoadedSliderPosition.RIGHT, isLandscape, presetIndex).setter()
        } else {
            springLoadedSliderPrefs(position, isLandscape, presetIndex).setter()
        }
    }

    fun syncVerticalSpringLoadedSliderParams(
        sourcePosition: SpringLoadedSliderPosition,
        isLandscape: Boolean,
        presetIndex: Int = 0,
    ) {
        if (sourcePosition == SpringLoadedSliderPosition.BOTTOM) return
        val source = springLoadedSliderPrefs(sourcePosition, isLandscape, presetIndex)
        val targetPosition = if (sourcePosition == SpringLoadedSliderPosition.LEFT) {
            SpringLoadedSliderPosition.RIGHT
        } else {
            SpringLoadedSliderPosition.LEFT
        }
        val target = springLoadedSliderPrefs(targetPosition, isLandscape, presetIndex)
        target.bottomOffset.set(source.bottomOffset.get())
        target.sideOffset.set(source.sideOffset.get())
        target.leftOffsetX.set(source.leftOffsetX.get())
        target.rightOffsetX.set(source.rightOffsetX.get())
        target.buttonSpacing.set(source.buttonSpacing.get())
    }

    enum class SpringLoadedSliderInvertMode(val titleRes: StringResource) {
        AUTO(MR.strings.pref_spring_loaded_slider_invert_auto),
        OFF(MR.strings.pref_spring_loaded_slider_invert_off),
        ON(MR.strings.pref_spring_loaded_slider_invert_on),
    }

    enum class SpringLoadedSliderSize(val titleRes: StringResource, val buttonSizeDp: Int, val iconSizeDp: Int) {
        SMALL(MR.strings.pref_spring_loaded_slider_size_small, 36, 18),
        MEDIUM(MR.strings.pref_spring_loaded_slider_size_medium, 44, 22),
        LARGE(MR.strings.pref_spring_loaded_slider_size_large, 52, 26),
    }

    // endregion

    // region WebGpu

    val transitionAnimation: Preference<TransitionAnimation> =
        preferenceStore.getEnum("webgpu_transition_animation", TransitionAnimation.BASIC)

    val transitionAnimationDual: Preference<TransitionAnimation> =
        preferenceStore.getEnum("webgpu_dual_transition_animation", TransitionAnimation.BASIC)

    val cutoutMode: Preference<CutoutMode> = preferenceStore.getEnum("webgpu_cutout_mode", CutoutMode.AVOID)

    val cutoutModeDual: Preference<CutoutMode> = preferenceStore.getEnum("webgpu_dual_cutout_mode", CutoutMode.IGNORE)

    val continuousMinWidth: Preference<Int> = preferenceStore.getInt("webgpu_continuous_minwidth", 100)

    val continuousGap: Preference<Int> = preferenceStore.getInt("webgpu_continuous_gap", 10)

    val fastRenderingOnly: Preference<Boolean> = preferenceStore.getBoolean("webgpu_fast_rendering_only", false)

    val holdUntilFinal: Preference<Boolean> = preferenceStore.getBoolean("webgpu_hold_until_final", false)

    val cropInsteadOfZoom: Preference<Boolean> = preferenceStore.getBoolean("webgpu_crop_instead_of_zoom", false)

    val disableDoubleTapGestures: Preference<Boolean> =
        preferenceStore.getBoolean("webgpu_disable_double_tap_gestures", false)

    /** In run order. */
    val imageFilters: Preference<List<WebGpuShader>> = preferenceStore.getObjectFromString(
        "webgpu_image_filters",
        emptyList(),
        WebGpuShaders::serialize,
        WebGpuShaders::deserialize,
    )

    /** In run order. */
    val tileFilters: Preference<List<WebGpuShader>> = preferenceStore.getObjectFromString(
        "webgpu_tile_filters",
        emptyList(),
        WebGpuShaders::serialize,
        WebGpuShaders::deserialize,
    )

    /** At most one; none for the default. */
    val upscaler: Preference<List<WebGpuShader>> = preferenceStore.getObjectFromString(
        "webgpu_upscaler",
        emptyList(),
        WebGpuShaders::serialize,
        WebGpuShaders::deserialize,
    )

    /** At most one; none for the default. */
    val downscaler: Preference<List<WebGpuShader>> = preferenceStore.getObjectFromString(
        "webgpu_downscaler",
        emptyList(),
        WebGpuShaders::serialize,
        WebGpuShaders::deserialize,
    )

    // endregion

    enum class FlashColor {
        BLACK,
        WHITE,
        WHITE_BLACK,
    }

    enum class TappingInvertMode(
        val titleRes: StringResource,
        val shouldInvertHorizontal: Boolean = false,
        val shouldInvertVertical: Boolean = false,
    ) {
        NONE(MR.strings.tapping_inverted_none),
        HORIZONTAL(
            MR.strings.tapping_inverted_horizontal,
            shouldInvertHorizontal = true,
        ),
        VERTICAL(
            MR.strings.tapping_inverted_vertical,
            shouldInvertVertical = true,
        ),
        BOTH(MR.strings.tapping_inverted_both, shouldInvertHorizontal = true, shouldInvertVertical = true),
    }

    /**
     * The [readerTheme] preference, stored as its [value].
     */
    enum class ReaderTheme(val value: Int) {
        WHITE(0),
        BLACK(1),
        GRAY(2),
        AUTOMATIC(3),
        ;

        companion object {
            fun fromValue(value: Int) = entries.find { it.value == value } ?: BLACK
        }
    }

    /**
     * The [imageScaleType] preference, stored as its [value], which is also the scale type the image view takes.
     */
    enum class ScaleType(val value: Int) {
        FIT_SCREEN(1),
        STRETCH(2),
        FIT_WIDTH(3),
        FIT_HEIGHT(4),
        ORIGINAL_SIZE(5),
        SMART_FIT(6),
        ;

        companion object {
            fun fromValue(value: Int) = entries.find { it.value == value } ?: FIT_SCREEN
        }
    }

    /**
     * The [zoomStart] preference, stored as its [value].
     */
    enum class ZoomStartType(val value: Int) {
        AUTOMATIC(1),
        LEFT(2),
        RIGHT(3),
        CENTER(4),
        ;

        companion object {
            fun fromValue(value: Int) = entries.find { it.value == value } ?: CENTER
        }
    }

    /**
     * The [navigationModePager] and [navigationModeWebtoon] preferences, stored as their [value].
     */
    enum class NavigationMode(val value: Int) {
        DEFAULT(0),
        L_SHAPED(1),
        KINDLISH(2),
        EDGE(3),
        RIGHT_AND_LEFT(4),
        DISABLED(5),
        ;

        companion object {
            fun fromValue(value: Int) = entries.find { it.value == value } ?: DEFAULT
        }
    }

    enum class ReaderHideThreshold(val threshold: Int) {
        HIGHEST(5),
        HIGH(13),
        LOW(31),
        LOWEST(47),
    }

    enum class TransitionAnimation(val titleRes: StringResource) {
        BASIC(MR.strings.transition_animation_basic),
        FLIP(MR.strings.transition_animation_flip),
        FLIP_LEFT(MR.strings.transition_animation_flip_left),
        FLIP_RIGHT(
            MR.strings.transition_animation_flip_right,
        ),
        STACK_LEFT(MR.strings.transition_animation_stack_left),
        STACK_RIGHT(MR.strings.transition_animation_stack_right),
        STACK_UP(
            MR.strings.transition_animation_stack_up,
        ),
        STACK_DOWN(MR.strings.transition_animation_stack_down),
        SPHERE(MR.strings.transition_animation_sphere),
        CUBE_INSIDE(
            MR.strings.transition_animation_cube_inside,
        ),
        CUBE_OUTSIDE(MR.strings.transition_animation_cube_outside),
        FADE(MR.strings.transition_animation_fade),
        FADE_WHITE(
            MR.strings.transition_animation_fade_white,
        ),
        NONE(MR.strings.transition_animation_none),
    }

    enum class CutoutMode(val titleRes: StringResource) {
        IGNORE(MR.strings.cutout_mode_ignore),
        AVOID(MR.strings.cutout_mode_avoid),
        SHIFT(MR.strings.cutout_mode_shift),
    }

    enum class DualPageView(val titleRes: StringResource) {
        NEVER(MR.strings.dual_page_view_never),
        ALWAYS(MR.strings.dual_page_view_always),
        WIDE(MR.strings.dual_page_view_wide),
    }

    enum class SpringLoadedSliderPosition(
        val titleRes: StringResource,
        val settingsTitleRes: StringResource,
    ) {
        BOTTOM(
            MR.strings.pref_spring_loaded_slider_position_bottom,
            MR.strings.pref_spring_loaded_slider_settings_bottom,
        ),
        LEFT(
            MR.strings.pref_spring_loaded_slider_position_left,
            MR.strings.pref_spring_loaded_slider_settings_left,
        ),
        RIGHT(
            MR.strings.pref_spring_loaded_slider_position_right,
            MR.strings.pref_spring_loaded_slider_settings_right,
        ),
    }

    class SpringLoadedSliderModePrefs(
        preferenceStore: PreferenceStore,
        position: SpringLoadedSliderPosition,
        isLandscape: Boolean,
        presetIndex: Int = 0,
    ) {
        private val orientationKey = if (isLandscape) "landscape" else "portrait"
        private val presetSuffix = if (presetIndex == 0) "" else "_p$presetIndex"
        private val posName = position.name.lowercase()
        private val keyPrefix = "pref_reader_spring_loaded_slider_percent_${orientationKey}_$posName$presetSuffix"
        private val baseKeyPrefix = "pref_reader_spring_loaded_slider_${orientationKey}_$posName$presetSuffix"

        init {
            preferenceStore.getInt("${baseKeyPrefix}_bottom_offset", 0).delete()
            preferenceStore.getInt("${baseKeyPrefix}_side_offset", 0).delete()
        }

        val defaultBottomOffset: Int = when {
            position == SpringLoadedSliderPosition.BOTTOM -> 10
            isLandscape -> 40
            else -> 20
        }

        val defaultSideOffset: Int = when {
            position == SpringLoadedSliderPosition.BOTTOM -> 50
            isLandscape -> 15
            else -> 50
        }

        val bottomOffset: Preference<Int> = preferenceStore.getInt(
            "${keyPrefix}_bottom_offset",
            defaultBottomOffset,
        )

        val sideOffset: Preference<Int> = preferenceStore.getInt(
            "${keyPrefix}_side_offset",
            defaultSideOffset,
        )

        val leftOffsetX: Preference<Int> = preferenceStore.getInt(
            "${baseKeyPrefix}_left_offset_x",
            SLIDER_LEFT_OFFSET_X_DEFAULT,
        )

        val rightOffsetX: Preference<Int> = preferenceStore.getInt(
            "${baseKeyPrefix}_right_offset_x",
            SLIDER_RIGHT_OFFSET_X_DEFAULT,
        )

        val buttonSpacing: Preference<Int> = preferenceStore.getInt(
            "${baseKeyPrefix}_button_spacing",
            SLIDER_BUTTON_SPACING_DEFAULT,
        )
    }

    companion object {
        const val WEBTOON_PADDING_MIN = 0
        const val WEBTOON_PADDING_MAX = 25

        const val SLIDER_LEFT_OFFSET_X_DEFAULT = -10
        const val SLIDER_RIGHT_OFFSET_X_DEFAULT = 10
        const val SLIDER_BUTTON_SPACING_DEFAULT = 16
        val SLIDER_BUTTON_SPACING_RANGE = -36..120

        const val MILLI_CONVERSION = 100

        val AUTO_SCROLL_INTERVALS = 1..30

        val TapZones = listOf(
            MR.strings.label_default,
            MR.strings.l_nav,
            MR.strings.kindlish_nav,
            MR.strings.edge_nav,
            MR.strings.right_and_left_nav,
            MR.strings.disabled_nav,
        )

        val ImageScaleType = listOf(
            MR.strings.scale_type_fit_screen,
            MR.strings.scale_type_stretch,
            MR.strings.scale_type_fit_width,
            MR.strings.scale_type_fit_height,
            MR.strings.scale_type_original_size,
            MR.strings.scale_type_smart_fit,
        )

        val ImageScaleTypeWebGpuViewer = listOf(
            MR.strings.scale_type_fit_screen,
            MR.strings.scale_type_fit_width,
            MR.strings.scale_type_fit_height,
            MR.strings.scale_type_original_size,
        )

        val ZoomStart = listOf(
            MR.strings.zoom_start_automatic,
            MR.strings.zoom_start_left,
            MR.strings.zoom_start_right,
            MR.strings.zoom_start_center,
        )

        val ColorFilterMode = buildList {
            addAll(
                listOf(
                    MR.strings.label_default to BlendMode.SrcOver,
                    MR.strings.filter_mode_multiply to BlendMode.Modulate,
                    MR.strings.filter_mode_screen to BlendMode.Screen,
                ),
            )
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                addAll(
                    listOf(
                        MR.strings.filter_mode_overlay to BlendMode.Overlay,
                        MR.strings.filter_mode_lighten to BlendMode.Lighten,
                        MR.strings.filter_mode_darken to BlendMode.Darken,
                    ),
                )
            }
        }
    }
}
