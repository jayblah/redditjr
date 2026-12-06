package ml.docilealligator.infinityforreddit.customviews.preference

import android.content.Context
import androidx.preference.Preference
import androidx.preference.PreferenceManager
import androidx.preference.PreferenceScreen
import androidx.test.core.app.ApplicationProvider
import ml.docilealligator.infinityforreddit.TestInfinity
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Folding a settings heading. The settings screens declare a heading as a row of its own with its
 * rows after it, not inside it, and the first version of folding looked for children and so hid
 * nothing at all. The screen here is built the same way.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], application = TestInfinity::class)
class ThemedPreferenceCategoryTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private lateinit var screen: PreferenceScreen
    private lateinit var global: ThemedPreferenceCategory
    private lateinit var other: ThemedPreferenceCategory
    private lateinit var apiKeys: Preference
    private lateinit var security: Preference
    private lateinit var about: Preference

    @Before
    fun buildScreen() {
        context.getSharedPreferences(SharedPreferencesUtils.INTERNAL_SHARED_PREFERENCES_FILE, Context.MODE_PRIVATE)
            .edit().clear().commit()
        screen = PreferenceManager(context).createPreferenceScreen(context)
        global = ThemedPreferenceCategory(context).apply { title = "Global" }
        apiKeys = Preference(context).apply { key = "api_keys"; title = "API Keys" }
        security = Preference(context).apply { key = "security"; title = "Security" }
        other = ThemedPreferenceCategory(context).apply { title = "Other" }
        about = Preference(context).apply { key = "about"; title = "About" }
        // Flat, like main_preferences.xml.
        listOf(global, apiKeys, security, other, about).forEach(screen::addPreference)
    }

    @Test
    fun foldingAHeadingHidesTheRowsUpToTheNextHeadingOnly() {
        global.expandOrCollapseForTest(true)
        assertFalse(apiKeys.isVisible)
        assertFalse(security.isVisible)
        assertTrue("the next group is untouched", about.isVisible)
        assertTrue("headings stay", global.isVisible && other.isVisible)
    }

    @Test
    fun openingAgainShowsThemBack() {
        global.expandOrCollapseForTest(true)
        global.expand()
        assertTrue(apiKeys.isVisible)
        assertTrue(security.isVisible)
    }

    @Test
    fun aRowHiddenForAnotherReasonStaysHidden() {
        security.isVisible = false
        global.expandOrCollapseForTest(true)
        global.expand()
        assertTrue(apiKeys.isVisible)
        assertFalse(security.isVisible)
    }

    @Test
    fun theFoldedStateIsRememberedAndReapplied() {
        global.expandOrCollapseForTest(true)

        // A fresh screen, as after leaving and coming back.
        buildScreenKeepingStoredState()
        global.applyStoredState()
        assertFalse(apiKeys.isVisible)
        assertFalse(security.isVisible)
        assertTrue(about.isVisible)
        other.applyStoredState()
        assertTrue("Other was never folded", about.isVisible)
    }

    @Test
    fun aKeyInsideAFoldedGroupIsFoundSoSearchCanOpenIt() {
        assertTrue(global.containsKey("security"))
        assertFalse(global.containsKey("about"))
    }

    private fun buildScreenKeepingStoredState() {
        screen = PreferenceManager(context).createPreferenceScreen(context)
        global = ThemedPreferenceCategory(context).apply { title = "Global" }
        apiKeys = Preference(context).apply { key = "api_keys"; title = "API Keys" }
        security = Preference(context).apply { key = "security"; title = "Security" }
        other = ThemedPreferenceCategory(context).apply { title = "Other" }
        about = Preference(context).apply { key = "about"; title = "About" }
        listOf(global, apiKeys, security, other, about).forEach(screen::addPreference)
    }
}
