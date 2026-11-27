package fenrir.build.service

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.sin
import kotlin.random.Random

enum class AmbientSoundPreset(val id: String, val label: String) {
    OFF("off", "Off"),
    RAIN("rain", "Rain"),
    BROWN("brown", "Brown"),
    LIBRARY("library", "Library"),
    CAFE("cafe", "Cafe"),
    FIREPLACE("fireplace", "Fireplace");

    companion object {
        fun fromId(raw: String?): AmbientSoundPreset =
            entries.firstOrNull { it.id == raw } ?: OFF
    }
}

class AmbientSoundPlayer {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var playJob: Job? = null

    @Volatile
    private var currentPreset: AmbientSoundPreset = AmbientSoundPreset.OFF

    @Volatile
    private var currentVolume: Float = 0.35f

    fun setVolume(vol: Float) {
        currentVolume = vol.coerceIn(0f, 1f)
    }

    fun play(preset: AmbientSoundPreset, vol: Float = currentVolume) {
        currentVolume = vol.coerceIn(0f, 1f)
        if (preset == AmbientSoundPreset.OFF) {
            stop()
            return
        }
        if (currentPreset == preset && playJob?.isActive == true) {
            return
        }
        stop()
        currentPreset = preset

        playJob = scope.launch {
            val sampleRate = 22050
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
            ).coerceAtLeast(4096)

            val track = runCatching {
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(minBuf)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
            }.getOrNull() ?: return@launch

            val pcm = ShortArray(2048)
            var lastOut = 0.0
            var b0 = 0.0
            var b1 = 0.0
            var b2 = 0.0
            var lpState = 0.0
            var sampleIdx = 0L

            try {
                track.play()
                while (isActive && currentPreset == preset) {
                    val gain = (currentVolume * 0.45f).coerceIn(0f, 0.45f)
                    for (i in pcm.indices) {
                        val white = Random.nextDouble(-1.0, 1.0)
                        val raw = when (preset) {
                            AmbientSoundPreset.BROWN -> {
                                lastOut = (lastOut + 0.02 * white) / 1.02
                                (lastOut * 2.8).coerceIn(-1.0, 1.0)
                            }
                            AmbientSoundPreset.FIREPLACE -> {
                                lastOut = (lastOut + 0.015 * white) / 1.015
                                val crackle = if (Random.nextFloat() > 0.9991f) Random.nextDouble(-0.5, 0.5) else 0.0
                                (lastOut * 2.2 + crackle).coerceIn(-1.0, 1.0)
                            }
                            else -> {
                                b0 = 0.99765 * b0 + white * 0.099046
                                b1 = 0.963 * b1 + white * 0.2965164
                                b2 = 0.57 * b2 + white * 1.0526913
                                val pink = (b0 + b1 + b2 + white * 0.1848) * 0.13
                                when (preset) {
                                    AmbientSoundPreset.RAIN -> {
                                        val drop = if (Random.nextFloat() > 0.997f) Random.nextDouble(-0.22, 0.22) else 0.0
                                        lpState = lpState * 0.72 + (pink + drop) * 0.28
                                        lpState
                                    }
                                    AmbientSoundPreset.CAFE -> {
                                        val murmur = sin(sampleIdx / (sampleRate * 0.28)) * 0.04
                                        lpState = lpState * 0.80 + (pink * (0.85 + murmur)) * 0.20
                                        lpState
                                    }
                                    else -> {
                                        lpState = lpState * 0.88 + (pink * 0.55) * 0.12
                                        lpState
                                    }
                                }
                            }
                        }
                        sampleIdx++
                        pcm[i] = (raw * gain * Short.MAX_VALUE).toInt()
                            .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                            .toShort()
                    }
                    track.write(pcm, 0, pcm.size)
                }
            } finally {
                runCatching { track.stop() }
                runCatching { track.release() }
            }
        }
    }

    fun stop() {
        currentPreset = AmbientSoundPreset.OFF
        playJob?.cancel()
        playJob = null
    }

    fun dispose() {
        stop()
        scope.cancel()
    }
}
