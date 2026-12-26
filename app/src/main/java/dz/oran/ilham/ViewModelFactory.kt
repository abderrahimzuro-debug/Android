package dz.oran.ilham

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import dz.oran.ilham.feature.azkar.AzkarViewModel
import dz.oran.ilham.feature.hadith.HadithViewModel
import dz.oran.ilham.feature.home.HomeViewModel
import dz.oran.ilham.feature.qibla.QiblaViewModel
import dz.oran.ilham.feature.quran.QuranViewModel
import dz.oran.ilham.feature.settings.SettingsViewModel

class IlhamViewModelFactory(private val context: Context, private val graph: AppGraph) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T = when {
        modelClass.isAssignableFrom(HomeViewModel::class.java) -> HomeViewModel(graph.home, graph.settings, graph.location, graph.prayer, graph.scheduler)
        modelClass.isAssignableFrom(QuranViewModel::class.java) -> QuranViewModel(graph.quran, graph.settings)
        modelClass.isAssignableFrom(HadithViewModel::class.java) -> HadithViewModel(graph.hadith)
        modelClass.isAssignableFrom(AzkarViewModel::class.java) -> AzkarViewModel(graph.azkar, graph.settings)
        modelClass.isAssignableFrom(SettingsViewModel::class.java) -> SettingsViewModel(graph.settings, graph.location, graph.scheduler)
        modelClass.isAssignableFrom(QiblaViewModel::class.java) -> QiblaViewModel(context.applicationContext, graph.settings, graph.prayer)
        else -> error("Unknown ViewModel ${modelClass.name}")
    } as T
}
