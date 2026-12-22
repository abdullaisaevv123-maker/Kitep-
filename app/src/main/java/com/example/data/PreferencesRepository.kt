package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "mashyguu_prefs")

class PreferencesRepository(private val context: Context) {
    private object Keys {
        val LANGUAGE = stringPreferencesKey("app_language")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val VIBRATION_ENABLED = booleanPreferencesKey("vibration_enabled")
        val READER_FONT_SIZE = floatPreferencesKey("reader_font_size")
        val READER_THEME = stringPreferencesKey("reader_theme")
        val READER_USE_SERIF = booleanPreferencesKey("reader_use_serif")
        val READER_LINE_SPACING = stringPreferencesKey("reader_line_spacing")
        val LAST_CHAPTER_ID = stringPreferencesKey("last_chapter_id")
        val DISCLAIMER_ACCEPTED = booleanPreferencesKey("disclaimer_accepted")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val DISPLAY_NAME = stringPreferencesKey("profile_display_name")
        val AGE = intPreferencesKey("profile_age")
        val COUNTRY = stringPreferencesKey("profile_country")
        val REGION = stringPreferencesKey("profile_region")
        val CITY = stringPreferencesKey("profile_city")
        val ADDRESS = stringPreferencesKey("profile_address")
    }

    val prefsFlow: Flow<UserPrefs> = context.dataStore.data.map { p ->
        UserPrefs(
            language = p[Keys.LANGUAGE]?.let { raw -> enumValues<AppLanguage>().firstOrNull { it.name == raw } } ?: AppLanguage.KY,
            themeMode = p[Keys.THEME_MODE]?.let { raw -> enumValues<ThemeMode>().firstOrNull { it.name == raw } } ?: ThemeMode.SYSTEM,
            soundEnabled = p[Keys.SOUND_ENABLED] ?: true,
            vibrationEnabled = p[Keys.VIBRATION_ENABLED] ?: true,
            readerFontSizeSp = (p[Keys.READER_FONT_SIZE] ?: 16f).coerceIn(13f, 24f),
            readerTheme = p[Keys.READER_THEME]?.let { raw -> enumValues<ReaderThemeMode>().firstOrNull { it.name == raw } } ?: ReaderThemeMode.LIGHT,
            readerUseSerif = p[Keys.READER_USE_SERIF] ?: true,
            readerLineSpacing = p[Keys.READER_LINE_SPACING]?.let { raw -> enumValues<ReaderLineSpacing>().firstOrNull { it.name == raw } } ?: ReaderLineSpacing.COMFORT,
            lastReadChapterId = p[Keys.LAST_CHAPTER_ID] ?: "intro",
            disclaimerAccepted = p[Keys.DISCLAIMER_ACCEPTED] ?: false,
            onboardingCompleted = p[Keys.ONBOARDING_COMPLETED] ?: false,
            displayName = p[Keys.DISPLAY_NAME].orEmpty(),
            age = p[Keys.AGE] ?: 0,
            country = p[Keys.COUNTRY].orEmpty(),
            region = p[Keys.REGION].orEmpty(),
            city = p[Keys.CITY].orEmpty(),
            address = p[Keys.ADDRESS].orEmpty()
        )
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.dataStore.edit { it[Keys.LANGUAGE] = language.name }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setSoundEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.SOUND_ENABLED] = enabled }
    }

    suspend fun setVibrationEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.VIBRATION_ENABLED] = enabled }
    }

    suspend fun setReaderFontSize(sizeSp: Float) {
        context.dataStore.edit { it[Keys.READER_FONT_SIZE] = sizeSp.coerceIn(13f, 24f) }
    }

    suspend fun setReaderTheme(theme: ReaderThemeMode) {
        context.dataStore.edit { it[Keys.READER_THEME] = theme.name }
    }

    suspend fun setReaderUseSerif(useSerif: Boolean) {
        context.dataStore.edit { it[Keys.READER_USE_SERIF] = useSerif }
    }

    suspend fun setReaderLineSpacing(spacing: ReaderLineSpacing) {
        context.dataStore.edit { it[Keys.READER_LINE_SPACING] = spacing.name }
    }

    suspend fun setLastChapterId(chapterId: String) {
        context.dataStore.edit { it[Keys.LAST_CHAPTER_ID] = chapterId }
    }

    suspend fun setDisclaimerAccepted(accepted: Boolean) {
        context.dataStore.edit { it[Keys.DISCLAIMER_ACCEPTED] = accepted }
    }

    suspend fun saveProfile(
        language: AppLanguage,
        displayName: String,
        age: Int,
        country: String,
        region: String,
        city: String,
        address: String,
        onboardingCompleted: Boolean
    ) {
        context.dataStore.edit {
            it[Keys.LANGUAGE] = language.name
            it[Keys.DISPLAY_NAME] = displayName.trim().take(80)
            it[Keys.AGE] = age.coerceIn(0, 120)
            it[Keys.COUNTRY] = country.trim().take(80)
            it[Keys.REGION] = region.trim().take(80)
            it[Keys.CITY] = city.trim().take(80)
            it[Keys.ADDRESS] = address.trim().take(160)
            it[Keys.ONBOARDING_COMPLETED] = onboardingCompleted
        }
    }
}
