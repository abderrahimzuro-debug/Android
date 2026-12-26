package dz.oran.ilham.core.prayer

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import dz.oran.ilham.AppGraph
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class AdhanReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_ADHAN) return
        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val graph = AppGraph.get(context)
                val settings = graph.settings.settings.first()
                if (settings.adhanEnabled) {
                    runCatching { context.startForegroundService(Intent(context, AdhanService::class.java)) }
                        .onFailure { AdhanService.showFallbackNotification(context) }
                }
                graph.scheduler.scheduleNext()
            } finally {
                pending.finish()
            }
        }
    }

    companion object { const val ACTION_ADHAN = "dz.oran.ilham.action.ADHAN" }
}
