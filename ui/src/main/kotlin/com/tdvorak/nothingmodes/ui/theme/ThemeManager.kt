package com.tdvorak.nothingmodes.ui.theme

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Manages persisted theme preferences: brightness mode (SYSTEM / DARK / LIGHT),
 * visual style (NOTHING / MATERIAL) and the Material color palette. Singleton -
 * call [ThemeManager.init] once at app startup, then use [instance].
 */
class ThemeManager private constructor(
    context: Context,
) {
    enum class ThemeMode { SYSTEM, DARK, LIGHT }

    enum class ThemeStyle { NOTHING, MATERIAL }

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _mode = MutableStateFlow(loadMode())
    val mode: StateFlow<ThemeMode> = _mode.asStateFlow()

    private val _style = MutableStateFlow(loadStyle())
    val style: StateFlow<ThemeStyle> = _style.asStateFlow()

    private val _materialPalette = MutableStateFlow(loadMaterialPalette())
    val materialPalette: StateFlow<MaterialPalette> = _materialPalette.asStateFlow()

    fun setStyle(style: ThemeStyle) {
        prefs.edit().putString(KEY_THEME_STYLE, style.name).apply()
        _style.value = style
    }

    fun setMaterialPalette(palette: MaterialPalette) {
        prefs.edit().putString(KEY_MATERIAL_PALETTE, palette.name).apply()
        _materialPalette.value = palette
    }

    private fun loadMaterialPalette(): MaterialPalette {
        val loaded =
            runCatching {
                MaterialPalette.valueOf(prefs.getString(KEY_MATERIAL_PALETTE, MaterialPalette.CRIMSON.name)!!)
            }.getOrDefault(MaterialPalette.CRIMSON)
        return if (loaded == MaterialPalette.WALLPAPER && !MaterialPalettes.wallpaperAvailable()) {
            MaterialPalette.CRIMSON
        } else {
            loaded
        }
    }

    private fun loadStyle(): ThemeStyle =
        runCatching {
            ThemeStyle.valueOf(prefs.getString(KEY_THEME_STYLE, ThemeStyle.NOTHING.name)!!)
        }.getOrDefault(ThemeStyle.NOTHING)

    fun setMode(mode: ThemeMode) {
        prefs.edit().putString(KEY_THEME, mode.name).apply()
        _mode.value = mode
    }

    private fun loadMode(): ThemeMode =
        runCatching {
            ThemeMode.valueOf(prefs.getString(KEY_THEME, ThemeMode.SYSTEM.name)!!)
        }.getOrDefault(ThemeMode.SYSTEM)

    companion object {
        private const val PREFS_NAME = "nothing_modes_prefs"
        private const val KEY_THEME = "theme_mode"
        private const val KEY_THEME_STYLE = "theme_style"
        private const val KEY_MATERIAL_PALETTE = "theme_material_palette"

        @Volatile
        private var _instance: ThemeManager? = null

        fun init(context: Context): ThemeManager =
            _instance ?: synchronized(this) {
                _instance ?: ThemeManager(context.applicationContext).also { _instance = it }
            }

        val instance: ThemeManager
            get() = _instance ?: error("ThemeManager.init() must be called first")
    }
}
