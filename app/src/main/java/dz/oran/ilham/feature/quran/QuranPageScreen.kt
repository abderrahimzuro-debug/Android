package dz.oran.ilham.feature.quran

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dz.oran.ilham.R
import dz.oran.ilham.core.data.QuranCorpus
import dz.oran.ilham.core.data.QuranPagination
import dz.oran.ilham.core.data.Surah
import dz.oran.ilham.core.ui.AppFonts
import dz.oran.ilham.core.ui.EmptyState
import kotlinx.coroutines.flow.collect

@Composable
fun QuranModeSwitch(mode: String, setMode: (String) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement=Arrangement.spacedBy(8.dp)) {
        FilterChip(
            selected=mode == "scroll", onClick={ setMode("scroll") },
            label={ Text(stringResource(R.string.quran_scroll_mode), textAlign=TextAlign.Center) },
            modifier=Modifier.weight(1f).heightIn(min=48.dp),
        )
        FilterChip(
            selected=mode == "page", onClick={ setMode("page") },
            label={ Text(stringResource(R.string.quran_page_mode), textAlign=TextAlign.Center) },
            modifier=Modifier.weight(1f).heightIn(min=48.dp),
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun QuranPageScreen(
    corpus: QuranCorpus,
    page: Int,
    riwayah: String,
    fonts: AppFonts,
    setMode: (String) -> Unit,
    goToPage: (Int) -> Boolean,
    stepPage: (Int) -> Unit,
    selectSurah: (Int, Int?) -> Unit,
) {
    var jump by rememberSaveable { mutableStateOf<String?>(null) }
    Column(Modifier.fillMaxSize().padding(horizontal=12.dp, vertical=8.dp), verticalArrangement=Arrangement.spacedBy(4.dp)) {
        QuranModeSwitch("page", setMode)
        Row(Modifier.fillMaxWidth(), verticalAlignment=Alignment.CenterVertically, horizontalArrangement=Arrangement.spacedBy(4.dp)) {
            TextButton(onClick={ stepPage(-1) }, enabled=page > QuranPagination.FIRST_PAGE, modifier=Modifier.weight(1f).heightIn(min=48.dp)) {
                Text(stringResource(R.string.quran_previous), textAlign=TextAlign.Center)
            }
            Text(stringResource(R.string.quran_page, page, QuranPagination.LAST_PAGE), modifier=Modifier.weight(1.4f), style=MaterialTheme.typography.titleMedium, textAlign=TextAlign.Center)
            TextButton(onClick={ stepPage(1) }, enabled=page < QuranPagination.LAST_PAGE, modifier=Modifier.weight(1f).heightIn(min=48.dp)) {
                Text(stringResource(R.string.quran_next), textAlign=TextAlign.Center)
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement=Arrangement.spacedBy(8.dp)) {
            TextButton(onClick={ jump="page" }, modifier=Modifier.weight(1f).heightIn(min=48.dp)) { Text(stringResource(R.string.quran_jump_page), textAlign=TextAlign.Center) }
            TextButton(onClick={ jump="surah" }, modifier=Modifier.weight(1f).heightIn(min=48.dp)) { Text(stringResource(R.string.quran_jump_surah), textAlign=TextAlign.Center) }
        }
        key(riwayah) {
            val pager = rememberPagerState(initialPage=QuranPagination.clamp(page)-1, pageCount={ QuranPagination.LAST_PAGE })
            val currentPage by rememberUpdatedState(page)
            val currentGoToPage by rememberUpdatedState(goToPage)
            LaunchedEffect(page, pager) { if (pager.currentPage != QuranPagination.clamp(page)-1) pager.scrollToPage(QuranPagination.clamp(page)-1) }
            LaunchedEffect(pager) {
                snapshotFlow { pager.settledPage }.collect { index ->
                    if (index+1 != currentPage) currentGoToPage(index+1)
                }
            }
            HorizontalPager(state=pager, modifier=Modifier.fillMaxWidth().weight(1f)) { index ->
                val ayahs = corpus.pages[index+1].orEmpty()
                if (ayahs.isEmpty()) EmptyState(stringResource(R.string.error_data)) else Box(Modifier.fillMaxSize(), contentAlignment=Alignment.TopCenter) {
                    LazyColumn(Modifier.fillMaxWidth().widthIn(max=720.dp), contentPadding=PaddingValues(horizontal=8.dp, vertical=8.dp), verticalArrangement=Arrangement.spacedBy(12.dp)) {
                        itemsIndexed(ayahs, key={ _, ayah -> ayah.id }) { position, ayah ->
                            if (position == 0 || ayahs[position-1].surahNo != ayah.surahNo) {
                                Text(ayah.surahNameAr, fontFamily=fonts.amiriBold, style=MaterialTheme.typography.headlineSmall, modifier=Modifier.fillMaxWidth(), textAlign=TextAlign.Center)
                            }
                            if (ayah.page.crossesPage) {
                                // The bundled verse has no word/line split positions; retain its complete text on both referenced pages.
                                val continuation = if (index+1 == ayah.page.start) R.string.quran_continues_to else R.string.quran_continues_from
                                val otherPage = if (index+1 == ayah.page.start) ayah.page.end else ayah.page.start
                                Text("${stringResource(R.string.ayah, ayah.ayahNo)} • ${stringResource(continuation, otherPage)}", style=MaterialTheme.typography.labelMedium, color=MaterialTheme.colorScheme.primary, modifier=Modifier.fillMaxWidth())
                            }
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                val font = if (riwayah == "warsh") fonts.amiri else fonts.hafs
                                val text = if (riwayah == "hafs" && font == null) ayah.plainText ?: ayah.text else ayah.text
                                Text(text, fontFamily=font ?: fonts.amiri, fontSize=if (font != null) 28.sp else 22.sp, lineHeight=if (font != null) 44.sp else 34.sp, textAlign=TextAlign.Start, modifier=Modifier.fillMaxWidth())
                            }
                        }
                    }
                }
            }
        }
    }
    when (jump) {
        "page" -> JumpPageDialog(page, { jump=null }, { value -> if (goToPage(value)) jump=null })
        "surah" -> JumpSurahDialog(corpus.surahs, fonts, { jump=null }, { value -> selectSurah(value, null); jump=null })
    }
}

@Composable
private fun JumpPageDialog(page: Int, dismiss: () -> Unit, goToPage: (Int) -> Unit) {
    var input by rememberSaveable { mutableStateOf(page.toString()) }
    val parsed = QuranPagination.parsePage(input)
    AlertDialog(
        onDismissRequest=dismiss,
        title={ Text(stringResource(R.string.quran_jump_page)) },
        text={
            Column(verticalArrangement=Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value=input, onValueChange={ input=it }, label={ Text(stringResource(R.string.quran_page_number)) },
                    singleLine=true, isError=input.isNotBlank() && parsed == null,
                    keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number, imeAction=ImeAction.Done),
                    keyboardActions=KeyboardActions(onDone={ parsed?.let(goToPage) }), modifier=Modifier.fillMaxWidth(),
                )
                Text(stringResource(R.string.quran_page_range), style=MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton={ TextButton(onClick={ parsed?.let(goToPage) }, enabled=parsed != null) { Text(stringResource(R.string.quran_go)) } },
        dismissButton={ TextButton(onClick=dismiss) { Text(stringResource(R.string.quran_cancel)) } },
    )
}

@Composable
private fun JumpSurahDialog(surahs: List<Surah>, fonts: AppFonts, dismiss: () -> Unit, select: (Int) -> Unit) {
    AlertDialog(
        onDismissRequest=dismiss,
        title={ Text(stringResource(R.string.quran_jump_surah)) },
        text={
            LazyColumn(Modifier.fillMaxWidth().heightIn(max=360.dp)) {
                items(surahs, key={ it.number }) { surah ->
                    TextButton(onClick={ select(surah.number) }, modifier=Modifier.fillMaxWidth().heightIn(min=48.dp)) {
                        Text(stringResource(R.string.quran_surah_option, surah.number, surah.nameAr), fontFamily=fonts.amiri, textAlign=TextAlign.Start, modifier=Modifier.fillMaxWidth())
                    }
                }
            }
        },
        confirmButton={ TextButton(onClick=dismiss) { Text(stringResource(R.string.quran_cancel)) } },
    )
}
