package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.speech.tts.TextToSpeech
import com.example.model.RADIO_STATIONS
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

class GameAudioEngine(context: Context) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var tts: TextToSpeech? = null
    private var ttsReady = false

    @Volatile
    var soundEnabled: Boolean = true

    private var radioJob: Job? = null
    private var currentStationIndex: Int = -1

    init {
        tts = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts?.language = Locale.US
                ttsReady = true
            }
        }
    }

    fun speakLine(speaker: String, text: String, gesture: String) {
        if (!soundEnabled || !ttsReady || text.isBlank()) return
        val sp = speaker.uppercase(Locale.US)
        val pitch = when {
            "MOIRA" in sp -> 1.24f
            "YENNEFER" in sp -> 1.15f
            "CATALINA" in sp -> 1.18f
            "PETER" in sp -> 0.72f
            "DAVE" in sp -> 0.85f
            "TACTICAL" in sp -> 0.96f
            "AVON" in sp -> 1.05f
            else -> 0.92f
        }
        val rate = when (gesture.lowercase(Locale.US)) {
            "angry", "stop" -> 1.12f
            "sad" -> 0.88f
            "happy", "excited" -> 1.06f
            else -> 1.0f
        }
        tts?.setPitch(pitch)
        tts?.setSpeechRate(rate)
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "luma_dlg_${System.currentTimeMillis()}")
    }

    fun stopSpeech() {
        tts?.stop()
    }

    fun playSound(type: String) {
        if (!soundEnabled) return
        scope.launch {
            when (type) {
                "punch", "bat" -> playSynthTone(130f, 65f, 95, 0.45f, noiseMix = 0.45f)
                "shoot", "pistol" -> playSynthTone(440f, 110f, 110, 0.55f, noiseMix = 0.75f)
                "deagle", "shotgun" -> playSynthTone(290f, 70f, 180, 0.72f, noiseMix = 0.85f)
                "smg", "m16a1", "heavy_shoot", "arx160" -> playSynthTone(380f, 95f, 95, 0.55f, noiseMix = 0.7f)
                "sniper" -> playSynthTone(520f, 65f, 240, 0.78f, noiseMix = 0.85f)
                "horn" -> playDualTone(340f, 425f, 220, 0.35f)
                "pickup" -> playArpeggio(floatArrayOf(523.25f, 659.25f, 783.99f), 70, 0.32f)
                "mission" -> playArpeggio(floatArrayOf(392f, 493.88f, 587.33f, 783.99f), 110, 0.38f)
                "ring" -> playArpeggio(floatArrayOf(880f, 1174.66f, 880f, 1174.66f), 95, 0.28f)
                "car" -> playSynthTone(110f, 165f, 160, 0.3f, noiseMix = 0.25f)
                "explosion" -> playSynthTone(95f, 32f, 420, 0.8f, noiseMix = 0.92f)
                "shutter" -> playSynthTone(1400f, 520f, 60, 0.3f, noiseMix = 0.5f)
                "splash" -> playSynthTone(300f, 140f, 140, 0.28f, noiseMix = 0.8f)
                "boom" -> playSynthTone(85f, 38f, 500, 0.65f, noiseMix = 0.25f)
            }
        }
    }

    fun setRadioStation(index: Int) {
        radioJob?.cancel()
        if (index < 0 || index >= RADIO_STATIONS.size) {
            currentStationIndex = -1
            return
        }
        currentStationIndex = index
        val station = RADIO_STATIONS[index]
        radioJob = scope.launch {
            var step = 0
            while (isActive && currentStationIndex == index) {
                if (soundEnabled) {
                    val note = station.notesHz[step % station.notesHz.size]
                    playSynthTone(note, note * 0.98f, (station.bpmMs * 0.78).toInt().coerceAtLeast(80), 0.14f, noiseMix = 0.04f)
                    if (step % 2 == 0) {
                        playSynthTone(note * 0.5f, 42f, 95, 0.18f, noiseMix = 0.22f)
                    }
                }
                step += 1
                delay(station.bpmMs)
            }
        }
    }

    private fun playArpeggio(freqs: FloatArray, noteMs: Int, amp: Float) {
        freqs.forEach { f ->
            playSynthTone(f, f, noteMs, amp, noiseMix = 0f)
        }
    }

    private fun playDualTone(f1: Float, f2: Float, durationMs: Int, amp: Float) {
        val sampleRate = 22050
        val count = (sampleRate * durationMs / 1000).coerceAtLeast(256)
        val buffer = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val env = sin(PI * i / count).toFloat()
            val s = 0.5 * sin(2.0 * PI * f1 * t) + 0.5 * sin(2.0 * PI * f2 * t)
            buffer[i] = (s * env * amp * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        writePcm(sampleRate, buffer)
    }

    private fun playSynthTone(
        startHz: Float,
        endHz: Float,
        durationMs: Int,
        amp: Float,
        noiseMix: Float
    ) {
        val sampleRate = 22050
        val count = (sampleRate * durationMs / 1000).coerceAtLeast(256)
        val buffer = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val frac = i.toFloat() / count
            val freq = startHz + (endHz - startHz) * frac
            phase += 2.0 * PI * freq / sampleRate
            val env = exp(-4.2 * frac).toFloat()
            val tone = sin(phase).toFloat()
            val noise = (Random.nextFloat() * 2f - 1f)
            val mixed = tone * (1f - noiseMix) + noise * noiseMix
            val sample = (mixed * env * amp * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            buffer[i] = sample.toShort()
        }
        writePcm(sampleRate, buffer)
    }

    private fun writePcm(sampleRate: Int, buffer: ShortArray) {
        runCatching {
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            )
            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(maxOf(minBuf, buffer.size * 2))
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
            track.write(buffer, 0, buffer.size)
            track.play()
            Thread.sleep((buffer.size * 1000L / sampleRate) + 30L)
            track.stop()
            track.release()
        }
    }

    fun release() {
        radioJob?.cancel()
        tts?.stop()
        tts?.shutdown()
        tts = null
    }
}
