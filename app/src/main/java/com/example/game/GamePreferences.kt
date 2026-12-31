package com.example.game

import android.content.Context
import android.content.SharedPreferences

class GamePreferences(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    var bestScore: Int
        get() = prefs.getInt(KEY_BEST_SCORE, 0)
        set(value) = prefs.edit().putInt(KEY_BEST_SCORE, value).apply()

    var highestStage: Int
        get() = prefs.getInt(KEY_HIGHEST_STAGE, 1)
        set(value) = prefs.edit().putInt(KEY_HIGHEST_STAGE, value).apply()

    var bestCombo: Int
        get() = prefs.getInt(KEY_BEST_COMBO, 0)
        set(value) = prefs.edit().putInt(KEY_BEST_COMBO, value).apply()

    var soundEnabled: Boolean
        get() = prefs.getBoolean(KEY_SOUND_ENABLED, true)
        set(value) = prefs.edit().putBoolean(KEY_SOUND_ENABLED, value).apply()

    var hapticsEnabled: Boolean
        get() = prefs.getBoolean(KEY_HAPTICS_ENABLED, true)
        set(value) = prefs.edit().putBoolean(KEY_HAPTICS_ENABLED, value).apply()

    var selectedSkin: PinSkin
        get() = PinSkin.fromId(prefs.getString(KEY_SELECTED_SKIN, PinSkin.CLASSIC.id))
        set(value) = prefs.edit().putString(KEY_SELECTED_SKIN, value.id).apply()

    var selectedTheme: com.example.ui.theme.AppThemeId
        get() = com.example.ui.theme.AppThemeId.fromId(
            prefs.getString(KEY_SELECTED_THEME, com.example.ui.theme.AppThemeId.WHITE.id)
        )
        set(value) = prefs.edit().putString(KEY_SELECTED_THEME, value.id).apply()

    companion object {
        private const val PREFS_NAME = "orbit_pin_prefs"
        private const val KEY_BEST_SCORE = "best_score"
        private const val KEY_HIGHEST_STAGE = "highest_stage"
        private const val KEY_BEST_COMBO = "best_combo"
        private const val KEY_SOUND_ENABLED = "sound_enabled"
        private const val KEY_HAPTICS_ENABLED = "haptics_enabled"
        private const val KEY_SELECTED_SKIN = "selected_skin"
        private const val KEY_SELECTED_THEME = "selected_theme"
    }
}
