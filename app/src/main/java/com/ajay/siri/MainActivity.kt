package com.ajay.siri

import android.Manifest
import android.app.AlertDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.speech.RecognizerIntent
import android.view.Gravity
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
    private lateinit var chatContainer: LinearLayout
    private lateinit var chatScroll: ScrollView
    private lateinit var etInput: EditText

    private val prefs by lazy { getSharedPreferences("siri_prefs", MODE_PRIVATE) }

    private val micPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) startVoiceInput()
            else Toast.makeText(this, "Mic permission chahiye", Toast.LENGTH_SHORT).show()
        }

    private val voiceLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
            val spoken = res.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
            if (!spoken.isNullOrBlank()) {
                handleCommand(spoken)
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        tvStatus = findViewById(R.id.tvStatus)
        chatContainer = findViewById(R.id.chatContainer)
        chatScroll = findViewById(R.id.chatScroll)
        etInput = findViewById(R.id.etInput)

        val btnKey = findViewById<Button>(R.id.btnKey)
        val btnMic = findViewById<Button>(R.id.btnMic)
        val btnSend = findViewById<Button>(R.id.btnSend)
        val chipWhatsapp = findViewById<Button>(R.id.chipWhatsapp)
        val chipTime = findViewById<Button>(R.id.chipTime)
        val chipClear = findViewById<Button>(R.id.chipClear)

        addBubble("Hi Ajay! Main ready hoon. Bol ya type kar.", isUser = false)

        btnKey.setOnClickListener { showApiKeyDialog() }

        btnMic.setOnClickListener {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO)
                == PackageManager.PERMISSION_GRANTED
            ) startVoiceInput()
            else micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }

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

        chipWhatsapp.setOnClickListener { handleCommand("open whatsapp") }
        chipTime.setOnClickListener { handleCommand("time") }
        chipClear.setOnClickListener {
            chatContainer.removeAllViews()
            addBubble("Chat clear ho gayi.", isUser = false)
        }
    }

    private fun showApiKeyDialog() {
        val input = EditText(this).apply {
            hint = "AIza..."
            setText(prefs.getString("gemini_key", "") ?: "")
            setPadding(40, 24, 40, 24)
        }
        AlertDialog.Builder(this)
            .setTitle("Gemini API Key")
            .setView(input)
            .setPositiveButton("Save") { _, _ ->
                prefs.edit().putString("gemini_key", input.text.toString().trim()).apply()
                Toast.makeText(this, "API key save ho gayi", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Cancel", null)
            .show()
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
            tvStatus.text = "● Ready"
            return
        }

        if (lower.contains("time")) {
            val now = SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date())
            addBubble("Abhi $now ho raha hai.", isUser = false)
            tvStatus.text = "● Ready"
            return
        }

        val key = prefs.getString("gemini_key", "") ?: ""
        if (key.isBlank()) {
            addBubble("Pehle upar API Key button se Gemini key save karo.", isUser = false)
        } else {
            addBubble("Key saved hai — agle update mein live Gemini reply jodein.", isUser = false)
        }
        tvStatus.text = "● Ready"
    }

    private fun addBubble(text: String, isUser: Boolean) {
        val wrapper = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = if (isUser) Gravity.END else Gravity.START
            setPadding(0, 6, 0, 6)
        }

        val bg = GradientDrawable().apply {
            cornerRadius = 36f
            setColor(if (isUser) Color.parseColor("#4F46E5") else Color.parseColor("#1E293B"))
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
