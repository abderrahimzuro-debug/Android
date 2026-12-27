package dz.oran.ilham.core.ui

import android.content.Context
import android.graphics.Typeface
import androidx.compose.ui.text.font.FontFamily
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

data class AppFonts(
    val amiri: FontFamily,
    val amiriBold: FontFamily,
    val hafs: FontFamily?,
    val warsh: FontFamily?,
)

class FontRepository(private val context: Context) {
    private val mutex = Mutex()
    private var cache: AppFonts? = null

    suspend fun load(): AppFonts = mutex.withLock {
        cache ?: runCatching {
            withContext(Dispatchers.IO) {
                fun font(path: String): FontFamily? = runCatching {
                    FontFamily(Typeface.createFromAsset(context.assets, path))
                }.getOrNull()
                AppFonts(
                    amiri = font("fonts/Amiri-Regular.ttf") ?: FontFamily.Default,
                    amiriBold = font("fonts/Amiri-Bold.ttf") ?: FontFamily.Default,
                    hafs = font("fonts/hafssmart.ttf"),
                    warsh = font("fonts/warsh.ttf"),
                )
            }
        }.getOrElse {
            AppFonts(amiri=FontFamily.Default, amiriBold=FontFamily.Default, hafs=null, warsh=null)
        }.also { cache = it }
    }
}
