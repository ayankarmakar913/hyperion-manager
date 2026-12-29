package io.github.ayankarmakar913.hyperion.data

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class ThemeMode(val key: String) {
    SYSTEM("system"),
    LIGHT("light"),
    DARK("dark");

    companion object {
        fun fromKey(key: String?): ThemeMode = entries.firstOrNull { it.key == key } ?: SYSTEM
    }
}

enum class AppLanguage(val code: String, val nativeName: String, val englishName: String) {
    EN("en", "English", "English"),
    HI("hi", "हिन्दी", "Hindi"),
    BN("bn", "বাংলা", "Bengali"),
    ZH("zh", "简体中文", "Chinese (Simplified)"),
    ES("es", "Español", "Spanish"),
    AR("ar", "العربية", "Arabic"),
    FR("fr", "Français", "French"),
    PT("pt", "Português", "Portuguese"),
    RU("ru", "Русский", "Russian"),
    JA("ja", "日本語", "Japanese"),
    DE("de", "Deutsch", "German"),
    KO("ko", "한국어", "Korean"),
    IT("it", "Italiano", "Italian"),
    TR("tr", "Türkçe", "Turkish"),
    ID("id", "Bahasa Indonesia", "Indonesian");

    companion object {
        fun fromCode(code: String?): AppLanguage = entries.firstOrNull { it.code == code } ?: EN
    }
}

data class ColorSwatch(val name: String, val hex: String, val color: Color)

const val DEFAULT_TOGGLE_COLOR_HEX = "#34C759"
const val DEFAULT_ACCENT_COLOR_HEX = "#FF9500"
const val DEFAULT_ACTIVE_TAB_COLOR_HEX = "#007AFF"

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
    val toggleColorHex: String = DEFAULT_TOGGLE_COLOR_HEX,
    val accentColorHex: String = DEFAULT_ACCENT_COLOR_HEX,
    val activeTabColorHex: String = DEFAULT_ACTIVE_TAB_COLOR_HEX,
    val dismissedUpdateTag: String = "",
)

fun parseHexColor(hex: String, fallback: Color): Color {
    val clean = hex.trim().removePrefix("#")
    if (clean.length != 6) return fallback
    val rgb = clean.toLongOrNull(16) ?: return fallback
    return Color((0xFF000000L or rgb).toInt())
}

fun normalizeHexOrEmpty(input: String): String {
    val clean = input.trim().removePrefix("#").uppercase()
    if (clean.isEmpty()) return ""
    if (clean.length == 6 && clean.all { it in '0'..'9' || it in 'A'..'F' }) {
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
    private const val KEY_TOGGLE_COLOR = "toggle_color_hex"
    private const val KEY_ACCENT_COLOR = "accent_color_hex"
    private const val KEY_ACTIVE_TAB_COLOR = "active_tab_color_hex"
    private const val KEY_DISMISSED_UPDATE = "dismissed_update_tag"

    private var prefs: SharedPreferences? = null
    private val _settings = MutableStateFlow(AppSettings())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    fun init(context: Context) {
        if (prefs != null) return
        val sp = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs = sp
        _settings.value = read(sp)
    }

    private fun read(sp: SharedPreferences): AppSettings = AppSettings(
        liquidGlassEnabled = sp.getBoolean(KEY_LIQUID_GLASS, false),
        frostedGlassEnabled = sp.getBoolean(KEY_FROSTED_GLASS, false),
        progressiveStatusBlurEnabled = sp.getBoolean(KEY_PROGRESSIVE_STATUS_BLUR, false),
        amoledEnabled = sp.getBoolean(KEY_AMOLED, false),
        themeMode = ThemeMode.fromKey(sp.getString(KEY_THEME_MODE, ThemeMode.SYSTEM.key)),
        language = AppLanguage.fromCode(sp.getString(KEY_LANGUAGE, AppLanguage.EN.code)),
        hapticsEnabled = sp.getBoolean(KEY_HAPTICS, true),
        touchSoundsEnabled = sp.getBoolean(KEY_TOUCH_SOUNDS, true),
        toggleColorHex = sp.getString(KEY_TOGGLE_COLOR, DEFAULT_TOGGLE_COLOR_HEX)
            .orEmpty().ifBlank { DEFAULT_TOGGLE_COLOR_HEX },
        accentColorHex = sp.getString(KEY_ACCENT_COLOR, DEFAULT_ACCENT_COLOR_HEX)
            .orEmpty().ifBlank { DEFAULT_ACCENT_COLOR_HEX },
        activeTabColorHex = sp.getString(KEY_ACTIVE_TAB_COLOR, DEFAULT_ACTIVE_TAB_COLOR_HEX)
            .orEmpty().ifBlank { DEFAULT_ACTIVE_TAB_COLOR_HEX },
        dismissedUpdateTag = sp.getString(KEY_DISMISSED_UPDATE, "").orEmpty(),
    )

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

    fun setToggleColorHex(hex: String) = update { ed, cur ->
        val norm = normalizeHexOrEmpty(hex)
        ed.putString(KEY_TOGGLE_COLOR, norm)
        cur.copy(toggleColorHex = norm)
    }

    fun setAccentColorHex(hex: String) = update { ed, cur ->
        val norm = normalizeHexOrEmpty(hex)
        ed.putString(KEY_ACCENT_COLOR, norm)
        cur.copy(accentColorHex = norm)
    }

    fun setActiveTabColorHex(hex: String) = update { ed, cur ->
        val norm = normalizeHexOrEmpty(hex)
        ed.putString(KEY_ACTIVE_TAB_COLOR, norm)
        cur.copy(activeTabColorHex = norm)
    }

    fun setDismissedUpdateTag(tag: String) = update { ed, cur ->
        ed.putString(KEY_DISMISSED_UPDATE, tag)
        cur.copy(dismissedUpdateTag = tag)
    }

    fun resetToDefaults() {
        val sp = prefs ?: return
        val keptDismissed = _settings.value.dismissedUpdateTag
        sp.edit().clear().putString(KEY_DISMISSED_UPDATE, keptDismissed).apply()
        _settings.value = AppSettings(dismissedUpdateTag = keptDismissed)
    }
}
