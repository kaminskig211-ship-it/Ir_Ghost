package com.irghost.app

import android.app.Activity
import android.hardware.ConsumerIrManager
import android.os.Bundle
import android.graphics.Color
import android.view.Gravity
import android.view.View
import android.widget.*
import android.text.InputType

class MainActivity : Activity() {
    private val bg = Color.rgb(8, 14, 18)
    private val panel = Color.rgb(16, 33, 38)
    private val cyan = Color.rgb(0, 229, 212)
    private var ir: ConsumerIrManager? = null
    private lateinit var status: TextView
    private lateinit var brand: Spinner

    // Popular example NEC codes. Actual codes vary by model and region.
    private val codes = mapOf(
        "LG" to mapOf(
            "POWER" to "20DF10EF", "VOL+" to "20DF40BF",
            "VOL-" to "20DFC03F", "MUTE" to "20DF906F",
            "INPUT" to "20DFD02F"
        ),
        "Samsung" to mapOf(
            "POWER" to "E0E09966", "VOL+" to "E0E0E01F",
            "VOL-" to "E0E0D02F", "MUTE" to "E0E0F00F",
            "INPUT" to "E0E0807F"
        )
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ir = getSystemService(CONSUMER_IR_SERVICE) as? ConsumerIrManager
        buildUi()
        refreshStatus()
    }

    private fun buildUi() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(22, 24, 22, 18)
            setBackgroundColor(bg)
        }
        val scroll = ScrollView(this)
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, 0, 0, 16)
        }
        scroll.addView(content)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))

        val header = TextView(this).apply {
            text = "◉  IR GHOST"
            textSize = 27f
            setTextColor(cyan)
            gravity = Gravity.CENTER
            setPadding(0, 8, 0, 4)
            typeface = android.graphics.Typeface.DEFAULT_BOLD
        }
        content.addView(header)
        addText(content, "INFRARED CONTROL SYSTEM", 11f, Color.LTGRAY, true)
        addText(content, "Wybierz markę urządzenia i użyj przycisków pilota.", 14f, Color.WHITE, false)

        brand = Spinner(this).apply {
            adapter = ArrayAdapter(this@MainActivity, android.R.layout.simple_spinner_dropdown_item,
                listOf("LG", "Samsung"))
        }
        content.addView(brand, lp(LinearLayout.LayoutParams(-1, 52), 12))
        addText(content, "PILOT TV / MONITOR", 12f, cyan, true)

        val power = makeButton("⏻  POWER")
        content.addView(power, lp(LinearLayout.LayoutParams(-1, 58), 8))
        power.setOnClickListener { sendPreset("POWER") }

        val row1 = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val volUp = makeButton("VOL +")
        val volDown = makeButton("VOL −")
        row1.addView(volUp, LinearLayout.LayoutParams(0, 54, 1f).apply { marginEnd = 6 })
        row1.addView(volDown, LinearLayout.LayoutParams(0, 54, 1f).apply { marginStart = 6 })
        content.addView(row1, lp(LinearLayout.LayoutParams(-1, -2), 8))
        volUp.setOnClickListener { sendPreset("VOL+") }
        volDown.setOnClickListener { sendPreset("VOL-") }

        val row2 = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val mute = makeButton("MUTE")
        val input = makeButton("INPUT")
        row2.addView(mute, LinearLayout.LayoutParams(0, 54, 1f).apply { marginEnd = 6 })
        row2.addView(input, LinearLayout.LayoutParams(0, 54, 1f).apply { marginStart = 6 })
        content.addView(row2, lp(LinearLayout.LayoutParams(-1, -2), 8))
        mute.setOnClickListener { sendPreset("MUTE") }
        input.setOnClickListener { sendPreset("INPUT") }

        addText(content, "WŁASNY KOD NEC", 12f, cyan, true)
        val codeInput = EditText(this).apply {
            hint = "np. 20DF10EF"
            setHintTextColor(Color.GRAY)
            setTextColor(Color.WHITE)
            textSize = 16f
            inputType = InputType.TYPE_CLASS_TEXT
            setSingleLine(true)
            setPadding(14, 8, 14, 8)
            setBackgroundColor(panel)
        }
        content.addView(codeInput, lp(LinearLayout.LayoutParams(-1, 52), 6))
        val sendCustom = makeButton("WYŚLIJ KOD")
        content.addView(sendCustom, lp(LinearLayout.LayoutParams(-1, 52), 8))
        sendCustom.setOnClickListener {
            val value = codeInput.text.toString().trim().uppercase()
            if (value.matches(Regex("[0-9A-F]{8}"))) sendNec(value)
            else setStatus("Wpisz 8 znaków HEX, np. 20DF10EF.")
        }

        status = TextView(this).apply {
            textSize = 13f
            setTextColor(cyan)
            setPadding(12, 14, 12, 14)
            setBackgroundColor(panel)
        }
        content.addView(status, lp(LinearLayout.LayoutParams(-1, -2), 14))
        addText(content, "Uwaga: kody są przykładowe. Nie każdy TV/monitor używa tych samych kodów. IR działa tylko w zasięgu nadajnika i wymaga widoczności odbiornika.", 12f, Color.LTGRAY, false)
        setContentView(root)
    }

    private fun lp(p: LinearLayout.LayoutParams, top: Int): LinearLayout.LayoutParams {
        p.topMargin = (top * resources.displayMetrics.density).toInt()
        return p
    }

    private fun addText(parent: LinearLayout, value: String, size: Float, color: Int, center: Boolean) {
        parent.addView(TextView(this).apply {
            text = value
            textSize = size
            setTextColor(color)
            gravity = if (center) Gravity.CENTER else Gravity.START
            setPadding(2, 8, 2, 8)
        })
    }

    private fun makeButton(label: String): Button = Button(this).apply {
        text = label
        textSize = 14f
        setTextColor(cyan)
        setBackgroundColor(panel)
        isAllCaps = false
    }

    private fun refreshStatus() {
        val manager = ir
        status.text = when {
            manager == null -> "Brak usługi podczerwieni w systemie Android."
            !manager.hasIrEmitter() -> "Nie wykryto nadajnika IR. Sprawdź model telefonu."
            else -> "IR GOTOWE • Nadajnik podczerwieni wykryty."
        }
    }

    private fun setStatus(message: String) {
        status.text = message
    }

    private fun sendPreset(key: String) {
        val maker = brand.selectedItem?.toString() ?: "LG"
        val code = codes[maker]?.get(key)
        if (code == null) setStatus("Brak kodu dla tej funkcji.")
        else sendNec(code)
    }

    private fun sendNec(hex: String) {
        val manager = ir
        if (manager == null || !manager.hasIrEmitter()) {
            setStatus("Telefon nie zgłasza nadajnika IR. Sprawdź zgodność urządzenia.")
            return
        }
        try {
            val value = hex.toLong(16)
            val pattern = ArrayList<Int>()
            pattern.add(9000); pattern.add(4500)
            for (i in 0 until 32) {
                pattern.add(560)
                pattern.add(if (((value shr i) and 1L) == 1L) 1690 else 560)
            }
            pattern.add(560)
            manager.transmit(38000, pattern.toIntArray())
            setStatus("Wysłano NEC: $hex • 38 kHz")
        } catch (e: Exception) {
            setStatus("Nie udało się wysłać sygnału: ${e.message ?: "błąd"}")
        }
    }
}
