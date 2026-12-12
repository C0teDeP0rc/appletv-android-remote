package app.atvremote.protocol

/**
 * Plans the remote presses that type a passcode on the tvOS passcode screen.
 *
 * tvOS has no network API for parental controls and does not offer the passcode prompt as a text
 * field, so the code is typed like a person would with the Siri Remote: move the focus along the
 * row of digits and press Select on each one. [row] is the order of the digits on screen
 * (left to right) and [startKey] the key that has the focus when the prompt appears. The focus
 * stays on the last key pressed, so each digit is reached from the previous one.
 */
data class PasscodeKeypad(val row: String = DEFAULT_ROW, val startKey: Char = DEFAULT_ROW.first()) {
    init {
        require(row.length == row.toSet().size && row.all(Char::isDigit) && row.length == 10) { "row must hold each digit once" }
        require(startKey in row) { "start key must be in the row" }
    }

    fun presses(code: String): List<HidCommand> {
        require(code.isNotEmpty() && code.all { it in row }) { "code must be digits" }
        val out = mutableListOf<HidCommand>()
        var at = row.indexOf(startKey)
        for (digit in code) {
            val to = row.indexOf(digit)
            val step = if (to > at) HidCommand.Right else HidCommand.Left
            repeat(kotlin.math.abs(to - at)) { out += step }
            out += HidCommand.Select
            at = to
        }
        return out
    }

    companion object {
        const val DEFAULT_ROW = "0123456789"
    }
}
