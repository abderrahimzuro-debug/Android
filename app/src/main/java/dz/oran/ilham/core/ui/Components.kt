package dz.oran.ilham.core.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dz.oran.ilham.R

enum class AppIconKind { PRAYER, QURAN, HADITH, AZKAR, SETTINGS, SEARCH, MIC, BACK, LOCATION, COMPASS, RESET, CLOSE }

@Composable
fun AppIcon(kind: AppIconKind, modifier: Modifier = Modifier, tint: Color = MaterialTheme.colorScheme.onSurface) {
    Canvas(modifier.size(24.dp)) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = w / 13f)
        fun line(x1: Float, y1: Float, x2: Float, y2: Float) = drawLine(tint, Offset(x1*w,y1*h), Offset(x2*w,y2*h), stroke.width)
        when (kind) {
            AppIconKind.PRAYER -> { drawCircle(tint, radius=w*.32f, style=stroke); line(.5f,.18f,.5f,.5f); line(.5f,.5f,.7f,.62f) }
            AppIconKind.QURAN -> { drawRoundRect(tint, topLeft=Offset(w*.12f,h*.18f), size=androidx.compose.ui.geometry.Size(w*.76f,h*.64f), style=stroke); line(.5f,.18f,.5f,.82f); line(.22f,.36f,.4f,.36f); line(.6f,.36f,.78f,.36f) }
            AppIconKind.HADITH -> { drawRoundRect(tint, topLeft=Offset(w*.14f,h*.15f), size=androidx.compose.ui.geometry.Size(w*.72f,h*.7f), style=stroke); line(.25f,.32f,.75f,.32f); line(.25f,.48f,.75f,.48f); line(.25f,.64f,.6f,.64f) }
            AppIconKind.AZKAR -> { drawCircle(tint, radius=w*.3f, style=stroke); drawCircle(tint, radius=w*.08f, center=Offset(w*.68f,h*.28f)); line(.18f,.75f,.82f,.75f) }
            AppIconKind.SETTINGS -> { drawCircle(tint, radius=w*.18f, style=stroke); for (i in 0..7) { val a=i*Math.PI/4; val x=.5f+kotlin.math.cos(a).toFloat()*.34f; val y=.5f+kotlin.math.sin(a).toFloat()*.34f; drawCircle(tint, radius=w*.055f, center=Offset(x*w,y*h)) } }
            AppIconKind.SEARCH -> { drawCircle(tint, radius=w*.29f, center=Offset(w*.43f,h*.43f), style=stroke); line(.64f,.64f,.88f,.88f) }
            AppIconKind.MIC -> { drawRoundRect(tint, topLeft=Offset(w*.37f,h*.1f), size=androidx.compose.ui.geometry.Size(w*.26f,h*.48f), style=stroke); drawArc(tint, 0f, 180f, false, Offset(w*.2f,h*.2f), androidx.compose.ui.geometry.Size(w*.6f,h*.6f), style=stroke); line(.5f,.8f,.5f,.93f); line(.3f,.93f,.7f,.93f) }
            AppIconKind.BACK -> { line(.7f,.18f,.3f,.5f); line(.3f,.5f,.7f,.82f) }
            AppIconKind.LOCATION -> { val path=Path().apply { moveTo(w*.5f,h*.9f); lineTo(w*.2f,h*.45f); quadraticBezierTo(w*.2f,h*.1f,w*.5f,h*.1f); quadraticBezierTo(w*.8f,h*.1f,w*.8f,h*.45f); close() }; drawPath(path,tint,style=stroke); drawCircle(tint,radius=w*.1f,center=Offset(w*.5f,h*.4f),style=stroke) }
            AppIconKind.COMPASS -> { drawCircle(tint,radius=w*.4f,style=stroke); val path=Path().apply { moveTo(w*.65f,h*.22f); lineTo(w*.55f,h*.56f); lineTo(w*.35f,h*.78f); lineTo(w*.45f,h*.44f); close() }; drawPath(path,tint) }
            AppIconKind.RESET -> { drawArc(tint, 35f, 280f, false, Offset(w*.15f,h*.15f), androidx.compose.ui.geometry.Size(w*.7f,h*.7f), style=stroke); line(.15f,.15f,.15f,.42f); line(.15f,.15f,.42f,.15f) }
            AppIconKind.CLOSE -> { line(.2f,.2f,.8f,.8f); line(.8f,.2f,.2f,.8f) }
        }
    }
}

@Composable
fun SearchField(value: String, onValueChange: (String) -> Unit, label: String, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val voice = remember(context) { VoiceInput(context) }
    var message by remember { mutableStateOf<String?>(null) }
    val unavailable = stringResource(R.string.voice_unavailable)
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) voice.start(onValueChange) { message = unavailable } else message = unavailable
    }
    DisposableEffect(voice) { onDispose { voice.destroy() } }
    Column(modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = value,
            onValueChange = { message = null; onValueChange(it) },
            label = { Text(label) },
            singleLine = true,
            leadingIcon = { AppIcon(AppIconKind.SEARCH) },
            trailingIcon = {
                IconButton(onClick = {
                    if (!voice.available()) { message = unavailable; return@IconButton }
                    if (context.checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                        voice.start(onValueChange) { message = unavailable }
                    } else permission.launch(Manifest.permission.RECORD_AUDIO)
                }, modifier = Modifier.size(48.dp)) { AppIcon(AppIconKind.MIC) }
            },
            modifier = Modifier.fillMaxWidth(),
        )
        if (message != null) Text(message!!, color=MaterialTheme.colorScheme.error, style=MaterialTheme.typography.bodySmall, modifier=Modifier.padding(top=4.dp))
    }
}

@Composable
fun LoadingState() { Box(Modifier.fillMaxSize(), contentAlignment=Alignment.Center) { CircularProgressIndicator() } }

@Composable
fun EmptyState(message: String) { Box(Modifier.fillMaxSize(), contentAlignment=Alignment.Center) { Text(message, modifier=Modifier.padding(24.dp), style=MaterialTheme.typography.bodyLarge) } }

@Composable
fun SectionHeader(title: String, action: (@Composable () -> Unit)? = null) {
    Row(Modifier.fillMaxWidth().heightIn(min=48.dp), horizontalArrangement=Arrangement.SpaceBetween, verticalAlignment=Alignment.CenterVertically) {
        Text(title, style=MaterialTheme.typography.titleLarge, modifier=Modifier.weight(1f))
        if (action != null) { Spacer(Modifier.width(8.dp)); action() }
    }
}
