package com.example.alikeyboard.ime

import android.content.Context
import android.graphics.Color
import android.inputmethodservice.InputMethodService
import android.media.AudioManager
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.Toast
import com.example.alikeyboard.R

class AliKeyboardService : InputMethodService() {

    private lateinit var numbersRow: LinearLayout
    private lateinit var keysContainer: LinearLayout
    private lateinit var btnLang: Button
    private lateinit var btnSymbols: Button
    private lateinit var btnSoundToggle: Button

    private var isArabic = true
    private var isSymbolsMode = false
    private var isSoundEnabled = true

    // بيانات المطور
    private val developerName = "علي"
    private val developerPhone = "+967778408430"

    // صفوف الأرقام
    private val arabicDigits = listOf("٠", "١", "٢", "٣", "٤", "٥", "٦", "٧", "٨", "٩")
    private val englishDigits = listOf("0", "1", "2", "3", "4", "5", "6", "7", "8", "9")

    // الحروف العربية
    private val arabicRows = listOf(
        listOf("ض", "ص", "ث", "ق", "ف", "غ", "ع", "ه", "خ", "ح", "ج"),
        listOf("ش", "س", "ي", "ب", "ل", "ا", "ت", "ن", "م", "ك", "ط"),
        listOf("ئ", "ء", "ؤ", "ر", "لا", "ى", "ة", "و", "ز", "ظ", "د", "ذ")
    )

    // الحروف الإنجليزية
    private val englishRows = listOf(
        listOf("q", "w", "e", "r", "t", "y", "u", "i", "o", "p"),
        listOf("a", "s", "d", "f", "g", "h", "j", "k", "l"),
        listOf("z", "x", "c", "v", "b", "n", "m")
    )

    // الرموز والشرطات الكاملة
    private val symbolRows = listOf(
        listOf("!", "@", "#", "$", "%", "^", "&", "*", "(", ")", "_"),
        listOf("-", "=", "+", "[", "]", "{", "}", "|", "\\", ":", ";"),
        listOf("\"", "'", "<", ">", ",", ".", "?", "/", "~", "`", "—", "–", "•")
    )

    override fun onCreateInputView(): View {
        val rootView = layoutInflater.inflate(R.layout.keyboard_view, null)

        val prefs = getSharedPreferences("ali_keyboard_prefs", Context.MODE_PRIVATE)
        isSoundEnabled = prefs.getBoolean("sound_enabled", true)

        numbersRow = rootView.findViewById(R.id.numbers_row)
        keysContainer = rootView.findViewById(R.id.keys_container)
        btnLang = rootView.findViewById(R.id.btn_lang)
        btnSymbols = rootView.findViewById(R.id.btn_symbols)
        btnSoundToggle = rootView.findViewById(R.id.btn_sound_toggle)

        updateSoundButtonText()
        renderNumbersRow()
        renderKeys()

        btnSoundToggle.setOnClickListener {
            isSoundEnabled = !isSoundEnabled
            prefs.edit().putBoolean("sound_enabled", isSoundEnabled).apply()
            updateSoundButtonText()
            playKeySound()
        }

        btnLang.setOnClickListener {
            playKeySound()
            isSymbolsMode = false
            isArabic = !isArabic
            btnLang.text = if (isArabic) "EN" else "عربي"
            btnSymbols.text = "!?#"
            renderNumbersRow()
            renderKeys()
        }

        btnSymbols.setOnClickListener {
            playKeySound()
            isSymbolsMode = !isSymbolsMode
            btnSymbols.text = if (isSymbolsMode) "أبجد" else "!?#"
            renderKeys()
        }

        rootView.findViewById<Button>(R.id.btn_space).setOnClickListener {
            playKeySound()
            currentInputConnection?.commitText(" ", 1)
        }

        rootView.findViewById<Button>(R.id.btn_backspace).setOnClickListener {
            playKeySound()
            val ic = currentInputConnection ?: return@setOnClickListener
            ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DEL))
            ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_DEL))
        }

        rootView.findViewById<Button>(R.id.btn_enter).setOnClickListener {
            playKeySound()
            val ic = currentInputConnection ?: return@setOnClickListener
            if (!ic.performEditorAction(android.view.inputmethod.EditorInfo.IME_ACTION_SEND) &&
                !ic.performEditorAction(android.view.inputmethod.EditorInfo.IME_ACTION_ENTER)
            ) {
                ic.commitText("\n", 1)
            }
        }

        rootView.findViewById<Button>(R.id.btn_settings).setOnClickListener {
            playKeySound()
            Toast.makeText(
                this,
                "المطور: $developerName | تواصل: $developerPhone",
                Toast.LENGTH_LONG
            ).show()
        }

        val comingSoonButtons = listOf(
            R.id.btn_decor to "زخرفة الأسماء",
            R.id.btn_calc to "الآلة الحاسبة",
            R.id.btn_clipboard to "الحافظة",
            R.id.btn_emoji to "الإيموجيات",
            R.id.btn_mic to "الميكروفون"
        )

        for ((id, name) in comingSoonButtons) {
            rootView.findViewById<Button>(id).setOnClickListener {
                playKeySound()
                Toast.makeText(this, "سنضيف وحدة ($name) في الخطوة القادمة", Toast.LENGTH_SHORT).show()
            }
        }

        return rootView
    }

    private fun renderNumbersRow() {
        numbersRow.removeAllViews()
        val digits = if (isArabic) arabicDigits else englishDigits
        for (digit in digits) {
            val keyBtn = createKeyButton(digit, heightPx = 76)
            numbersRow.addView(keyBtn)
        }
    }

    private fun renderKeys() {
        keysContainer.removeAllViews()
        val rows = when {
            isSymbolsMode -> symbolRows
            isArabic -> arabicRows
            else -> englishRows
        }

        for (row in rows) {
            val rowLayout = LinearLayout(this).apply {
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    topMargin = 6
                }
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER
            }

            for (char in row) {
                val keyBtn = createKeyButton(char, heightPx = 96)
                rowLayout.addView(keyBtn)
            }
            keysContainer.addView(rowLayout)
        }
    }

    private fun createKeyButton(label: String, heightPx: Int): Button {
        return Button(this).apply {
            text = label
            textSize = 15f
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.parseColor("#1E293B"))
            val params = LinearLayout.LayoutParams(0, heightPx, 1f).apply {
                marginStart = 3
                marginEnd = 3
            }
            layoutParams = params
            setPadding(0, 0, 0, 0)
            setOnClickListener {
                playKeySound()
                currentInputConnection?.commitText(label, 1)
            }
        }
    }

    private fun playKeySound() {
        if (!isSoundEnabled) return
        val audioManager = getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        audioManager?.playSoundEffect(AudioManager.FX_KEYPRESS_STANDARD)
    }

    private fun updateSoundButtonText() {
        btnSoundToggle.text = if (isSoundEnabled) "🔊 الصوت: يعمل" else "🔇 الصوت: متوقف"
    }
}
