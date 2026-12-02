package com.example.nosleep

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Matrix
import android.media.AudioAttributes
import android.media.Ringtone
import android.media.RingtoneManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import com.google.mediapipe.framework.image.BitmapImageBuilder
import com.google.mediapipe.tasks.core.BaseOptions
import com.google.mediapipe.tasks.vision.core.RunningMode
import com.google.mediapipe.tasks.vision.facelandmarker.FaceLandmarker
import com.google.mediapipe.tasks.vision.facelandmarker.FaceLandmarkerResult
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** Всё, что экраны показывают о текущем состоянии слежения. */
data class EngineState(
    val faceVisible: Boolean = false,
    val closure: Float = 0f,
    val closedMs: Long = 0L,
    val perclos: Int = 0,
    val blinksPerMin: Int = 0,
    val alarmActive: Boolean = false,
    val alarmCount: Int = 0,
    val yawnCount: Int = 0,
    val longestClosedMs: Long = 0L,
    val lastAlarmClosedMs: Long = 0L,
    val calibLeft: Int = 0,
    val monitoring: Boolean = false,
    val tripStartedAt: Long = 0L,
    val modelError: String? = null,
)

/**
 * Камера -> MediaPipe Face Landmarker -> оценка закрытия глаз -> сигнал.
 * Всё считается на телефоне. Кадры нигде не сохраняются.
 */
class DrowsinessEngine(private val context: Context, private val store: Store) {

    private val _state = MutableStateFlow(EngineState())
    val state: StateFlow<EngineState> = _state

    private val executor: ExecutorService = Executors.newSingleThreadExecutor()
    private val main = Handler(Looper.getMainLooper())
    private var landmarker: FaceLandmarker? = null
    private var ringtone: Ringtone? = null

    // Состояние потока анализа.
    private var lastTs = 0L
    private var closedSince = 0L
    private var openSince = 0L
    private var noFaceSince = 0L
    private var alarmOn = false
    private var yawnSince = 0L
    private var yawnCounted = false
    private val samples = ArrayDeque<Pair<Long, Boolean>>()
    private var windowClosed = 0
    private val blinks = ArrayDeque<Long>()
    private var lastEmit = 0L
    private val calibSamples = ArrayList<Float>()
    private var calibUntil = 0L

    // Поездка.
    private var monitoring = false
    private var tripStartWall = 0L
    private var tripStartUptime = 0L
    private var alarmCount = 0
    private var yawnCount = 0
    private var longestClosed = 0L
    private var lastAlarmClosed = 0L
    private val alarmOffsets = ArrayList<Long>()

    init {
        try {
            val base = BaseOptions.builder().setModelAssetPath("face_landmarker.task").build()
            val options = FaceLandmarker.FaceLandmarkerOptions.builder()
                .setBaseOptions(base)
                .setRunningMode(RunningMode.VIDEO)
                .setNumFaces(1)
                .setOutputFaceBlendshapes(true)
                .build()
            landmarker = FaceLandmarker.createFromOptions(context, options)
        } catch (e: Exception) {
            _state.value = _state.value.copy(modelError = e.message ?: "unknown")
        }
    }

    /** Новый поток кадров для привязки к камере. */
    fun createAnalysis(): ImageAnalysis {
        val analysis = ImageAnalysis.Builder()
            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
            .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888)
            .build()
        analysis.setAnalyzer(executor) { proxy -> analyze(proxy) }
        return analysis
    }

    fun release() {
        stopSound()
        executor.shutdown()
        landmarker?.close()
    }

    // ---------- Управление ----------

    @Synchronized
    fun startTrip() {
        monitoring = true
        tripStartWall = System.currentTimeMillis()
        tripStartUptime = SystemClock.uptimeMillis()
        alarmCount = 0
        yawnCount = 0
        longestClosed = 0L
        lastAlarmClosed = 0L
        alarmOffsets.clear()
        _state.value = _state.value.copy(
            monitoring = true, tripStartedAt = tripStartWall,
            alarmCount = 0, yawnCount = 0, longestClosedMs = 0L, alarmActive = false,
        )
    }

    @Synchronized
    fun endTrip(): Trip {
        val now = SystemClock.uptimeMillis()
        monitoring = false
        alarmOn = false
        main.post { stopSound() }
        val trip = Trip(
            startMs = tripStartWall,
            durationMs = now - tripStartUptime,
            alarmOffsetsMs = alarmOffsets.toList(),
            longestClosedMs = longestClosed,
            yawns = yawnCount,
        )
        _state.value = _state.value.copy(monitoring = false, alarmActive = false)
        return trip
    }

    @Synchronized
    fun dismissAlarm() {
        if (alarmOn) {
            alarmOn = false
            openSince = 0L
            // Если глаза всё ещё закрыты, отсчёт до следующего сигнала начинается заново.
            closedSince = if (closedSince != 0L) SystemClock.uptimeMillis() else 0L
        }
        main.post { stopSound() }
        _state.value = _state.value.copy(alarmActive = false)
    }

    @Synchronized
    fun startCalibration() {
        calibSamples.clear()
        calibUntil = SystemClock.uptimeMillis() + 5000
    }

    /** Короткий пробный сигнал, чтобы проверить громкость и звук. */
    fun testAlarm() {
        main.post {
            playSound()
            main.postDelayed({ stopSound() }, 2500)
        }
    }

    // ---------- Анализ кадра ----------

    private fun analyze(proxy: ImageProxy) {
        try {
            val lm = landmarker ?: return
            val rotation = proxy.imageInfo.rotationDegrees
            val src = proxy.toBitmap()
            // Поворачиваем кадр "лицом вверх", чтобы модель работала в любой ориентации телефона.
            val bmp = if (rotation != 0) {
                val m = Matrix().apply { postRotate(rotation.toFloat()) }
                Bitmap.createBitmap(src, 0, 0, src.width, src.height, m, true)
            } else src
            var ts = proxy.imageInfo.timestamp / 1_000_000L
            if (ts <= lastTs) ts = lastTs + 1
            lastTs = ts
            val result = lm.detectForVideo(BitmapImageBuilder(bmp).build(), ts)
            handle(result, SystemClock.uptimeMillis())
        } catch (e: Exception) {
            // Пропускаем проблемный кадр.
        } finally {
            proxy.close()
        }
    }

    @Synchronized
    private fun handle(result: FaceLandmarkerResult, now: Long) {
        var closure = 0f
        var jaw = 0f
        var face = false
        val shapes = result.faceBlendshapes()
        if (result.faceLandmarks().isNotEmpty() && shapes.isPresent && shapes.get().isNotEmpty()) {
            var left = 0f
            var right = 0f
            var found = 0
            for (c in shapes.get()[0]) {
                when (c.categoryName()) {
                    "eyeBlinkLeft" -> {
                        left = c.score()
                        found++
                    }
                    "eyeBlinkRight" -> {
                        right = c.score()
                        found++
                    }
                    "jawOpen" -> {
                        jaw = c.score()
                    }
                }
            }
            if (found == 2) {
                face = true
                closure = (left + right) / 2f
            }
        }

        val threshold = store.threshold
        val hold = store.holdMs
        var closedMs = 0L
        var calibLeft = 0
        var force = false

        if (face) {
            noFaceSince = 0L
            val isClosed = closure > threshold
            samples.addLast(now to isClosed)
            if (isClosed) windowClosed++
            while (samples.isNotEmpty() && samples.first().first < now - 60_000) {
                if (samples.removeFirst().second) windowClosed--
            }
            while (blinks.isNotEmpty() && blinks.first() < now - 60_000) blinks.removeFirst()

            if (isClosed) {
                if (closedSince == 0L) closedSince = now
                closedMs = now - closedSince
                openSince = 0L
                if (monitoring && closedMs > longestClosed) longestClosed = closedMs
                if (monitoring && closedMs >= hold && !alarmOn) {
                    alarmOn = true
                    alarmCount++
                    lastAlarmClosed = closedMs
                    alarmOffsets.add(now - tripStartUptime)
                    force = true
                    main.post { playSound() }
                }
            } else {
                if (closedSince != 0L) {
                    val dur = now - closedSince
                    if (dur in 60..700) blinks.addLast(now)
                    closedSince = 0L
                }
                if (alarmOn) {
                    if (openSince == 0L) openSince = now
                    if (now - openSince >= 800) {
                        alarmOn = false
                        openSince = 0L
                        force = true
                        main.post { stopSound() }
                    }
                }
            }

            // Зевота: рот сильно открыт дольше 1,5 с (только Pro).
            if (monitoring && store.pro && store.yawnEnabled) {
                if (jaw > 0.6f) {
                    if (yawnSince == 0L) yawnSince = now
                    if (!yawnCounted && now - yawnSince >= 1500) {
                        yawnCounted = true
                        yawnCount++
                    }
                } else if (jaw < 0.4f) {
                    yawnSince = 0L
                    yawnCounted = false
                }
            }

            // Калибровка: порог ставим между вашим "открытым" значением и уверенным закрытием (0,8).
            val until = calibUntil
            if (until > 0) {
                if (now < until) {
                    calibSamples.add(closure)
                    calibLeft = ((until - now) / 1000).toInt() + 1
                } else {
                    val mean = if (calibSamples.isEmpty()) 0.1f else calibSamples.average().toFloat()
                    val t = ((mean + 0.8f) / 2f).coerceIn(0.3f, 0.7f)
                    calibUntil = 0L
                    store.updateThreshold(t)
                    store.updateCalibrated(true)
                    force = true
                }
            }
        } else {
            closedSince = 0L
            if (noFaceSince == 0L) noFaceSince = now
            if (alarmOn && now - noFaceSince > 3000) {
                alarmOn = false
                force = true
                main.post { stopSound() }
            }
            if (calibUntil > 0) calibLeft = ((calibUntil - now) / 1000).toInt() + 1
        }

        if (force || now - lastEmit >= 100) {
            lastEmit = now
            val perclos = if (samples.isEmpty()) 0 else windowClosed * 100 / samples.size
            _state.value = _state.value.copy(
                faceVisible = face,
                closure = closure,
                closedMs = closedMs,
                perclos = perclos,
                blinksPerMin = blinks.size,
                alarmActive = alarmOn,
                alarmCount = alarmCount,
                yawnCount = yawnCount,
                longestClosedMs = longestClosed,
                lastAlarmClosedMs = lastAlarmClosed,
                calibLeft = calibLeft,
            )
        }
    }

    // ---------- Звук ----------

    private fun playSound() {
        stopSound()
        val type = when (store.soundType) {
            1 -> RingtoneManager.TYPE_RINGTONE
            2 -> RingtoneManager.TYPE_NOTIFICATION
            else -> RingtoneManager.TYPE_ALARM
        }
        val uri = RingtoneManager.getDefaultUri(type)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
        val r = RingtoneManager.getRingtone(context, uri) ?: return
        r.setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            r.isLooping = true
            r.volume = store.volume / 100f
        }
        r.play()
        ringtone = r
    }

    private fun stopSound() {
        ringtone?.stop()
        ringtone = null
    }
}
