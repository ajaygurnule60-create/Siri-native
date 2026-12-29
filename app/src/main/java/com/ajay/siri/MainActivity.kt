package com.ajay.siri

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import android.widget.Button
import android.widget.EditText
import android.widget.ScrollView
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import org.json.JSONArray
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import kotlin.concurrent.thread

class MainActivity : AppCompatActivity() {

    private lateinit var tvChat: TextView
    private lateinit var scrollChat: ScrollView
    private lateinit var etApiKey: EditText
    private lateinit var etPrompt: EditText
    private var tts: TextToSpeech? = null

    private val voiceLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
            if (res.resultCode == RESULT_OK) {
                val list = res.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                val spoken = list?.firstOrNull().orEmpty()
                if (spoken.isNotBlank()) {
                    etPrompt.setText(spoken)
                    handleInput(spoken)
                }
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        tvChat = findViewById(R.id.tvChat)
        scrollChat = findViewById(R.id.scrollChat)
        etApiKey = findViewById(R.id.etApiKey)
        etPrompt = findViewById(R.id.etPrompt)

        val prefs = getSharedPreferences("siri_prefs", MODE_PRIVATE)
        etApiKey.setText(prefs.getString("gemini_key", ""))

        tts = TextToSpeech(this) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts?.language = Locale("hi", "IN")
            }
        }

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO)
            != PackageManager.PERMISSION_GRANTED
        ) {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.RECORD_AUDIO), 101)
        }

        findViewById<Button>(R.id.btnSaveKey).setOnClickListener {
            val key = etApiKey.text.toString().trim()
            prefs.edit().putString("gemini_key", key).apply()
            appendChat("Siri", "API key save ho gayi dost!")
        }

        findViewById<Button>(R.id.btnSend).setOnClickListener {
            val text = etPrompt.text.toString().trim()
            if (text.isNotEmpty()) {
                etPrompt.setText("")
                handleInput(text)
            }
        }

        findViewById<Button>(R.id.btnMic).setOnClickListener {
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "hi-IN")
                putExtra(RecognizerIntent.EXTRA_PROMPT, "Siri sun rahi hai...")
            }
            voiceLauncher.launch(intent)
        }
    }

    private fun handleInput(text: String) {
        appendChat("Tum", text)
        val lower = text.lowercase(Locale.ROOT)

        if (lower.startsWith("open ")) {
            val target = lower.removePrefix("open ").trim()
            if (openAppByName(target)) {
                val reply = "$target khol diya!"
                appendChat("Siri", reply)
                speak(reply)
                return
            }
        }

        val key = getSharedPreferences("siri_prefs", MODE_PRIVATE).getString("gemini_key", "").orEmpty()
        if (key.isBlank()) {
            val reply = "Pehle upar Gemini API key save kar lo, phir main full baat karungi."
            appendChat("Siri", reply)
            speak(reply)
            return
        }

        thread {
            try {
                val url = URL("https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key=$key")
                val conn = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    setRequestProperty("Content-Type", "application/json")
                    doOutput = true
                }
                val body = JSONObject().apply {
                    put("systemInstruction", JSONObject().put("parts", JSONArray().put(JSONObject().put("text", "Tum Siri ho, Ajay ki friendly AI dost. Short, warm aur helpful Hinglish me jawab do."))))
                    put("contents", JSONArray().put(JSONObject().put("parts", JSONArray().put(JSONObject().put("text", text)))))
                }
                OutputStreamWriter(conn.outputStream).use { it.write(body.toString()) }
                val raw = conn.inputStream.bufferedReader().readText()
                val reply = JSONObject(raw)
                    .optJSONArray("candidates")
                    ?.optJSONObject(0)
                    ?.optJSONObject("content")
                    ?.optJSONArray("parts")
                    ?.optJSONObject(0)
                    ?.optString("text")
                    ?: "Abhi jawab nahi mila."

                runOnUiThread {
                    appendChat("Siri", reply)
                    speak(reply)
                }
            } catch (e: Exception) {
                runOnUiThread { appendChat("Siri", "Error: ${e.message}") }
            }
        }
    }

    private fun openAppByName(query: String): Boolean {
        val pm = packageManager
        val apps = pm.getInstalledApplications(PackageManager.GET_META_DATA)
        val match = apps.firstOrNull { app ->
            pm.getApplicationLabel(app).toString().lowercase(Locale.ROOT).contains(query)
        } ?: return false
        val launch = pm.getLaunchIntentForPackage(match.packageName) ?: return false
        startActivity(launch)
        return true
    }

    private fun appendChat(sender: String, msg: String) {
        tvChat.append("$sender: $msg\n\n")
        scrollChat.post { scrollChat.fullScroll(ScrollView.FOCUS_DOWN) }
    }

    private fun speak(msg: String) {
        tts?.speak(msg, TextToSpeech.QUEUE_FLUSH, null, "siri_utt")
    }

    override fun onDestroy() {
        tts?.stop()
        tts?.shutdown()
        super.onDestroy()
    }
}
