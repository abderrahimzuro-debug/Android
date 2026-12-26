package dz.oran.ilham

import android.content.Context
import dz.oran.ilham.core.data.AssetReader
import dz.oran.ilham.core.data.AzkarRepository
import dz.oran.ilham.core.data.HadithRepository
import dz.oran.ilham.core.data.HomeRepository
import dz.oran.ilham.core.data.QuranRepository
import dz.oran.ilham.core.location.LocationRepository
import dz.oran.ilham.core.prayer.PrayerRepository
import dz.oran.ilham.core.prayer.PrayerScheduler
import dz.oran.ilham.core.settings.SettingsRepository
import dz.oran.ilham.core.ui.FontRepository

class AppGraph private constructor(context: Context) {
    val settings = SettingsRepository(context)
    val assets = AssetReader(context)
    val fonts = FontRepository(context)
    val home = HomeRepository(assets)
    val quran = QuranRepository(assets)
    val hadith = HadithRepository(assets)
    val azkar = AzkarRepository(assets)
    val location = LocationRepository(context)
    val prayer = PrayerRepository()
    val scheduler = PrayerScheduler(context, settings, prayer)

    companion object {
        @Volatile private var instance: AppGraph? = null

        fun get(context: Context): AppGraph = instance ?: synchronized(this) {
            instance ?: AppGraph(context.applicationContext).also { instance = it }
        }
    }
}
