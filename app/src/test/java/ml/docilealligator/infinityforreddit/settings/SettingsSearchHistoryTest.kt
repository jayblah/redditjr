package ml.docilealligator.infinityforreddit.settings

import org.junit.Assert.assertEquals
import org.junit.Test

class SettingsSearchHistoryTest {

    @Test
    fun theLatestComesFirst() {
        assertEquals(listOf("b", "a"), SettingsSearchHistory.record(listOf("a"), "b"))
    }

    @Test
    fun anOpenedSettingMovesUpRatherThanRepeating() {
        assertEquals(listOf("c", "a", "b"), SettingsSearchHistory.record(listOf("a", "b", "c"), "c"))
    }

    @Test
    fun theOldestFallsOffPastTheLimit() {
        val full = (1..SettingsSearchHistory.MAX).map { "id$it" }

        val result = SettingsSearchHistory.record(full, "new")

        assertEquals(SettingsSearchHistory.MAX, result.size)
        assertEquals("new", result.first())
        assertEquals("id${SettingsSearchHistory.MAX - 1}", result.last())
    }
}
