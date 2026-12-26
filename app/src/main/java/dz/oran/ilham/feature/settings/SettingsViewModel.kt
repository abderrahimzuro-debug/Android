package dz.oran.ilham.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dz.oran.ilham.core.location.LocationRepository
import dz.oran.ilham.core.prayer.PrayerScheduler
import dz.oran.ilham.core.settings.SettingsRepository
import dz.oran.ilham.core.settings.SettingsState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val repository: SettingsRepository,
    private val location: LocationRepository,
    private val scheduler: PrayerScheduler,
) : ViewModel() {
    val settings = repository.settings.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), SettingsState())
    private val _locationStatus = MutableStateFlow<Int?>(null)
    val locationStatus = _locationStatus.asStateFlow()

    fun language(value: String) { viewModelScope.launch { repository.setLanguage(value) } }
    fun riwayah(value: String) { viewModelScope.launch { repository.setRiwayah(value) } }
    fun method(value: String) { viewModelScope.launch { repository.setMethod(value); scheduler.scheduleNext() } }
    fun madhab(value: String) { viewModelScope.launch { repository.setMadhab(value); scheduler.scheduleNext() } }
    fun fajrAngle(value: Double) { viewModelScope.launch { repository.setFajrAngle(value); scheduler.scheduleNext() } }
    fun ishaAngle(value: Double) { viewModelScope.launch { repository.setIshaAngle(value); scheduler.scheduleNext() } }
    fun adhan(value: Boolean) { viewModelScope.launch { repository.setAdhanEnabled(value); scheduler.scheduleNext() } }
    fun sound(value: String) { viewModelScope.launch { repository.setAdhanSound(value) } }
    fun exactAvailable() = scheduler.exactAvailable()
    fun locationDenied() { _locationStatus.value = 0 }

    fun locate() { viewModelScope.launch {
        try {
            val result = location.current()
            if (result == null) { _locationStatus.value = 0; return@launch }
            repository.setLocation(result.latitude, result.longitude)
            try {
                scheduler.scheduleNext()
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                // The location is still saved if alarm scheduling is unavailable.
            }
            _locationStatus.value = 1
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            _locationStatus.value = 0
        }
    } }
}
