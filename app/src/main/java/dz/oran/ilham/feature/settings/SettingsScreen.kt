package dz.oran.ilham.feature.settings

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import dz.oran.ilham.R
import dz.oran.ilham.core.ui.SectionHeader

@Composable
fun SettingsScreen(viewModel: SettingsViewModel, section: String = "") {
    val state by viewModel.settings.collectAsState()
    val locationStatus by viewModel.locationStatus.collectAsState()
    val context = LocalContext.current
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { granted ->
        if (granted.values.any { it }) viewModel.locate() else viewModel.locationDenied()
    }
    val notification = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    val list = rememberLazyListState()
    LaunchedEffect(section, state.method) {
        val offset = if (state.method == "OTHER") 1 else 0
        val index = when (section) { "language" -> 1; "riwayah" -> 2; "method" -> 3; "location" -> 5 + offset; "adhan" -> 6 + offset; else -> 0 }
        list.scrollToItem(index)
    }
    LazyColumn(Modifier.fillMaxSize().padding(16.dp), state=list, verticalArrangement=Arrangement.spacedBy(12.dp)) {
        item { SectionHeader(stringResource(R.string.settings_title)) }
        item { ChoiceCard(stringResource(R.string.language), listOf("ar" to R.string.arabic, "en" to R.string.english), state.language, viewModel::language) }
        item { ChoiceCard(stringResource(R.string.riwayah), listOf("hafs" to R.string.hafs, "warsh" to R.string.warsh), state.riwayah, viewModel::riwayah) }
        item { ChoiceCard(stringResource(R.string.calculation_method), methods, state.method, viewModel::method) }
        if (state.method == "OTHER") item {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement=Arrangement.spacedBy(8.dp)) {
                    var fajr by rememberSaveable { mutableStateOf(state.fajrAngle.toString()) }
                    var isha by rememberSaveable { mutableStateOf(state.ishaAngle.toString()) }
                    OutlinedTextField(fajr, { value -> fajr=value; value.toDoubleOrNull()?.let { if (it in 1.0..30.0) viewModel.fajrAngle(it) } }, label={Text(stringResource(R.string.fajr_angle))}, singleLine=true, keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Decimal), modifier=Modifier.fillMaxWidth())
                    OutlinedTextField(isha, { value -> isha=value; value.toDoubleOrNull()?.let { if (it in 1.0..30.0) viewModel.ishaAngle(it) } }, label={Text(stringResource(R.string.isha_angle))}, singleLine=true, keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Decimal), modifier=Modifier.fillMaxWidth())
                }
            }
        }
        item { ChoiceCard(stringResource(R.string.madhab), listOf("SHAFI" to R.string.standard, "HANAFI" to R.string.hanafi), state.madhab, viewModel::madhab) }
        item {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement=Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.location), style=MaterialTheme.typography.titleMedium)
                    Text(stringResource(R.string.coordinates, state.latitude, state.longitude))
                    TextButton(onClick={ permission.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)) }, modifier=Modifier.heightIn(min=48.dp)) { Text(stringResource(R.string.locate_now)) }
                    if (locationStatus != null) Text(stringResource(if (locationStatus == 1) R.string.location_success else R.string.location_failed))
                }
            }
        }
        item {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement=Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement=Arrangement.SpaceBetween, verticalAlignment=Alignment.CenterVertically) {
                        Text(stringResource(R.string.adhan_enabled), style=MaterialTheme.typography.titleMedium)
                        Switch(checked=state.adhanEnabled, onCheckedChange={viewModel.adhan(it)})
                    }
                    Text(stringResource(R.string.adhan_sound), style=MaterialTheme.typography.titleSmall)
                    FilterChip(selected=state.adhanSound=="adhan.mp3", onClick={viewModel.sound("adhan.mp3")}, label={Text(stringResource(R.string.adhan_sound_name))}, modifier=Modifier.fillMaxWidth().heightIn(min=48.dp))
                    if (Build.VERSION.SDK_INT >= 31 && !viewModel.exactAvailable()) {
                        Text(stringResource(R.string.exact_alarm_missing))
                        TextButton(onClick={ context.startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${context.packageName}")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }, modifier=Modifier.heightIn(min=48.dp)) { Text(stringResource(R.string.open_alarm_settings)) }
                    }
                    if (Build.VERSION.SDK_INT >= 33 && context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                        Text(stringResource(R.string.notification_permission_missing))
                        TextButton(onClick={ notification.launch(Manifest.permission.POST_NOTIFICATIONS) }, modifier=Modifier.heightIn(min=48.dp)) { Text(stringResource(R.string.open_notification_settings)) }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChoiceCard(title: String, options: List<Pair<String, Int>>, selected: String, onSelect: (String) -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement=Arrangement.spacedBy(8.dp)) {
            Text(title, style=MaterialTheme.typography.titleMedium)
            options.forEach { (value, label) ->
                FilterChip(selected=selected==value, onClick={onSelect(value)}, label={Text(stringResource(label))}, modifier=Modifier.fillMaxWidth().heightIn(min=48.dp))
            }
        }
    }
}

private val methods = listOf(
    "MUSLIM_WORLD_LEAGUE" to R.string.method_mwl,
    "EGYPTIAN" to R.string.method_egyptian,
    "KARACHI" to R.string.method_karachi,
    "UMM_AL_QURA" to R.string.method_umm,
    "DUBAI" to R.string.method_dubai,
    "MOON_SIGHTING_COMMITTEE" to R.string.method_moon,
    "NORTH_AMERICA" to R.string.method_north_america,
    "KUWAIT" to R.string.method_kuwait,
    "QATAR" to R.string.method_qatar,
    "SINGAPORE" to R.string.method_singapore,
    "TURKEY" to R.string.method_turkey,
    "OTHER" to R.string.method_other,
)
