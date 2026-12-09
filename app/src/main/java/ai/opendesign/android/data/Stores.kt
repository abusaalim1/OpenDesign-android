package ai.opendesign.android.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

/**
 * On-device persistence. Upstream keeps projects in the daemon's SQLite;
 * on Android the same project/message/file model is stored as JSON in
 * filesDir (no cloud, keys never leave the device).
 */
class ProjectStore(context: Context) {
    private val dir = File(context.filesDir, "projects").apply { mkdirs() }

    fun list(): List<Project> =
        dir.listFiles { f -> f.extension == "json" }
            ?.mapNotNull { runCatching { fromJson(JSONObject(it.readText())) }.getOrNull() }
            ?.sortedByDescending { it.updatedAt }
            ?: emptyList()

    fun load(id: String): Project? {
        val f = File(dir, "$id.json")
        if (!f.exists()) return null
        return runCatching { fromJson(JSONObject(f.readText())) }.getOrNull()
    }

    fun save(project: Project) {
        File(dir, "${project.id}.json").writeText(toJson(project).toString())
    }

    fun delete(id: String) {
        File(dir, "$id.json").delete()
    }

    fun newProject(
        name: String,
        kind: ArtifactKind,
        designSystemId: String?,
        skillId: String?,
        intent: String? = null,
    ): Project {
        val now = System.currentTimeMillis()
        val project = Project(
            id = UUID.randomUUID().toString(),
            name = name,
            kind = kind,
            designSystemId = designSystemId,
            skillId = skillId,
            intent = intent,
            createdAt = now,
            updatedAt = now,
        )
        save(project)
        return project
    }

    private fun toJson(p: Project): JSONObject {
        val messages = JSONArray()
        for (m in p.messages) {
            messages.put(
                JSONObject()
                    .put("id", m.id)
                    .put("role", m.role.name)
                    .put("content", m.content)
                    .put("createdAt", m.createdAt)
                    .put("artifactHtml", m.artifactHtml ?: JSONObject.NULL),
            )
        }
        val files = JSONObject()
        for ((k, v) in p.files) files.put(k, v)
        return JSONObject()
            .put("id", p.id)
            .put("name", p.name)
            .put("kind", p.kind.id)
            .put("designSystemId", p.designSystemId ?: JSONObject.NULL)
            .put("intent", p.intent ?: JSONObject.NULL)
            .put("skillId", p.skillId ?: JSONObject.NULL)
            .put("createdAt", p.createdAt)
            .put("updatedAt", p.updatedAt)
            .put("messages", messages)
            .put("files", files)
    }

    private fun fromJson(o: JSONObject): Project {
        val messages = mutableListOf<ChatMessage>()
        val ma = o.optJSONArray("messages")
        if (ma != null) {
            for (i in 0 until ma.length()) {
                val m = ma.getJSONObject(i)
                messages += ChatMessage(
                    id = m.optString("id"),
                    role = runCatching { MessageRole.valueOf(m.optString("role")) }
                        .getOrDefault(MessageRole.ASSISTANT),
                    content = m.optString("content"),
                    createdAt = m.optLong("createdAt"),
                    artifactHtml = m.optString("artifactHtml").ifBlank { null },
                )
            }
        }
        val files = mutableMapOf<String, String>()
        val fo = o.optJSONObject("files")
        if (fo != null) {
            val keys = fo.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                files[k] = fo.optString(k)
            }
        }
        return Project(
            id = o.optString("id"),
            name = o.optString("name"),
            kind = ArtifactKind.fromId(o.optString("kind")),
            designSystemId = o.optString("designSystemId").ifBlank { null },
            intent = o.optString("intent").ifBlank { null },
            skillId = o.optString("skillId").ifBlank { null },
            createdAt = o.optLong("createdAt"),
            updatedAt = o.optLong("updatedAt"),
            messages = messages,
            files = files,
        )
    }
}

class SettingsStore(context: Context) {
    private val prefs = context.getSharedPreferences("opendesign-settings", Context.MODE_PRIVATE)

    fun load(): AppSettings = AppSettings(
        protocol = prefs.getString("protocol", "anthropic") ?: "anthropic",
        apiKey = prefs.getString("apiKey", "") ?: "",
        model = prefs.getString("model", "claude-sonnet-4-5") ?: "claude-sonnet-4-5",
        baseUrl = prefs.getString("baseUrl", "https://api.anthropic.com") ?: "https://api.anthropic.com",
        apiVersion = prefs.getString("apiVersion", "") ?: "",
        providerLabel = prefs.getString("providerLabel", "Anthropic (Claude)") ?: "Anthropic (Claude)",
        defaultDesignSystemId = prefs.getString("defaultDesignSystemId", null),
        defaultSkillId = prefs.getString("defaultSkillId", null),
        customInstructions = prefs.getString("customInstructions", "") ?: "",
    )

    fun save(settings: AppSettings) {
        prefs.edit()
            .putString("protocol", settings.protocol)
            .putString("apiKey", settings.apiKey)
            .putString("model", settings.model)
            .putString("baseUrl", settings.baseUrl)
            .putString("apiVersion", settings.apiVersion)
            .putString("providerLabel", settings.providerLabel)
            .putString("defaultDesignSystemId", settings.defaultDesignSystemId)
            .putString("defaultSkillId", settings.defaultSkillId)
            .putString("customInstructions", settings.customInstructions)
            .apply()
    }
}
