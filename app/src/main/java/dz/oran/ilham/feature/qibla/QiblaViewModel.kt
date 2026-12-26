package dz.oran.ilham.feature.qibla

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dz.oran.ilham.core.prayer.PrayerRepository
import dz.oran.ilham.core.settings.SettingsRepository
import dz.oran.ilham.core.settings.SettingsState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn

class QiblaViewModel(context: Context, repository: SettingsRepository, val prayer: PrayerRepository) : ViewModel() {
    val settings = repository.settings.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), SettingsState())
    private val sensors = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val sensor = sensors.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
    private val _heading = MutableStateFlow<Float?>(null)
    val heading = _heading.asStateFlow()
    val available: Boolean get() = sensor != null
    private var registered = false
    private val rotation = FloatArray(9)
    private val orientation = FloatArray(3)
    private val listener = object : SensorEventListener {
        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        override fun onSensorChanged(event: SensorEvent) {
            SensorManager.getRotationMatrixFromVector(rotation, event.values)
            SensorManager.getOrientation(rotation, orientation)
            val raw = ((Math.toDegrees(orientation[0].toDouble()) + 360) % 360).toFloat()
            val previous = _heading.value
            val delta = if (previous == null) 0f else ((raw - previous + 540f) % 360f) - 180f
            _heading.value = if (previous == null) raw else (previous + delta * .2f + 360f) % 360f
        }
    }

    fun start() { if (!registered && sensor != null) { registered = sensors.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI) } }
    fun stop() { if (registered) sensors.unregisterListener(listener); registered = false }
    override fun onCleared() { stop(); super.onCleared() }
}
