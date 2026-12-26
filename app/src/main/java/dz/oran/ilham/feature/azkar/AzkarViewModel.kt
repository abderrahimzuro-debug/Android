package dz.oran.ilham.feature.azkar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dz.oran.ilham.core.data.AzkarItem
import dz.oran.ilham.core.data.AzkarRepository
import dz.oran.ilham.core.settings.SettingsRepository
import dz.oran.ilham.core.settings.SettingsState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class AzkarViewModel(private val repository: AzkarRepository, private val settingsRepository: SettingsRepository) : ViewModel() {
    private val _settings = MutableStateFlow(SettingsState())
    val settings = _settings.asStateFlow()
    private val _items = MutableStateFlow<List<AzkarItem>>(emptyList())
    val items = _items.asStateFlow()
    private val _filter = MutableStateFlow(0)
    val filter = _filter.asStateFlow()
    private val _counts = MutableStateFlow<Map<Int, Int>>(emptyMap())
    val counts = _counts.asStateFlow()
    private val _error = MutableStateFlow(false)
    val error = _error.asStateFlow()

    init {
        viewModelScope.launch {
            settingsRepository.settings.collectLatest { state ->
                _settings.value = state
                try { _items.value = repository.items(state.language); _error.value = false } catch (_: Exception) { _error.value = true }
            }
        }
    }

    fun filter(value: Int) { _filter.value = value }
    fun increment(item: AzkarItem) { _counts.value = _counts.value + (item.order to ((_counts.value[item.order] ?: 0) + 1).coerceAtMost(item.count)) }
    fun reset(item: AzkarItem) { _counts.value = _counts.value - item.order }
}
