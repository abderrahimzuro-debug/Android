package dz.oran.ilham.feature.quran

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dz.oran.ilham.core.data.QuranAyah
import dz.oran.ilham.core.data.QuranCorpus
import dz.oran.ilham.core.data.QuranRepository
import dz.oran.ilham.core.settings.SettingsRepository
import dz.oran.ilham.core.settings.SettingsState
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class QuranViewModel(private val repository: QuranRepository, private val settingsRepository: SettingsRepository) : ViewModel() {
    private val _settings = MutableStateFlow(SettingsState())
    val settings = _settings.asStateFlow()
    private val _corpus = MutableStateFlow<QuranCorpus?>(null)
    val corpus = _corpus.asStateFlow()
    private val _query = MutableStateFlow("")
    val query = _query.asStateFlow()
    private val _results = MutableStateFlow<List<QuranAyah>>(emptyList())
    val results = _results.asStateFlow()
    private val _loading = MutableStateFlow(true)
    val loading = _loading.asStateFlow()
    private val _searching = MutableStateFlow(false)
    val searching = _searching.asStateFlow()
    private val _error = MutableStateFlow(false)
    val error = _error.asStateFlow()
    private val _selected = MutableStateFlow<Int?>(null)
    val selected = _selected.asStateFlow()
    private val _target = MutableStateFlow<Int?>(null)
    val target = _target.asStateFlow()
    private var searchJob: Job? = null

    init {
        viewModelScope.launch {
            settingsRepository.settings.collectLatest { state ->
                _settings.value = state
                _loading.value = true
                try { _corpus.value = repository.corpus(state.riwayah); _error.value = false } catch (_: Exception) { _error.value = true }
                _loading.value = false
                if (_query.value.isNotBlank()) search(_query.value)
            }
        }
    }

    fun search(value: String) {
        _query.value = value
        searchJob?.cancel()
        if (value.isBlank()) { _results.value = emptyList(); _searching.value = false; return }
        searchJob = viewModelScope.launch {
            _searching.value = true
            delay(180)
            try { _results.value = repository.search(_settings.value.riwayah, value); _error.value = false } catch (_: Exception) { _error.value = true }
            _searching.value = false
        }
    }

    fun select(surah: Int, ayah: Int? = null) { _selected.value = surah; _target.value = ayah }
    fun clearSelection() { _selected.value = null; _target.value = null }
}
