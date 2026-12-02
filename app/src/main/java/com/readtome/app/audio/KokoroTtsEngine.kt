package com.readtome.app.audio

import android.content.Context
import android.util.Log
import com.k2fsa.sherpa.onnx.GeneratedAudio
import com.k2fsa.sherpa.onnx.GenerationConfig
import com.k2fsa.sherpa.onnx.OfflineTts
import com.k2fsa.sherpa.onnx.OfflineTtsConfig
import com.k2fsa.sherpa.onnx.OfflineTtsKokoroModelConfig
import com.k2fsa.sherpa.onnx.OfflineTtsModelConfig
import com.k2fsa.sherpa.onnx.OfflineTtsSupertonicModelConfig
import com.k2fsa.sherpa.onnx.OfflineTtsVitsModelConfig
import com.readtome.app.data.UserPreferencesRepository
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.File

/**
 * Motor de síntese de voz 100% On-Device (Offline) de alta fidelidade
 * baseado no modelo Kokoro-82M executado localmente via Sherpa-ONNX.
 *
 * Não consome internet, não tem custo de API e não expõe dados do usuário.
 */
class KokoroTtsEngine(
    private val context: Context,
    private val preferences: UserPreferencesRepository
) : TtsEngine {

    companion object {
        private const val TAG = "KokoroTts"

    }

    private var tts: OfflineTts? = null
    private var pronunciation: KokoroPronunciation? = null
    private val ttsLock = Any()
    private val synthesisOrder = Mutex()
    private var modelSelection: Triple<Boolean, String, File?>? = null
    private val playback = BufferedTtsEngine(context, preferences) { configureLocal(kokoroOnly = true) }

    override val playbackState: StateFlow<PlaybackState> get() = playback.playbackState
    override val currentSpeed: Float get() = playback.currentSpeed
    override val supportsSentenceNavigation: Boolean get() = playback.supportsSentenceNavigation

    var onErrorFallback: ((String, Float) -> Unit)?
        get() = playback.onFallback
        set(value) { playback.onFallback = value }

    /**
     * Localiza a pasta onde os arquivos do modelo Supertonic-3 (Português & Multilíngue) estão instalados.
     */
    fun getSupertonicModelDir(): File? {
        val candidates = listOfNotNull(
            File(context.filesDir, "supertonic"),
            File(context.filesDir, "sherpa-onnx-supertonic-3-tts-int8-2026-05-11"),
            context.getExternalFilesDir(null)?.resolve("supertonic"),
            File("/sdcard/Android/data/${context.packageName}/files/supertonic")
        )
        val dir = candidates.firstOrNull { File(it, "duration_predictor.int8.onnx").exists() && File(it, "voice.bin").exists() }
        Log.i(TAG, "getSupertonicModelDir() resolvido: ${dir?.absolutePath}")
        return dir
    }

    /**
     * Localiza a pasta onde os arquivos do modelo Piper VITS (pt-BR) estão instalados.
     */
    fun getPiperModelDir(): File? {
        val candidates = listOfNotNull(
            File(context.filesDir, "piper-pt_BR"),
            File(context.filesDir, "piper"),
            File(context.filesDir, "vits-piper-pt_BR-faber-medium"),
            context.getExternalFilesDir(null)?.resolve("piper-pt_BR"),
            context.getExternalFilesDir(null)?.resolve("piper"),
            File("/sdcard/Android/data/${context.packageName}/files/piper-pt_BR"),
            File("/sdcard/Android/data/${context.packageName}/files/piper")
        )
        val dir = candidates.firstOrNull { d ->
            d.exists() && d.listFiles()?.any { it.name.endsWith(".onnx") && !it.name.contains("kokoro") } == true
        }
        Log.i(TAG, "getPiperModelDir() resolvido: ${dir?.absolutePath}")
        return dir
    }

    /**
     * Localiza a pasta espeak-ng-data necessária para fonetização dinâmica.
     */
    fun getEspeakDataDir(): File? {
        val candidates = listOfNotNull(
            File(context.filesDir, "piper-pt_BR/espeak-ng-data"),
            File(context.filesDir, "kokoro/kokoro-int8-multi-lang-v1_1/espeak-ng-data"),
            File(context.filesDir, "espeak-ng-data"),
            context.getExternalFilesDir(null)?.resolve("piper-pt_BR/espeak-ng-data"),
            context.getExternalFilesDir(null)?.resolve("kokoro/kokoro-int8-multi-lang-v1_1/espeak-ng-data"),
            context.getExternalFilesDir(null)?.resolve("espeak-ng-data"),
            File("/sdcard/Android/data/${context.packageName}/files/piper-pt_BR/espeak-ng-data"),
            File("/sdcard/Android/data/${context.packageName}/files/kokoro/kokoro-int8-multi-lang-v1_1/espeak-ng-data")
        )
        val dir = candidates.firstOrNull { it.exists() && (File(it, "phondata").exists() || File(it, "pt_dict").exists()) }
        Log.i(TAG, "getEspeakDataDir() resolvido: ${dir?.absolutePath}")
        return dir
    }

    /**
     * Localiza a pasta onde os arquivos do modelo Kokoro estão instalados.
     */
    fun getKokoroModelDir(): File? {
        if (preferences.kokoroModelId.isNotBlank()) {
            return KokoroModelImport.directory(context, preferences)?.takeIf(KokoroModelImport::isPackage)
        }
        val candidates = listOfNotNull(
            File(context.filesDir, "kokoro/kokoro-int8-multi-lang-v1_1"),
            File(context.filesDir, "kokoro-model/kokoro-int8-multi-lang-v1_1"),
            File(context.filesDir, "kokoro"),
            context.getExternalFilesDir(null)?.resolve("kokoro/kokoro-int8-multi-lang-v1_1"),
            context.getExternalFilesDir(null)?.resolve("kokoro"),
            File("/sdcard/Android/data/${context.packageName}/files/kokoro/kokoro-int8-multi-lang-v1_1"),
            File("/sdcard/Android/data/${context.packageName}/files/kokoro")
        )
        val dir = candidates.firstOrNull(KokoroModelImport::isPackage)
        Log.i(TAG, "getKokoroModelDir() resolvido: ${dir?.absolutePath}")
        return dir
    }

    fun getModelDir(): File? {
        return getSupertonicModelDir() ?: getPiperModelDir() ?: getKokoroModelDir()
    }

    fun isModelInstalled(): Boolean {
        val hasSupertonic = getSupertonicModelDir() != null
        val hasPiper = getPiperModelDir() != null && getEspeakDataDir() != null
        val hasKokoro = getKokoroModelDir() != null
        val installed = hasSupertonic || hasPiper || hasKokoro
        Log.i(TAG, "isModelInstalled() = $installed (Supertonic: $hasSupertonic, Piper: $hasPiper, Kokoro: $hasKokoro)")
        return installed
    }

    private fun ensureTtsInitialized(kokoroOnly: Boolean, language: String, kokoroDir: File?): Boolean {
        val selection = Triple(kokoroOnly, language, kokoroDir)
        if (tts != null && modelSelection == selection) return true
        tts?.release()
        tts = null
        pronunciation = null
        modelSelection = selection

        // Prioridade 1: Supertonic-3 (Fonetização nativa end-to-end com unicode indexer para 31 idiomas incluindo Português)
        val supertonicDir = if (kokoroOnly) null else getSupertonicModelDir()
        if (supertonicDir != null) {
            try {
                Log.i(TAG, "Inicializando Sherpa-ONNX Supertonic-3 Neural TTS (Português & Multilíngue)...")
                val supertonicConfig = OfflineTtsSupertonicModelConfig(
                    durationPredictor = File(supertonicDir, "duration_predictor.int8.onnx").absolutePath,
                    textEncoder = File(supertonicDir, "text_encoder.int8.onnx").absolutePath,
                    vectorEstimator = File(supertonicDir, "vector_estimator.int8.onnx").absolutePath,
                    vocoder = File(supertonicDir, "vocoder.int8.onnx").absolutePath,
                    ttsJson = File(supertonicDir, "tts.json").absolutePath,
                    unicodeIndexer = File(supertonicDir, "unicode_indexer.bin").absolutePath,
                    voiceStyle = File(supertonicDir, "voice.bin").absolutePath
                )

                val modelConfig = OfflineTtsModelConfig(
                    supertonic = supertonicConfig,
                    numThreads = 4,
                    debug = false,
                    provider = "cpu"
                )

                val ttsConfig = OfflineTtsConfig(
                    model = modelConfig,
                    maxNumSentences = 1
                )

                tts = OfflineTts(assetManager = null, config = ttsConfig)
                Log.i(TAG, "Sherpa-ONNX Supertonic-3 inicializado com sucesso! SampleRate: ${tts?.sampleRate()}, Falantes: ${tts?.numSpeakers()}")
                return true
            } catch (e: Exception) {
                Log.e(TAG, "Falha ao instanciar Supertonic-3: ${e.message}", e)
            }
        }

        // Prioridade 2: Piper VITS
        val piperDir = if (kokoroOnly) null else getPiperModelDir()
        val espeakDir = getEspeakDataDir()
        if (piperDir != null && espeakDir != null) {
            try {
                Log.i(TAG, "Inicializando Sherpa-ONNX Piper VITS (Português do Brasil)...")
                val onnxFile = piperDir.listFiles()?.firstOrNull { it.name.endsWith(".onnx") && !it.name.contains("kokoro") }
                    ?: File(piperDir, "pt_BR-faber-medium.onnx")
                val tokensFile = piperDir.listFiles()?.firstOrNull { it.name == "tokens.txt" }
                    ?: File(piperDir, "tokens.txt")

                val vitsConfig = OfflineTtsVitsModelConfig(
                    model = onnxFile.absolutePath,
                    tokens = tokensFile.absolutePath,
                    dataDir = espeakDir.absolutePath,
                    lexicon = "",
                    dictDir = "",
                    noiseScale = 0.667f,
                    noiseScaleW = 0.8f,
                    lengthScale = 1.0f
                )

                val modelConfig = OfflineTtsModelConfig(
                    vits = vitsConfig,
                    numThreads = 4,
                    debug = false,
                    provider = "cpu"
                )

                val ttsConfig = OfflineTtsConfig(
                    model = modelConfig,
                    maxNumSentences = 1
                )

                tts = OfflineTts(assetManager = null, config = ttsConfig)
                Log.i(TAG, "Sherpa-ONNX Piper VITS inicializado com sucesso! Modelo: ${onnxFile.name}, SampleRate: ${tts?.sampleRate()}, Falantes: ${tts?.numSpeakers()}")
                return true
            } catch (e: Exception) {
                Log.e(TAG, "Falha ao instanciar Piper VITS: ${e.message}", e)
            }
        }

        // Prioridade 3: Kokoro 82M
        if (kokoroDir != null) {
            try {
                Log.i(TAG, "Inicializando Sherpa-ONNX Kokoro 82M...")
                val modelFile = checkNotNull(KokoroModelImport.modelFile(kokoroDir))
                val voicesFile = File(kokoroDir, "voices.bin")
                val tokensFile = File(kokoroDir, "tokens.txt")
                val dictDir = File(kokoroDir, "dict")
                val englishLexicon = listOfNotNull(if (language == "en-gb") "lexicon-gb-en.txt" else null,
                    "lexicon-us-en.txt", "lexicon-en-us.txt", "lexicon-gb-en.txt")
                    .map { File(kokoroDir, it) }.firstOrNull(File::isFile)
                val chineseLexicon = File(kokoroDir, "lexicon-zh.txt").takeIf(File::isFile)
                val lexicons = if (language.startsWith("zh")) listOfNotNull(chineseLexicon, englishLexicon)
                    else listOfNotNull(englishLexicon, chineseLexicon)

                val kokoroConfig = OfflineTtsKokoroModelConfig(
                    model = modelFile.absolutePath,
                    voices = voicesFile.absolutePath,
                    tokens = tokensFile.absolutePath,
                    dictDir = if (dictDir.exists()) dictDir.absolutePath else "",
                    lexicon = lexicons.joinToString(",", transform = File::getAbsolutePath),
                    lengthScale = 1.0f
                )

                val modelConfig = OfflineTtsModelConfig(
                    kokoro = kokoroConfig,
                    numThreads = 4,
                    debug = false,
                    provider = "cpu"
                )

                val ttsConfig = OfflineTtsConfig(
                    model = modelConfig,
                    maxNumSentences = 1
                )

                val frontend = KokoroPronunciation(tokensFile, lexicons)
                tts = OfflineTts(assetManager = null, config = ttsConfig)
                pronunciation = frontend
                Log.i(TAG, "Sherpa-ONNX Kokoro TTS inicializado! SampleRate: ${tts?.sampleRate()}, Falantes: ${tts?.numSpeakers()}")
                return true
            } catch (e: Exception) {
                Log.e(TAG, "Falha crítica ao instanciar Kokoro TTS: ${e.message}", e)
            }
        }

        Log.e(TAG, "Nenhum diretório de modelo neural offline válido foi encontrado.")
        return false
    }

    override fun speak(text: String, speed: Float) = playback.speak(text, speed)

    internal fun speakLocal(text: String, speed: Float, kokoroOnly: Boolean) =
        playback.speakWith(text, speed) { configureLocal(kokoroOnly) }

    private fun configureLocal(kokoroOnly: Boolean): SpeechSource {
        val kokoroDir = getKokoroModelDir()
        require(if (kokoroOnly) kokoroDir != null else isModelInstalled()) {
            "The Kokoro model was not found. Install a Kokoro voice package."
        }
        val language = preferences.speechLanguage.lowercase()
        val speaker = if (kokoroOnly) preferences.kokoroSpeakerId else preferences.automaticLocalSpeakerId
        return SpeechSource("wav", 250,
            render = { text, file ->
                val coroutine = currentCoroutineContext()
                synthesisOrder.withLock {
                    synchronized(ttsLock) {
                        coroutine.ensureActive()
                        check(ensureTtsInitialized(kokoroOnly, language, kokoroDir))
                        val engine = checkNotNull(tts)
                        val count = engine.numSpeakers()
                        if (kokoroOnly && speaker !in 0 until count) throw UnavailableSpeaker()
                        val voice = speaker.coerceIn(0, (count - 1).coerceAtLeast(0))
                        val frontend = pronunciation
                        val audio = if (frontend != null) {
                            val phonemes = frontend.encode(text)
                            if (phonemes.isEmpty()) {
                                val sampleRate = engine.sampleRate()
                                GeneratedAudio(FloatArray(sampleRate / 10), sampleRate)
                            } else {
                                val generation = GenerationConfig(sid = voice, speed = 1f, phonemeCodepoints = phonemes)
                                engine.generateWithConfig("", generation)
                            }
                        } else engine.generate(text = text, sid = voice, speed = 1f)
                        coroutine.ensureActive()
                        check(audio.samples.isNotEmpty() && audio.save(file.absolutePath) && file.length() > 0)
                    }
                }
            },
            describeFailure = {
                if (it is UnavailableSpeaker) "The selected speaker is unavailable in this Kokoro model."
                else "Kokoro synthesis or playback failed. Check the model files and speech language."
            },
            canFallback = { !kokoroOnly },
            orderedRendering = true
        )
    }

    private class UnavailableSpeaker : IllegalArgumentException()

    override fun previousSentence() = playback.previousSentence()
    override fun nextSentence() = playback.nextSentence()
    override fun pause() = playback.pause()
    override fun resume() = playback.resume()
    override fun stop() = playback.stop()
    override fun setPlaybackSpeed(speed: Float) = playback.setPlaybackSpeed(speed)

    override fun release() {
        playback.release()
        synchronized(ttsLock) {
            tts?.release()
            tts = null
            pronunciation = null
        }
    }
}
