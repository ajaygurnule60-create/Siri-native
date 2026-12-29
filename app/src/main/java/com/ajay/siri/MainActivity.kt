package com.ajay.siri

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.speech.RecognizerIntent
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

class MainActivity : AppCompatActivity() {

    private lateinit var tvStatus: TextView
    private lateinit var setupPanel: LinearLayout
    private lateinit var etApiKey: EditText
    private lateinit var chatContainer: LinearLayout
    private lateinit var chatScroll: ScrollView
    private lateinit var etInput: EditText

    private val prefs by lazy { getSharedPreferences("siri_prefs", MODE_PRIVATE) }

    private val micPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) {
                Toast.makeText(this, "Mic allow ho gaya", Toast.LENGTH_SHORT).show()
                startVoiceInput()
            } else {
                Toast.makeText(this, "Mic permission chahiye", Toast.LENGTH_SHORT).show()
            }
        }

    private val voiceLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
            val spoken = res.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
            tvStatus.text = "● Ready"
            if (!spoken.isNullOrBlank()) handleCommand(spoken)
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        tvStatus = findViewById(R.id.tvStatus)
        setupPanel = findViewById(R.id.setupPanel)
        etApiKey = findViewById(R.id.etApiKey)
        chatContainer = findViewById(R.id.chatContainer)
        chatScroll = findViewById(R.id.chatScroll)
        etInput = findViewById(R.id.etInput)

        val savedKey = prefs.getString("gemini_key", "") ?: ""
        etApiKey.setText(savedKey)
        setupPanel.visibility = if (savedKey.isBlank()) View.VISIBLE else View.GONE

        findViewById<Button>(R.id.btnToggleSetup).setOnClickListener {
            setupPanel.visibility =
                if (setupPanel.visibility == View.VISIBLE) View.GONE else View.VISIBLE
        }

        findViewById<Button>(R.id.btnSaveKey).setOnClickListener {
            val k = etApiKey.text.toString().trim()
            prefs.edit().putString("gemini_key", k).apply()
            setupPanel.visibility = View.GONE
            Toast.makeText(this, "Gemini key save ho gayi", Toast.LENGTH_SHORT).show()
        }

        findViewById<Button>(R.id.btnMicPerm).setOnClickListener {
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

        addBubble("Welcome Ajay! Main Siri hoon — bolo ya type karo.", isUser = false)
    }

    private fun startVoiceInput() {
        tvStatus.text = "● Listening..."
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "hi-IN")
        }
        try {
            voiceLauncher.launch(intent)
        } catch (_: Exception) {
            tvStatus.text = "● Ready"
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
            } else {
                addBubble("Is phone mein WhatsApp nahi mila.", isUser = false)
            }
            return
        }

        if (lower.contains("time")) {
            val now = SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date())
            addBubble("Abhi $now ho raha hai.", isUser = false)
            return
        }

        val key = prefs.getString("gemini_key", "") ?: ""
        if (key.isBlank()) {
            setupPanel.visibility = View.VISIBLE
            addBubble("Pehle Setup mein Gemini API key save karo.", isUser = false)
        } else {
            addBubble("Key saved hai — agle step mein live Gemini reply jodenge.", isUser = false)
        }
    }

    private fun addBubble(text: String, isUser: Boolean) {
        val wrapper = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = if (isUser) Gravity.END else Gravity.START
            setPadding(0, 6, 0, 6)
        }
        val bg = GradientDrawable().apply {
            cornerRadius = 36f
            setColor(if (isUser) Color.parseColor("#2563EB") else Color.parseColor("#1E293B"))
        }
        val bubble = TextView(this).apply {
            this.text = text
            setTextColor(Color.parseColor("#F8FAFC"))
            textSize = 15f
            background = bg
            setPadding(36, 22, 36, 22)
            maxWidth = (resources.displayMetrics.widthPixels * 0.78).toInt()
        }
        wrapper.addView(bubble)
        chatContainer.addView(wrapper)
        chatScroll.post { chatScroll.fullScroll(ScrollView.FOCUS_DOWN) }
    }
}
