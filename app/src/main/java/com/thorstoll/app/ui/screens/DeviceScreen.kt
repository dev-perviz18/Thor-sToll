package com.thorstoll.app.ui.screens

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.camera2.CameraCaptureSession
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraDevice
import android.hardware.camera2.CameraManager
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaRecorder
import android.os.Handler
import android.os.HandlerThread
import android.os.Looper
import android.view.Surface
import android.view.TextureView
import android.view.WindowManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.thorstoll.app.ui.components.GlassCard
import com.thorstoll.app.ui.components.GoldButton
import com.thorstoll.app.ui.components.Muted
import com.thorstoll.app.ui.components.SoftButton
import com.thorstoll.app.ui.theme.LocalCopy
import com.thorstoll.app.ui.theme.LocalPalette
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.PI
import kotlin.math.sin
import kotlin.math.sqrt

private data class Motion(
    val ax: Float = 0f,
    val ay: Float = 0f,
    val az: Float = 0f,
    val gx: Float = 0f,
    val gy: Float = 0f,
    val gz: Float = 0f,
    val heading: Float? = null,
    val lux: Float? = null,
    val proxNear: Boolean? = null,
    val hasAccel: Boolean = false,
    val hasGyro: Boolean = false,
    val hasCompass: Boolean = false,
    val hasLight: Boolean = false,
    val hasProx: Boolean = false,
)

@Composable
fun DeviceScreen() {
    val copy = LocalCopy.current
    val pal = LocalPalette.current
    val context = LocalContext.current
    val motion = rememberMotion()
    var micOn by remember { mutableStateOf(false) }
    var level by remember { mutableFloatStateOf(0f) }
    var tone by remember { mutableStateOf(false) }
    var camOk by remember { mutableStateOf(false) }
    var facing by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    var camGranted by remember {
        mutableStateOf(granted(context, Manifest.permission.CAMERA))
    }
    var micGranted by remember {
        mutableStateOf(granted(context, Manifest.permission.RECORD_AUDIO))
    }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        camGranted = result[Manifest.permission.CAMERA] == true || granted(context, Manifest.permission.CAMERA)
        micGranted = result[Manifest.permission.RECORD_AUDIO] == true || granted(context, Manifest.permission.RECORD_AUDIO)
    }
    DisposableEffect(Unit) {
        val activity = context.findActivity()
        activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose { activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }
    }
    if (micOn && micGranted) {
        MicLevel(onLevel = { level = it })
    }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(horizontal = 18.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        GlassCard { Muted(copy.devBlurb) }
        if (!camGranted || !micGranted) {
            GoldButton(copy.grant, Modifier.fillMaxWidth()) {
                ask.launch(arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO))
            }
        }
        GlassCard {
            Text(copy.devAccel, color = pal.ink, fontWeight = FontWeight.SemiBold)
            if (!motion.hasAccel) Muted(copy.devMissing) else {
                Muted("x ${fmt(motion.ax)}   y ${fmt(motion.ay)}   z ${fmt(motion.az)}")
                Muted("|a| ${fmt(sqrt(motion.ax * motion.ax + motion.ay * motion.ay + motion.az * motion.az))} m/s²")
            }
            Text(copy.devGyro, color = pal.ink, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 10.dp))
            if (!motion.hasGyro) Muted(copy.devMissing) else Muted("x ${fmt(motion.gx)}   y ${fmt(motion.gy)}   z ${fmt(motion.gz)} rad/s")
            Text(copy.devCompass, color = pal.ink, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 10.dp))
            if (!motion.hasCompass) {
                Muted(copy.devMissing)
            } else {
                Compass(motion.heading ?: 0f)
                Muted("${(motion.heading ?: 0f).toInt()}°")
            }
        }
        GlassCard {
            Text(copy.devLight, color = pal.ink, fontWeight = FontWeight.SemiBold)
            Muted(if (motion.hasLight) "${fmt(motion.lux ?: 0f)} lux" else copy.devMissing)
            Text(copy.devProx, color = pal.ink, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 10.dp))
            Muted(
                when {
                    !motion.hasProx -> copy.devMissing
                    motion.proxNear == true -> copy.devNear
                    else -> copy.devFar
                },
            )
        }
        GlassCard {
            Text(copy.devMic, color = pal.ink, fontWeight = FontWeight.SemiBold)
            if (!micGranted) {
                Muted(copy.needPerm)
            } else {
                Box(
                    Modifier
                        .padding(vertical = 8.dp)
                        .fillMaxWidth()
                        .height(12.dp)
                        .clip(RoundedCornerShape(100))
                        .background(pal.field),
                ) {
                    Box(
                        Modifier
                            .fillMaxWidth(level.coerceIn(0.02f, 1f))
                            .height(12.dp)
                            .background(pal.accent),
                    )
                }
                SoftButton(if (micOn) copy.devStop else copy.devListen) {
                    micOn = !micOn
                    if (!micOn) level = 0f
                }
            }
            Text(copy.devSpeaker, color = pal.ink, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 12.dp))
            SoftButton(copy.devPlay) {
                if (tone) return@SoftButton
                tone = true
                scope.launch {
                    try {
                        playChime()
                    } finally {
                        tone = false
                    }
                }
            }
            if (tone) Muted(copy.devPlaying, Modifier.padding(top = 6.dp))
        }
        GlassCard {
            Text(copy.devCamera, color = pal.ink, fontWeight = FontWeight.SemiBold)
            if (!camGranted) {
                Muted(copy.needPerm)
            } else {
                CameraPane(onFacing = { name, live ->
                    facing = name
                    camOk = live
                })
                Muted(
                    when {
                        camOk && facing == "back" -> "${copy.devLive} · ${copy.devBack}"
                        camOk && facing == "front" -> "${copy.devLive} · ${copy.devFront}"
                        camOk -> copy.devLive
                        else -> copy.devWait
                    },
                    Modifier.padding(top = 8.dp),
                )
            }
        }
        GlassCard {
            Text(copy.devTouch, color = pal.ink, fontWeight = FontWeight.SemiBold)
            Muted(copy.devTouchHint)
            TouchPad()
        }
    }
}

@Composable
private fun rememberMotion(): Motion {
    val context = LocalContext.current
    val state = remember { mutableStateOf(Motion()) }
    DisposableEffect(Unit) {
        val sensors = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val accel = sensors.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val gyro = sensors.getDefaultSensor(Sensor.TYPE_GYROSCOPE)
        val mag = sensors.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)
        val light = sensors.getDefaultSensor(Sensor.TYPE_LIGHT)
        val prox = sensors.getDefaultSensor(Sensor.TYPE_PROXIMITY)
        var gravity = FloatArray(3)
        var field = FloatArray(3)
        var haveG = false
        var haveM = false
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val now = state.value
                state.value = when (event.sensor.type) {
                    Sensor.TYPE_ACCELEROMETER -> {
                        gravity = event.values.clone()
                        haveG = true
                        now.copy(ax = event.values[0], ay = event.values[1], az = event.values[2], hasAccel = true, heading = heading(haveG, haveM, gravity, field) ?: now.heading, hasCompass = haveG && haveM || now.hasCompass)
                    }
                    Sensor.TYPE_GYROSCOPE -> now.copy(gx = event.values[0], gy = event.values[1], gz = event.values[2], hasGyro = true)
                    Sensor.TYPE_MAGNETIC_FIELD -> {
                        field = event.values.clone()
                        haveM = true
                        now.copy(heading = heading(haveG, haveM, gravity, field) ?: now.heading, hasCompass = haveG && haveM)
                    }
                    Sensor.TYPE_LIGHT -> now.copy(lux = event.values[0], hasLight = true)
                    Sensor.TYPE_PROXIMITY -> {
                        val max = event.sensor.maximumRange
                        now.copy(proxNear = event.values[0] < max * 0.8f, hasProx = true)
                    }
                    else -> now
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        listOf(accel, gyro, mag, light, prox).forEach { sensor ->
            if (sensor != null) sensors.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)
        }
        onDispose { sensors.unregisterListener(listener) }
    }
    return state.value
}

private fun heading(haveG: Boolean, haveM: Boolean, gravity: FloatArray, field: FloatArray): Float? {
    if (!haveG || !haveM) return null
    val matrix = FloatArray(9)
    val orientation = FloatArray(3)
    if (!SensorManager.getRotationMatrix(matrix, null, gravity, field)) return null
    SensorManager.getOrientation(matrix, orientation)
    var degrees = Math.toDegrees(orientation[0].toDouble()).toFloat()
    if (degrees < 0f) degrees += 360f
    return degrees
}

@Composable
private fun Compass(degrees: Float) {
    val pal = LocalPalette.current
    Canvas(Modifier.size(140.dp).padding(top = 8.dp)) {
        drawCircle(pal.stroke, style = Stroke(3f))
        drawCircle(pal.accent, radius = 4f)
        rotate(degrees, center) {
            drawLine(pal.accent, center, Offset(center.x, center.y - size.minDimension * 0.36f), strokeWidth = 6f)
        }
    }
}

@Composable
private fun MicLevel(onLevel: (Float) -> Unit) {
    DisposableEffect(Unit) {
        val sample = 44100
        val min = AudioRecord.getMinBufferSize(sample, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT)
        if (min <= 0) return@DisposableEffect onDispose {}
        val record = try {
            AudioRecord(MediaRecorder.AudioSource.MIC, sample, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, min * 2)
        } catch (_: SecurityException) {
            return@DisposableEffect onDispose {}
        }
        if (record.state != AudioRecord.STATE_INITIALIZED) {
            record.release()
            return@DisposableEffect onDispose {}
        }
        record.startRecording()
        val thread = Thread {
            val buffer = ShortArray(min)
            while (!Thread.currentThread().isInterrupted) {
                val count = record.read(buffer, 0, buffer.size)
                if (count <= 0) continue
                var sum = 0.0
                for (i in 0 until count) sum += buffer[i] * buffer[i]
                val rms = (sqrt(sum / count) / 32768.0).toFloat().coerceIn(0f, 1f)
                Handler(Looper.getMainLooper()).post { onLevel(rms) }
            }
        }
        thread.start()
        onDispose {
            thread.interrupt()
            try {
                record.stop()
            } catch (_: Exception) {
            }
            record.release()
        }
    }
}

private suspend fun playChime() {
    val sampleRate = 44100
    val notes = listOf(523.25 to 0.16, 659.25 to 0.16, 783.99 to 0.28)
    val gap = (0.03 * sampleRate).toInt()
    val total = notes.sumOf { (sampleRate * it.second).toInt() } + gap * notes.size
    val data = ShortArray(total)
    var index = 0
    for ((freq, seconds) in notes) {
        val count = (sampleRate * seconds).toInt()
        for (i in 0 until count) {
            val env = sin(PI * i / count)
            val wave = sin(2.0 * PI * freq * i / sampleRate) * env * 0.4
            data[index++] = (wave * 32767).toInt().toShort()
        }
        index += gap
    }
    val track = AudioTrack.Builder()
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                .build(),
        )
        .setAudioFormat(
            AudioFormat.Builder()
                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                .setSampleRate(sampleRate)
                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                .build(),
        )
        .setBufferSizeInBytes(data.size * 2)
        .setTransferMode(AudioTrack.MODE_STATIC)
        .build()
    try {
        track.write(data, 0, data.size)
        track.play()
        delay(1100)
    } finally {
        track.release()
    }
}

@Composable
private fun CameraPane(onFacing: (String, Boolean) -> Unit) {
    val context = LocalContext.current
    val holder = remember { CameraHolder() }
    var view by remember { mutableStateOf<TextureView?>(null) }
    AndroidView(
        factory = { ctx -> TextureView(ctx).also { view = it } },
        modifier = Modifier
            .fillMaxWidth()
            .height(200.dp)
            .clip(RoundedCornerShape(20.dp)),
    )
    DisposableEffect(view) {
        val texture = view ?: return@DisposableEffect onDispose { holder.close() }
        val listener = object : TextureView.SurfaceTextureListener {
            override fun onSurfaceTextureAvailable(surface: android.graphics.SurfaceTexture, width: Int, height: Int) {
                holder.open(context.applicationContext, Surface(surface), onFacing)
            }

            override fun onSurfaceTextureSizeChanged(surface: android.graphics.SurfaceTexture, width: Int, height: Int) = Unit

            override fun onSurfaceTextureDestroyed(surface: android.graphics.SurfaceTexture): Boolean {
                holder.close()
                onFacing("", false)
                return true
            }

            override fun onSurfaceTextureUpdated(surface: android.graphics.SurfaceTexture) {
                onFacing(holder.facing, true)
            }
        }
        texture.surfaceTextureListener = listener
        if (texture.isAvailable) {
            texture.surfaceTexture?.let { listener.onSurfaceTextureAvailable(it, texture.width, texture.height) }
        }
        onDispose { holder.close() }
    }
}

private class CameraHolder {
    var facing: String = ""
    private var device: CameraDevice? = null
    private var session: CameraCaptureSession? = null
    private var thread: HandlerThread? = null

    @Suppress("DEPRECATION")
    fun open(context: Context, surface: Surface, onFacing: (String, Boolean) -> Unit) {
        close()
        val worker = HandlerThread("thors-camera").also { it.start() }
        thread = worker
        val handler = Handler(worker.looper)
        val manager = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
        val id = manager.cameraIdList.firstOrNull { cam ->
            manager.getCameraCharacteristics(cam).get(CameraCharacteristics.LENS_FACING) == CameraCharacteristics.LENS_FACING_BACK
        } ?: manager.cameraIdList.firstOrNull() ?: return
        facing = if (manager.getCameraCharacteristics(id).get(CameraCharacteristics.LENS_FACING) == CameraCharacteristics.LENS_FACING_FRONT) "front" else "back"
        try {
            manager.openCamera(
                id,
                object : CameraDevice.StateCallback() {
                    override fun onOpened(camera: CameraDevice) {
                        device = camera
                        try {
                            camera.createCaptureSession(
                                listOf(surface),
                                object : CameraCaptureSession.StateCallback() {
                                    override fun onConfigured(capture: CameraCaptureSession) {
                                        session = capture
                                        val request = camera.createCaptureRequest(CameraDevice.TEMPLATE_PREVIEW).apply {
                                            addTarget(surface)
                                        }.build()
                                        capture.setRepeatingRequest(request, null, handler)
                                        Handler(Looper.getMainLooper()).post { onFacing(facing, true) }
                                    }

                                    override fun onConfigureFailed(capture: CameraCaptureSession) = Unit
                                },
                                handler,
                            )
                        } catch (_: Exception) {
                        }
                    }

                    override fun onDisconnected(camera: CameraDevice) {
                        camera.close()
                    }

                    override fun onError(camera: CameraDevice, error: Int) {
                        camera.close()
                    }
                },
                handler,
            )
        } catch (_: SecurityException) {
        } catch (_: Exception) {
        }
    }

    fun close() {
        try {
            session?.close()
        } catch (_: Exception) {
        }
        try {
            device?.close()
        } catch (_: Exception) {
        }
        session = null
        device = null
        thread?.quitSafely()
        thread = null
    }
}

@Composable
private fun TouchPad() {
    val pal = LocalPalette.current
    val copy = LocalCopy.current
    val cols = 8
    val rows = 10
    val total = cols * rows
    val marks = remember { BooleanArray(total) }
    var version by remember { mutableIntStateOf(0) }
    val covered = remember(version) { marks.count { it } }
    Column {
        Muted("$covered / $total")
        Canvas(
            Modifier
                .padding(top = 8.dp)
                .fillMaxWidth()
                .aspectRatio(0.8f)
                .clip(RoundedCornerShape(18.dp))
                .pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent()
                            val cellW = size.width.toFloat() / cols
                            val cellH = size.height.toFloat() / rows
                            var changed = false
                            event.changes.forEach { change ->
                                if (change.pressed) {
                                    val c = (change.position.x / cellW).toInt().coerceIn(0, cols - 1)
                                    val r = (change.position.y / cellH).toInt().coerceIn(0, rows - 1)
                                    val index = r * cols + c
                                    if (!marks[index]) {
                                        marks[index] = true
                                        changed = true
                                    }
                                    change.consume()
                                }
                            }
                            if (changed) version++
                        }
                    }
                },
        ) {
            val shown = version
            if (shown < 0) return@Canvas
            val cellW = size.width / cols
            val cellH = size.height / rows
            for (r in 0 until rows) {
                for (c in 0 until cols) {
                    val on = marks[r * cols + c]
                    drawRect(
                        color = if (on) pal.accent else pal.field,
                        topLeft = Offset(c * cellW + 2f, r * cellH + 2f),
                        size = androidx.compose.ui.geometry.Size(cellW - 4f, cellH - 4f),
                    )
                }
            }
        }
        SoftButton(copy.reset, Modifier.padding(top = 8.dp)) {
            marks.fill(false)
            version++
        }
    }
}

private fun granted(context: Context, permission: String): Boolean {
    return ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
}

private fun fmt(value: Float): String = String.format(Locale.US, "%.2f", value)

private fun Context.findActivity(): Activity? {
    var current: Context = this
    while (current is ContextWrapper) {
        if (current is Activity) return current
        current = current.baseContext
    }
    return null
}
