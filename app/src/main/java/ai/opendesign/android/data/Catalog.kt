package ai.opendesign.android.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * Loads the bundled upstream catalogs (assets/catalog JSON files), extracted
 * verbatim from nexu-io/open-design v0.27.3 design-systems/ + skills/.
 */
object Catalog {
    @Volatile private var designSystemsCache: List<DesignSystemEntry>? = null
    @Volatile private var skillsCache: List<SkillEntry>? = null

    fun designSystems(context: Context): List<DesignSystemEntry> {
        designSystemsCache?.let { return it }
        val text = context.assets.open("catalog/design-systems.json")
            .bufferedReader().use { it.readText() }
        val arr = JSONArray(text)
        val out = ArrayList<DesignSystemEntry>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            val colors = mutableListOf<String>()
            val ca = o.optJSONArray("colors")
            if (ca != null) for (j in 0 until ca.length()) colors += ca.optString(j)
            val tokens = mutableMapOf<String, String>()
            val to = o.optJSONObject("colorTokens")
            if (to != null) {
                val keys = to.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    tokens[k] = to.optString(k)
                }
            }
            out += DesignSystemEntry(
                id = o.optString("id"),
                name = o.optString("name"),
                category = o.optString("category"),
                description = o.optString("description"),
                colors = colors,
                colorTokens = tokens,
                designMd = o.optString("designMd"),
            )
        }
        designSystemsCache = out
        return out
    }

    fun skills(context: Context): List<SkillEntry> {
        skillsCache?.let { return it }
        val text = context.assets.open("catalog/skills.json")
            .bufferedReader().use { it.readText() }
        val arr = JSONArray(text)
        val out = ArrayList<SkillEntry>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            val triggers = mutableListOf<String>()
            val ta = o.optJSONArray("triggers")
            if (ta != null) for (j in 0 until ta.length()) triggers += ta.optString(j)
            out += SkillEntry(
                id = o.optString("id"),
                name = o.optString("name"),
                description = o.optString("description"),
                category = o.optString("category").ifBlank { null },
                mode = o.optString("mode").ifBlank { null },
                body = o.optString("body"),
                triggers = triggers,
                emoji = o.optString("emoji").ifBlank { null },
            )
        }
        skillsCache = out
        return out
    }

    fun designSystem(context: Context, id: String?): DesignSystemEntry? =
        id?.let { wanted -> designSystems(context).firstOrNull { it.id == wanted } }

    fun skill(context: Context, id: String?): SkillEntry? =
        id?.let { wanted -> skills(context).firstOrNull { it.id == wanted } }
}
