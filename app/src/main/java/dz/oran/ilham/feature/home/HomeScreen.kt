package dz.oran.ilham.feature.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dz.oran.ilham.R
import dz.oran.ilham.core.data.HomeItem
import dz.oran.ilham.core.prayer.PrayerKind
import dz.oran.ilham.core.settings.SettingsState
import dz.oran.ilham.core.ui.AppIcon
import dz.oran.ilham.core.ui.AppIconKind
import dz.oran.ilham.core.ui.SearchField
import dz.oran.ilham.core.ui.SectionHeader
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.chrono.HijrahChronology
import java.time.format.DateTimeFormatter
import java.util.Locale

fun prayerName(kind: PrayerKind): Int = when (kind) {
    PrayerKind.FAJR -> R.string.fajr
    PrayerKind.SUNRISE -> R.string.sunrise
    PrayerKind.DHUHR -> R.string.dhuhr
    PrayerKind.ASR -> R.string.asr
    PrayerKind.MAGHRIB -> R.string.maghrib
    PrayerKind.ISHA -> R.string.isha
}

private fun formatPrayerTime(timeMillis: Long, formatter: DateTimeFormatter?): String {
    val minutes = Math.floorMod(timeMillis, 86_400_000L) / 60_000L
    val fallback = "${(minutes / 60).toString().padStart(2, '0')}:${(minutes % 60).toString().padStart(2, '0')}"
    return runCatching { formatter?.format(Instant.ofEpochMilli(timeMillis)) ?: fallback }.getOrElse { fallback }
}

private fun icon(id: String): AppIconKind = when (id) {
    "quran_surahs" -> AppIconKind.QURAN
    "hadith_collections" -> AppIconKind.HADITH
    "azkar_morning", "azkar_evening" -> AppIconKind.AZKAR
    "adhan_alert", "settings_language", "settings_prayer_method", "settings_location", "settings_riwaya" -> AppIconKind.SETTINGS
    "qibla" -> AppIconKind.COMPASS
    else -> AppIconKind.PRAYER
}

@Composable
fun HomeScreen(viewModel: HomeViewModel, navigate: (String) -> Unit) {
    val settings by viewModel.settings.collectAsState()
    val query by viewModel.query.collectAsState()
    val results by viewModel.results.collectAsState()
    val now by viewModel.now.collectAsState()
    val error by viewModel.error.collectAsState()
    val date = remember(now) {
        runCatching { Instant.ofEpochMilli(now).atZone(ZoneId.systemDefault()).toLocalDate() }
            .getOrElse { LocalDate.ofEpochDay(Math.floorDiv(now, 86_400_000L)) }
    }
    val prayer = remember(settings, date) { runCatching { viewModel.prayer.day(settings, date) }.getOrNull() }
    val next = remember(settings, now) { runCatching { viewModel.prayer.next(settings, now) }.getOrNull() }
    val locale = remember(settings.language) { runCatching { Locale.forLanguageTag(settings.language) }.getOrDefault(Locale.US) }
    val formatter = remember(locale) {
        runCatching { DateTimeFormatter.ofPattern("HH:mm", locale).withZone(ZoneId.systemDefault()) }.getOrNull()
    }
    val gregorian = remember(date, locale, settings.language) {
        runCatching {
            DateTimeFormatter.ofPattern(if (settings.language == "en") "EEEE, d MMMM yyyy" else "EEEE، d MMMM yyyy", locale).format(date)
        }.getOrElse { date.toString() }
    }
    val hijri = remember(date, locale) {
        runCatching {
            DateTimeFormatter.ofPattern("d MMMM yyyy", locale).withChronology(HijrahChronology.INSTANCE).format(date)
        }.getOrNull()
    }
    LazyColumn(Modifier.fillMaxSize().padding(16.dp), verticalArrangement=Arrangement.spacedBy(12.dp)) {
        item { SectionHeader(stringResource(R.string.prayer_times)) }
        item {
            Column(verticalArrangement=Arrangement.spacedBy(4.dp)) {
                Text(gregorian, style=MaterialTheme.typography.bodyLarge)
                if (hijri != null) Text(hijri, style=MaterialTheme.typography.bodyMedium)
            }
        }
        item {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement=Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.next_prayer), style=MaterialTheme.typography.labelLarge)
                    if (next != null) {
                        val remaining = ((next.timeMillis - now) / 1000).coerceAtLeast(0)
                        val countdown = String.format(Locale.getDefault(), "%02d:%02d:%02d", remaining / 3600, (remaining / 60) % 60, remaining % 60)
                        Text("${stringResource(prayerName(next.kind))} — $countdown", style=MaterialTheme.typography.headlineMedium, fontWeight=FontWeight.Bold)
                    }
                }
            }
        }
        if (prayer != null) {
            items(prayer.events) { event ->
                val highlighted = event.kind == next?.kind
                val color = if (highlighted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                Row(Modifier.fillMaxWidth().padding(horizontal=8.dp), horizontalArrangement=Arrangement.SpaceBetween) {
                    Text(stringResource(prayerName(event.kind)), style=MaterialTheme.typography.bodyLarge, color=color, fontWeight=if (highlighted) FontWeight.Bold else FontWeight.Normal)
                    Text(formatPrayerTime(event.timeMillis, formatter), style=MaterialTheme.typography.bodyLarge, color=color, fontWeight=if (highlighted) FontWeight.Bold else FontWeight.Normal)
                }
            }
        }
        item { TextButton(onClick={navigate("qibla")}, modifier=Modifier.fillMaxWidth().heightIn(min=48.dp)) { AppIcon(AppIconKind.COMPASS, tint=MaterialTheme.colorScheme.primary); Spacer(Modifier.width(8.dp)); Text(stringResource(R.string.qibla)) } }
        item { Spacer(Modifier.height(8.dp)); SearchField(query, viewModel::search, stringResource(R.string.home_search)) }
        item { SectionHeader(stringResource(R.string.home_sections)) }
        if (error) { item { Text(stringResource(R.string.error_data), color=MaterialTheme.colorScheme.error) } }
        if (query.isNotBlank() && results.isEmpty() && !error) { item { Text(stringResource(R.string.search_empty), modifier=Modifier.padding(12.dp)) } }
        items(results, key={it.id}) { item -> HomeItemRow(item, settings, navigate) }
    }
}

@Composable
private fun HomeItemRow(item: HomeItem, settings: SettingsState, navigate: (String) -> Unit) {
    val route = when (item.id) {
        "prayer_times" -> "prayer"
        "qibla" -> "qibla"
        "quran_surahs" -> "quran"
        "hadith_collections" -> "hadith"
        "azkar_morning" -> "azkar?filter=1"
        "azkar_evening" -> "azkar?filter=2"
        "adhan_alert" -> "settings?section=adhan"
        "settings_language" -> "settings?section=language"
        "settings_prayer_method" -> "settings?section=method"
        "settings_location" -> "settings?section=location"
        "settings_riwaya" -> "settings?section=riwayah"
        else -> return
    }
    Card(Modifier.fillMaxWidth().clickable { navigate(route) }) {
        Row(Modifier.padding(16.dp), verticalAlignment=Alignment.CenterVertically) {
            AppIcon(icon(item.id), tint=MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(12.dp))
            Column { Text(if (settings.language == "en") item.titleEn else item.titleAr, style=MaterialTheme.typography.titleMedium); if (settings.language == "ar" && item.subtitleAr.isNotBlank()) Text(item.subtitleAr, style=MaterialTheme.typography.bodySmall) }
        }
    }
}
