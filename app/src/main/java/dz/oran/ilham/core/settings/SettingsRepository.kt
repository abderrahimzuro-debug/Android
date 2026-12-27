package dz.oran.ilham.core.settings

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

private val Context.ilhamSettings by preferencesDataStore("ilham_settings")

data class QuranReadingPosition(val page: Int, val surah: Int, val ayah: Int)

data class SettingsState(
    val language: String = "ar",
    val riwayah: String = "hafs",
    val method: String = "MUSLIM_WORLD_LEAGUE",
    val madhab: String = "SHAFI",
    val fajrAngle: Double = 18.0,
    val ishaAngle: Double = 17.0,
    val latitude: Double = 35.6964,
    val longitude: Double = -0.6337,
    val adhanEnabled: Boolean = true,
    val adhanSound: String = "adhan.mp3",
    val quranMode: String = "scroll",
    val hafsPosition: QuranReadingPosition? = null,
    val warshPosition: QuranReadingPosition? = null,
) {
    fun quranPosition(riwayah: String): QuranReadingPosition? = if (riwayah == "warsh") warshPosition else hafsPosition
}

class SettingsRepository(private val context: Context) {
    private object Keys {
        val language = stringPreferencesKey("language")
        val riwayah = stringPreferencesKey("riwayah")
        val method = stringPreferencesKey("method")
        val madhab = stringPreferencesKey("madhab")
        val fajrAngle = doublePreferencesKey("fajr_angle")
        val ishaAngle = doublePreferencesKey("isha_angle")
        val latitude = doublePreferencesKey("latitude")
        val longitude = doublePreferencesKey("longitude")
        val adhanEnabled = booleanPreferencesKey("adhan_enabled")
        val adhanSound = stringPreferencesKey("adhan_sound")
        val quranMode = stringPreferencesKey("quran_mode")
        val hafsPage = intPreferencesKey("quran_hafs_page")
        val hafsSurah = intPreferencesKey("quran_hafs_surah")
        val hafsAyah = intPreferencesKey("quran_hafs_ayah")
        val warshPage = intPreferencesKey("quran_warsh_page")
        val warshSurah = intPreferencesKey("quran_warsh_surah")
        val warshAyah = intPreferencesKey("quran_warsh_ayah")
    }

    val settings: Flow<SettingsState> = context.ilhamSettings.data
        .catch { error -> if (error is IOException) emit(emptyPreferences()) else throw error }
        .map { preferences ->
            SettingsState(
                language = preferences[Keys.language] ?: "ar",
                riwayah = preferences[Keys.riwayah] ?: "hafs",
                method = preferences[Keys.method] ?: "MUSLIM_WORLD_LEAGUE",
                madhab = preferences[Keys.madhab] ?: "SHAFI",
                fajrAngle = preferences[Keys.fajrAngle] ?: 18.0,
                ishaAngle = preferences[Keys.ishaAngle] ?: 17.0,
                latitude = preferences[Keys.latitude] ?: 35.6964,
                longitude = preferences[Keys.longitude] ?: -0.6337,
                adhanEnabled = preferences[Keys.adhanEnabled] ?: true,
                adhanSound = preferences[Keys.adhanSound] ?: "adhan.mp3",
                quranMode = (preferences[Keys.quranMode] ?: "scroll").let { if (it == "page") it else "scroll" },
                hafsPosition = position(preferences[Keys.hafsPage], preferences[Keys.hafsSurah], preferences[Keys.hafsAyah]),
                warshPosition = position(preferences[Keys.warshPage], preferences[Keys.warshSurah], preferences[Keys.warshAyah]),
            )
        }

    private fun position(page: Int?, surah: Int?, ayah: Int?): QuranReadingPosition? =
        if (page != null && page in 1..604 && surah != null && surah in 1..114 && ayah != null && ayah >= 1) {
            QuranReadingPosition(page, surah, ayah)
        } else null

    suspend fun setLanguage(value: String) = context.ilhamSettings.edit { it[Keys.language] = value }
    suspend fun setRiwayah(value: String) = context.ilhamSettings.edit { it[Keys.riwayah] = value }
    suspend fun setMethod(value: String) = context.ilhamSettings.edit { it[Keys.method] = value }
    suspend fun setMadhab(value: String) = context.ilhamSettings.edit { it[Keys.madhab] = value }
    suspend fun setFajrAngle(value: Double) { if (value in 1.0..30.0) context.ilhamSettings.edit { it[Keys.fajrAngle] = value } }
    suspend fun setIshaAngle(value: Double) { if (value in 1.0..30.0) context.ilhamSettings.edit { it[Keys.ishaAngle] = value } }
    suspend fun setAdhanEnabled(value: Boolean) = context.ilhamSettings.edit { it[Keys.adhanEnabled] = value }
    suspend fun setAdhanSound(value: String) = context.ilhamSettings.edit { it[Keys.adhanSound] = value }

    suspend fun setQuranMode(value: String) {
        if (value != "scroll" && value != "page") return
        context.ilhamSettings.edit { it[Keys.quranMode] = value }
    }

    suspend fun setQuranPosition(riwayah: String, position: QuranReadingPosition) {
        if (position.page !in 1..604 || position.surah !in 1..114 || position.ayah < 1) return
        context.ilhamSettings.edit { preferences ->
            val warsh = riwayah == "warsh"
            preferences[if (warsh) Keys.warshPage else Keys.hafsPage] = position.page
            preferences[if (warsh) Keys.warshSurah else Keys.hafsSurah] = position.surah
            preferences[if (warsh) Keys.warshAyah else Keys.hafsAyah] = position.ayah
        }
    }

    suspend fun setLocation(latitude: Double, longitude: Double) {
        if (!latitude.isFinite() || !longitude.isFinite() || latitude !in -90.0..90.0 || longitude !in -180.0..180.0) return
        context.ilhamSettings.edit {
            it[Keys.latitude] = latitude
            it[Keys.longitude] = longitude
        }
    }
}
