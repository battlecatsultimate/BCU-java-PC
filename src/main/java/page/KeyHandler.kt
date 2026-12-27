package page

import common.CommonStatic
import common.CommonStatic.FakeKey
import java.awt.event.KeyEvent
import java.util.*

abstract class KeyHandler protected constructor(p: Page?) : Page(p), FakeKey {
    protected var press: MutableMap<Int, Int> = TreeMap()
    @Synchronized
    override fun pressed(type: Int, slot: Int): Boolean {
        val key = keyOf(type, slot)
        return press.containsKey(key) && press[key] != 1
    }

    @Synchronized
    override fun remove(type: Int, slot: Int) {
        press[keyOf(type, slot)] = 3
    }

    private fun keyOf(type: Int, slot: Int): Int {
        val index = when (type) {
            -3 -> KeyBinds.CHANGE
            -2 -> KeyBinds.LOCK
            -1 -> KeyBinds.WORKER + slot
            else -> (if (CommonStatic.getConfig().twoRow && type == 1) KeyBinds.ROW_2 else KeyBinds.ROW_1) + slot
        }

        return KeyBinds.get(index)
    }

    @Synchronized
    override fun keyPressed(e: KeyEvent) {
        super.keyPressed(e)
        val code = KeyBinds.codeOf(e)
        if (code != KeyEvent.VK_UNDEFINED) press[code] = 2
    }

    @Synchronized
    override fun keyReleased(e: KeyEvent) {
        val `val` = KeyBinds.codeOf(e)
        if (press.containsKey(`val`) && press[`val`] != 1) press[`val`] = 3
    }

    @Synchronized
    protected fun updateKey() {
        for (`val` in press.keys) {
            if (press[`val`] == 2) press[`val`] = 0 else if (press[`val`] == 3) press[`val`] = 1
        }
    }

    companion object {
        private const val serialVersionUID = 1L
    }
}
