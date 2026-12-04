package ml.docilealligator.infinityforreddit.settings

import android.content.SharedPreferences

/**
 * The settings the user opened from search, most recent first, so that the next search starts with
 * the ones they keep going back to instead of the whole index in file order.
 *
 * A setting is named by [SettingsSearchItem.id], which does not depend on the language the title is
 * shown in, so the history survives a change of language and an update that rewords a title.
 */
object SettingsSearchHistory {

    private const val KEY = "settings_search_history"
    const val MAX = 10

    /** [ids] with [id] moved to the front, and no more than [MAX] kept. */
    @JvmStatic
    fun record(ids: List<String>, id: String): List<String> =
        (listOf(id) + ids.filter { it != id }).take(MAX)

    @JvmStatic
    fun load(preferences: SharedPreferences): List<String> =
        preferences.getString(KEY, null)?.split('\n')?.filter { it.isNotEmpty() } ?: emptyList()

    @JvmStatic
    fun save(preferences: SharedPreferences, ids: List<String>) {
        preferences.edit().putString(KEY, ids.joinToString("\n")).apply()
    }
}
