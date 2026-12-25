package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

enum class MusicMode {
    SILENT,
    HUB,
    DIALOG,
    COMBAT
}

enum class SoundEffect {
    SHOT_LIGHT,
    SHOT_HEAVY,
    SHOT_ENERGY,
    RELOAD,
    BOOST,
    ENEMY_HIT,
    ENEMY_KILL,
    EXPLOSION,
    COIN_PICKUP,
    GEM_PICKUP,
    MEDKIT_PICKUP,
    PLAYER_HIT,
    WAVE_CLEAR,
    VICTORY,
    DEFEAT,
    UI_CLICK,
    DIALOG_BLIP,
    OVERDRIVE
}

/**
 * Self-contained offline procedural PCM music sequencer & sound effects mixer.
 * Features 3 randomly selected Home Screen tracks (#19), 3 randomly selected Battle Stage tracks (#19),
 * silent loading-screen gating (#8), and live master volume control (#20, #25).
 */
object SoundEngine {
    private const val SAMPLE_RATE = 22050
    private const val CHUNK_SAMPLES = 512

    private data class ActiveVoice(
        val buffer: ShortArray,
        var index: Int = 0,
        val gain: Float = 1f
    )

    private val running = AtomicBoolean(false)
    @Volatile private var musicMode: MusicMode = MusicMode.SILENT
    @Volatile private var musicEnabled: Boolean = true
    @Volatile private var sfxEnabled: Boolean = true
    @Volatile private var masterVolume: Float = 1.0f
    @Volatile private var appInForeground: Boolean = true
    @Volatile private var isLoadingMuted: Boolean = false
    @Volatile private var activeHubTrack: Int = Random.nextInt(3)
    @Volatile private var activeCombatTrack: Int = Random.nextInt(3)

    private val pendingVoices = ConcurrentLinkedQueue<ActiveVoice>()
    private val sfxCache: Map<SoundEffect, ShortArray> by lazy { buildSfxCache() }
    private var audioThread: Thread? = null
    private val lastPlayedMs = mutableMapOf<SoundEffect, Long>()

    fun start() {
        if (running.compareAndSet(false, true)) {
            val thread = Thread({ runAudioLoop() }, "NeonAudioMixer").apply {
                isDaemon = true
            }
            audioThread = thread
            thread.start()
        }
    }

    fun setAppForeground(inForeground: Boolean) {
        appInForeground = inForeground
    }

    fun setLoadingMuted(muted: Boolean) {
        isLoadingMuted = muted
        if (muted) {
            pendingVoices.clear()
        }
    }

    fun setMusicMode(mode: MusicMode) {
        val prev = musicMode
        musicMode = mode
        if (mode != prev) {
            when (mode) {
                MusicMode.HUB -> activeHubTrack = Random.nextInt(3)
                MusicMode.COMBAT -> activeCombatTrack = Random.nextInt(3)
                MusicMode.SILENT -> pendingVoices.clear()
                else -> Unit
            }
        }
    }

    fun setMusicEnabled(enabled: Boolean) {
        musicEnabled = enabled
    }

    fun setSfxEnabled(enabled: Boolean) {
        sfxEnabled = enabled
        if (!enabled) pendingVoices.clear()
    }

    fun setMasterVolume(volume: Float) {
        masterVolume = volume.coerceIn(0f, 1f)
    }

    fun currentHubTrackIndex(): Int = activeHubTrack
    fun currentCombatTrackIndex(): Int = activeCombatTrack

    fun playSfx(effect: SoundEffect, gain: Float = 1f) {
        if (!sfxEnabled || !appInForeground || isLoadingMuted || masterVolume <= 0.001f) return
        val now = System.currentTimeMillis()
        val minIntervalMs = when (effect) {
            SoundEffect.ENEMY_HIT -> 45L
            SoundEffect.SHOT_LIGHT, SoundEffect.SHOT_ENERGY -> 40L
            SoundEffect.DIALOG_BLIP -> 55L
            else -> 15L
        }
        synchronized(lastPlayedMs) {
            val prev = lastPlayedMs[effect] ?: 0L
            if (now - prev < minIntervalMs) return
            lastPlayedMs[effect] = now
        }
        val pcm = sfxCache[effect] ?: return
        if (pendingVoices.size < 20) {
            pendingVoices.offer(ActiveVoice(pcm, 0, gain))
        }
    }

    fun release() {
        running.set(false)
        audioThread?.interrupt()
        audioThread = null
        pendingVoices.clear()
    }

    private fun runAudioLoop() {
        var track: AudioTrack? = null
        try {
            val minBuf = AudioTrack.getMinBufferSize(
                SAMPLE_RATE,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(CHUNK_SAMPLES * 4)

            track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(SAMPLE_RATE)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(minBuf)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()

            track.play()

            val activeVoices = mutableListOf<ActiveVoice>()
            val outBuf = ShortArray(CHUNK_SAMPLES)
            var musicSampleIndex = 0L

            sfxCache

            while (running.get() && !Thread.currentThread().isInterrupted) {
                if (!appInForeground || isLoadingMuted) {
                    activeVoices.clear()
                    pendingVoices.clear()
                    Thread.sleep(60L)
                    continue
                }

                while (pendingVoices.isNotEmpty() && activeVoices.size < 16) {
                    pendingVoices.poll()?.let { activeVoices.add(it) }
                }
                if (pendingVoices.size > 16) pendingVoices.clear()

                val vol = masterVolume
                val currentMode = if (musicEnabled && vol > 0.001f) musicMode else MusicMode.SILENT

                for (i in 0 until CHUNK_SAMPLES) {
                    var mix = if (currentMode != MusicMode.SILENT) {
                        synthesizeMusicSample(currentMode, musicSampleIndex)
                    } else {
                        0f
                    }
                    musicSampleIndex++

                    val it = activeVoices.iterator()
                    while (it.hasNext()) {
                        val v = it.next()
                        if (v.index < v.buffer.size) {
                            mix += (v.buffer[v.index].toFloat() / 32767f) * v.gain * 0.58f
                            v.index++
                        } else {
                            it.remove()
                        }
                    }

                    val limited = (mix * vol).coerceIn(-0.96f, 0.96f)
                    outBuf[i] = (limited * 32767f).toInt().toShort()
                }

                track.write(outBuf, 0, CHUNK_SAMPLES)
            }
        } catch (_: Throwable) {
        } finally {
            try {
                track?.stop()
                track?.release()
            } catch (_: Throwable) {
            }
        }
    }

    private fun synthesizeMusicSample(mode: MusicMode, sampleIdx: Long): Float {
        val t = sampleIdx.toDouble() / SAMPLE_RATE
        return when (mode) {
            MusicMode.SILENT -> 0f
            MusicMode.HUB -> when (activeHubTrack % 3) {
                0 -> synthHubTrackDawnHorizon(t)
                1 -> synthHubTrackGlassSignal(t)
                else -> synthHubTrackStarlightDrift(t)
            }
            MusicMode.DIALOG -> {
                val stepSec = 60.0 / 90.0 / 2.0
                val step = (t / stepSec).toInt()
                val localT = t % stepSec
                val drone = (sin(2.0 * PI * 65.41 * t) + 0.5 * sin(2.0 * PI * 98.0 * t)) * 0.08
                val pingEnv = if (step % 8 == 0) exp(-localT * 9.0) else 0.0
                val ping = sin(2.0 * PI * 659.25 * t) * pingEnv * 0.075
                (drone + ping).toFloat()
            }
            MusicMode.COMBAT -> when (activeCombatTrack % 3) {
                0 -> synthBattleTrackHyperPulse(t, sampleIdx)
                1 -> synthBattleTrackEventHorizon(t, sampleIdx)
                else -> synthBattleTrackApexOverdrive(t, sampleIdx)
            }
        }
    }

    // === 3 RANDOM HOME SCREEN TRACKS (#19) ===
    private fun synthHubTrackDawnHorizon(t: Double): Float {
        val stepSec = 60.0 / 96.0 / 2.0
        val step = (t / stepSec).toInt()
        val localT = t % stepSec
        val env = exp(-localT * 5.0)
        val bass = doubleArrayOf(65.41, 73.42, 82.41, 55.0) // C2, D2, E2, A1
        val bFreq = bass[(step / 8) % bass.size]
        val pad = (sin(2.0 * PI * bFreq * t) + 0.4 * sin(2.0 * PI * bFreq * 1.5 * t)) * 0.12
        val arp = doubleArrayOf(261.63, 329.63, 392.0, 493.88, 392.0, 329.63, 293.66, 392.0)
        val aFreq = arp[step % arp.size]
        val bell = (sin(2.0 * PI * aFreq * t) + 0.25 * sin(4.0 * PI * aFreq * t)) * env * 0.08
        return (pad + bell).toFloat()
    }

    private fun synthHubTrackGlassSignal(t: Double): Float {
        val stepSec = 60.0 / 108.0 / 2.0
        val step = (t / stepSec).toInt()
        val localT = t % stepSec
        val env = exp(-localT * 7.2)
        val chords = doubleArrayOf(82.41, 61.74, 73.42, 65.41) // E2, B1, D2, C2
        val bassFreq = chords[(step / 4) % chords.size]
        val bass = sin(2.0 * PI * bassFreq * t) * 0.13
        val notes = doubleArrayOf(329.63, 392.0, 493.88, 659.25, 493.88, 440.0, 392.0, 329.63)
        val lead = sin(2.0 * PI * notes[step % notes.size] * t) * env * 0.075
        val shimmer = sin(2.0 * PI * (notes[(step + 2) % notes.size] * 0.5) * t) * 0.045
        return (bass + lead + shimmer).toFloat()
    }

    private fun synthHubTrackStarlightDrift(t: Double): Float {
        val stepSec = 60.0 / 88.0 / 2.0
        val step = (t / stepSec).toInt()
        val localT = t % stepSec
        val env = exp(-localT * 4.2)
        val root = doubleArrayOf(58.27, 65.41, 49.0, 55.0)[(step / 8) % 4] // Bb1, C2, G1, A1
        val sub = sin(2.0 * PI * root * t) * 0.14
        val melody = doubleArrayOf(233.08, 293.66, 349.23, 440.0, 392.0, 349.23, 293.66, 261.63)
        val m = melody[step % melody.size]
        val pluck = (sin(2.0 * PI * m * t) + 0.35 * sin(2.0 * PI * m * 2.0 * t)) * env * 0.07
        return (sub + pluck).toFloat()
    }

    // === 3 RANDOM BATTLE STAGE TRACKS (#19) ===
    private fun synthBattleTrackHyperPulse(t: Double, sampleIdx: Long): Float {
        val sixteenthSec = 60.0 / 142.0 / 4.0
        val step = (t / sixteenthSec).toInt()
        val localT = t % sixteenthSec
        val kick = if (step % 4 == 0) {
            sin(2.0 * PI * (150.0 * exp(-localT * 26.0) + 46.0) * localT) * exp(-localT * 24.0) * 0.24
        } else 0.0
        val hat = if (step % 2 == 1) {
            val noise = (((sampleIdx * 1103515245L + 12345L) ushr 16) and 0x7FFF) / 32767.0 * 2.0 - 1.0
            noise * exp(-localT * 52.0) * 0.048
        } else 0.0
        val roots = doubleArrayOf(65.41, 65.41, 51.91, 58.27)
        val root = roots[(step / 16) % roots.size]
        val bassFreq = if (step % 2 == 0) root else root * 2.0
        val bass = (sin(2.0 * PI * bassFreq * t) + 0.5 * sin(4.0 * PI * bassFreq * t)) * exp(-localT * 9.0) * 0.12
        val lead = doubleArrayOf(523.25, 0.0, 622.25, 587.33, 523.25, 466.16, 392.0, 466.16)[(step / 2) % 8]
        val leadSig = if (lead > 0.0) sin(2.0 * PI * lead * t) * exp(-(t % (sixteenthSec * 2)) * 8.0) * 0.07 else 0.0
        return (kick + hat + bass + leadSig).toFloat()
    }

    private fun synthBattleTrackEventHorizon(t: Double, sampleIdx: Long): Float {
        val sixteenthSec = 60.0 / 132.0 / 4.0
        val step = (t / sixteenthSec).toInt()
        val localT = t % sixteenthSec
        val kick = if (step % 4 == 0 || step % 16 == 14) {
            sin(2.0 * PI * (125.0 * exp(-localT * 20.0) + 40.0) * localT) * exp(-localT * 22.0) * 0.23
        } else 0.0
        val snare = if (step % 8 == 4) {
            val noise = (((sampleIdx * 1664525L + 1013904223L) ushr 16) and 0x7FFF) / 32767.0 * 2.0 - 1.0
            noise * exp(-localT * 24.0) * 0.09
        } else 0.0
        val roots = doubleArrayOf(49.0, 49.0, 43.65, 55.0)
        val root = roots[(step / 16) % roots.size]
        val bass = (sin(2.0 * PI * root * t) + 0.45 * sin(6.0 * PI * root * t)) * exp(-localT * 7.5) * 0.13
        val riff = doubleArrayOf(392.0, 392.0, 466.16, 0.0, 523.25, 466.16, 392.0, 349.23)[(step / 2) % 8]
        val leadSig = if (riff > 0.0) (sin(2.0 * PI * riff * t) + 0.2 * sin(4.0 * PI * riff * t)) * exp(-localT * 9.0) * 0.068 else 0.0
        return (kick + snare + bass + leadSig).toFloat()
    }

    private fun synthBattleTrackApexOverdrive(t: Double, sampleIdx: Long): Float {
        val sixteenthSec = 60.0 / 150.0 / 4.0
        val step = (t / sixteenthSec).toInt()
        val localT = t % sixteenthSec
        val kick = if (step % 4 == 0) {
            sin(2.0 * PI * (165.0 * exp(-localT * 28.0) + 50.0) * localT) * exp(-localT * 26.0) * 0.22
        } else 0.0
        val hat = if (step % 4 == 2) {
            val noise = (((sampleIdx * 214013L + 2531011L) ushr 16) and 0x7FFF) / 32767.0 * 2.0 - 1.0
            noise * exp(-localT * 42.0) * 0.055
        } else 0.0
        val roots = doubleArrayOf(73.42, 65.41, 55.0, 61.74)
        val root = roots[(step / 16) % roots.size]
        val bassFreq = if (step % 4 == 3) root * 1.5 else root
        val bass = (sin(2.0 * PI * bassFreq * t) + 0.6 * sin(4.0 * PI * bassFreq * t)) * exp(-localT * 11.0) * 0.11
        val lead = doubleArrayOf(587.33, 659.25, 783.99, 659.25, 587.33, 523.25, 440.0, 523.25)[step % 8]
        val leadSig = sin(2.0 * PI * lead * t) * exp(-localT * 10.0) * 0.058
        return (kick + hat + bass + leadSig).toFloat()
    }

    private fun buildSfxCache(): Map<SoundEffect, ShortArray> = mapOf(
        SoundEffect.SHOT_LIGHT to synthSweep(durSec = 0.085, fStart = 960.0, fEnd = 220.0, amp = 0.55, noiseMix = 0.25),
        SoundEffect.SHOT_HEAVY to synthSweep(durSec = 0.16, fStart = 320.0, fEnd = 55.0, amp = 0.85, noiseMix = 0.45),
        SoundEffect.SHOT_ENERGY to synthSweep(durSec = 0.11, fStart = 1480.0, fEnd = 460.0, amp = 0.60, noiseMix = 0.08),
        SoundEffect.RELOAD to synthSequence(
            listOf(Triple(420.0, 0.04, 0.45), Triple(0.0, 0.03, 0.0), Triple(740.0, 0.06, 0.55))
        ),
        SoundEffect.BOOST to synthSweep(durSec = 0.20, fStart = 180.0, fEnd = 820.0, amp = 0.72, noiseMix = 0.35),
        SoundEffect.ENEMY_HIT to synthSweep(durSec = 0.045, fStart = 420.0, fEnd = 160.0, amp = 0.38, noiseMix = 0.15),
        SoundEffect.ENEMY_KILL to synthSweep(durSec = 0.14, fStart = 520.0, fEnd = 110.0, amp = 0.65, noiseMix = 0.35),
        SoundEffect.EXPLOSION to synthSweep(durSec = 0.28, fStart = 160.0, fEnd = 36.0, amp = 0.90, noiseMix = 0.65),
        SoundEffect.COIN_PICKUP to synthSequence(
            listOf(Triple(987.77, 0.045, 0.48), Triple(1318.51, 0.08, 0.52))
        ),
        SoundEffect.GEM_PICKUP to synthSequence(
            listOf(Triple(880.0, 0.045, 0.48), Triple(1174.66, 0.045, 0.52), Triple(1760.0, 0.09, 0.58))
        ),
        SoundEffect.MEDKIT_PICKUP to synthSequence(
            listOf(Triple(523.25, 0.055, 0.48), Triple(659.25, 0.055, 0.50), Triple(783.99, 0.10, 0.55))
        ),
        SoundEffect.PLAYER_HIT to synthSweep(durSec = 0.16, fStart = 210.0, fEnd = 70.0, amp = 0.78, noiseMix = 0.40),
        SoundEffect.WAVE_CLEAR to synthSequence(
            listOf(Triple(523.25, 0.07, 0.50), Triple(659.25, 0.07, 0.52), Triple(1046.50, 0.14, 0.60))
        ),
        SoundEffect.VICTORY to synthSequence(
            listOf(
                Triple(523.25, 0.08, 0.55),
                Triple(659.25, 0.08, 0.55),
                Triple(783.99, 0.08, 0.58),
                Triple(1046.50, 0.22, 0.65)
            )
        ),
        SoundEffect.DEFEAT to synthSequence(
            listOf(Triple(392.0, 0.11, 0.55), Triple(311.13, 0.11, 0.55), Triple(220.0, 0.24, 0.60))
        ),
        SoundEffect.UI_CLICK to synthSweep(durSec = 0.032, fStart = 920.0, fEnd = 620.0, amp = 0.35, noiseMix = 0.0),
        SoundEffect.DIALOG_BLIP to synthSweep(durSec = 0.025, fStart = 760.0, fEnd = 900.0, amp = 0.24, noiseMix = 0.0),
        SoundEffect.OVERDRIVE to synthSequence(
            listOf(
                Triple(330.0, 0.055, 0.55),
                Triple(440.0, 0.055, 0.60),
                Triple(659.25, 0.065, 0.65),
                Triple(880.0, 0.14, 0.72)
            )
        )
    )

    private fun synthSweep(
        durSec: Double,
        fStart: Double,
        fEnd: Double,
        amp: Double,
        noiseMix: Double
    ): ShortArray {
        val count = (SAMPLE_RATE * durSec).toInt().coerceAtLeast(1)
        val buf = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val frac = i.toDouble() / count
            val freq = fStart + (fEnd - fStart) * frac
            phase += 2.0 * PI * freq / SAMPLE_RATE
            val env = (1.0 - frac) * (1.0 - frac)
            val tone = sin(phase) * (1.0 - noiseMix)
            val noise = (Random.nextDouble() * 2.0 - 1.0) * noiseMix
            val sample = (tone + noise) * env * amp
            buf[i] = (sample.coerceIn(-1.0, 1.0) * 32767.0).toInt().toShort()
        }
        return buf
    }

    private fun synthSequence(notes: List<Triple<Double, Double, Double>>): ShortArray {
        val totalSamples = notes.sumOf { (SAMPLE_RATE * it.second).toInt() }.coerceAtLeast(1)
        val buf = ShortArray(totalSamples)
        var cursor = 0
        for ((freq, dur, amp) in notes) {
            val n = (SAMPLE_RATE * dur).toInt()
            for (i in 0 until n) {
                if (cursor >= totalSamples) break
                val frac = i.toDouble() / n.coerceAtLeast(1)
                val env = (1.0 - frac)
                val sample = if (freq > 0.0) sin(2.0 * PI * freq * (i.toDouble() / SAMPLE_RATE)) * env * amp else 0.0
                buf[cursor++] = (sample.coerceIn(-1.0, 1.0) * 32767.0).toInt().toShort()
            }
        }
        return buf
    }
}
