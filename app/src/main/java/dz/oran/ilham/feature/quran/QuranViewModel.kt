package dz.oran.ilham.feature.quran

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dz.oran.ilham.core.data.QuranAyah
import dz.oran.ilham.core.data.QuranCorpus
import dz.oran.ilham.core.data.QuranPagination
import dz.oran.ilham.core.data.QuranRepository
import dz.oran.ilham.core.settings.QuranReadingPosition
import dz.oran.ilham.core.settings.SettingsRepository
import dz.oran.ilham.core.settings.SettingsState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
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
    private val _page = MutableStateFlow(QuranPagination.FIRST_PAGE)
    val page = _page.asStateFlow()
    private var searchJob: Job? = null
    private var loadedRiwayah: String? = null
    private var activePosition: QuranReadingPosition? = null

    init {
        viewModelScope.launch {
            settingsRepository.settings.collect { state ->
                _settings.value = state
                if (loadedRiwayah != state.riwayah) {
                    if (loadedRiwayah != null) {
                        _corpus.value = null
                        _selected.value = null
                        _target.value = null
                        _page.value = QuranPagination.FIRST_PAGE
                        activePosition = null
                        _results.value = emptyList()
                    }
                    loadedRiwayah = state.riwayah
                    _loading.value = true
                    try {
                        val corpus = repository.corpus(state.riwayah)
                        _corpus.value = corpus
                        restore(state.quranPosition(state.riwayah), corpus)
                        _error.value = false
                    } catch (error: CancellationException) {
                        throw error
                    } catch (_: Exception) {
                        _error.value = true
                    }
                    _loading.value = false
                    if (_query.value.isNotBlank()) search(_query.value)
                }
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
            try { _results.value = repository.search(_settings.value.riwayah, value); _error.value = false } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) { _error.value = true }
            _searching.value = false
        }
    }

    fun setMode(value: String) {
        if (value != "scroll" && value != "page") return
        if (_settings.value.quranMode == value) return
        val position = activePosition ?: pagePosition(_page.value)
        if (position != null) {
            activePosition = position
            _page.value = position.page
            _selected.value = position.surah
            _target.value = position.ayah
        }
        val riwayah = _settings.value.riwayah
        viewModelScope.launch {
            settingsRepository.setQuranMode(value)
            if (position != null) settingsRepository.setQuranPosition(riwayah, position)
        }
    }

    fun select(surah: Int, ayah: Int? = null) {
        val chapter = _corpus.value?.surahs?.firstOrNull { it.number == surah } ?: return
        val verse = if (ayah == null) chapter.ayahs.firstOrNull() else chapter.ayahs.firstOrNull { it.ayahNo == ayah }
        val page = verse?.page?.start ?: _page.value
        _selected.value = surah
        _target.value = verse?.ayahNo
        if (verse != null) activate(QuranReadingPosition(QuranPagination.clamp(page), surah, verse.ayahNo))
    }

    fun goToPage(value: Int): Boolean {
        if (!QuranPagination.isPage(value)) return false
        val position = pagePosition(value) ?: return false
        activate(position)
        return true
    }

    fun stepPage(delta: Int) { goToPage(QuranPagination.step(_page.value, delta)) }

    fun resume() {
        val position = activePosition ?: _settings.value.quranPosition(_settings.value.riwayah) ?: pagePosition(QuranPagination.FIRST_PAGE) ?: return
        activate(position)
    }

    fun recordScroll(surah: Int, ayah: Int) {
        if (_selected.value != surah || _settings.value.quranMode != "scroll") return
        val verse = _corpus.value?.surahs?.firstOrNull { it.number == surah }?.ayahs?.firstOrNull { it.ayahNo == ayah } ?: return
        val page = if (QuranPagination.pages(verse.page.start, verse.page.end)?.contains(_page.value) == true) _page.value else verse.page.start
        val position = QuranReadingPosition(QuranPagination.clamp(page), surah, ayah)
        if (activePosition == position) return
        activePosition = position
        _page.value = position.page
        save(position)
    }

    fun clearSelection() { _selected.value = null; _target.value = null }

    private fun restore(position: QuranReadingPosition?, corpus: QuranCorpus) {
        if (position == null) return
        val page = if (corpus.pages.containsKey(position.page)) position.page else QuranPagination.FIRST_PAGE
        val chapter = corpus.surahs.firstOrNull { it.number == position.surah }
        val verse = chapter?.ayahs?.firstOrNull { it.ayahNo == position.ayah }
        val validVerse = if (verse != null && QuranPagination.pages(verse.page.start, verse.page.end)?.contains(page) == true) verse else corpus.pages[page]?.firstOrNull()
        val restored = if (validVerse != null) QuranReadingPosition(page, validVerse.surahNo, validVerse.ayahNo) else return
        _page.value = restored.page
        _selected.value = restored.surah
        _target.value = restored.ayah
        activePosition = restored
    }

    private fun pagePosition(page: Int): QuranReadingPosition? {
        val ayah = _corpus.value?.pages?.get(page)?.firstOrNull() ?: return null
        return QuranReadingPosition(page, ayah.surahNo, ayah.ayahNo)
    }

    private fun activate(position: QuranReadingPosition) {
        activePosition = position
        _page.value = position.page
        _selected.value = position.surah
        _target.value = position.ayah
        save(position)
    }

    private fun save(position: QuranReadingPosition) {
        val riwayah = _settings.value.riwayah
        viewModelScope.launch { settingsRepository.setQuranPosition(riwayah, position) }
    }
}
