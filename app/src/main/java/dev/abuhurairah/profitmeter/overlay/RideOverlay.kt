package dev.abuhurairah.profitmeter.overlay

import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.util.Log
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import dev.abuhurairah.profitmeter.calc.CalcResult
import dev.abuhurairah.profitmeter.calc.Problem
import dev.abuhurairah.profitmeter.calc.Verdict
import dev.abuhurairah.profitmeter.parse.NumberParsing
import dev.abuhurairah.profitmeter.session.Field
import java.util.Locale
import kotlin.math.abs

/**
 * The small floating panel. Built from plain Android Views (not Compose) because a window
 * owned by an accessibility service has no Activity lifecycle, which Compose needs.
 *
 * It is an ACCESSIBILITY overlay, so it needs no "display over other apps" permission.
 * It never taps or changes anything in the ride app.
 */
class RideOverlay(
    private val context: Context,
    private val host: Host,
    startX: Int,
    startY: Int,
    private var minimized: Boolean,
) {
    interface Host {
        /** You typed on the pad. value == null means the field was emptied. */
        fun onValueTyped(field: Field, value: Double?)
        fun onHideForThisRide()
        fun onMinimizedChanged(minimized: Boolean)
        fun onMoved(x: Int, y: Int)
    }

    enum class Mode { IDLE, RIDE }

    data class Model(
        val mode: Mode,
        val currency: String = "PKR",
        val fare: Double? = null,
        val pickupKm: Double? = null,
        val dropKm: Double? = null,
        val fareOverridden: Boolean = false,
        val pickupOverridden: Boolean = false,
        val fareMismatch: Boolean = false,
        val result: CalcResult? = null,
    )

    private companion object {
        const val TAG = "ProfitMeter"
        val PANEL = Color.parseColor("#F2102620")
        val STROKE = Color.parseColor("#33FFB81C")
        val TEXT = Color.parseColor("#FFF4D6")
        val MUTED = Color.parseColor("#9DB5A8")
        val KEY_BG = Color.parseColor("#2A4338")
        val SELECTED_BG = Color.parseColor("#3A5A4A")
        val GOOD = Color.parseColor("#4FE08A")
        val LOW = Color.parseColor("#FFB81C")
        val BAD = Color.parseColor("#FF6B5A")
        val UNSURE = Color.parseColor("#9DB5A8")
        val WARN = Color.parseColor("#FFB81C")
    }

    private val wm = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private val density = context.resources.displayMetrics.density
    private fun dp(v: Int) = (v * density).toInt()

    private val buffer = KeypadBuffer()
    private var selected: Field? = Field.DROP
    private var keypadOpen = true
    private var attached = false
    private var last = Model(Mode.IDLE)

    // ---- views -------------------------------------------------------------------------------

    private val root = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        background = rounded(PANEL, 14, STROKE)
        setPadding(dp(10), dp(6), dp(10), dp(10))
    }
    private val title = label("Profit meter", 11f, MUTED, bold = true)
    private val btnMin = iconButton("▾") {
        minimized = !minimized
        host.onMinimizedChanged(minimized)
        render(last)
    }
    private val btnClose = iconButton("✕") { host.onHideForThisRide() }
    private val header = LinearLayout(context).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        addView(title, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        addView(btnMin)
        addView(btnClose)
    }

    private val idleText = label("Open a request to see profit", 12f, MUTED)
    private val profitValue = label("—", 26f, UNSURE, bold = true)
    private val profitSub = label("", 11f, UNSURE)
    private val profitBox = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(2), dp(2), dp(2), dp(4))
        addView(profitValue)
        addView(profitSub)
    }

    private val rowFare = Row("Fare") { select(Field.FARE) }
    private val rowPickup = Row("Pickup") { select(Field.PICKUP) }
    private val rowDrop = Row("Drop") { select(Field.DROP) }
    private val rowTotal = Row("Total")
    private val rowFuel = Row("Fuel")
    private val rowOther = Row("Other costs")
    private val warning = label("", 11f, WARN).apply { visibility = View.GONE; setPadding(dp(2), dp(4), dp(2), 0) }
    private val rowsBox = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        listOf(rowFare, rowPickup, rowDrop, rowTotal, rowFuel, rowOther).forEach { addView(it.container) }
        addView(warning)
    }

    private val keypadBox = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(0, dp(6), 0, 0)
        for (keys in listOf("123", "456", "789", ".0<")) {
            addView(LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                keys.forEach { c -> addView(keyButton(c)) }
            })
        }
        addView(
            label("Done", 13f, TEXT, bold = true).apply {
                gravity = Gravity.CENTER
                background = rounded(KEY_BG, 8)
                setOnClickListener { keypadOpen = false; render(last) }
            },
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(32)).apply { topMargin = dp(2) },
        )
    }
    private val footer = label("Estimate only. Not guaranteed profit.", 10f, MUTED).apply { setPadding(dp(2), dp(6), 0, 0) }

    private val lp = WindowManager.LayoutParams(
        dp(236),
        WindowManager.LayoutParams.WRAP_CONTENT,
        WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
        PixelFormat.TRANSLUCENT,
    ).apply {
        gravity = Gravity.TOP or Gravity.START
        val dm = context.resources.displayMetrics
        x = if (startX >= 0) startX else (dm.widthPixels - dp(236) - dp(8)).coerceAtLeast(0)
        y = if (startY >= 0) startY else dp(110)
    }

    init {
        root.addView(header)
        root.addView(idleText)
        root.addView(profitBox)
        root.addView(rowsBox)
        root.addView(keypadBox)
        root.addView(footer)
        enableDragging()
        render(last)
    }

    // ---- public API --------------------------------------------------------------------------

    /** Forget what was typed and get ready for a fresh ride (drop distance is the field you usually fill). */
    fun resetInput() {
        buffer.clear()
        selected = Field.DROP
        keypadOpen = true
    }

    fun show() {
        if (attached) return
        try {
            wm.addView(root, lp)
            attached = true
        } catch (e: Exception) {
            Log.w(TAG, "Could not show overlay: ${e.javaClass.simpleName}")
        }
    }

    fun hide() {
        if (!attached) return
        try {
            wm.removeViewImmediate(root)
        } catch (e: Exception) {
            Log.w(TAG, "Could not remove overlay: ${e.javaClass.simpleName}")
        }
        attached = false
    }

    fun render(m: Model) {
        last = m
        val ride = m.mode == Mode.RIDE
        val expanded = ride && !minimized
        idleText.visibility = if (ride) View.GONE else View.VISIBLE
        profitBox.visibility = if (ride) View.VISIBLE else View.GONE
        rowsBox.visibility = if (expanded) View.VISIBLE else View.GONE
        keypadBox.visibility = if (expanded && keypadOpen && selected != null) View.VISIBLE else View.GONE
        footer.visibility = if (expanded) View.VISIBLE else View.GONE
        btnMin.text = if (minimized) "▴" else "▾"
        if (!ride) return

        val r = m.result
        if (r is CalcResult.Ready) {
            profitValue.text = signedMoney(r.profit, m.currency)
            profitValue.setTextColor(verdictColor(r.verdict))
            profitSub.text = String.format(Locale.US, "%.1f %s/km · %s", r.profitPerKm, m.currency, verdictText(r.verdict))
            profitSub.setTextColor(verdictColor(r.verdict))
        } else {
            val problems = (r as? CalcResult.Incomplete)?.problems.orEmpty()
            profitValue.text = "—"
            profitValue.setTextColor(UNSURE)
            profitSub.text = if (problems.isEmpty()) "Not enough data" else problemSummary(problems)
            profitSub.setTextColor(UNSURE)
        }
        if (!expanded) return

        rowFare.set(
            display(Field.FARE, m.fare?.let { money(it, m.currency) }, "unreadable") + if (m.fareOverridden) " ✎" else "",
            m.fare == null, selected == Field.FARE && keypadOpen,
        )
        rowPickup.set(
            display(Field.PICKUP, m.pickupKm?.let { km(it) }, "unreadable") + if (m.pickupOverridden) " ✎" else "",
            m.pickupKm == null, selected == Field.PICKUP && keypadOpen,
        )
        rowDrop.set(
            display(Field.DROP, m.dropKm?.let { km(it) }, "tap to enter"),
            m.dropKm == null, selected == Field.DROP && keypadOpen,
        )
        if (r is CalcResult.Ready) {
            rowTotal.set(km(r.totalKm))
            rowFuel.set(money(r.fuelCost, m.currency))
            rowOther.set(money(r.otherCost, m.currency))
            rowOther.container.visibility = if (r.otherCost > 0.0) View.VISIBLE else View.GONE
        } else {
            rowTotal.set("—"); rowFuel.set("—")
            rowOther.container.visibility = View.GONE
        }

        val notes = mutableListOf<String>()
        if (m.fareMismatch) notes += "⚠ Fare label and button differ. Check the fare."
        if (m.fare == null) notes += "Fare not readable. Tap Fare to type it."
        if (m.pickupKm == null) notes += "Pickup not readable. Tap Pickup to type it."
        warning.text = notes.joinToString("\n")
        warning.visibility = if (notes.isEmpty()) View.GONE else View.VISIBLE
    }

    // ---- input -------------------------------------------------------------------------------

    private fun select(f: Field) {
        if (selected == f && keypadOpen) {
            keypadOpen = false
        } else {
            selected = f
            keypadOpen = true
            buffer.clear()
        }
        render(last)
    }

    private fun onKey(c: Char) {
        val f = selected ?: return
        if (c == '<') buffer.backspace() else buffer.press(c)
        host.onValueTyped(f, NumberParsing.parseTyped(buffer.text))
    }

    /** What to show in a row: the digits being typed, else the known value, else a hint. */
    private fun display(field: Field, known: String?, hint: String): String =
        if (selected == field && keypadOpen && buffer.text.isNotEmpty()) buffer.text else (known ?: hint)

    private fun enableDragging() {
        header.setOnTouchListener(object : View.OnTouchListener {
            var downX = 0f; var downY = 0f; var startX = 0; var startY = 0; var moved = false
            override fun onTouch(v: View, e: MotionEvent): Boolean {
                when (e.actionMasked) {
                    MotionEvent.ACTION_DOWN -> {
                        downX = e.rawX; downY = e.rawY; startX = lp.x; startY = lp.y; moved = false
                        return true
                    }
                    MotionEvent.ACTION_MOVE -> {
                        val dm = context.resources.displayMetrics
                        val h = if (root.height > 0) root.height else dp(300)
                        lp.x = (startX + (e.rawX - downX)).toInt().coerceIn(0, (dm.widthPixels - lp.width).coerceAtLeast(0))
                        lp.y = (startY + (e.rawY - downY)).toInt().coerceIn(0, (dm.heightPixels - h).coerceAtLeast(0))
                        moved = true
                        if (attached) wm.updateViewLayout(root, lp)
                        return true
                    }
                    MotionEvent.ACTION_UP -> {
                        if (moved) host.onMoved(lp.x, lp.y)
                        return true
                    }
                }
                return false
            }
        })
    }

    // ---- formatting --------------------------------------------------------------------------

    private fun money(v: Double, cur: String) = String.format(Locale.US, "%s %,.0f", cur, v)
    private fun signedMoney(v: Double, cur: String) =
        (if (v < 0) "-" else "") + String.format(Locale.US, "%s %,.0f", cur, abs(v))
    private fun km(v: Double) = String.format(Locale.US, "%.1f km", v)

    private fun verdictColor(v: Verdict) = when (v) {
        Verdict.PROFITABLE -> GOOD
        Verdict.LOW_MARGIN -> LOW
        Verdict.UNPROFITABLE -> BAD
    }

    private fun verdictText(v: Verdict) = when (v) {
        Verdict.PROFITABLE -> "profitable"
        Verdict.LOW_MARGIN -> "low margin"
        Verdict.UNPROFITABLE -> "unprofitable"
    }

    private fun problemSummary(p: List<Problem>): String {
        val s = p.joinToString(", ") {
            when (it) {
                Problem.DROP_MISSING -> "enter drop distance"
                Problem.FARE_MISSING -> "fare unreadable"
                Problem.PICKUP_MISSING -> "pickup unreadable"
                Problem.SETTINGS_INVALID -> "check settings"
            }
        }
        return s.replaceFirstChar { it.uppercase() }
    }

    // ---- small view helpers ------------------------------------------------------------------

    private fun rounded(color: Int, radiusDp: Int, stroke: Int? = null) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = dp(radiusDp).toFloat()
        if (stroke != null) setStroke(dp(1), stroke)
    }

    private fun label(t: String, sp: Float, color: Int, bold: Boolean = false) = TextView(context).apply {
        text = t
        setTextSize(TypedValue.COMPLEX_UNIT_SP, sp)
        setTextColor(color)
        includeFontPadding = false
        if (bold) typeface = Typeface.DEFAULT_BOLD
    }

    private fun iconButton(symbol: String, onClick: () -> Unit) = label(symbol, 16f, MUTED).apply {
        setPadding(dp(10), dp(6), dp(6), dp(6))
        setOnClickListener { onClick() }
    }

    private fun keyButton(c: Char): View {
        val shown = if (c == '<') "⌫" else c.toString()
        return label(shown, 16f, TEXT, bold = true).apply {
            gravity = Gravity.CENTER
            background = rounded(KEY_BG, 8)
            setOnClickListener { onKey(c) }
            layoutParams = LinearLayout.LayoutParams(0, dp(34), 1f).apply { setMargins(dp(2), dp(2), dp(2), dp(2)) }
        }
    }

    /** One "label ........ value" line. Tappable rows open the number pad for that field. */
    private inner class Row(name: String, onClick: (() -> Unit)? = null) {
        val labelView = label(name, 12f, MUTED)
        val valueView = label("—", 13f, TEXT, bold = true).apply { gravity = Gravity.END }
        val container = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(dp(4), dp(4), dp(4), dp(4))
            addView(labelView, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
            addView(valueView, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT))
            if (onClick != null) setOnClickListener { onClick() }
        }

        fun set(text: String, attention: Boolean = false, highlighted: Boolean = false) {
            valueView.text = text
            valueView.setTextColor(if (attention) WARN else TEXT)
            container.background = if (highlighted) rounded(SELECTED_BG, 8) else null
        }
    }
}
