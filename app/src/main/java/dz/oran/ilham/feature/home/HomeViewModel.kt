package dz.oran.ilham.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dz.oran.ilham.core.data.HomeItem
import dz.oran.ilham.core.data.HomeRepository
import dz.oran.ilham.core.location.LocationRepository
import dz.oran.ilham.core.prayer.PrayerRepository
import dz.oran.ilham.core.prayer.PrayerScheduler
import dz.oran.ilham.core.settings.SettingsRepository
import dz.oran.ilham.core.settings.SettingsState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class HomeViewModel(
    private val home: HomeRepository,
    private val settingsRepository: SettingsRepository,
    private val location: LocationRepository,
    val prayer: PrayerRepository,
    private val scheduler: PrayerScheduler,
) : ViewModel() {
    val settings = settingsRepository.settings.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), SettingsState())
    private val _query = MutableStateFlow("")
    val query = _query.asStateFlow()
    private val _results = MutableStateFlow<List<HomeItem>>(emptyList())
    val results = _results.asStateFlow()
    private val _now = MutableStateFlow(System.currentTimeMillis())
    val now: StateFlow<Long> = _now.asStateFlow()
    private val _error = MutableStateFlow(false)
    val error = _error.asStateFlow()
    private var searchJob: Job? = null

    init {
        viewModelScope.launch {
            while (isActive) { _now.value = System.currentTimeMillis(); delay(1000) }
        }
        viewModelScope.launch { settingsRepository.settings.collect { runCatching { scheduler.scheduleNext() } } }
        viewModelScope.launch {
            try {
                if (location.hasPermission()) location.current()?.let { settingsRepository.setLocation(it.latitude, it.longitude) }
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                // Keep the saved or default coordinates when automatic location is unavailable.
            }
        }
        search("")
    }

    fun search(value: String) {
        _query.value = value
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            delay(150)
            try { _results.value = home.search(value); _error.value = false } catch (_: Exception) { _error.value = true }
        }
    }
}
