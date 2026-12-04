package ml.docilealligator.infinityforreddit.account

import android.content.Context
import android.content.SharedPreferences
import androidx.preference.PreferenceManager
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import ml.docilealligator.infinityforreddit.RedditDataRoomDatabase
import ml.docilealligator.infinityforreddit.commentfilter.CommentFilter
import ml.docilealligator.infinityforreddit.postfilter.PostFilter
import ml.docilealligator.infinityforreddit.postfilter.PostFilterUsage
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * Resetting is the one place the classification is read for its own sake rather than to route a
 * single key, so what matters is that it agrees with it exactly: everything an account owns goes,
 * and nothing else is touched — not the app's own settings and not some third account that happens
 * to share the file.
 */
@RunWith(RobolectricTestRunner::class)
class AccountSettingsTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    private lateinit var defaultPreferences: SharedPreferences
    private lateinit var sortType: SharedPreferences
    private lateinit var nsfwAndSpoiler: SharedPreferences
    private lateinit var bottomAppBar: SharedPreferences
    private lateinit var database: RedditDataRoomDatabase

    @Before
    fun setUp() {
        defaultPreferences = PreferenceManager.getDefaultSharedPreferences(context)
        sortType = file(SharedPreferencesUtils.SORT_TYPE_SHARED_PREFERENCES_FILE)
        nsfwAndSpoiler = file(SharedPreferencesUtils.NSFW_AND_SPOILER_SHARED_PREFERENCES_FILE)
        bottomAppBar = file(SharedPreferencesUtils.BOTTOM_APP_BAR_SHARED_PREFERENCES_FILE)

        for (preferences in listOf(defaultPreferences, sortType, nsfwAndSpoiler, bottomAppBar)) {
            preferences.edit().clear().commit()
        }

        // A real database, not a mock: filters are per-account settings too, so a reset
        // has to be answerable about them.
        database = Room.inMemoryDatabaseBuilder(context, RedditDataRoomDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        database.close()
    }

    private fun postFilter(name: String, accountName: String) = PostFilter().apply {
        this.name = name
        this.username = accountName
    }

    private fun commentFilter(name: String, accountName: String) = CommentFilter().apply {
        this.name = name
        this.username = accountName
    }

    private fun file(name: String): SharedPreferences =
        context.getSharedPreferences(name, Context.MODE_PRIVATE)

    private fun key(accountName: String?, base: String) = AccountScope.key(accountName, base)

    @Test
    fun `a reset takes the account's filters and nobody else's`() {
        database.postFilterDao().insert(postFilter("NSFW", "alice"))
        database.postFilterUsageDao().insert(
            PostFilterUsage("NSFW", "alice", PostFilterUsage.HOME_TYPE, null))
        database.commentFilterDao().insert(commentFilter("Rude", "alice"))
        database.postFilterDao().insert(postFilter("NSFW", "bob"))

        AccountSettings.reset(context, database, "alice")

        assertTrue(database.postFilterDao().getAllPostFilters("alice").isEmpty())
        assertTrue(database.commentFilterDao().getAllCommentFilters("alice").isEmpty())
        assertTrue("the usages cascade off the filter",
            database.postFilterUsageDao().getAllPostFilterUsage("NSFW", "alice").isEmpty())
        assertEquals("a filter of the same name is still another account's", 1,
            database.postFilterDao().getAllPostFilters("bob").size)
    }

    @Test
    fun `a reset takes everything the account owns`() {
        defaultPreferences.edit()
            .putString(key("alice", SharedPreferencesUtils.THEME_KEY), "2")
            .putString(key("alice", SharedPreferencesUtils.LINK_HANDLER_BASE), "4")
            .commit()
        sortType.edit().putString(key("alice", "sort_type_best_post"), "top").commit()
        nsfwAndSpoiler.edit().putBoolean(key("alice", SharedPreferencesUtils.NSFW_BASE), true).commit()
        bottomAppBar.edit()
            .putInt(key("alice", SharedPreferencesUtils.MAIN_ACTIVITY_BOTTOM_APP_BAR_FAB), 9)
            .commit()

        AccountSettings.reset(context, database, "alice")

        assertFalse(defaultPreferences.contains(key("alice", SharedPreferencesUtils.THEME_KEY)))
        assertFalse(defaultPreferences.contains(key("alice", SharedPreferencesUtils.LINK_HANDLER_BASE)))
        assertFalse(sortType.contains(key("alice", "sort_type_best_post")))
        assertFalse(nsfwAndSpoiler.contains(key("alice", SharedPreferencesUtils.NSFW_BASE)))
        assertFalse(bottomAppBar.contains(
            key("alice", SharedPreferencesUtils.MAIN_ACTIVITY_BOTTOM_APP_BAR_FAB)))
    }

    @Test
    fun `a reset leaves every other account and the app's own settings alone`() {
        defaultPreferences.edit()
            .putBoolean(SharedPreferencesUtils.APP_LOCK, true)
            .putString(key("alice", SharedPreferencesUtils.THEME_KEY), "2")
            .putString(key("bob", SharedPreferencesUtils.THEME_KEY), "5")
            .putString(key(null, SharedPreferencesUtils.THEME_KEY), "1")
            .commit()

        AccountSettings.reset(context, database, "alice")

        assertTrue(defaultPreferences.getBoolean(SharedPreferencesUtils.APP_LOCK, false))
        assertEquals("5", defaultPreferences.getString(key("bob", SharedPreferencesUtils.THEME_KEY), null))
        assertEquals("1", defaultPreferences.getString(key(null, SharedPreferencesUtils.THEME_KEY), null))
    }

    @Test
    fun `resetting anonymous does not reach an account whose name it is a prefix of`() {
        defaultPreferences.edit()
            .putString(key(null, SharedPreferencesUtils.THEME_KEY), "1")
            .putString(key("anonymous", SharedPreferencesUtils.THEME_KEY), "5")
            .commit()

        AccountSettings.reset(context, database, Account.ANONYMOUS_ACCOUNT)

        assertFalse(defaultPreferences.contains(key(null, SharedPreferencesUtils.THEME_KEY)))
        assertEquals("a user really called anonymous is a different account",
            "5", defaultPreferences.getString(key("anonymous", SharedPreferencesUtils.THEME_KEY), null))
    }

    @Test
    fun `a reset of everything takes every account's settings and the ones that belong to none`() {
        database.accountDao().insert(Account("alice", null, null, null, null, null, 0, true, false))
        database.postFilterDao().insertAll(listOf(postFilter("alice's", "alice")))
        defaultPreferences.edit()
            .putString(key("alice", SharedPreferencesUtils.THEME_KEY), "2")
            .putString(key(null, SharedPreferencesUtils.THEME_KEY), "1")
            .putString(SharedPreferencesUtils.IMAGE_DOWNLOAD_LOCATION, "content://somewhere")
            .putString(SharedPreferencesUtils.CLIENT_ID_PREF_KEY, "abc")
            .commit()
        sortType.edit().putString(key("alice", "sort_type_best_post"), "top").commit()
        val proxy = file(SharedPreferencesUtils.PROXY_SHARED_PREFERENCES_FILE)
        proxy.edit().putString(SharedPreferencesUtils.PROXY_HOSTNAME, "10.0.0.1").commit()
        val security = file(SharedPreferencesUtils.SECURITY_SHARED_PREFERENCES_FILE)
        security.edit().putBoolean(SharedPreferencesUtils.APP_LOCK, true).commit()

        AccountSettings.resetAll(context, database)

        assertTrue("the default file is empty", defaultPreferences.all.isEmpty())
        assertTrue(sortType.all.isEmpty())
        assertTrue(proxy.all.isEmpty())
        assertTrue(database.postFilterDao().getAllPostFilters("alice").isEmpty())
        assertTrue("the security settings have their own screen",
            security.getBoolean(SharedPreferencesUtils.APP_LOCK, false))
    }
}
