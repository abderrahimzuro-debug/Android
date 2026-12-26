package dz.oran.ilham.feature.azkar

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import dz.oran.ilham.R
import dz.oran.ilham.core.ui.AppFonts
import dz.oran.ilham.core.ui.AppIcon
import dz.oran.ilham.core.ui.AppIconKind
import dz.oran.ilham.core.ui.EmptyState
import dz.oran.ilham.core.ui.SectionHeader

@Composable
fun AzkarScreen(viewModel: AzkarViewModel, fonts: AppFonts) {
    val items by viewModel.items.collectAsState()
    val filter by viewModel.filter.collectAsState()
    val counts by viewModel.counts.collectAsState()
    val error by viewModel.error.collectAsState()
    val haptics = LocalHapticFeedback.current
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement=Arrangement.spacedBy(12.dp)) {
        SectionHeader(stringResource(R.string.azkar_title))
        Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
            FilterChip(selected=filter==0, onClick={viewModel.filter(0)}, label={Text(stringResource(R.string.all))}, modifier=Modifier.weight(1f).heightIn(min=48.dp))
            FilterChip(selected=filter==1, onClick={viewModel.filter(1)}, label={Text(stringResource(R.string.morning))}, modifier=Modifier.weight(1f).heightIn(min=48.dp))
            FilterChip(selected=filter==2, onClick={viewModel.filter(2)}, label={Text(stringResource(R.string.evening))}, modifier=Modifier.weight(1f).heightIn(min=48.dp))
        }
        if (error) { EmptyState(stringResource(R.string.error_data)); return }
        Box(Modifier.fillMaxSize(), contentAlignment=Alignment.TopCenter) {
            LazyColumn(Modifier.fillMaxWidth().widthIn(max=720.dp), verticalArrangement=Arrangement.spacedBy(12.dp)) {
                items(items.filter { filter == 0 || it.type == 0 || it.type == filter }, key={it.order}) { item ->
                    val count = counts[item.order] ?: 0
                    var expanded by rememberSaveable(item.order) { mutableStateOf(false) }
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp), verticalArrangement=Arrangement.spacedBy(10.dp)) {
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) { Text(item.content, fontFamily=fonts.amiri, style=MaterialTheme.typography.bodyLarge, textAlign=TextAlign.Start) }
                            if (!item.translation.isNullOrBlank()) Text(item.translation, style=MaterialTheme.typography.bodyMedium)
                            if (!item.transliteration.isNullOrBlank()) Text(item.transliteration, style=MaterialTheme.typography.bodySmall)
                            if (item.countDescription.isNotBlank()) Text(item.countDescription, style=MaterialTheme.typography.bodySmall)
                            if (item.fadl.isNotBlank() || item.source.isNotBlank()) {
                                TextButton(onClick={expanded=!expanded}, modifier=Modifier.heightIn(min=48.dp)) { Text(stringResource(R.string.virtue)) }
                                if (expanded) {
                                    if (item.fadl.isNotBlank()) Text(item.fadl, style=MaterialTheme.typography.bodySmall)
                                    if (item.source.isNotBlank()) Text(item.source, style=MaterialTheme.typography.labelSmall)
                                }
                            }
                            LinearProgressIndicator(progress={if (item.count > 0) count.toFloat()/item.count else 0f}, modifier=Modifier.fillMaxWidth())
                            Row(Modifier.fillMaxWidth(), horizontalArrangement=Arrangement.SpaceBetween, verticalAlignment=Alignment.CenterVertically) {
                                Text("$count / ${item.count}", style=MaterialTheme.typography.titleLarge, color=MaterialTheme.colorScheme.primary)
                                Row(verticalAlignment=Alignment.CenterVertically) {
                                    IconButton(onClick={viewModel.reset(item)}) { AppIcon(AppIconKind.RESET) }
                                    Button(onClick={viewModel.increment(item); if (count + 1 >= item.count) haptics.performHapticFeedback(HapticFeedbackType.LongPress)}, enabled=count < item.count, modifier=Modifier.heightIn(min=48.dp)) { Text(if (count >= item.count) stringResource(R.string.completed) else stringResource(R.string.tap)) }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
