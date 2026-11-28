package dev.abuhurairah.profitmeter.overlay

/** The text being typed on the overlay's number pad. Pure Kotlin so it can be tested. */
class KeypadBuffer(private val maxLength: Int = 6) {
    var text: String = ""
        private set

    fun clear() { text = "" }

    fun press(key: Char) {
        when {
            key.isDigit() -> if (text.length < maxLength) text += key
            key == '.' -> if ('.' !in text && text.length < maxLength) text = if (text.isEmpty()) "0." else "$text."
        }
    }

    fun backspace() { text = text.dropLast(1) }
}
