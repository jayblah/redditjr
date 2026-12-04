package ml.docilealligator.infinityforreddit.account

import android.annotation.SuppressLint
import android.content.Context
import android.content.SharedPreferences
import androidx.preference.PreferenceManager
import ml.docilealligator.infinityforreddit.RedditDataRoomDatabase
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils

/**
 * One account's stored settings, moved or removed wholesale.
 *
 * Backs Reset all settings, which puts an account back where a newly added account starts. It is
 * exact because [AccountScopedKeys] already answers, for every key, whether it belongs to an account.
 *
 * Like [AccountSettingsMigration] this opens the preference files itself rather than taking them
 * injected: the injected ones are [AccountScopedSharedPreferences], which show only the current
 * account's view of a file, and the reset has to reach every account's keys.
 *
 * Everything writes with `commit()`: the reset is followed immediately by an app restart, and
 * `apply()` only promises the write eventually reaches disk — the process is gone before then.
 */
object AccountSettings {

    /**
     * A preferences file that per-account keys can be in, and which of its keys those are.
     *
     * Every namespaced key is per-account in all of them but the default file, which mixes both and
     * so carries a base list.
     */
    private class ScopedFile(
        val name: String,
        val holdsBase: (String) -> Boolean = { true },
    )

    /**
     * The default file's per-account bases: the ones [AccountScopedKeys] routes, plus the link
     * handler and browser pickers, which build their own [AccountScope] keys. Those three are
     * deliberately absent from [AccountScopedKeys] — listing them there would scope them twice —
     * so this is the one place that has to name them.
     */
    private val DEFAULT_FILE_BASES: Set<String> =
        AccountScopedKeys.scopedDefaultKeys() + setOf(
            SharedPreferencesUtils.LINK_HANDLER_BASE,
            SharedPreferencesUtils.EPHEMERAL_CUSTOM_TAB_PACKAGE_BASE,
            SharedPreferencesUtils.SPECIFIC_BROWSER_PACKAGE_BASE,
        )

    /**
     * Every file a per-account key can be in: the six the façade routes, the four that scope their
     * own keys, and the default file.
     */
    private val SCOPED_FILES: List<ScopedFile> = listOf(
        ScopedFile(AccountScopedKeys.DEFAULT_PREFERENCES) { it in DEFAULT_FILE_BASES },
        ScopedFile(SharedPreferencesUtils.POST_LAYOUT_SHARED_PREFERENCES_FILE),
        ScopedFile(SharedPreferencesUtils.BOTTOM_APP_BAR_SHARED_PREFERENCES_FILE),
        ScopedFile(SharedPreferencesUtils.SORT_TYPE_SHARED_PREFERENCES_FILE),
        ScopedFile(SharedPreferencesUtils.NAVIGATION_DRAWER_SHARED_PREFERENCES_FILE),
        ScopedFile(SharedPreferencesUtils.POST_DETAILS_SHARED_PREFERENCES_FILE),
        ScopedFile(SharedPreferencesUtils.NSFW_AND_SPOILER_SHARED_PREFERENCES_FILE),
        ScopedFile(SharedPreferencesUtils.POST_HISTORY_SHARED_PREFERENCES_FILE),
        ScopedFile(SharedPreferencesUtils.USER_TAGS_SHARED_PREFERENCES_FILE),
    )

    /**
     * Removes every setting [accountName] owns, which leaves it reading the code
     * defaults — the state an account added after the migration starts in.
     *
     * Blocking. Call it off the main thread.
     */
    @JvmStatic
    fun reset(
        context: Context,
        redditDataRoomDatabase: RedditDataRoomDatabase,
        accountName: String?,
    ) {
        // The usages and the blocked-subreddit rows cascade off the filters.
        val account = accountName ?: Account.ANONYMOUS_ACCOUNT
        redditDataRoomDatabase.runInTransaction {
            redditDataRoomDatabase.postFilterDao().deleteAllPostFilters(account)
            redditDataRoomDatabase.commentFilterDao().deleteAllCommentFilters(account)
        }

        for (file in SCOPED_FILES) {
            removeAccountKeys(context, file, accountName)
        }
    }

    /**
     * Every setting the app has, which is what "Reset all settings" means: [reset] for anonymous and
     * for each account the database holds, then what belongs to no account -- the default file as a
     * whole, global keys and API keys included, and the proxy.
     *
     * Left alone on purpose: the security settings, which are changed on a screen that asks for the
     * device lock; and the caches and where each feed was scrolled to, which are state rather than settings.
     *
     * Blocking. Call it off the main thread.
     */
    @SuppressLint("ApplySharedPref")
    @JvmStatic
    fun resetAll(context: Context, redditDataRoomDatabase: RedditDataRoomDatabase) {
        reset(context, redditDataRoomDatabase, Account.ANONYMOUS_ACCOUNT)
        for (account in redditDataRoomDatabase.accountDao().getAllAccounts()) {
            reset(context, redditDataRoomDatabase, account.accountName)
        }
        open(context, AccountScopedKeys.DEFAULT_PREFERENCES).edit().clear().commit()
        open(context, SharedPreferencesUtils.PROXY_SHARED_PREFERENCES_FILE).edit().clear().commit()
    }

    /** Takes [accountName]'s keys out of one file, leaving every other account's in place. */
    @SuppressLint("ApplySharedPref")
    private fun removeAccountKeys(context: Context, file: ScopedFile, accountName: String?) {
        val namespace = AccountScope.namespace(accountName)
        val preferences = open(context, file.name)
        val editor = preferences.edit()
        var changed = false

        for (key in preferences.all.keys) {
            if (belongsTo(namespace, key, file)) {
                editor.remove(key)
                changed = true
            }
        }

        if (changed) {
            editor.commit()
        }
    }

    /** Whether [key] is one of [namespace]'s, and one this file counts as belonging to an account. */
    private fun belongsTo(namespace: String, key: String, file: ScopedFile): Boolean {
        if (AccountScope.namespaceOf(key) != namespace) {
            return false
        }
        val base = AccountScope.baseOf(key) ?: return false
        return file.holdsBase(base)
    }

    /**
     * Opens a file by name, except the default one: [AccountScopedKeys.DEFAULT_PREFERENCES] is an
     * identifier, and the file `PreferenceManager` uses is not the one
     * [SharedPreferencesUtils.DEFAULT_PREFERENCES_FILE] names.
     */
    private fun open(context: Context, fileName: String): SharedPreferences =
        if (fileName == AccountScopedKeys.DEFAULT_PREFERENCES) {
            PreferenceManager.getDefaultSharedPreferences(context)
        } else {
            context.getSharedPreferences(fileName, Context.MODE_PRIVATE)
        }
}
