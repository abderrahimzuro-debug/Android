package dz.oran.ilham.feature.hadith

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dz.oran.ilham.core.data.HadithBook
import dz.oran.ilham.core.data.HadithHit
import dz.oran.ilham.core.data.HadithRecord
import dz.oran.ilham.core.data.HadithRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class HadithViewModel(private val repository: HadithRepository) : ViewModel() {
    private val _index = MutableStateFlow<List<HadithBook>>(emptyList())
    val index = _index.asStateFlow()
    private val _collection = MutableStateFlow<String?>(null)
    val collection = _collection.asStateFlow()
    private val _book = MutableStateFlow<HadithBook?>(null)
    val book = _book.asStateFlow()
    private val _records = MutableStateFlow<List<HadithRecord>>(emptyList())
    val records = _records.asStateFlow()
    private val _query = MutableStateFlow("")
    val query = _query.asStateFlow()
    private val _results = MutableStateFlow<List<HadithHit>>(emptyList())
    val results = _results.asStateFlow()
    private val _loading = MutableStateFlow(true)
    val loading = _loading.asStateFlow()
    private val _searching = MutableStateFlow(false)
    val searching = _searching.asStateFlow()
    private val _error = MutableStateFlow(false)
    val error = _error.asStateFlow()
    private val _target = MutableStateFlow<Int?>(null)
    val target = _target.asStateFlow()
    private var searchJob: Job? = null
    private var bookJob: Job? = null

    init {
        viewModelScope.launch {
            try { _index.value = repository.index(); _error.value = false } catch (_: Exception) { _error.value = true }
            _loading.value = false
        }
    }

    fun selectCollection(value: String?) { _collection.value = value; _book.value = null; _records.value = emptyList(); _target.value = null }

    fun open(book: HadithBook, target: Int? = null) {
        _collection.value = book.collection
        _book.value = book
        _target.value = target
        _records.value = emptyList()
        bookJob?.cancel()
        bookJob = viewModelScope.launch {
            _loading.value = true
            try { _records.value = repository.book(book.file); _error.value = false } catch (_: Exception) { _error.value = true }
            _loading.value = false
        }
    }

    fun search(value: String) {
        _query.value = value
        searchJob?.cancel()
        if (value.isBlank()) { _results.value = emptyList(); _searching.value = false; return }
        searchJob = viewModelScope.launch {
            _searching.value = true
            _results.value = emptyList()
            delay(180)
            try {
                _results.value = repository.search(value) { hits -> _results.value = hits }
                _error.value = false
            } catch (_: Exception) { _error.value = true }
            _searching.value = false
        }
    }
}
