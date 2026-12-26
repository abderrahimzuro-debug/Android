package dz.oran.ilham.feature.qibla

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dz.oran.ilham.R
import dz.oran.ilham.core.ui.SectionHeader
import kotlin.math.roundToInt

@Composable
fun QiblaScreen(viewModel: QiblaViewModel) {
    val settings by viewModel.settings.collectAsState()
    val heading by viewModel.heading.collectAsState()
    val direction = viewModel.prayer.qiblaDirection(settings)
    val color = MaterialTheme.colorScheme.primary
    val outline = MaterialTheme.colorScheme.outline
    val secondary = MaterialTheme.colorScheme.secondary
    DisposableEffect(viewModel) { viewModel.start(); onDispose { viewModel.stop() } }
    Column(Modifier.fillMaxSize().padding(16.dp), horizontalAlignment=Alignment.CenterHorizontally, verticalArrangement=Arrangement.spacedBy(16.dp)) {
        SectionHeader(stringResource(R.string.qibla))
        Text(stringResource(R.string.qibla_direction), style=MaterialTheme.typography.titleLarge)
        Text("${direction.roundToInt()}°", style=MaterialTheme.typography.displayMedium, color=color)
        Canvas(Modifier.size(280.dp)) {
            val radius=size.minDimension*.42f
            val center=Offset(size.width/2,size.height/2)
            drawCircle(outline,radius,center,style=Stroke(4f))
            drawCircle(color,10f,center)
            rotate((direction-(heading ?: 0f)).toFloat(),center) {
                val path=Path().apply { moveTo(center.x,center.y-radius*.82f); lineTo(center.x-radius*.13f,center.y+radius*.2f); lineTo(center.x,center.y+radius*.08f); lineTo(center.x+radius*.13f,center.y+radius*.2f); close() }
                drawPath(path,secondary)
            }
            drawLine(outline, Offset(center.x,center.y-radius), Offset(center.x,center.y-radius*.88f), 5f)
            if (heading != null) rotate(-(heading ?: 0f), center) {
                drawCircle(color, 7f, Offset(center.x,center.y-radius*.96f))
            }
        }
        if (heading != null) Text("${stringResource(R.string.heading)}: ${heading!!.roundToInt()}°")
        Text(stringResource(R.string.north), color=outline)
        if (!viewModel.available) Text(stringResource(R.string.sensor_missing), color=MaterialTheme.colorScheme.error)
        Text(stringResource(R.string.distance_km, viewModel.prayer.distanceKm(settings)), style=MaterialTheme.typography.bodyLarge)
    }
}
