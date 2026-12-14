package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.model.AiDifficulty
import com.example.domain.model.AppLanguage
import com.example.domain.model.UserSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "khokho_settings")

class SettingsRepository(private val context: Context) {

    private object Keys {
        val LANGUAGE = stringPreferencesKey("language")
        val JOYSTICK_SCALE = floatPreferencesKey("joystick_scale")
        val JOYSTICK_SENSITIVITY = floatPreferencesKey("joystick_sensitivity")
        val HAPTICS = booleanPreferencesKey("haptics")
        val SFX_VOLUME = floatPreferencesKey("sfx_volume")
        val VOICE_CALLOUTS = booleanPreferencesKey("voice_callouts")
        val HIGH_QUALITY = booleanPreferencesKey("high_quality")
        val DIFFICULTY = stringPreferencesKey("difficulty")
    }

    val settingsFlow: Flow<UserSettings> = context.dataStore.data.map { prefs ->
        UserSettings(
            language = prefs[Keys.LANGUAGE]?.let { code ->
                AppLanguage.entries.firstOrNull { it.code == code }
            } ?: AppLanguage.ENGLISH,
            joystickScale = prefs[Keys.JOYSTICK_SCALE] ?: 1.0f,
            joystickSensitivity = prefs[Keys.JOYSTICK_SENSITIVITY] ?: 1.0f,
            hapticsEnabled = prefs[Keys.HAPTICS] ?: true,
            sfxVolume = prefs[Keys.SFX_VOLUME] ?: 0.85f,
            voiceCalloutsEnabled = prefs[Keys.VOICE_CALLOUTS] ?: true,
            highQualityGraphics = prefs[Keys.HIGH_QUALITY] ?: true,
            difficulty = prefs[Keys.DIFFICULTY]?.let { name ->
                AiDifficulty.entries.firstOrNull { it.name == name }
            } ?: AiDifficulty.INTERMEDIATE
        )
    }

    suspend fun updateSettings(transform: (UserSettings) -> UserSettings) {
        context.dataStore.edit { prefs ->
            val current = UserSettings(
                language = prefs[Keys.LANGUAGE]?.let { code ->
                    AppLanguage.entries.firstOrNull { it.code == code }
                } ?: AppLanguage.ENGLISH,
                joystickScale = prefs[Keys.JOYSTICK_SCALE] ?: 1.0f,
                joystickSensitivity = prefs[Keys.JOYSTICK_SENSITIVITY] ?: 1.0f,
                hapticsEnabled = prefs[Keys.HAPTICS] ?: true,
                sfxVolume = prefs[Keys.SFX_VOLUME] ?: 0.85f,
                voiceCalloutsEnabled = prefs[Keys.VOICE_CALLOUTS] ?: true,
                highQualityGraphics = prefs[Keys.HIGH_QUALITY] ?: true,
                difficulty = prefs[Keys.DIFFICULTY]?.let { name ->
                    AiDifficulty.entries.firstOrNull { it.name == name }
                } ?: AiDifficulty.INTERMEDIATE
            )
            val updated = transform(current)
            prefs[Keys.LANGUAGE] = updated.language.code
            prefs[Keys.JOYSTICK_SCALE] = updated.joystickScale
            prefs[Keys.JOYSTICK_SENSITIVITY] = updated.joystickSensitivity
            prefs[Keys.HAPTICS] = updated.hapticsEnabled
            prefs[Keys.SFX_VOLUME] = updated.sfxVolume
            prefs[Keys.VOICE_CALLOUTS] = updated.voiceCalloutsEnabled
            prefs[Keys.HIGH_QUALITY] = updated.highQualityGraphics
            prefs[Keys.DIFFICULTY] = updated.difficulty.name
        }
    }
}
