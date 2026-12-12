package app.atvremote.protocol

import app.atvremote.protocol.HidCommand.Left
import app.atvremote.protocol.HidCommand.Right
import app.atvremote.protocol.HidCommand.Select
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class PasscodeKeypadTest {
    @Test fun movesFromKeyToKey() {
        val presses = PasscodeKeypad().presses("2051")
        assertEquals(listOf(Right, Right, Select, Left, Left, Select, Right, Right, Right, Right, Right, Select, Left, Left, Left, Left, Select), presses)
    }

    @Test fun repeatedDigitIsSelectedAgainWithoutMoving() {
        assertEquals(listOf(Select, Select, Select, Select), PasscodeKeypad().presses("0000"))
    }

    @Test fun followsCustomRowAndStartKey() {
        val keypad = PasscodeKeypad(row = "1234567890", startKey = '5')
        assertEquals(listOf(Right, Right, Right, Right, Right, Select, Left, Left, Left, Left, Select), keypad.presses("06"))
    }

    @Test fun rejectsBadInput() {
        assertThrows(IllegalArgumentException::class.java) { PasscodeKeypad(row = "012345678") }
        assertThrows(IllegalArgumentException::class.java) { PasscodeKeypad().presses("12a4") }
    }
}
