package dz.oran.ilham.feature.hadith

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Card
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import dz.oran.ilham.R
import dz.oran.ilham.core.data.HadithBook
import dz.oran.ilham.core.data.HadithRecord
import dz.oran.ilham.core.ui.AppFonts
import dz.oran.ilham.core.ui.AppIcon
import dz.oran.ilham.core.ui.AppIconKind
import dz.oran.ilham.core.ui.EmptyState
import dz.oran.ilham.core.ui.LoadingState
import dz.oran.ilham.core.ui.SearchField
import dz.oran.ilham.core.ui.SectionHeader

@Composable
fun HadithScreen(viewModel: HadithViewModel, fonts: AppFonts) {
    val index by viewModel.index.collectAsState()
    val collection by viewModel.collection.collectAsState()
    val selectedBook by viewModel.book.collectAsState()
    val records by viewModel.records.collectAsState()
    val query by viewModel.query.collectAsState()
    val results by viewModel.results.collectAsState()
    val loading by viewModel.loading.collectAsState()
    val searching by viewModel.searching.collectAsState()
    val error by viewModel.error.collectAsState()
    val target by viewModel.target.collectAsState()
    val book = selectedBook
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement=Arrangement.spacedBy(12.dp)) {
        if (book != null) {
            BoxWithConstraints(Modifier.fillMaxSize()) {
                if (maxWidth >= 840.dp) Row(Modifier.fillMaxSize()) {
                    Box(Modifier.weight(.32f)) { BookList(index.filter { it.collection == book.collection }, { viewModel.open(it) }) }
                    Box(Modifier.weight(.68f)) { HadithReader(book, records, target, loading, error, fonts, { viewModel.selectCollection(book.collection) }) }
                } else HadithReader(book, records, target, loading, error, fonts, { viewModel.selectCollection(book.collection) })
            }
            return
        }
        if (collection == null) SectionHeader(stringResource(R.string.hadith_title)) else Row(verticalAlignment=Alignment.CenterVertically) {
            IconButton(onClick={viewModel.selectCollection(null)}) { AppIcon(AppIconKind.BACK) }
            Text(if (collection == "bukhari") stringResource(R.string.bukhari) else stringResource(R.string.muslim), style=MaterialTheme.typography.titleLarge)
        }
        SearchField(query, viewModel::search, stringResource(R.string.hadith_search))
        when {
            query.isNotBlank() && searching && results.isEmpty() -> { LinearProgressIndicator(Modifier.fillMaxWidth()); LoadingState() }
            query.isNotBlank() && results.isEmpty() -> EmptyState(stringResource(R.string.search_empty))
            query.isNotBlank() -> LazyColumn(Modifier.fillMaxSize(), verticalArrangement=Arrangement.spacedBy(8.dp)) {
                if (searching) item { LinearProgressIndicator(Modifier.fillMaxWidth()) }
                items(results, key={"${it.book.file}:${it.record?.id ?: 0}"}) { hit ->
                    Card(Modifier.fillMaxWidth().clickable { viewModel.open(hit.book, hit.record?.id) }) {
                        Column(Modifier.padding(16.dp), verticalArrangement=Arrangement.spacedBy(8.dp)) {
                            Text(if (hit.book.collection == "bukhari") stringResource(R.string.bukhari) else stringResource(R.string.muslim), style=MaterialTheme.typography.labelLarge, color=MaterialTheme.colorScheme.primary)
                            Text(hit.book.title, style=MaterialTheme.typography.titleMedium)
                            Text(hit.snippet, fontFamily=fonts.amiri, style=MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
            }
            loading -> LoadingState()
            error -> EmptyState(stringResource(R.string.error_data))
            collection == null -> LazyColumn(Modifier.fillMaxSize(), verticalArrangement=Arrangement.spacedBy(8.dp)) {
                items(listOf("bukhari", "muslim")) { name ->
                    Card(Modifier.fillMaxWidth().clickable { viewModel.selectCollection(name) }) {
                        Row(Modifier.padding(16.dp), horizontalArrangement=Arrangement.SpaceBetween) {
                            Text(if (name == "bukhari") stringResource(R.string.bukhari) else stringResource(R.string.muslim), style=MaterialTheme.typography.titleLarge)
                            Text(stringResource(R.string.hadith_count, index.filter { it.collection == name }.sumOf { it.count }), style=MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
            else -> BookList(index.filter { it.collection == collection }, { viewModel.open(it) })
        }
    }
}

@Composable
private fun BookList(books: List<HadithBook>, onSelect: (HadithBook) -> Unit) {
    LazyColumn(Modifier.fillMaxSize().padding(horizontal=8.dp), verticalArrangement=Arrangement.spacedBy(8.dp)) {
        items(books, key={it.file}) { item ->
            Card(Modifier.fillMaxWidth().clickable { onSelect(item) }) {
                Column(Modifier.padding(16.dp), verticalArrangement=Arrangement.spacedBy(4.dp)) {
                    Text(item.title, style=MaterialTheme.typography.titleMedium)
                    Text(stringResource(R.string.hadith_count, item.count), style=MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable
private fun HadithReader(book: HadithBook, records: List<HadithRecord>, target: Int?, loading: Boolean, error: Boolean, fonts: AppFonts, back: () -> Unit) {
    val state = rememberLazyListState()
    LaunchedEffect(target, records) { if (target != null) state.scrollToItem(records.indexOfFirst { it.id == target }.coerceAtLeast(0)) }
    Column(Modifier.fillMaxSize(), verticalArrangement=Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment=Alignment.CenterVertically) {
            IconButton(onClick=back) { AppIcon(AppIconKind.BACK) }
            Text(book.title, style=MaterialTheme.typography.titleLarge)
        }
        if (loading) { LoadingState(); return }
        if (error) { EmptyState(stringResource(R.string.error_data)); return }
        Box(Modifier.fillMaxSize(), contentAlignment=Alignment.TopCenter) {
            LazyColumn(Modifier.fillMaxWidth().widthIn(max=720.dp), state=state, verticalArrangement=Arrangement.spacedBy(10.dp)) {
                items(records, key={it.id}) { record ->
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp), verticalArrangement=Arrangement.spacedBy(8.dp)) {
                            Text(record.reference, style=MaterialTheme.typography.labelLarge, color=MaterialTheme.colorScheme.primary)
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) { Text(record.arabic, fontFamily=fonts.amiri, style=MaterialTheme.typography.bodyLarge, textAlign=TextAlign.Start) }
                            if (record.grade.isNotBlank()) Text(record.grade, style=MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    }
}
