package dz.oran.ilham.core.prayer

import com.batoulapps.adhan2.CalculationMethod
import com.batoulapps.adhan2.Coordinates
import com.batoulapps.adhan2.Madhab
import com.batoulapps.adhan2.PrayerTimes
import com.batoulapps.adhan2.Qibla
import com.batoulapps.adhan2.data.DateComponents
import dz.oran.ilham.core.settings.SettingsState
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

enum class PrayerKind { FAJR, SUNRISE, DHUHR, ASR, MAGHRIB, ISHA }

data class PrayerEvent(val kind: PrayerKind, val timeMillis: Long)

data class PrayerDay(val date: LocalDate, val events: List<PrayerEvent>)

class PrayerRepository {
    @Suppress("API_NOT_AVAILABLE")
    @OptIn(kotlin.time.ExperimentalTime::class)
    fun day(settings: SettingsState, date: LocalDate = LocalDate.now()): PrayerDay {
        val method = runCatching { CalculationMethod.valueOf(settings.method) }.getOrDefault(CalculationMethod.MUSLIM_WORLD_LEAGUE)
        val madhab = runCatching { Madhab.valueOf(settings.madhab) }.getOrDefault(Madhab.SHAFI)
        val parameters = if (method == CalculationMethod.OTHER) {
            method.parameters.copy(madhab=madhab, fajrAngle=settings.fajrAngle, ishaAngle=settings.ishaAngle)
        } else method.parameters.copy(madhab=madhab)
        val times = PrayerTimes(
            Coordinates(settings.latitude, settings.longitude),
            DateComponents(date.year, date.monthValue, date.dayOfMonth),
            parameters,
        )
        return PrayerDay(
            date,
            listOf(
                PrayerEvent(PrayerKind.FAJR, times.fajr.toEpochMilliseconds()),
                PrayerEvent(PrayerKind.SUNRISE, times.sunrise.toEpochMilliseconds()),
                PrayerEvent(PrayerKind.DHUHR, times.dhuhr.toEpochMilliseconds()),
                PrayerEvent(PrayerKind.ASR, times.asr.toEpochMilliseconds()),
                PrayerEvent(PrayerKind.MAGHRIB, times.maghrib.toEpochMilliseconds()),
                PrayerEvent(PrayerKind.ISHA, times.isha.toEpochMilliseconds()),
            ),
        )
    }

    fun next(settings: SettingsState, now: Long = System.currentTimeMillis()): PrayerEvent {
        val date = Instant.ofEpochMilli(now).atZone(ZoneId.systemDefault()).toLocalDate()
        val today = day(settings, date)
        return today.events.firstOrNull { it.kind != PrayerKind.SUNRISE && it.timeMillis > now }
            ?: day(settings, date.plusDays(1)).events.first { it.kind == PrayerKind.FAJR }
    }

    fun qiblaDirection(settings: SettingsState): Double = Qibla(Coordinates(settings.latitude, settings.longitude)).direction

    fun distanceKm(settings: SettingsState): Double {
        val lat1 = Math.toRadians(settings.latitude)
        val lat2 = Math.toRadians(21.4225241)
        val deltaLat = lat2 - lat1
        val deltaLon = Math.toRadians(39.8261818 - settings.longitude)
        val a = sin(deltaLat / 2) * sin(deltaLat / 2) + cos(lat1) * cos(lat2) * sin(deltaLon / 2) * sin(deltaLon / 2)
        return 6371.0 * 2 * atan2(sqrt(a), sqrt(1 - a))
    }
}
