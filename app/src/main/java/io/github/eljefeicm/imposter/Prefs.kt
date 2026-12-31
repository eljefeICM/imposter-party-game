package io.github.eljefeicm.imposter

import android.content.Context
import org.json.JSONArray

/** Remembers the table between launches, and which words have already come up. */
class Prefs(context: Context) {
    private val store = context.getSharedPreferences("imposter", Context.MODE_PRIVATE)

    var names: List<String>
        get() = store.getString("names", null)?.let { json ->
            JSONArray(json).let { array -> List(array.length()) { array.getString(it) } }
        } ?: List(MIN_PLAYERS) { "" }
        set(value) = store.edit().putString("names", JSONArray(value).toString()).apply()

    var imposterCount: Int
        get() = store.getInt("imposters", 1)
        set(value) = store.edit().putInt("imposters", value).apply()

    fun nextSecret(): Secret {
        val used = store.getStringSet("used", emptySet()).orEmpty()
        val secret = pickSecret(used)
        val stillUsed = if (used.size >= SECRETS.size) emptySet() else used
        store.edit().putStringSet("used", stillUsed + secret.word).apply()
        return secret
    }
}
