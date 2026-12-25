package id.haho.muslimdaily.data.sensor

import android.content.Context
import android.hardware.GeomagneticField
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.display.DisplayManager
import android.view.Display
import android.view.Surface
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.roundToInt

/** A compass reading: heading from true north and how much to trust it. */
data class Heading(val degrees: Double, val reliable: Boolean, val tilt: Tilt = Tilt.Flat)

/** How the phone leans, -1 to 1 each way: [x] to the right, [y] toward the reader. Only for the light on the glass. */
data class Tilt(val x: Float, val y: Float) {
    companion object {
        val Flat = Tilt(0f, 0f)
    }
}

/**
 * Device heading from the rotation-vector sensor (gyro-stabilised where the phone has one),
 * corrected from magnetic to true north for the given place.
 */
@Singleton
class CompassRepository @Inject constructor(@ApplicationContext private val context: Context) {
    private val sensors = context.getSystemService(SensorManager::class.java)
    private val displays = context.getSystemService(DisplayManager::class.java)

    private val sensor: Sensor?
        get() = sensors?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
            ?: sensors?.getDefaultSensor(Sensor.TYPE_GEOMAGNETIC_ROTATION_VECTOR)

    fun available(): Boolean = sensor != null

    fun headings(latitude: Double, longitude: Double): Flow<Heading> = callbackFlow {
        val s = sensor ?: run { close(); return@callbackFlow }
        val declination = GeomagneticField(latitude.toFloat(), longitude.toFloat(), 0f, System.currentTimeMillis()).declination
        val rotation = FloatArray(9)
        val orientation = FloatArray(3)
        var accuracy = SensorManager.SENSOR_STATUS_ACCURACY_HIGH
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                SensorManager.getRotationMatrixFromVector(rotation, event.values)
                SensorManager.getOrientation(rotation, orientation)
                val magnetic = Math.toDegrees(orientation[0].toDouble())
                // getOrientation gives the azimuth of the phone's natural top; in landscape the
                // screen's top is a quarter turn away from it.
                val turned = displays?.getDisplay(Display.DEFAULT_DISPLAY)?.rotation ?: Surface.ROTATION_0
                val screen = 90.0 * turned
                val trueNorth = ((magnetic + screen + declination) % 360.0 + 360.0) % 360.0
                trySend(Heading(trueNorth, accuracy >= SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM, tilt(orientation[2], -orientation[1], turned)))
            }

            override fun onAccuracyChanged(sensor: Sensor, value: Int) {
                accuracy = value
            }
        }
        sensors!!.registerListener(listener, s, SensorManager.SENSOR_DELAY_GAME)
        awaitClose { sensors.unregisterListener(listener) }
    }.conflate()

    /** Radians to steps of 1/50, so a phone lying still sends nothing new. */
    private fun tilt(roll: Float, pitch: Float, rotation: Int): Tilt {
        fun part(v: Float) = ((v / MAX_TILT).coerceIn(-1f, 1f) * 50).roundToInt() / 50f
        val x = part(roll)
        val y = part(pitch)
        return when (rotation) {
            Surface.ROTATION_90 -> Tilt(-y, x)
            Surface.ROTATION_180 -> Tilt(-x, -y)
            Surface.ROTATION_270 -> Tilt(y, -x)
            else -> Tilt(x, y)
        }
    }

    private companion object {
        /** About 35 degrees. */
        const val MAX_TILT = 0.61f
    }
}
