package com.ajay.siri

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import android.view.Gravity
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : AppCompatActivity(), TextToSpeech.OnInitListener {

    private lateinit var screenSplash: View
    private lateinit var screenSetup: View
    private lateinit var screenHome: View
    private lateinit var tvMicState: TextView
    private lateinit var tvStatus: TextView
    private lateinit var etApiKey: EditText
    private lateinit var chatContainer: LinearLayout
    private lateinit var chatScroll: ScrollView
    private lateinit var etInput: EditText

    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var pendingSpeak: String? = "Roshni ko chhuo, phir aage badho."

    private val prefs by lazy { getSharedPreferences("siri_prefs", MODE_PRIVATE) }

    private val micPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            updateMicBadge()
            Toast.makeText(
                this,
                if (granted) "Mic allow ho gaya" else "Mic permission chahiye",
                Toast.LENGTH_SHORT
            ).show()
            if (granted && screenHome.visibility == View.VISIBLE) startVoiceInput()
        }

    private val voiceLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
            val spoken = res.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
            tvStatus.text = "Main taiyaar hoon, bas bolo."
            if (!spoken.isNullOrBlank()) handleCommand(spoken)
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        tts = TextToSpeech(this, this)

        screenSplash = findViewById(R.id.screenSplash)
        screenSetup = findViewById(R.id.screenSetup)
        screenHome = findViewById(R.id.screenHome)
        tvMicState = findViewById(R.id.tvMicState)
        tvStatus = findViewById(R.id.tvStatus)
        etApiKey = findViewById(R.id.etApiKey)
        chatContainer = findViewById(R.id.chatContainer)
        chatScroll = findViewById(R.id.chatScroll)
        etInput = findViewById(R.id.etInput)

        val savedKey = prefs.getString("gemini_key", "") ?: ""
        etApiKey.setText(savedKey)
        updateMicBadge()

        showScreen(screenSplash)

        val goNext = {
            val k = prefs.getString("gemini_key", "") ?: ""
            showScreen(if (k.isBlank()) screenSetup else screenHome)
        }

        findViewById<View>(R.id.splashOrb).setOnClickListener { goNext() }
        findViewById<Button>(R.id.btnStart).setOnClickListener { goNext() }
        findViewById<TextView>(R.id.btnSkipSplash).setOnClickListener { showScreen(screenHome) }
        findViewById<TextView>(R.id.btnSpeakSplash).setOnClickListener {
            speak("Roshni ko chhuo, phir aage badho.")
        }

        findViewById<Button>(R.id.btnFreeKey).setOnClickListener {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://aistudio.google.com/apikey")))
        }
        findViewById<Button>(R.id.btnOpenSetup).setOnClickListener { showScreen(screenSetup) }
        findViewById<Button>(R.id.btnGoHome).setOnClickListener { showScreen(screenHome) }

        findViewById<Button>(R.id.btnSaveKey).setOnClickListener {
            val k = etApiKey.text.toString().trim()
            prefs.edit().putString("gemini_key", k).apply()
            Toast.makeText(this, "Gemini key save ho gayi", Toast.LENGTH_SHORT).show()
            showScreen(screenHome)
        }

        findViewById<Button>(R.id.btnGrantMic).setOnClickListener {
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }

        findViewById<Button>(R.id.btnMic).setOnClickListener {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO)
                == PackageManager.PERMISSION_GRANTED
            ) startVoiceInput()
            else micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }

        val btnSend = findViewById<Button>(R.id.btnSend)
        btnSend.setOnClickListener {
            val text = etInput.text.toString().trim()
            if (text.isNotEmpty()) {
                etInput.setText("")
                handleCommand(text)
            }
        }

        etInput.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEND) {
                btnSend.performClick()
                true
            } else false
        }

        findViewById<Button>(R.id.chipWhatsapp).setOnClickListener { handleCommand("open whatsapp") }
        findViewById<Button>(R.id.chipTime).setOnClickListener { handleCommand("time") }
        findViewById<Button>(R.id.chipClear).setOnClickListener {
            chatContainer.removeAllViews()
            addBubble("Chat clear ho gayi.", isUser = false)
        }

        addBubble("Welcome to the future, boss. Main taiyaar hoon, bas bolo.", isUser = false)
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            val res = tts?.setLanguage(Locale("hi", "IN"))
            if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
                tts?.language = Locale.getDefault()
            }
            ttsReady = true
            pendingSpeak?.let {
                pendingSpeak = null
                speak(it)
            }
        }
    }

    private fun speak(text: String) {
        if (!ttsReady) {
            pendingSpeak = text
            return
        }
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "siri_tts")
    }

    override fun onDestroy() {
        tts?.stop()
        tts?.shutdown()
        super.onDestroy()
    }

    private fun showScreen(target: View) {
        screenSplash.visibility = if (target == screenSplash) View.VISIBLE else View.GONE
        screenSetup.visibility = if (target == screenSetup) View.VISIBLE else View.GONE
        screenHome.visibility = if (target == screenHome) View.VISIBLE else View.GONE
    }

    private fun updateMicBadge() {
        val ok = ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        tvMicState.text = if (ok) "Ready" else "Baaki hai"
        tvMicState.setTextColor(Color.parseColor(if (ok) "#34D399" else "#FBBF24"))
    }

    private fun startVoiceInput() {
        tvStatus.text = "Listening..."
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "hi-IN")
        }
        try {
            voiceLauncher.launch(intent)
        } catch (_: Exception) {
            tvStatus.text = "Main taiyaar hoon, bas bolo."
            Toast.makeText(this, "Speech recognizer available nahi hai", Toast.LENGTH_SHORT).show()
        }
    }

    private fun handleCommand(raw: String) {
        addBubble(raw, isUser = true)
        val lower = raw.lowercase(Locale.getDefault())

        if (lower.contains("whatsapp")) {
            val launch = packageManager.getLaunchIntentForPackage("com.whatsapp")
            if (launch != null) {
                startActivity(launch)
                addBubble("WhatsApp open kar raha hoon.", isUser = false)
                speak("WhatsApp open kar raha hoon")
            } else {
                addBubble("Is phone mein WhatsApp nahi mila.", isUser = false)
            }
            return
        }

        if (lower.contains("time")) {
            val now = SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date())
            addBubble("Abhi $now ho raha hai.", isUser = false)
            speak("Abhi $now ho raha hai")
            return
        }

        val key = prefs.getString("gemini_key", "") ?: ""
        if (key.isBlank()) {
            addBubble("Pehle Setup mein Gemini API key save karo.", isUser = false)
        } else {
            addBubble("Key saved hai — agle step mein live Gemini reply jodenge.", isUser = false)
        }
    }

    private fun addBubble(text: String, isUser: Boolean) {
        val wrapper = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = if (isUser) Gravity.END else Gravity.START
            setPadding(0, 8, 0, 8)
        }
        val bg = GradientDrawable().apply {
            cornerRadius = 38f
            setColor(if (isUser) Color.parseColor("#2563EB") else Color.parseColor("#132242"))
        }
        val bubble = TextView(this).apply {
            this.text = text
            setTextColor(Color.parseColor("#F8FAFC"))
            textSize = 15f
            background = bg
            setPadding(36, 24, 36, 24)
            maxWidth = (resources.displayMetrics.widthPixels * 0.78).toInt()
        }
        wrapper.addView(bubble)
        chatContainer.addView(wrapper)
        chatScroll.post { chatScroll.fullScroll(ScrollView.FOCUS_DOWN) }
    }
}
