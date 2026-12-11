package com.lollifin.app.player

import android.media.audiofx.BassBoost
import android.media.audiofx.DynamicsProcessing
import android.media.audiofx.Equalizer
import android.media.audiofx.LoudnessEnhancer
import android.media.audiofx.Virtualizer
import android.os.Build
import androidx.media3.common.C
import com.lollifin.app.data.preferences.AudioEnhancementMode
import com.lollifin.app.data.preferences.AudioOutputProfile

/**
 * Controlador de mejoras acústicas en tiempo real (DSP) conectado al `audioSessionId` de ExoPlayer.
 * Utiliza `DynamicsProcessing` en Android 9+ (con respaldo a `Equalizer` + `BassBoost`),
 * además de `LoudnessEnhancer` y `Virtualizer` para optimizar cine, diálogos y sonido envolvente.
 */
class AudioEnhancementController {
    private var attachedSessionId: Int = C.AUDIO_SESSION_ID_UNSET
    private var dynamicsProcessing: DynamicsProcessing? = null
    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var loudnessEnhancer: LoudnessEnhancer? = null
    private var virtualizer: Virtualizer? = null

    fun apply(
        audioSessionId: Int,
        outputProfile: AudioOutputProfile,
        enhancementMode: AudioEnhancementMode,
        enablePassthrough: Boolean,
        audioMimeType: String?
    ) {
        if (audioSessionId == C.AUDIO_SESSION_ID_UNSET || audioSessionId == 0) {
            release()
            return
        }

        // No intervenir con efectos PCM cuando se envía bitstream comprimido por Passthrough HDMI
        val isCompressedBitstream = audioMimeType != null && (
            audioMimeType.contains("ac3", ignoreCase = true) ||
                audioMimeType.contains("eac3", ignoreCase = true) ||
                audioMimeType.contains("dts", ignoreCase = true) ||
                audioMimeType.contains("truehd", ignoreCase = true)
            )
        if (enhancementMode == AudioEnhancementMode.OFF || (enablePassthrough && isCompressedBitstream)) {
            release()
            return
        }

        if (attachedSessionId != audioSessionId) {
            release()
            attachedSessionId = audioSessionId
        }

        val bandGainsDb = when (enhancementMode) {
            AudioEnhancementMode.CINEMA_HOME_THEATER -> {
                if (outputProfile == AudioOutputProfile.STEREO_HIFI) {
                    floatArrayOf(3.2f, 2.2f, -0.8f, 1.5f, 2.2f, 2.4f)
                } else {
                    floatArrayOf(4.0f, 2.8f, -1.0f, 1.8f, 2.2f, 2.0f)
                }
            }
            AudioEnhancementMode.CLEAR_DIALOGUE -> {
                floatArrayOf(-2.0f, -0.5f, 1.5f, 4.2f, 3.2f, 1.0f)
            }
            AudioEnhancementMode.VIRTUAL_SURROUND -> {
                floatArrayOf(2.6f, 1.6f, -0.5f, 1.8f, 2.6f, 2.8f)
            }
            AudioEnhancementMode.OFF -> floatArrayOf(0f, 0f, 0f, 0f, 0f, 0f)
        }

        val loudnessMb = when (enhancementMode) {
            AudioEnhancementMode.CINEMA_HOME_THEATER -> 320
            AudioEnhancementMode.CLEAR_DIALOGUE -> 520
            AudioEnhancementMode.VIRTUAL_SURROUND -> 240
            AudioEnhancementMode.OFF -> 0
        }

        val virtualizerStrength: Short = when (enhancementMode) {
            AudioEnhancementMode.VIRTUAL_SURROUND -> 780
            AudioEnhancementMode.CINEMA_HOME_THEATER -> if (outputProfile.maxChannels <= 2) 380 else 0
            AudioEnhancementMode.CLEAR_DIALOGUE,
            AudioEnhancementMode.OFF -> 0
        }

        val bassStrength: Short = when (enhancementMode) {
            AudioEnhancementMode.CINEMA_HOME_THEATER -> 360
            AudioEnhancementMode.VIRTUAL_SURROUND -> 220
            AudioEnhancementMode.CLEAR_DIALOGUE,
            AudioEnhancementMode.OFF -> 0
        }

        var appliedDynamics = false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            appliedDynamics = runCatching {
                val dp = dynamicsProcessing ?: run {
                    val cfg = DynamicsProcessing.Config.Builder(
                        DynamicsProcessing.VARIANT_FAVOR_FREQUENCY_RESOLUTION,
                        1,
                        true,
                        6,
                        false,
                        0,
                        false,
                        0,
                        true
                    ).build()
                    DynamicsProcessing(0, audioSessionId, cfg).also { dynamicsProcessing = it }
                }
                val cutoffs = floatArrayOf(70f, 180f, 450f, 1600f, 4200f, 12000f)
                for (i in cutoffs.indices) {
                    dp.setPreEqBandAllChannelsTo(
                        i,
                        DynamicsProcessing.EqBand(true, cutoffs[i], bandGainsDb[i])
                    )
                }
                dp.setLimiterAllChannelsTo(
                    DynamicsProcessing.Limiter(
                        true,
                        true,
                        0,
                        1.5f,
                        60f,
                        4f,
                        -0.8f,
                        0f
                    )
                )
                dp.enabled = true
                true
            }.getOrDefault(false)
        }

        if (!appliedDynamics) {
            applyLegacyEqAndBass(audioSessionId, bandGainsDb, bassStrength)
        } else {
            releaseLegacyEqAndBass()
        }

        runCatching {
            val le = loudnessEnhancer ?: LoudnessEnhancer(audioSessionId).also { loudnessEnhancer = it }
            le.setTargetGain(loudnessMb)
            le.enabled = loudnessMb > 0
        }

        if (virtualizerStrength > 0) {
            runCatching {
                val virt = virtualizer ?: Virtualizer(0, audioSessionId).also { virtualizer = it }
                if (virt.strengthSupported) {
                    virt.setStrength(virtualizerStrength)
                }
                virt.enabled = true
            }
        } else {
            runCatching { virtualizer?.release() }
            virtualizer = null
        }
    }

    private fun applyLegacyEqAndBass(
        audioSessionId: Int,
        bandGainsDb: FloatArray,
        bassStrength: Short
    ) {
        runCatching {
            val eq = equalizer ?: Equalizer(0, audioSessionId).also { equalizer = it }
            val numBands = eq.numberOfBands.toInt()
            val range = eq.bandLevelRange
            val minMb = range[0].toInt()
            val maxMb = range[1].toInt()
            for (b in 0 until numBands) {
                val mappedIdx = ((b.toFloat() / numBands.coerceAtLeast(1)) * bandGainsDb.size)
                    .toInt()
                    .coerceIn(0, bandGainsDb.lastIndex)
                val targetMb = (bandGainsDb[mappedIdx] * 100f).toInt().coerceIn(minMb, maxMb)
                eq.setBandLevel(b.toShort(), targetMb.toShort())
            }
            eq.enabled = true
        }

        if (bassStrength > 0) {
            runCatching {
                val bb = bassBoost ?: BassBoost(0, audioSessionId).also { bassBoost = it }
                if (bb.strengthSupported) {
                    bb.setStrength(bassStrength)
                }
                bb.enabled = true
            }
        } else {
            runCatching { bassBoost?.release() }
            bassBoost = null
        }
    }

    private fun releaseLegacyEqAndBass() {
        runCatching { equalizer?.release() }
        equalizer = null
        runCatching { bassBoost?.release() }
        bassBoost = null
    }

    fun release() {
        attachedSessionId = C.AUDIO_SESSION_ID_UNSET
        runCatching { dynamicsProcessing?.release() }
        dynamicsProcessing = null
        releaseLegacyEqAndBass()
        runCatching { loudnessEnhancer?.release() }
        loudnessEnhancer = null
        runCatching { virtualizer?.release() }
        virtualizer = null
    }
}
