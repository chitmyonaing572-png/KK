package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Bundle
import android.speech.tts.TextToSpeech
import com.example.model.AudioSettings
import com.example.model.GiftType
import com.example.model.MyanmarCopyrightFreeTracks
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.tanh
import kotlin.random.Random

enum class SfxKind {
    GIFT_ROSE,
    GIFT_HEART,
    GIFT_LIGHTNING,
    GIFT_BLADE,
    GIFT_DRAGON,
    GIFT_CROWN,
    SWORD_CLASH,
    ARROW_SHOT,
    CANNON_BLAST,
    BASE_EXPLOSION,
    VICTORY_FANFARE,
    ROUND_START,
}

private class ActiveSfxVoice(
    val samples: FloatArray,
    var cursor: Int = 0,
    val gain: Float = 1f,
)

/**
 * Self-contained, 100% copyright-free Myanmar-inspired music synthesizer, real-time SFX mixer,
 * and Burmese (my-MM) TextToSpeech voice announcer.
 */
class MyanmarAudioEngine(context: Context) {

    companion object {
        private const val SAMPLE_RATE = 22050
        private const val CHUNK_SAMPLES = 512
        private const val TWO_PI = 2.0 * PI
    }

    private val appContext = context.applicationContext
    private val settingsRef = AtomicReference(AudioSettings())
    private val isReleased = AtomicBoolean(false)
    private val isPaused = AtomicBoolean(false)

    private var tts: TextToSpeech? = null
    private val ttsReady = AtomicBoolean(false)
    private val myanmarLocaleSupported = AtomicBoolean(false)

    private val _ttsAvailable = MutableStateFlow(false)
    val ttsAvailable: StateFlow<Boolean> = _ttsAvailable.asStateFlow()

    private val _lastVoiceText = MutableStateFlow("မင်္ဂလာပါ! Clash Live စစ်မြေပြင်မှ ကြိုဆိုပါတယ်")
    val lastVoiceText: StateFlow<String> = _lastVoiceText.asStateFlow()

    private var lastSpeechMs = 0L

    private val activeSfxVoices = CopyOnWriteArrayList<ActiveSfxVoice>()
    private val sfxCache: Map<SfxKind, FloatArray> = buildSfxCache()

    private var audioThread: Thread? = null

    init {
        initTts()
        startAudioThread()
    }

    private fun initTts() {
        try {
            tts = TextToSpeech(appContext) { status ->
                if (status == TextToSpeech.SUCCESS && !isReleased.get()) {
                    val engine = tts ?: return@TextToSpeech
                    val myLocale = Locale("my", "MM")
                    val res = engine.setLanguage(myLocale)
                    val supported = res != TextToSpeech.LANG_MISSING_DATA &&
                        res != TextToSpeech.LANG_NOT_SUPPORTED
                    myanmarLocaleSupported.set(supported)
                    if (!supported) {
                        engine.setLanguage(Locale.US)
                    }
                    engine.setSpeechRate(1.03f)
                    engine.setPitch(1.05f)
                    ttsReady.set(true)
                    _ttsAvailable.value = supported
                }
            }
        } catch (_: Throwable) {
            ttsReady.set(false)
            _ttsAvailable.value = false
        }
    }

    fun updateSettings(settings: AudioSettings) {
        settingsRef.set(settings)
    }

    fun onPause() {
        isPaused.set(true)
    }

    fun onResume() {
        isPaused.set(false)
    }

    fun playGiftSfx(gift: GiftType) {
        val kind = when (gift) {
            GiftType.ROSE -> SfxKind.GIFT_ROSE
            GiftType.HEART -> SfxKind.GIFT_HEART
            GiftType.ICE_CREAM -> SfxKind.GIFT_LIGHTNING
            GiftType.DOUGHNUT -> SfxKind.GIFT_BLADE
            GiftType.LION -> SfxKind.GIFT_DRAGON
            GiftType.CROWN -> SfxKind.GIFT_CROWN
        }
        playSfx(kind, gain = 0.95f)
    }

    fun playSfx(kind: SfxKind, gain: Float = 0.75f) {
        if (isReleased.get() || isPaused.get()) return
        val settings = settingsRef.get()
        if (settings.isMuted || settings.sfxVolume <= 0.01f) return
        if (activeSfxVoices.size >= 14) {
            // Keep mixer responsive under intense combat
            if (kind == SfxKind.SWORD_CLASH || kind == SfxKind.ARROW_SHOT) return
            activeSfxVoices.removeAt(0)
        }
        val buf = sfxCache[kind] ?: return
        activeSfxVoices.add(ActiveSfxVoice(samples = buf, gain = gain))
    }

    fun announceBurmese(textMm: String, priority: Boolean = false) {
        _lastVoiceText.value = textMm
        val settings = settingsRef.get()
        if (settings.isMuted || settings.voiceVolume <= 0.01f || isPaused.get()) return
        if (!ttsReady.get()) return

        val now = System.currentTimeMillis()
        if (!priority && now - lastSpeechMs < 2400L) return
        lastSpeechMs = now

        try {
            val engine = tts ?: return
            if (!myanmarLocaleSupported.get()) {
                // Skip speaking Myanmar script on an English-only TTS engine so it doesn't read gibberish;
                // the Burmese caption & synthesized gong chime still play cleanly!
                return
            }
            val params = Bundle().apply {
                putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, settings.voiceVolume.coerceIn(0f, 1f))
            }
            val mode = if (priority) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
            engine.speak(textMm, mode, params, "clash_voice_$now")
        } catch (_: Throwable) {
            // Ignore TTS platform hiccups safely
        }
    }

    fun release() {
        isReleased.set(true)
        try {
            audioThread?.interrupt()
            audioThread = null
        } catch (_: Throwable) {
        }
        try {
            tts?.stop()
            tts?.shutdown()
            tts = null
        } catch (_: Throwable) {
        }
    }

    private fun startAudioThread() {
        val thread = Thread(
            {
                android.os.Process.setThreadPriority(android.os.Process.THREAD_PRIORITY_AUDIO)
                var track: AudioTrack? = null
                try {
                    val minBuf = AudioTrack.getMinBufferSize(
                        SAMPLE_RATE,
                        AudioFormat.CHANNEL_OUT_MONO,
                        AudioFormat.ENCODING_PCM_16BIT,
                    ).coerceAtLeast(CHUNK_SAMPLES * 4)

                    track = AudioTrack.Builder()
                        .setAudioAttributes(
                            AudioAttributes.Builder()
                                .setUsage(AudioAttributes.USAGE_GAME)
                                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                                .build(),
                        )
                        .setAudioFormat(
                            AudioFormat.Builder()
                                .setSampleRate(SAMPLE_RATE)
                                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                                .build(),
                        )
                        .setBufferSizeInBytes(minBuf)
                        .setTransferMode(AudioTrack.MODE_STREAM)
                        .build()

                    track.play()
                    runAudioRenderLoop(track)
                } catch (_: Throwable) {
                    // Fail gracefully on environments without audio hardware
                } finally {
                    try {
                        track?.stop()
                        track?.release()
                    } catch (_: Throwable) {
                    }
                }
            },
            "ClashLiveAudioThread",
        )
        thread.isDaemon = true
        thread.start()
        audioThread = thread
    }

    private fun runAudioRenderLoop(track: AudioTrack) {
        val pcmBuffer = ShortArray(CHUNK_SAMPLES)
        val mixBuffer = FloatArray(CHUNK_SAMPLES)
        var sampleTimeIndex = 0L
        var currentTrackIdx = -1
        var trackSamplePos = 0

        // Track synthesis state
        var melPhase = 0.0
        var bassPhase = 0.0
        var padPhase1 = 0.0
        var padPhase2 = 0.0
        var activeStep = -1

        while (!isReleased.get() && !Thread.currentThread().isInterrupted) {
            if (isPaused.get()) {
                Thread.sleep(60)
                continue
            }

            val settings = settingsRef.get()
            val trackMeta = MyanmarCopyrightFreeTracks[settings.selectedTrackIndex.coerceIn(0, 4)]
            if (currentTrackIdx != trackMeta.index) {
                currentTrackIdx = trackMeta.index
                trackSamplePos = 0
                activeStep = -1
            }

            val musicGain = if (settings.isMuted || !settings.isMusicPlaying) 0f else settings.musicVolume * 0.48f
            val sfxGain = if (settings.isMuted) 0f else settings.sfxVolume * 0.85f

            val samplesPerStep = (SAMPLE_RATE * 60.0 / (trackMeta.bpm * 2.0)).toInt().coerceAtLeast(1)
            val pattern = getMyanmarTrackPattern(trackMeta.index)

            for (i in 0 until CHUNK_SAMPLES) {
                var sample = 0f

                if (musicGain > 0.005f) {
                    val stepIndex = (trackSamplePos / samplesPerStep) % 32
                    val stepSampleOffset = trackSamplePos % samplesPerStep
                    val stepProgress = stepSampleOffset.toFloat() / samplesPerStep.toFloat()

                    if (stepIndex != activeStep) {
                        activeStep = stepIndex
                    }

                    val melMidi = pattern.melody[stepIndex]
                    val bassMidi = pattern.bass[stepIndex]
                    val drumType = pattern.drums[stepIndex]

                    // 1. Melody instrument (Pattala / Bamboo / Hne-inspired timbre)
                    if (melMidi > 0) {
                        val freq = midiToFreq(melMidi)
                        melPhase += TWO_PI * freq / SAMPLE_RATE
                        if (melPhase > TWO_PI) melPhase -= TWO_PI
                        val env = when (trackMeta.index) {
                            1, 3 -> exp(-stepProgress * 4.5f) // Crisp Pattala / Kalimba pluck
                            2 -> exp(-stepProgress * 2.1f)    // Expressive Hne / Reed
                            else -> exp(-stepProgress * 3.0f) // Heroic brass/bamboo
                        }
                        val fundamental = sin(melPhase).toFloat()
                        val overtone = sin(melPhase * 2.0).toFloat() * 0.28f +
                            sin(melPhase * 3.0).toFloat() * if (trackMeta.index == 2) 0.22f else 0.09f
                        sample += (fundamental + overtone) * env * 0.42f
                    }

                    // 2. Warm Bass & Drone Pad
                    if (bassMidi > 0) {
                        val bFreq = midiToFreq(bassMidi)
                        bassPhase += TWO_PI * bFreq / SAMPLE_RATE
                        if (bassPhase > TWO_PI) bassPhase -= TWO_PI
                        val bEnv = exp(-stepProgress * 2.4f)
                        sample += (sin(bassPhase).toFloat() * 0.7f + sin(bassPhase * 2.0).toFloat() * 0.2f) * bEnv * 0.34f
                    }

                    // Soft harmonic fifth pad
                    val padRoot = midiToFreq(pattern.padRootMidi)
                    val padFifth = midiToFreq(pattern.padRootMidi + 7)
                    padPhase1 += TWO_PI * padRoot / SAMPLE_RATE
                    padPhase2 += TWO_PI * padFifth / SAMPLE_RATE
                    if (padPhase1 > TWO_PI) padPhase1 -= TWO_PI
                    if (padPhase2 > TWO_PI) padPhase2 -= TWO_PI
                    sample += (sin(padPhase1).toFloat() + sin(padPhase2).toFloat()) * 0.09f

                    // 3. Myanmar Drum Circle / Percussion (Pat Waing & Si/Wa bell)
                    if (drumType == 1 && stepSampleOffset < 2600) {
                        // Deep Pat Waing / Bass drum hit
                        val t = stepSampleOffset / SAMPLE_RATE.toFloat()
                        val pitchSweep = 135f * exp(-t * 28f) + 52f
                        val dEnv = exp(-t * 16f)
                        sample += sin(TWO_PI * pitchSweep * t).toFloat() * dEnv * 0.55f
                    } else if (drumType == 2 && stepSampleOffset < 1400) {
                        // Crisp Si & Wa / Rim / Gong shimmer
                        val t = stepSampleOffset / SAMPLE_RATE.toFloat()
                        val bell = sin(TWO_PI * 1680.0 * t).toFloat() +
                            sin(TWO_PI * 2520.0 * t).toFloat() * 0.5f
                        val cEnv = exp(-t * 26f)
                        sample += bell * cEnv * 0.22f
                    } else if (drumType == 3 && stepSampleOffset < 1800) {
                        // Snare / Mid drum slap
                        val t = stepSampleOffset / SAMPLE_RATE.toFloat()
                        val tone = sin(TWO_PI * 210.0 * t).toFloat()
                        val noise = ((sampleTimeIndex * 1103515245L + 12345L) and 0xFFFF).toFloat() / 32768f - 1f
                        val sEnv = exp(-t * 22f)
                        sample += (tone * 0.45f + noise * 0.35f) * sEnv * 0.32f
                    }

                    sample *= musicGain
                    trackSamplePos++
                }

                mixBuffer[i] = sample
                sampleTimeIndex++
            }

            // Mix active SFX voices
            if (sfxGain > 0.005f && activeSfxVoices.isNotEmpty()) {
                val finished = ArrayList<ActiveSfxVoice>()
                for (voice in activeSfxVoices) {
                    val src = voice.samples
                    val len = src.size
                    val vGain = voice.gain * sfxGain
                    var c = voice.cursor
                    for (i in 0 until CHUNK_SAMPLES) {
                        if (c >= len) break
                        mixBuffer[i] += src[c++] * vGain
                    }
                    voice.cursor = c
                    if (c >= len) {
                        finished.add(voice)
                    }
                }
                if (finished.isNotEmpty()) {
                    activeSfxVoices.removeAll(finished.toSet())
                }
            }

            // Soft-clip to prevent any distortion
            for (i in 0 until CHUNK_SAMPLES) {
                val clipped = tanh(mixBuffer[i].toDouble()).toFloat()
                pcmBuffer[i] = (clipped * 32760f).toInt().coerceIn(-32767, 32767).toShort()
            }

            val written = track.write(pcmBuffer, 0, CHUNK_SAMPLES)
            if (written < 0) break
        }
    }

    private fun midiToFreq(midi: Int): Double {
        return 440.0 * Math.pow(2.0, (midi - 69) / 12.0)
    }

    private data class TrackPattern(
        val melody: IntArray,
        val bass: IntArray,
        val drums: IntArray, // 0=rest, 1=kick/pat-waing, 2=si-wa bell, 3=snare/slap
        val padRootMidi: Int,
    )

    private fun getMyanmarTrackPattern(index: Int): TrackPattern {
        return when (index) {
            0 -> TrackPattern( // 1. စစ်ချီတေး (Shwe War March - Heroic D Pentatonic)
                melody = intArrayOf(
                    62, 0, 64, 67, 69, 0, 67, 64,
                    62, 64, 67, 69, 74, 0, 72, 69,
                    67, 0, 69, 72, 74, 0, 72, 69,
                    67, 64, 62, 64, 67, 0, 62, 0,
                ),
                bass = intArrayOf(
                    38, 0, 0, 0, 38, 0, 45, 0,
                    38, 0, 0, 0, 43, 0, 45, 0,
                    43, 0, 0, 0, 45, 0, 43, 0,
                    38, 0, 45, 0, 38, 0, 38, 0,
                ),
                drums = intArrayOf(
                    1, 0, 2, 0, 3, 0, 2, 1,
                    1, 0, 2, 0, 3, 2, 3, 2,
                    1, 0, 2, 0, 3, 0, 2, 1,
                    1, 2, 3, 2, 1, 3, 2, 0,
                ),
                padRootMidi = 50,
            )
            1 -> TrackPattern( // 2. ပတ္တလားသံစဉ် (Pattala Breeze - C Major Pentatonic)
                melody = intArrayOf(
                    72, 74, 76, 79, 81, 79, 76, 74,
                    72, 0, 76, 79, 84, 0, 81, 79,
                    76, 79, 81, 79, 76, 74, 72, 74,
                    76, 0, 74, 72, 69, 0, 72, 0,
                ),
                bass = intArrayOf(
                    48, 0, 0, 0, 55, 0, 0, 0,
                    48, 0, 0, 0, 53, 0, 55, 0,
                    45, 0, 0, 0, 52, 0, 0, 0,
                    50, 0, 55, 0, 48, 0, 0, 0,
                ),
                drums = intArrayOf(
                    1, 0, 2, 0, 2, 0, 3, 0,
                    1, 0, 2, 2, 3, 0, 2, 0,
                    1, 0, 2, 0, 2, 0, 3, 0,
                    1, 2, 3, 2, 1, 0, 2, 0,
                ),
                padRootMidi = 48,
            )
            2 -> TrackPattern( // 3. ဆိုင်းဝိုင်းမြူး (Hsaing Waing Beat - Energetic G Pentatonic)
                melody = intArrayOf(
                    67, 69, 71, 74, 76, 74, 71, 74,
                    79, 0, 76, 74, 71, 69, 67, 0,
                    74, 76, 79, 76, 74, 71, 69, 71,
                    74, 76, 74, 71, 69, 67, 67, 0,
                ),
                bass = intArrayOf(
                    43, 0, 50, 0, 43, 0, 50, 0,
                    48, 0, 43, 0, 50, 0, 43, 0,
                    43, 43, 50, 0, 45, 0, 50, 0,
                    43, 0, 50, 48, 43, 0, 43, 0,
                ),
                drums = intArrayOf(
                    1, 2, 3, 2, 1, 3, 2, 3,
                    1, 2, 3, 1, 3, 2, 3, 2,
                    1, 1, 3, 2, 1, 3, 2, 3,
                    1, 2, 3, 3, 1, 3, 2, 2,
                ),
                padRootMidi = 55,
            )
            3 -> TrackPattern( // 4. ရွှေမြန်မာည (Golden Yangon Lo-Fi - Warm F Pentatonic)
                melody = intArrayOf(
                    65, 0, 69, 72, 0, 74, 72, 69,
                    65, 0, 67, 69, 0, 0, 65, 0,
                    72, 0, 74, 77, 0, 74, 72, 69,
                    67, 0, 69, 72, 69, 0, 65, 0,
                ),
                bass = intArrayOf(
                    41, 0, 0, 0, 48, 0, 0, 0,
                    41, 0, 0, 0, 45, 0, 48, 0,
                    46, 0, 0, 0, 48, 0, 0, 0,
                    43, 0, 48, 0, 41, 0, 0, 0,
                ),
                drums = intArrayOf(
                    1, 0, 0, 2, 3, 0, 2, 0,
                    1, 0, 2, 0, 3, 0, 2, 0,
                    1, 0, 0, 2, 3, 0, 2, 2,
                    1, 0, 2, 0, 3, 0, 2, 0,
                ),
                padRootMidi = 53,
            )
            else -> TrackPattern( // 5. အောင်ပွဲသံစဉ် (Victory Anthem - Epic E Minor / G Pentatonic)
                melody = intArrayOf(
                    64, 67, 71, 0, 74, 76, 74, 71,
                    76, 0, 79, 76, 74, 0, 71, 0,
                    67, 71, 74, 0, 76, 79, 83, 0,
                    79, 76, 74, 71, 76, 0, 76, 0,
                ),
                bass = intArrayOf(
                    40, 0, 47, 0, 40, 0, 47, 0,
                    48, 0, 43, 0, 47, 0, 40, 0,
                    43, 0, 47, 0, 48, 0, 52, 0,
                    43, 0, 47, 0, 40, 0, 40, 0,
                ),
                drums = intArrayOf(
                    1, 0, 3, 2, 1, 0, 3, 2,
                    1, 2, 3, 2, 1, 3, 2, 2,
                    1, 0, 3, 2, 1, 2, 3, 3,
                    1, 2, 3, 2, 1, 3, 1, 0,
                ),
                padRootMidi = 52,
            )
        }
    }

    private fun buildSfxCache(): Map<SfxKind, FloatArray> {
        return mapOf(
            SfxKind.GIFT_ROSE to synthArpeggio(floatArrayOf(587.3f, 739.9f, 880f, 1174.6f), 0.06f, 0.35f),
            SfxKind.GIFT_HEART to synthArpeggio(floatArrayOf(523.2f, 659.2f, 783.9f, 1046.5f, 1318.5f), 0.055f, 0.45f),
            SfxKind.GIFT_LIGHTNING to synthThunderZap(),
            SfxKind.GIFT_BLADE to synthBladeSlash(),
            SfxKind.GIFT_DRAGON to synthDragonRoar(),
            SfxKind.GIFT_CROWN to synthCrownSupernova(),
            SfxKind.SWORD_CLASH to synthSwordClash(),
            SfxKind.ARROW_SHOT to synthArrowWhoosh(),
            SfxKind.CANNON_BLAST to synthExplosion(0.24f, 120f),
            SfxKind.BASE_EXPLOSION to synthExplosion(0.45f, 95f),
            SfxKind.VICTORY_FANFARE to synthArpeggio(floatArrayOf(523.2f, 659.2f, 783.9f, 1046.5f, 1318.5f, 1567.9f), 0.09f, 0.75f),
            SfxKind.ROUND_START to synthArpeggio(floatArrayOf(440f, 554.4f, 659.2f, 880f), 0.08f, 0.5f),
        )
    }

    private fun synthArpeggio(freqs: FloatArray, stepSec: Float, tailSec: Float): FloatArray {
        val total = ((freqs.size * stepSec + tailSec) * SAMPLE_RATE).toInt()
        val out = FloatArray(total)
        val stepSamples = (stepSec * SAMPLE_RATE).toInt()
        freqs.forEachIndexed { idx, freq ->
            val start = idx * stepSamples
            for (i in start until total) {
                val t = (i - start) / SAMPLE_RATE.toFloat()
                val env = exp(-t * 7.5f)
                out[i] += (sin(TWO_PI * freq * t).toFloat() * 0.65f +
                    sin(TWO_PI * freq * 2.0 * t).toFloat() * 0.25f) * env * 0.42f
            }
        }
        return out
    }

    private fun synthThunderZap(): FloatArray {
        val total = (0.45f * SAMPLE_RATE).toInt()
        val out = FloatArray(total)
        val rng = Random(42)
        for (i in 0 until total) {
            val t = i / SAMPLE_RATE.toFloat()
            val freq = 980f * exp(-t * 8f) + 180f
            val env = exp(-t * 6.5f)
            val noise = (rng.nextFloat() * 2f - 1f) * 0.35f
            out[i] = (sin(TWO_PI * freq * t).toFloat() * 0.7f + noise) * env * 0.65f
        }
        return out
    }

    private fun synthBladeSlash(): FloatArray {
        val total = (0.38f * SAMPLE_RATE).toInt()
        val out = FloatArray(total)
        val rng = Random(77)
        for (i in 0 until total) {
            val t = i / SAMPLE_RATE.toFloat()
            val sweep = 1400f * exp(-t * 10f) + 320f
            val metal = sin(TWO_PI * sweep * t).toFloat() + sin(TWO_PI * sweep * 1.47 * t).toFloat() * 0.5f
            val whoosh = (rng.nextFloat() * 2f - 1f) * exp(-t * 14f) * 0.45f
            out[i] = (metal * exp(-t * 8f) * 0.55f + whoosh) * 0.65f
        }
        return out
    }

    private fun synthDragonRoar(): FloatArray {
        val total = (0.75f * SAMPLE_RATE).toInt()
        val out = FloatArray(total)
        val rng = Random(99)
        for (i in 0 until total) {
            val t = i / SAMPLE_RATE.toFloat()
            val growlFreq = 145f - t * 60f
            val env = (1f - exp(-t * 18f)) * exp(-t * 3.2f)
            val growl = sin(TWO_PI * growlFreq * t).toFloat() +
                sin(TWO_PI * growlFreq * 1.5 * t).toFloat() * 0.6f
            val fire = (rng.nextFloat() * 2f - 1f) * 0.55f
            out[i] = (growl * 0.65f + fire) * env * 0.75f
        }
        return out
    }

    private fun synthCrownSupernova(): FloatArray {
        val notes = floatArrayOf(523.2f, 659.2f, 783.9f, 1046.5f, 1318.5f, 1567.9f, 2093f)
        val base = synthArpeggio(notes, 0.055f, 0.65f)
        val boom = synthExplosion(0.55f, 110f)
        val out = FloatArray(maxOf(base.size, boom.size))
        for (i in out.indices) {
            val a = if (i < base.size) base[i] else 0f
            val b = if (i < boom.size) boom[i] * 0.55f else 0f
            out[i] = (a + b).coerceIn(-0.95f, 0.95f)
        }
        return out
    }

    private fun synthSwordClash(): FloatArray {
        val total = (0.14f * SAMPLE_RATE).toInt()
        val out = FloatArray(total)
        val rng = Random(11)
        for (i in 0 until total) {
            val t = i / SAMPLE_RATE.toFloat()
            val ring = sin(TWO_PI * 1950.0 * t).toFloat() + sin(TWO_PI * 2840.0 * t).toFloat() * 0.6f
            val spark = (rng.nextFloat() * 2f - 1f) * 0.35f
            out[i] = (ring * 0.45f + spark) * exp(-t * 28f) * 0.45f
        }
        return out
    }

    private fun synthArrowWhoosh(): FloatArray {
        val total = (0.11f * SAMPLE_RATE).toInt()
        val out = FloatArray(total)
        val rng = Random(23)
        for (i in 0 until total) {
            val t = i / SAMPLE_RATE.toFloat()
            val whistle = sin(TWO_PI * (1400f - t * 4500f) * t).toFloat() * 0.35f
            val air = (rng.nextFloat() * 2f - 1f) * 0.25f
            out[i] = (whistle + air) * exp(-t * 24f) * 0.35f
        }
        return out
    }

    private fun synthExplosion(durationSec: Float, baseFreq: Float): FloatArray {
        val total = (durationSec * SAMPLE_RATE).toInt()
        val out = FloatArray(total)
        val rng = Random(55)
        for (i in 0 until total) {
            val t = i / SAMPLE_RATE.toFloat()
            val sub = sin(TWO_PI * (baseFreq * exp(-t * 6f) + 38f) * t).toFloat()
            val rumble = (rng.nextFloat() * 2f - 1f)
            val env = exp(-t * (4.2f / durationSec.coerceAtLeast(0.2f)))
            out[i] = (sub * 0.6f + rumble * 0.5f) * env * 0.72f
        }
        return out
    }
}
