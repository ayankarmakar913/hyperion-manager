package io.github.ayankarmakar913.hyperion.data

import android.content.Context
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.os.Build
import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray

enum class CacheLimitMode(val key: String) {
    SIZE("size"),
    COUNT("count");

    companion object {
        fun fromKey(key: String?): CacheLimitMode = if (key == "count") COUNT else SIZE
    }
}

enum class WallpaperSwitchMode(val key: String) {
    MANUAL("manual"),
    ON_OPEN("on_open"),
    TIMED("timed");

    companion object {
        fun fromKey(key: String?): WallpaperSwitchMode = when (key) {
            "on_open" -> ON_OPEN
            "timed", "1m", "5m", "15m" -> TIMED
            else -> MANUAL
        }
    }
}

enum class ThemeMode(val key: String) {
    SYSTEM("system"),
    LIGHT("light"),
    DARK("dark");

    companion object {
        fun fromKey(key: String?): ThemeMode = entries.firstOrNull { it.key == key } ?: SYSTEM
    }
}

enum class AppLanguage(
    val code: String,
    val nativeName: String,
    val englishName: String,
    val isRtl: Boolean = false,
) {
    EN("en", "English", "English"),
    HI("hi", "हिन्दी", "Hindi"),
    BN("bn", "বাংলা", "Bengali"),
    ZH("zh", "简体中文", "Chinese (Simplified)"),
    ZH_TW("zh-TW", "繁體中文", "Chinese (Traditional)"),
    ES("es", "Español", "Spanish"),
    AR("ar", "العربية", "Arabic", isRtl = true),
    FR("fr", "Français", "French"),
    PT("pt", "Português", "Portuguese"),
    RU("ru", "Русский", "Russian"),
    JA("ja", "日本語", "Japanese"),
    DE("de", "Deutsch", "German"),
    KO("ko", "한국어", "Korean"),
    IT("it", "Italiano", "Italian"),
    TR("tr", "Türkçe", "Turkish"),
    ID("id", "Bahasa Indonesia", "Indonesian"),
    VI("vi", "Tiếng Việt", "Vietnamese"),
    TH("th", "ไทย", "Thai"),
    NL("nl", "Nederlands", "Dutch"),
    PL("pl", "Polski", "Polish"),
    UK("uk", "Українська", "Ukrainian"),
    SV("sv", "Svenska", "Swedish"),
    EL("el", "Ελληνικά", "Greek"),
    CS("cs", "Čeština", "Czech"),
    RO("ro", "Română", "Romanian"),
    HU("hu", "Magyar", "Hungarian"),
    DA("da", "Dansk", "Danish"),
    FI("fi", "Suomi", "Finnish"),
    NO("no", "Norsk", "Norwegian"),
    TA("ta", "தமிழ்", "Tamil"),
    TE("te", "తెలుగు", "Telugu"),
    MR("mr", "मराठी", "Marathi"),
    UR("ur", "اردو", "Urdu", isRtl = true),
    MS("ms", "Bahasa Melayu", "Malay"),
    FIL("fil", "Filipino", "Filipino"),
    HE("he", "עברית", "Hebrew", isRtl = true),
    FA("fa", "فارسی", "Persian", isRtl = true),
    SW("sw", "Kiswahili", "Swahili");

    companion object {
        val sortedAlphabetically: List<AppLanguage> by lazy {
            entries.sortedBy { it.englishName.lowercase() }
        }

        fun fromCode(code: String?): AppLanguage = when (code?.trim()) {
            "zh-CN", "zh" -> ZH
            "zh-TW", "zh-HK", "zh-Hant" -> ZH_TW
            "tl", "fil" -> FIL
            "iw", "he" -> HE
            "nb", "nn", "no" -> NO
            else -> entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: EN
        }
    }
}

data class ColorSwatch(val name: String, val hex: String, val color: Color)

const val DEFAULT_TOGGLE_COLOR_HEX = "#34C759"
const val DEFAULT_BUTTON_COLOR_HEX = "#FF9500"
const val DEFAULT_ACCENT_COLOR_HEX = "#007AFF"

const val DEFAULT_GLASS_BLUR_DP = 2f
const val DEFAULT_GLASS_LENS_HEIGHT_DP = 12f
const val DEFAULT_GLASS_LENS_AMOUNT_DP = 24f
const val DEFAULT_GLASS_BRIGHTNESS = 0f
const val DEFAULT_GLASS_SATURATION = 1.0f
const val DEFAULT_GLASS_TINT_ALPHA = 0.32f
const val DEFAULT_GLASS_DEPTH_EFFECT = true
const val DEFAULT_GLASS_CHROMATIC_ABERRATION = true

const val DEFAULT_FROSTED_BLUR_DP = 16f
const val DEFAULT_FROSTED_TINT_ALPHA = 0.56f
const val DEFAULT_FROSTED_BRIGHTNESS = 0f
const val DEFAULT_FROSTED_SATURATION = 1.15f

val HYPERION_COLOR_SWATCHES: List<ColorSwatch> = listOf(
    ColorSwatch("Green", "#34C759", Color(0xFF34C759)),
    ColorSwatch("Yellow", "#FFCC00", Color(0xFFFFCC00)),
    ColorSwatch("Blue", "#007AFF", Color(0xFF007AFF)),
    ColorSwatch("Cyan", "#00B8D9", Color(0xFF00B8D9)),
    ColorSwatch("Indigo", "#5856D6", Color(0xFF5856D6)),
    ColorSwatch("Purple", "#AF52DE", Color(0xFFAF52DE)),
    ColorSwatch("Pink", "#FF2D55", Color(0xFFFF2D55)),
    ColorSwatch("Orange", "#FF9500", Color(0xFFFF9500)),
    ColorSwatch("Red", "#FF3B30", Color(0xFFFF3B30)),
    ColorSwatch("Mint", "#00C7BE", Color(0xFF00C7BE)),
    ColorSwatch("Teal", "#30B0C7", Color(0xFF30B0C7)),
    ColorSwatch("Sky", "#32ADE6", Color(0xFF32ADE6)),
    ColorSwatch("Navy", "#1D4ED8", Color(0xFF1D4ED8)),
    ColorSwatch("Emerald", "#10B981", Color(0xFF10B981)),
    ColorSwatch("Lime", "#84CC16", Color(0xFF84CC16)),
    ColorSwatch("Chartreuse", "#A3E635", Color(0xFFA3E635)),
    ColorSwatch("Gold", "#EAB308", Color(0xFFEAB308)),
    ColorSwatch("Amber", "#F59E0B", Color(0xFFF59E0B)),
    ColorSwatch("Coral", "#FF6B6B", Color(0xFFFF6B6B)),
    ColorSwatch("Rose", "#F43F5E", Color(0xFFF43F5E)),
    ColorSwatch("Magenta", "#D946EF", Color(0xFFD946EF)),
    ColorSwatch("Violet", "#7C3AED", Color(0xFF7C3AED)),
    ColorSwatch("Brown", "#A2845E", Color(0xFFA2845E)),
    ColorSwatch("Slate", "#64748B", Color(0xFF64748B)),
)

data class AppSettings(
    val liquidGlassEnabled: Boolean = false,
    val frostedGlassEnabled: Boolean = false,
    val progressiveStatusBlurEnabled: Boolean = false,
    val amoledEnabled: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val language: AppLanguage = AppLanguage.EN,
    val hapticsEnabled: Boolean = true,
    val touchSoundsEnabled: Boolean = true,
    val predictiveBackEnabled: Boolean = false,
    val toggleColorHex: String = DEFAULT_TOGGLE_COLOR_HEX,
    val buttonColorHex: String = DEFAULT_BUTTON_COLOR_HEX,
    val accentColorHex: String = DEFAULT_ACCENT_COLOR_HEX,
    val wallpaperEnabled: Boolean = false,
    val wallpapers: List<String> = emptyList(),
    val activeWallpaperIndex: Int = 0,
    val wallpaperDim: Float = 0.60f,
    val wallpaperBlur: Float = 0f,
    val wallpaperSwitchMode: WallpaperSwitchMode = WallpaperSwitchMode.MANUAL,
    val wallpaperIntervalHours: Int = 0,
    val wallpaperIntervalMinutes: Int = 5,
    val wallpaperCacheLimitMode: CacheLimitMode = CacheLimitMode.SIZE,
    val wallpaperCacheLimitMb: Int = 100,
    val wallpaperCacheLimitCount: Int = 50,
    val glassBlurDp: Float = DEFAULT_GLASS_BLUR_DP,
    val glassLensHeightDp: Float = DEFAULT_GLASS_LENS_HEIGHT_DP,
    val glassLensAmountDp: Float = DEFAULT_GLASS_LENS_AMOUNT_DP,
    val glassBrightness: Float = DEFAULT_GLASS_BRIGHTNESS,
    val glassSaturation: Float = DEFAULT_GLASS_SATURATION,
    val glassTintAlpha: Float = DEFAULT_GLASS_TINT_ALPHA,
    val glassDepthEffect: Boolean = DEFAULT_GLASS_DEPTH_EFFECT,
    val glassChromaticAberration: Boolean = DEFAULT_GLASS_CHROMATIC_ABERRATION,
    val frostedBlurDp: Float = DEFAULT_FROSTED_BLUR_DP,
    val frostedTintAlpha: Float = DEFAULT_FROSTED_TINT_ALPHA,
    val frostedBrightness: Float = DEFAULT_FROSTED_BRIGHTNESS,
    val frostedSaturation: Float = DEFAULT_FROSTED_SATURATION,
    val dismissedUpdateTag: String = "",
    val onboardingCompleted: Boolean = false,
) {
    val activeWallpaperFile: String?
        get() = if (wallpaperEnabled && wallpapers.isNotEmpty()) {
            wallpapers[activeWallpaperIndex.coerceIn(0, wallpapers.lastIndex)]
        } else {
            null
        }

    val timedIntervalMs: Long?
        get() {
            if (wallpaperSwitchMode != WallpaperSwitchMode.TIMED) return null
            val totalSec = wallpaperIntervalHours.coerceAtLeast(0) * 3600L +
                wallpaperIntervalMinutes.coerceAtLeast(0) * 60L
            return if (totalSec > 0L) totalSec * 1000L else null
        }
}

fun parseHexColor(hex: String, fallback: Color): Color {
    val clean = hex.trim().removePrefix("#")
    return when (clean.length) {
        6 -> {
            val rgb = clean.toLongOrNull(16) ?: return fallback
            Color((0xFF000000L or rgb).toInt())
        }
        8 -> {
            val argb = clean.toLongOrNull(16) ?: return fallback
            Color(argb.toInt())
        }
        else -> fallback
    }
}

fun normalizeHexOrEmpty(input: String): String {
    val clean = input.trim().removePrefix("#").uppercase()
    if (clean.isEmpty()) return ""
    if ((clean.length == 6 || clean.length == 8) && clean.all { it in '0'..'9' || it in 'A'..'F' }) {
        return "#$clean"
    }
    return ""
}

object AppPreferences {
    private const val PREFS_NAME = "hyperion_prefs"
    private const val KEY_LIQUID_GLASS = "liquid_glass_enabled"
    private const val KEY_FROSTED_GLASS = "frosted_glass_enabled"
    private const val KEY_PROGRESSIVE_STATUS_BLUR = "progressive_status_blur_enabled"
    private const val KEY_AMOLED = "amoled_enabled"
    private const val KEY_THEME_MODE = "theme_mode"
    private const val KEY_LANGUAGE = "language"
    private const val KEY_HAPTICS = "haptics_enabled"
    private const val KEY_TOUCH_SOUNDS = "touch_sounds_enabled"
    private const val KEY_PREDICTIVE_BACK = "predictive_back_enabled"
    private const val KEY_TOGGLE_COLOR = "toggle_color_hex"
    private const val KEY_BUTTON_COLOR = "button_color_hex"
    private const val KEY_ACCENT_COLOR = "accent_color_hex"
    private const val KEY_ACCENT_COLOR_V2 = "accent_v2_color_hex"
    private const val KEY_ACTIVE_TAB_COLOR = "active_tab_color_hex"
    private const val KEY_WP_ENABLED = "wallpaper_enabled"
    private const val KEY_WP_LIST = "wallpaper_list_json"
    private const val KEY_WP_INDEX = "wallpaper_active_index"
    private const val KEY_WP_DIM = "wallpaper_dim"
    private const val KEY_WP_BLUR = "wallpaper_blur"
    private const val KEY_WP_SWITCH = "wallpaper_switch_mode"
    private const val KEY_WP_INTERVAL_H = "wallpaper_interval_hours"
    private const val KEY_WP_INTERVAL_M = "wallpaper_interval_minutes"
    private const val KEY_WP_CACHE_MODE = "wallpaper_cache_limit_mode"
    private const val KEY_WP_CACHE_MB = "wallpaper_cache_limit_mb"
    private const val KEY_WP_CACHE_COUNT = "wallpaper_cache_limit_count"
    private const val KEY_GLASS_BLUR = "glass_blur_dp"
    private const val KEY_GLASS_LENS_H = "glass_lens_height_dp"
    private const val KEY_GLASS_LENS_AMT = "glass_lens_amount_dp"
    private const val KEY_GLASS_BRIGHTNESS = "glass_brightness"
    private const val KEY_GLASS_SATURATION = "glass_saturation"
    private const val KEY_GLASS_TINT_ALPHA = "glass_tint_alpha"
    private const val KEY_GLASS_DEPTH = "glass_depth_effect"
    private const val KEY_GLASS_CHROMATIC = "glass_chromatic_aberration"
    private const val KEY_FROSTED_BLUR = "frosted_blur_dp"
    private const val KEY_FROSTED_TINT_ALPHA = "frosted_tint_alpha"
    private const val KEY_FROSTED_BRIGHTNESS = "frosted_brightness"
    private const val KEY_FROSTED_SATURATION = "frosted_saturation"
    private const val KEY_DISMISSED_UPDATE = "dismissed_update_tag"
    private const val KEY_ONBOARDING_COMPLETED = "onboarding_completed"

    private var prefs: SharedPreferences? = null
    private val _settings = MutableStateFlow(AppSettings())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    fun init(context: Context) {
        if (prefs != null) return
        val appCtx = context.applicationContext
        val sp = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (!sp.contains(KEY_ONBOARDING_COMPLETED)) {
            val hasExistingPrefs = sp.all.isNotEmpty()
            val isUpdatedInstall = runCatching {
                val pm = appCtx.packageManager
                val pkg = appCtx.packageName
                val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    pm.getPackageInfo(pkg, PackageManager.PackageInfoFlags.of(0))
                } else {
                    @Suppress("DEPRECATION")
                    pm.getPackageInfo(pkg, 0)
                }
                info.firstInstallTime != info.lastUpdateTime
            }.getOrDefault(false)
            if (hasExistingPrefs || isUpdatedInstall) {
                sp.edit().putBoolean(KEY_ONBOARDING_COMPLETED, true).apply()
            }
        }
        prefs = sp
        _settings.value = read(sp)
    }

    private fun parseWallpapersJson(raw: String?): List<String> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val s = arr.optString(i).trim()
                    if (s.isNotEmpty()) add(s)
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun encodeWallpapersJson(list: List<String>): String =
        JSONArray().apply { list.forEach { put(it) } }.toString()

    private fun read(sp: SharedPreferences): AppSettings {
        val wpList = parseWallpapersJson(sp.getString(KEY_WP_LIST, null))
        val rawIdx = sp.getInt(KEY_WP_INDEX, 0)
        val safeIdx = if (wpList.isEmpty()) 0 else rawIdx.coerceIn(0, wpList.lastIndex)
        return AppSettings(
            liquidGlassEnabled = sp.getBoolean(KEY_LIQUID_GLASS, false),
            frostedGlassEnabled = sp.getBoolean(KEY_FROSTED_GLASS, false),
            progressiveStatusBlurEnabled = sp.getBoolean(KEY_PROGRESSIVE_STATUS_BLUR, false),
            amoledEnabled = sp.getBoolean(KEY_AMOLED, false),
            themeMode = ThemeMode.fromKey(sp.getString(KEY_THEME_MODE, ThemeMode.SYSTEM.key)),
            language = AppLanguage.fromCode(sp.getString(KEY_LANGUAGE, AppLanguage.EN.code)),
            hapticsEnabled = sp.getBoolean(KEY_HAPTICS, true),
            touchSoundsEnabled = sp.getBoolean(KEY_TOUCH_SOUNDS, true),
            predictiveBackEnabled = sp.getBoolean(KEY_PREDICTIVE_BACK, false),
            toggleColorHex = sp.getString(KEY_TOGGLE_COLOR, DEFAULT_TOGGLE_COLOR_HEX)
                .orEmpty().ifBlank { DEFAULT_TOGGLE_COLOR_HEX },
            buttonColorHex = (sp.getString(KEY_BUTTON_COLOR, null)
                ?: sp.getString(KEY_ACCENT_COLOR, null)
                ?: DEFAULT_BUTTON_COLOR_HEX).ifBlank { DEFAULT_BUTTON_COLOR_HEX },
            accentColorHex = (sp.getString(KEY_ACCENT_COLOR_V2, null)
                ?: sp.getString(KEY_ACTIVE_TAB_COLOR, null)
                ?: DEFAULT_ACCENT_COLOR_HEX).ifBlank { DEFAULT_ACCENT_COLOR_HEX },
            wallpaperEnabled = sp.getBoolean(KEY_WP_ENABLED, false),
            wallpapers = wpList,
            activeWallpaperIndex = safeIdx,
            wallpaperDim = sp.getFloat(KEY_WP_DIM, 0.60f).coerceIn(0f, 0.90f),
            wallpaperBlur = sp.getFloat(KEY_WP_BLUR, 0f).coerceIn(0f, 30f),
            wallpaperSwitchMode = WallpaperSwitchMode.fromKey(sp.getString(KEY_WP_SWITCH, WallpaperSwitchMode.MANUAL.key)),
            wallpaperIntervalHours = sp.getInt(KEY_WP_INTERVAL_H, 0).coerceIn(0, 99),
            wallpaperIntervalMinutes = sp.getInt(KEY_WP_INTERVAL_M, 5).coerceIn(0, 59),
            wallpaperCacheLimitMode = CacheLimitMode.fromKey(sp.getString(KEY_WP_CACHE_MODE, CacheLimitMode.SIZE.key)),
            wallpaperCacheLimitMb = sp.getInt(KEY_WP_CACHE_MB, 100).coerceIn(25, 2048),
            wallpaperCacheLimitCount = sp.getInt(KEY_WP_CACHE_COUNT, 50).coerceIn(10, 500),
            glassBlurDp = sp.getFloat(KEY_GLASS_BLUR, DEFAULT_GLASS_BLUR_DP).coerceIn(0f, 30f),
            glassLensHeightDp = sp.getFloat(KEY_GLASS_LENS_H, DEFAULT_GLASS_LENS_HEIGHT_DP).coerceIn(0f, 32f),
            glassLensAmountDp = sp.getFloat(KEY_GLASS_LENS_AMT, DEFAULT_GLASS_LENS_AMOUNT_DP).coerceIn(0f, 48f),
            glassBrightness = sp.getFloat(KEY_GLASS_BRIGHTNESS, DEFAULT_GLASS_BRIGHTNESS).coerceIn(-0.40f, 0.40f),
            glassSaturation = sp.getFloat(KEY_GLASS_SATURATION, DEFAULT_GLASS_SATURATION).coerceIn(0.50f, 2.00f),
            glassTintAlpha = sp.getFloat(KEY_GLASS_TINT_ALPHA, DEFAULT_GLASS_TINT_ALPHA).coerceIn(0.05f, 0.80f),
            glassDepthEffect = sp.getBoolean(KEY_GLASS_DEPTH, DEFAULT_GLASS_DEPTH_EFFECT),
            glassChromaticAberration = sp.getBoolean(KEY_GLASS_CHROMATIC, DEFAULT_GLASS_CHROMATIC_ABERRATION),
            frostedBlurDp = sp.getFloat(KEY_FROSTED_BLUR, DEFAULT_FROSTED_BLUR_DP).coerceIn(0f, 36f),
            frostedTintAlpha = sp.getFloat(KEY_FROSTED_TINT_ALPHA, DEFAULT_FROSTED_TINT_ALPHA).coerceIn(0.10f, 0.90f),
            frostedBrightness = sp.getFloat(KEY_FROSTED_BRIGHTNESS, DEFAULT_FROSTED_BRIGHTNESS).coerceIn(-0.40f, 0.40f),
            frostedSaturation = sp.getFloat(KEY_FROSTED_SATURATION, DEFAULT_FROSTED_SATURATION).coerceIn(0.50f, 2.00f),
            dismissedUpdateTag = sp.getString(KEY_DISMISSED_UPDATE, "").orEmpty(),
            onboardingCompleted = sp.getBoolean(KEY_ONBOARDING_COMPLETED, false),
        )
    }

    private inline fun update(block: (SharedPreferences.Editor, AppSettings) -> AppSettings) {
        val sp = prefs ?: return
        val editor = sp.edit()
        val next = block(editor, _settings.value)
        editor.apply()
        _settings.value = next
    }

    fun setLiquidGlassEnabled(enabled: Boolean) = update { ed, cur ->
        ed.putBoolean(KEY_LIQUID_GLASS, enabled)
        cur.copy(liquidGlassEnabled = enabled)
    }

    fun setFrostedGlassEnabled(enabled: Boolean) = update { ed, cur ->
        ed.putBoolean(KEY_FROSTED_GLASS, enabled)
        cur.copy(frostedGlassEnabled = enabled)
    }

    fun setProgressiveStatusBlurEnabled(enabled: Boolean) = update { ed, cur ->
        ed.putBoolean(KEY_PROGRESSIVE_STATUS_BLUR, enabled)
        cur.copy(progressiveStatusBlurEnabled = enabled)
    }

    fun setAmoledEnabled(enabled: Boolean) = update { ed, cur ->
        ed.putBoolean(KEY_AMOLED, enabled)
        cur.copy(amoledEnabled = enabled)
    }

    fun setThemeMode(mode: ThemeMode) = update { ed, cur ->
        ed.putString(KEY_THEME_MODE, mode.key)
        cur.copy(themeMode = mode)
    }

    fun setLanguage(language: AppLanguage) = update { ed, cur ->
        ed.putString(KEY_LANGUAGE, language.code)
        cur.copy(language = language)
    }

    fun setHapticsEnabled(enabled: Boolean) = update { ed, cur ->
        ed.putBoolean(KEY_HAPTICS, enabled)
        cur.copy(hapticsEnabled = enabled)
    }

    fun setTouchSoundsEnabled(enabled: Boolean) = update { ed, cur ->
        ed.putBoolean(KEY_TOUCH_SOUNDS, enabled)
        cur.copy(touchSoundsEnabled = enabled)
    }

    fun setPredictiveBackEnabled(enabled: Boolean) = update { ed, cur ->
        ed.putBoolean(KEY_PREDICTIVE_BACK, enabled)
        cur.copy(predictiveBackEnabled = enabled)
    }

    fun setToggleColorHex(hex: String) = update { ed, cur ->
        val norm = normalizeHexOrEmpty(hex)
        ed.putString(KEY_TOGGLE_COLOR, norm)
        cur.copy(toggleColorHex = norm)
    }

    fun setButtonColorHex(hex: String) = update { ed, cur ->
        val norm = normalizeHexOrEmpty(hex)
        ed.putString(KEY_BUTTON_COLOR, norm)
        cur.copy(buttonColorHex = norm)
    }

    fun setAccentColorHex(hex: String) = update { ed, cur ->
        val norm = normalizeHexOrEmpty(hex)
        ed.putString(KEY_ACCENT_COLOR_V2, norm)
        cur.copy(accentColorHex = norm)
    }

    fun setWallpaperEnabled(enabled: Boolean) = update { ed, cur ->
        ed.putBoolean(KEY_WP_ENABLED, enabled)
        cur.copy(wallpaperEnabled = enabled)
    }

    fun addWallpapers(newFiles: List<String>) = update { ed, cur ->
        if (newFiles.isEmpty()) return@update cur
        val merged = (cur.wallpapers + newFiles).distinct()
        val wasEmpty = cur.wallpapers.isEmpty()
        val nextEnabled = if (wasEmpty) true else cur.wallpaperEnabled
        val nextIndex = if (wasEmpty) 0 else cur.activeWallpaperIndex.coerceIn(0, merged.lastIndex)
        ed.putString(KEY_WP_LIST, encodeWallpapersJson(merged))
            .putBoolean(KEY_WP_ENABLED, nextEnabled)
            .putInt(KEY_WP_INDEX, nextIndex)
        cur.copy(wallpapers = merged, wallpaperEnabled = nextEnabled, activeWallpaperIndex = nextIndex)
    }

    fun removeWallpaper(fileName: String) = removeWallpapers(setOf(fileName))

    fun removeWallpapers(fileNames: Set<String>) = update { ed, cur ->
        if (fileNames.isEmpty()) return@update cur
        val activeName = cur.wallpapers.getOrNull(cur.activeWallpaperIndex)
        val nextList = cur.wallpapers.filterNot { it in fileNames }
        if (nextList.size == cur.wallpapers.size) return@update cur
        val nextIdx = if (nextList.isEmpty()) {
            0
        } else if (activeName != null && activeName !in fileNames) {
            nextList.indexOf(activeName).coerceAtLeast(0)
        } else {
            cur.activeWallpaperIndex.coerceIn(0, nextList.lastIndex)
        }
        ed.putString(KEY_WP_LIST, encodeWallpapersJson(nextList))
            .putInt(KEY_WP_INDEX, nextIdx)
        cur.copy(wallpapers = nextList, activeWallpaperIndex = nextIdx)
    }

    fun selectWallpaper(index: Int) = update { ed, cur ->
        if (cur.wallpapers.isEmpty()) return@update cur
        val safe = index.coerceIn(0, cur.wallpapers.lastIndex)
        ed.putInt(KEY_WP_INDEX, safe).putBoolean(KEY_WP_ENABLED, true)
        cur.copy(activeWallpaperIndex = safe, wallpaperEnabled = true)
    }

    fun nextWallpaper() = update { ed, cur ->
        if (cur.wallpapers.size < 2) return@update cur
        val nextIdx = (cur.activeWallpaperIndex + 1) % cur.wallpapers.size
        ed.putInt(KEY_WP_INDEX, nextIdx)
        cur.copy(activeWallpaperIndex = nextIdx)
    }

    fun setWallpaperDim(dim: Float) = update { ed, cur ->
        val clamped = dim.coerceIn(0f, 0.90f)
        ed.putFloat(KEY_WP_DIM, clamped)
        cur.copy(wallpaperDim = clamped)
    }

    fun setWallpaperBlur(blur: Float) = update { ed, cur ->
        val clamped = blur.coerceIn(0f, 30f)
        ed.putFloat(KEY_WP_BLUR, clamped)
        cur.copy(wallpaperBlur = clamped)
    }

    fun setWallpaperSwitchMode(mode: WallpaperSwitchMode) = update { ed, cur ->
        ed.putString(KEY_WP_SWITCH, mode.key)
        cur.copy(wallpaperSwitchMode = mode)
    }

    fun setWallpaperInterval(hours: Int, minutes: Int) = update { ed, cur ->
        val safeH = hours.coerceIn(0, 99)
        val safeM = minutes.coerceIn(0, 59)
        ed.putInt(KEY_WP_INTERVAL_H, safeH)
            .putInt(KEY_WP_INTERVAL_M, safeM)
            .putString(KEY_WP_SWITCH, WallpaperSwitchMode.TIMED.key)
        cur.copy(
            wallpaperIntervalHours = safeH,
            wallpaperIntervalMinutes = safeM,
            wallpaperSwitchMode = WallpaperSwitchMode.TIMED,
        )
    }

    fun setWallpaperCacheLimitMode(mode: CacheLimitMode) = update { ed, cur ->
        ed.putString(KEY_WP_CACHE_MODE, mode.key)
        cur.copy(wallpaperCacheLimitMode = mode)
    }

    fun setWallpaperCacheLimitMb(mb: Int) = update { ed, cur ->
        val clamped = mb.coerceIn(25, 2048)
        ed.putInt(KEY_WP_CACHE_MB, clamped)
        cur.copy(wallpaperCacheLimitMb = clamped)
    }

    fun setWallpaperCacheLimitCount(count: Int) = update { ed, cur ->
        val clamped = count.coerceIn(10, 500)
        ed.putInt(KEY_WP_CACHE_COUNT, clamped)
        cur.copy(wallpaperCacheLimitCount = clamped)
    }

    fun setGlassBlurDp(blur: Float) = update { ed, cur ->
        val clamped = blur.coerceIn(0f, 30f)
        ed.putFloat(KEY_GLASS_BLUR, clamped)
        cur.copy(glassBlurDp = clamped)
    }

    fun setGlassLensHeightDp(height: Float) = update { ed, cur ->
        val clamped = height.coerceIn(0f, 32f)
        ed.putFloat(KEY_GLASS_LENS_H, clamped)
        cur.copy(glassLensHeightDp = clamped)
    }

    fun setGlassLensAmountDp(amount: Float) = update { ed, cur ->
        val clamped = amount.coerceIn(0f, 48f)
        ed.putFloat(KEY_GLASS_LENS_AMT, clamped)
        cur.copy(glassLensAmountDp = clamped)
    }

    fun setGlassBrightness(brightness: Float) = update { ed, cur ->
        val clamped = brightness.coerceIn(-0.40f, 0.40f)
        ed.putFloat(KEY_GLASS_BRIGHTNESS, clamped)
        cur.copy(glassBrightness = clamped)
    }

    fun setGlassSaturation(saturation: Float) = update { ed, cur ->
        val clamped = saturation.coerceIn(0.50f, 2.00f)
        ed.putFloat(KEY_GLASS_SATURATION, clamped)
        cur.copy(glassSaturation = clamped)
    }

    fun setGlassTintAlpha(alpha: Float) = update { ed, cur ->
        val clamped = alpha.coerceIn(0.05f, 0.80f)
        ed.putFloat(KEY_GLASS_TINT_ALPHA, clamped)
        cur.copy(glassTintAlpha = clamped)
    }

    fun setGlassDepthEffect(enabled: Boolean) = update { ed, cur ->
        ed.putBoolean(KEY_GLASS_DEPTH, enabled)
        cur.copy(glassDepthEffect = enabled)
    }

    fun setGlassChromaticAberration(enabled: Boolean) = update { ed, cur ->
        ed.putBoolean(KEY_GLASS_CHROMATIC, enabled)
        cur.copy(glassChromaticAberration = enabled)
    }

    fun resetLiquidGlassDefaults() = update { ed, cur ->
        ed.remove(KEY_GLASS_BLUR)
            .remove(KEY_GLASS_LENS_H)
            .remove(KEY_GLASS_LENS_AMT)
            .remove(KEY_GLASS_BRIGHTNESS)
            .remove(KEY_GLASS_SATURATION)
            .remove(KEY_GLASS_TINT_ALPHA)
            .remove(KEY_GLASS_DEPTH)
            .remove(KEY_GLASS_CHROMATIC)
        cur.copy(
            glassBlurDp = DEFAULT_GLASS_BLUR_DP,
            glassLensHeightDp = DEFAULT_GLASS_LENS_HEIGHT_DP,
            glassLensAmountDp = DEFAULT_GLASS_LENS_AMOUNT_DP,
            glassBrightness = DEFAULT_GLASS_BRIGHTNESS,
            glassSaturation = DEFAULT_GLASS_SATURATION,
            glassTintAlpha = DEFAULT_GLASS_TINT_ALPHA,
            glassDepthEffect = DEFAULT_GLASS_DEPTH_EFFECT,
            glassChromaticAberration = DEFAULT_GLASS_CHROMATIC_ABERRATION,
        )
    }

    fun setFrostedBlurDp(blur: Float) = update { ed, cur ->
        val clamped = blur.coerceIn(0f, 36f)
        ed.putFloat(KEY_FROSTED_BLUR, clamped)
        cur.copy(frostedBlurDp = clamped)
    }

    fun setFrostedTintAlpha(alpha: Float) = update { ed, cur ->
        val clamped = alpha.coerceIn(0.10f, 0.90f)
        ed.putFloat(KEY_FROSTED_TINT_ALPHA, clamped)
        cur.copy(frostedTintAlpha = clamped)
    }

    fun setFrostedBrightness(brightness: Float) = update { ed, cur ->
        val clamped = brightness.coerceIn(-0.40f, 0.40f)
        ed.putFloat(KEY_FROSTED_BRIGHTNESS, clamped)
        cur.copy(frostedBrightness = clamped)
    }

    fun setFrostedSaturation(saturation: Float) = update { ed, cur ->
        val clamped = saturation.coerceIn(0.50f, 2.00f)
        ed.putFloat(KEY_FROSTED_SATURATION, clamped)
        cur.copy(frostedSaturation = clamped)
    }

    fun resetFrostedGlassDefaults() = update { ed, cur ->
        ed.remove(KEY_FROSTED_BLUR)
            .remove(KEY_FROSTED_TINT_ALPHA)
            .remove(KEY_FROSTED_BRIGHTNESS)
            .remove(KEY_FROSTED_SATURATION)
        cur.copy(
            frostedBlurDp = DEFAULT_FROSTED_BLUR_DP,
            frostedTintAlpha = DEFAULT_FROSTED_TINT_ALPHA,
            frostedBrightness = DEFAULT_FROSTED_BRIGHTNESS,
            frostedSaturation = DEFAULT_FROSTED_SATURATION,
        )
    }

    fun setDismissedUpdateTag(tag: String) = update { ed, cur ->
        ed.putString(KEY_DISMISSED_UPDATE, tag)
        cur.copy(dismissedUpdateTag = tag)
    }

    fun completeOnboarding() = update { ed, cur ->
        ed.putBoolean(KEY_ONBOARDING_COMPLETED, true)
        cur.copy(onboardingCompleted = true)
    }

    fun resetToDefaults() {
        val sp = prefs ?: return
        val keptDismissed = _settings.value.dismissedUpdateTag
        val keptOnboarding = _settings.value.onboardingCompleted
        sp.edit()
            .clear()
            .putString(KEY_DISMISSED_UPDATE, keptDismissed)
            .putBoolean(KEY_ONBOARDING_COMPLETED, keptOnboarding)
            .apply()
        _settings.value = AppSettings(
            dismissedUpdateTag = keptDismissed,
            onboardingCompleted = keptOnboarding,
        )
    }
}
