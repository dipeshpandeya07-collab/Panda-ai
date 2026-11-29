package ai.panda

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import java.util.Locale

class MainActivity : Activity(), RecognitionListener {
    private lateinit var status: TextView
    private var speech: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    private var ready = false

    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.rgb(5, 9, 20))
            setPadding(48, 64, 48, 48)
        }
        fun label(s: String) = TextView(this).apply {
            text = s
            setTextColor(Color.rgb(70, 230, 255))
            textSize = 22f
        }
        layout.addView(label("PANDA AI // VOICE CONTROL"))
        status = label("Ready · Tap microphone")
        layout.addView(status)
        layout.addView(Button(this).apply {
            text = "ACTIVATE MICROPHONE"
            setOnClickListener { listen() }
        })
        setContentView(layout)
        tts = TextToSpeech(this) { result ->
            ready = result == TextToSpeech.SUCCESS
            if (ready) tts?.language = Locale.US
        }
    }

    private fun listen() {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), 10)
            return
        }
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            status.text = "Speech recognition unavailable"
            return
        }
        speech?.destroy()
        speech = SpeechRecognizer.createSpeechRecognizer(this).also {
            it.setRecognitionListener(this)
            it.startListening(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "en-US")
            })
        }
        status.text = "Listening…"
    }

    private fun respond(s: String) {
        status.text = s
        if (ready) tts?.speak(s, TextToSpeech.QUEUE_FLUSH, null, "panda")
    }

    private fun openApp(name: String) {
        if (name.isBlank()) {
            respond("Say an app name after open")
            return
        }
        val query = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val matches = packageManager.queryIntentActivities(query, 0).filter {
            it.loadLabel(packageManager).toString().trim().equals(name, true)
        }
        if (matches.size != 1) {
            respond(if (matches.isEmpty()) "App not found" else "Multiple apps match")
            return
        }
        val info = matches.first().activityInfo
        val launch = Intent(Intent.ACTION_MAIN)
            .addCategory(Intent.CATEGORY_LAUNCHER)
            .setClassName(info.packageName, info.name)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            startActivity(launch)
            respond("Opening $name")
        } catch (_: SecurityException) {
            respond("App cannot be opened")
        }
    }

    override fun onRequestPermissionsResult(code: Int, permissions: Array<out String>, results: IntArray) {
        super.onRequestPermissionsResult(code, permissions, results)
        if (code != 10) return
        if (results.firstOrNull() == PackageManager.PERMISSION_GRANTED) listen()
        else status.text = "Microphone permission required"
    }

    override fun onResults(results: Bundle?) {
        val phrase = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
            ?.firstOrNull()?.trim().orEmpty()
        when {
            phrase.equals("home", true) -> {
                startActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                respond("Home")
            }
            phrase.startsWith("open ", true) -> openApp(phrase.substring(5).trim())
            phrase.startsWith("search ", true) -> {
                val query = phrase.substring(7).trim()
                if (query.isEmpty()) respond("Say what to search for")
                else {
                    try {
                        startActivity(Intent(Intent.ACTION_WEB_SEARCH).putExtra("query", query))
                        respond("Searching")
                    } catch (_: android.content.ActivityNotFoundException) {
                        respond("Search unavailable")
                    }
                }
            }
            else -> respond("Command not supported")
        }
    }

    override fun onError(error: Int) {
        status.text = "Speech unavailable ($error). Tap to retry."
    }
    override fun onReadyForSpeech(p: Bundle?) {}
    override fun onBeginningOfSpeech() {}
    override fun onRmsChanged(r: Float) {}
    override fun onBufferReceived(b: ByteArray?) {}
    override fun onEndOfSpeech() {}
    override fun onPartialResults(b: Bundle?) {}
    override fun onEvent(e: Int, b: Bundle?) {}
    override fun onDestroy() {
        speech?.destroy()
        tts?.shutdown()
        super.onDestroy()
    }
}
