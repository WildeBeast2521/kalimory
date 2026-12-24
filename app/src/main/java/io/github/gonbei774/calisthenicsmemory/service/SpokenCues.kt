package io.github.gonbei774.calisthenicsmemory.service

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import io.github.gonbei774.calisthenicsmemory.R
import io.github.gonbei774.calisthenicsmemory.util.SoundPlayer
import io.github.gonbei774.calisthenicsmemory.workout.SpokenCueLabels
import java.util.Locale

/** Says a line aloud. An interface so tests can stand in for the phone's voice. */
interface CueSpeaker {
    fun speak(text: String)
    fun stop()
    fun shutdown()
}

/** The cue words, read from the app's strings in the language the app is set to. */
class AndroidSpokenCueLabels(private val context: Context) : SpokenCueLabels {
    private val res get() = context.resources
    override fun set(number: Int, total: Int) = res.getString(R.string.spoken_cue_set, number, total)
    override fun setWithSide(number: Int, total: Int, side: String) = res.getString(R.string.spoken_cue_set_side, number, total, side)
    override fun side(side: String) = when (side) {
        "Right" -> res.getString(R.string.side_right)
        "Left" -> res.getString(R.string.side_left)
        else -> null
    }
    override fun minutes(count: Int) = res.getQuantityString(R.plurals.spoken_minutes, count, count)
    override fun seconds(count: Int) = res.getQuantityString(R.plurals.spoken_seconds, count, count)
    override fun minutesAndSeconds(minutes: String, seconds: String) = res.getString(R.string.spoken_duration_min_sec, minutes, seconds)
    override fun rest(duration: String) = res.getString(R.string.spoken_cue_rest, duration)
    override fun work(duration: String) = res.getString(R.string.spoken_cue_work, duration)
}

/**
 * The phone's own text-to-speech (#174). It starts on the first cue, so it costs nothing while cues are
 * off. It speaks in the app's language with an installed voice that needs no network; when there is
 * none (no engine, no data, no such voice) it stays silent, records that for Settings and never throws.
 * Only counts are spoken, so nothing personal reaches the voice engine.
 */
class AndroidCueSpeaker(
    context: Context,
    private val onProblem: (Boolean) -> Unit,
) : CueSpeaker {
    private val appContext = context.applicationContext
    private val main = Handler(Looper.getMainLooper())
    private val audio = appContext.getSystemService(AudioManager::class.java)
    private val locale = spokenLocale(context.resources.configuration.locales[0])
    private var tts: TextToSpeech? = null
    private var ready = false
    private var failed = false
    private var pending: String? = null
    private var focus: AudioFocusRequest? = null

    private val attributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_MEDIA)
        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
        .build()

    override fun speak(text: String) {
        if (failed) return
        val engine = tts
        if (engine == null) {
            pending = text
            start()
        } else if (!ready) {
            pending = text
        } else {
            say(engine, text)
        }
    }

    override fun stop() {
        pending = null
        if (ready) tts?.stop()
    }

    override fun shutdown() {
        main.removeCallbacksAndMessages(null)
        abandonFocus()
        tts?.shutdown()
        tts = null
        ready = false
    }

    private fun start() {
        try {
            tts = TextToSpeech(appContext) { status -> main.post { onInit(status) } }
        } catch (e: Exception) {
            fail()
        }
    }

    private fun onInit(status: Int) {
        val engine = tts ?: return
        if (status != TextToSpeech.SUCCESS || !useOfflineVoice(engine)) return fail()
        engine.setAudioAttributes(attributes)
        engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {
                main.post { requestFocus() }
            }

            override fun onDone(utteranceId: String?) {
                main.post { abandonFocus() }
            }

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                main.post { abandonFocus() }
            }

            override fun onStop(utteranceId: String?, interrupted: Boolean) {
                main.post { abandonFocus() }
            }
        })
        ready = true
        onProblem(false)
        pending?.also { pending = null }?.let { say(engine, it) }
    }

    /** Chooses the best installed voice of the language that needs no network; false when there is none. */
    private fun useOfflineVoice(engine: TextToSpeech): Boolean {
        val result = engine.setLanguage(locale)
        if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) return false
        val voice = engine.voices.orEmpty()
            .filter { it.locale.language == locale.language }
            .filter { !it.isNetworkConnectionRequired && TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED !in it.features }
            .maxByOrNull { it.quality }
            ?: return false
        return engine.setVoice(voice) == TextToSpeech.SUCCESS
    }

    private fun say(engine: TextToSpeech, text: String) {
        // The beep that marks every set and rest lasts about a second and a half; the words follow it.
        engine.playSilentUtterance(CUE_LEAD_MS, TextToSpeech.QUEUE_FLUSH, null)
        engine.speak(text, TextToSpeech.QUEUE_ADD, null, "cue")
    }

    private fun fail() {
        failed = true
        pending = null
        onProblem(true)
    }

    // Music is lowered while a cue is spoken and restored after; it is never paused for good.
    private fun requestFocus() {
        if (focus != null) return
        val request = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
            .setAudioAttributes(attributes)
            .build()
        focus = request
        audio.requestAudioFocus(request)
    }

    private fun abandonFocus() {
        focus?.let { audio.abandonAudioFocusRequest(it) }
        focus = null
    }

    companion object {
        private const val CUE_LEAD_MS = SoundPlayer.SET_DONE_MS

        private val SUPPORTED = setOf("ja", "en", "es", "de", "zh", "fr", "it", "uk", "ru", "ar", "fa")

        /** The voice follows the app's text: a language the app has no strings for is spoken in English. */
        fun spokenLocale(locale: Locale): Locale = if (locale.language in SUPPORTED) locale else Locale.ENGLISH
    }
}
