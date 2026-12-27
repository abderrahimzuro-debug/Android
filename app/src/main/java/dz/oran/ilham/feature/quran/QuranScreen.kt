package dz.oran.ilham.feature.quran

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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Card
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dz.oran.ilham.R
import dz.oran.ilham.core.data.QuranAyah
import dz.oran.ilham.core.data.Surah
import dz.oran.ilham.core.search.ArabicSearch
import dz.oran.ilham.core.ui.AppFonts
import dz.oran.ilham.core.ui.AppIcon
import dz.oran.ilham.core.ui.AppIconKind
import dz.oran.ilham.core.ui.EmptyState
import dz.oran.ilham.core.ui.LoadingState
import dz.oran.ilham.core.ui.SearchField
import dz.oran.ilham.core.ui.SectionHeader
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest

@Composable
fun QuranScreen(viewModel: QuranViewModel, fonts: AppFonts) {
    val corpus by viewModel.corpus.collectAsState()
    val settings by viewModel.settings.collectAsState()
    val query by viewModel.query.collectAsState()
    val results by viewModel.results.collectAsState()
    val loading by viewModel.loading.collectAsState()
    val searching by viewModel.searching.collectAsState()
    val error by viewModel.error.collectAsState()
    val selected by viewModel.selected.collectAsState()
    val target by viewModel.target.collectAsState()
    val page by viewModel.page.collectAsState()
    val data = corpus
    val surah = data?.surahs?.firstOrNull { it.number == selected }
    if (loading && data == null) { LoadingState(); return }
    if (error && data == null) { EmptyState(stringResource(R.string.error_data)); return }
    if (data == null) return
    if (settings.quranMode == "page") {
        QuranPageScreen(data, page, settings.riwayah, fonts, viewModel::setMode, viewModel::goToPage, viewModel::stepPage, viewModel::select)
        return
    }
    if (surah != null) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            if (maxWidth >= 840.dp) Row(Modifier.fillMaxSize()) {
                Box(Modifier.weight(.32f)) { SurahList(data.surahs, fonts, { viewModel.select(it) }) }
                Box(Modifier.weight(.68f)) { SurahScreen(surah, target, settings.riwayah, fonts, viewModel::clearSelection, viewModel::setMode, viewModel::recordScroll) }
            } else SurahScreen(surah, target, settings.riwayah, fonts, viewModel::clearSelection, viewModel::setMode, viewModel::recordScroll)
        }
        return
    }
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement=Arrangement.spacedBy(12.dp)) {
        SectionHeader(stringResource(R.string.quran_title))
        QuranModeSwitch(settings.quranMode, viewModel::setMode)
        SearchField(query, viewModel::search, stringResource(R.string.quran_search))
        if (settings.quranPosition(settings.riwayah) != null) TextButton(onClick=viewModel::resume) { Text(stringResource(R.string.quran_resume)) }
        when {
            searching -> LoadingState()
            query.isNotBlank() && results.isEmpty() -> EmptyState(stringResource(R.string.search_empty))
            query.isNotBlank() -> LazyColumn(Modifier.fillMaxSize(), verticalArrangement=Arrangement.spacedBy(8.dp)) {
                items(results, key={it.id}) { ayah -> QuranResult(ayah, query, fonts) { viewModel.select(ayah.surahNo, ayah.ayahNo) } }
            }
            else -> SurahList(data.surahs, fonts, { viewModel.select(it) })
        }
    }
}

@Composable
private fun SurahList(surahs: List<Surah>, fonts: AppFonts, onSelect: (Int) -> Unit) {
    LazyColumn(Modifier.fillMaxSize().padding(horizontal=8.dp), verticalArrangement=Arrangement.spacedBy(8.dp)) {
        item { SectionHeader(stringResource(R.string.surahs)) }
        items(surahs, key={it.number}) { item ->
            Card(Modifier.fillMaxWidth().clickable { onSelect(item.number) }) {
                Row(Modifier.padding(16.dp), verticalAlignment=Alignment.CenterVertically, horizontalArrangement=Arrangement.SpaceBetween) {
                    Text(item.number.toString(), modifier=Modifier.weight(.15f), color=MaterialTheme.colorScheme.primary)
                    Text(item.nameAr, modifier=Modifier.weight(.6f), fontFamily=fonts.amiri, style=MaterialTheme.typography.titleLarge)
                    Text(stringResource(R.string.ayahs, item.count), modifier=Modifier.weight(.25f), style=MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable
private fun QuranResult(ayah: QuranAyah, query: String, fonts: AppFonts, onClick: () -> Unit) {
    Card(Modifier.fillMaxWidth().clickable(onClick=onClick)) {
        Column(Modifier.padding(16.dp), verticalArrangement=Arrangement.spacedBy(8.dp)) {
            Text("${ayah.surahNameAr} — ${stringResource(R.string.ayah, ayah.ayahNo)}", fontFamily=fonts.amiri, style=MaterialTheme.typography.titleMedium)
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Text(ArabicSearch.snippet(ayah.plainText ?: ayah.text, query), fontFamily=fonts.amiri, textAlign=TextAlign.Start)
            }
        }
    }
}

@Composable
private fun SurahScreen(
    surah: Surah,
    target: Int?,
    riwayah: String,
    fonts: AppFonts,
    back: () -> Unit,
    setMode: (String) -> Unit,
    recordScroll: (Int, Int) -> Unit,
) {
    val state = rememberLazyListState()
    val font = if (riwayah == "warsh") fonts.amiri else fonts.hafs
    val scrollPosition = remember(surah.number, riwayah) { { index: Int -> surah.ayahs.getOrNull(index)?.ayahNo?.let { recordScroll(surah.number, it) } } }
    LaunchedEffect(target, surah.number, riwayah) { state.scrollToItem(if (target == null) 0 else surah.ayahs.indexOfFirst { it.ayahNo == target }.coerceAtLeast(0)) }
    LaunchedEffect(surah.number, riwayah) {
        var interacted = false
        snapshotFlow { state.isScrollInProgress to state.firstVisibleItemIndex }.collectLatest { (moving, index) ->
            if (moving) interacted = true
            if (interacted) { delay(if (moving) 300 else 150); scrollPosition(index) }
        }
    }
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement=Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment=Alignment.CenterVertically) {
            IconButton(onClick=back) { AppIcon(AppIconKind.BACK) }
            Text(surah.nameAr, fontFamily=fonts.amiriBold, style=MaterialTheme.typography.headlineMedium, modifier=Modifier.weight(1f))
        }
        QuranModeSwitch("scroll", setMode)
        Box(Modifier.fillMaxSize(), contentAlignment=Alignment.TopCenter) {
            LazyColumn(Modifier.fillMaxWidth().widthIn(max=720.dp), state=state, verticalArrangement=Arrangement.spacedBy(12.dp)) {
                itemsIndexed(surah.ayahs, key={_, ayah -> ayah.id}) { index, ayah ->
                    if (index == 0 || surah.ayahs[index-1].jozz != ayah.jozz) Text(stringResource(R.string.juz, ayah.jozz), style=MaterialTheme.typography.titleMedium, color=MaterialTheme.colorScheme.primary)
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp), verticalArrangement=Arrangement.spacedBy(8.dp)) {
                            Text(stringResource(R.string.ayah, ayah.ayahNo), style=MaterialTheme.typography.labelLarge, color=MaterialTheme.colorScheme.primary)
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                val text = if (riwayah == "hafs" && font == null) ayah.plainText ?: ayah.text else ayah.text
                                Text(text, fontFamily=font ?: fonts.amiri, fontSize=if (font != null) 28.sp else 22.sp, lineHeight=if (font != null) 44.sp else 34.sp, textAlign=TextAlign.Start)
                            }
                        }
                    }
                }
            }
        }
    }
}
