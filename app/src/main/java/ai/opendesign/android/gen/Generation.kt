package ai.opendesign.android.gen

import android.content.Context
import ai.opendesign.android.data.AppSettings
import ai.opendesign.android.data.ArtifactKind
import ai.opendesign.android.data.ChatMessage
import ai.opendesign.android.data.DesignSystemEntry
import ai.opendesign.android.data.FALLBACK_MAX_TOKENS
import ai.opendesign.android.data.MessageRole
import ai.opendesign.android.data.Project
import ai.opendesign.android.data.SkillEntry
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/**
 * Generation layer ported from upstream (nexu-io/open-design v0.27.3,
 * Apache-2.0):
 *  - prompt assembly: packages/contracts/src/prompts/system.ts
 *    composeSystemPrompt (plain/API streamFormat stack). The prompt text
 *    constants themselves are bundled verbatim in assets/prompts/.
 *  - wire protocols: apps/daemon/src/routes/chat.ts upstream request shapes
 *    (Android has no CORS and no daemon, so it calls the provider directly).
 *  - artifact extraction: apps/web/src/artifacts/parser.ts + recover.ts.
 */

object PromptAssets {
    private val cache = mutableMapOf<String, String>()

    fun load(context: Context, name: String): String =
        cache.getOrPut(name) {
            context.assets.open("prompts/$name").bufferedReader().use { it.readText() }
        }
}

/**
 * composeSystemPrompt — plain (BYOK) stack, load-bearing layers in upstream
 * order: API-mode override → discovery → identity charter → custom
 * instructions → active design system → active skill → semantic file names →
 * project metadata → deck framework → DS visual-direction override →
 * comment-identity directive (always last).
 */
fun composeSystemPrompt(
    context: Context,
    project: Project,
    designSystem: DesignSystemEntry?,
    skill: SkillEntry?,
    customInstructions: String,
): String {
    val parts = StringBuilder()
    fun sep() { parts.append("\n\n---\n\n") }

    // 1. API-mode override (streamFormat === 'plain')
    parts.append(PromptAssets.load(context, "api-mode-override.txt"))
    // 5. Discovery layer
    sep()
    parts.append(PromptAssets.load(context, "discovery.txt"))
    // 6. Identity charter
    sep()
    parts.append("# Identity and workflow charter (background)\n\n")
    parts.append(PromptAssets.load(context, "official-designer.txt"))
    // 9. Custom instructions (user-level)
    if (customInstructions.isNotBlank()) {
        parts.append("\n\n## Custom instructions (user-level)\n\n")
        parts.append(customInstructions.trim())
    }
    // 10. Active design system
    if (designSystem != null) {
        parts.append("\n\n## Active design system — ${designSystem.name}\n\n")
        parts.append(
            "Treat the following DESIGN.md as authoritative for color, typography, " +
                "spacing, and component rules. Do not invent tokens outside this palette. " +
                "When you copy the active skill's seed template, bind these tokens into " +
                "its `:root` block before generating any layout.\n\n",
        )
        parts.append(designSystem.designMd)
    }
    // 11. Active skill
    if (skill != null) {
        parts.append("\n\n## Active skill — ${skill.name}\n\n")
        parts.append("Follow this skill's workflow exactly.\n\n")
        parts.append(skill.body.trim())
    }
    // 12. Semantic file names
    sep()
    parts.append(PromptAssets.load(context, "semantic-file-names.txt"))
    // 14. Project metadata block
    parts.append("\n\n## Project metadata\n")
    parts.append(
        "These are the structured choices the user made (or skipped) when creating " +
            "this project. Treat known fields as authoritative.\n",
    )
    parts.append("- **kind**: ${project.kind.id}\n")
    project.intent?.let { parts.append("- **intent**: $it\n") }
    designSystem?.let { parts.append("- **design system**: ${it.name} (${it.id})\n") }
    skill?.let { parts.append("- **skill**: ${it.name} (${it.id})\n") }
    // 15. Deck framework
    if (project.kind == ArtifactKind.DECK || skill?.mode == "deck") {
        sep()
        parts.append(PromptAssets.load(context, "deck-framework.txt"))
    }
    // 17. DS visual-direction override
    if (designSystem != null) {
        parts.append(PromptAssets.load(context, "ds-visual-direction.txt"))
    }
    // 18. Comment-identity directive — always last
    sep()
    parts.append(PromptAssets.load(context, "comment-identity.txt"))
    return parts.toString()
}

/** Result of artifact extraction from a completed assistant turn. */
data class ExtractedArtifact(
    val identifier: String,
    val title: String,
    val html: String,
    /** Chat text with the artifact block removed (stripArtifact). */
    val chatText: String,
)

private val ARTIFACT_OPEN = Regex(
    """<artifact(?=[\s>])((?:\s+\w+\s*=\s*(?:"[^"]*"|'[^']*'))*)\s*>""",
)
private val ATTR = Regex("""(\w+)\s*=\s*(?:"([^"]*)"|'([^']*)')""")

private fun looksLikeHtmlDocument(s: String): Boolean {
    val t = s.trim().removePrefix("﻿").trim()
    return (t.startsWith("<!doctype html", ignoreCase = true) ||
        t.startsWith("<html", ignoreCase = true)) &&
        t.contains("</html>", ignoreCase = true)
}

/**
 * Artifact extraction ported from parser.ts + recover.ts: take the last
 * complete <artifact> block; fall back to a standalone HTML document, then
 * to a single ```html fence containing a complete document.
 */
fun extractArtifact(response: String): ExtractedArtifact? {
    val matches = ARTIFACT_OPEN.findAll(response).toList()
    for (m in matches.asReversed()) {
        val closeIdx = response.indexOf("</artifact>", m.range.last + 1)
        val body = if (closeIdx >= 0) {
            response.substring(m.range.last + 1, closeIdx)
        } else {
            // flush(): unclosed artifact still emitted with what arrived
            response.substring(m.range.last + 1)
        }.trim()
        if (!looksLikeHtmlDocument(body)) continue
        val attrs = ATTR.findAll(m.groupValues[1]).associate {
            it.groupValues[1] to (it.groupValues[2].ifEmpty { it.groupValues[3] })
        }
        val chat = StringBuilder()
        chat.append(response.substring(0, m.range.first))
        if (closeIdx >= 0) chat.append(response.substring(closeIdx + "</artifact>".length))
        return ExtractedArtifact(
            identifier = attrs["identifier"].orEmpty(),
            title = attrs["title"].orEmpty(),
            html = body,
            chatText = chat.toString().trim(),
        )
    }
    // recoverStandaloneHtmlDocument
    val trimmed = response.trim().removePrefix("﻿").trim()
    if (trimmed.endsWith("</html>", ignoreCase = true) && looksLikeHtmlDocument(trimmed)) {
        val start = listOf(
            trimmed.indexOf("<!doctype", ignoreCase = true),
            trimmed.indexOf("<html", ignoreCase = true),
        ).filter { it >= 0 }.minOrNull() ?: 0
        return ExtractedArtifact("", "", trimmed.substring(start), trimmed.substring(0, start).trim())
    }
    // recoverHtmlDocumentFromMarkdownFence: exactly one ```html fence
    val fences = Regex("""```html\s*\n(.*?)```""", RegexOption.DOT_MATCHES_ALL)
        .findAll(response).toList()
    if (fences.size == 1) {
        val body = fences[0].groupValues[1].trim()
        if (looksLikeHtmlDocument(body)) {
            return ExtractedArtifact(
                "", "", body,
                response.removeRange(fences[0].range).trim(),
            )
        }
    }
    return null
}

/** Streaming view: text before an in-flight artifact + its live content. */
data class StreamingSplit(val head: String, val liveHtml: String?, val liveTitle: String)

fun splitStreamingArtifact(content: String): StreamingSplit {
    val m = ARTIFACT_OPEN.find(content) ?: return StreamingSplit(content, null, "")
    val attrs = ATTR.findAll(m.groupValues[1]).associate {
        it.groupValues[1] to (it.groupValues[2].ifEmpty { it.groupValues[3] })
    }
    val rest = content.substring(m.range.last + 1)
    val closeIdx = rest.indexOf("</artifact>")
    val live = if (closeIdx >= 0) rest.substring(0, closeIdx) else rest
    return StreamingSplit(content.substring(0, m.range.first).trim(), live, attrs["title"].orEmpty())
}

// ---------------------------------------------------------------------------
// Wire protocols (daemon routes/chat.ts upstream shapes, called directly)
// ---------------------------------------------------------------------------

class GenerationException(message: String) : Exception(message)

/** appendVersionedApiPath: inject /v1 unless base path already has a /vN segment. */
fun appendVersionedApiPath(baseUrl: String, path: String): String {
    val base = baseUrl.trim().trimEnd('/')
    val afterScheme = base.substringAfter("://", base)
    val pathPart = afterScheme.substringAfter('/', "")
    val hasVersion = Regex("""(^|/)v\d+""").containsMatchIn(pathPart)
    return if (hasVersion) "$base$path" else "$base/v1$path"
}

private fun openConnection(url: String, headers: Map<String, String>): HttpURLConnection {
    val conn = URL(url).openConnection() as HttpURLConnection
    conn.requestMethod = "POST"
    conn.doOutput = true
    conn.connectTimeout = 30_000
    conn.readTimeout = 300_000
    conn.setRequestProperty("Content-Type", "application/json")
    for ((k, v) in headers) conn.setRequestProperty(k, v)
    return conn
}

private fun postJson(conn: HttpURLConnection, body: JSONObject) {
    conn.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
    val code = conn.responseCode
    if (code !in 200..299) {
        val err = runCatching {
            (conn.errorStream ?: conn.inputStream).bufferedReader().use { it.readText() }
        }.getOrDefault("")
        val msg = runCatching {
            val o = JSONObject(err)
            o.optJSONObject("error")?.optString("message")?.ifBlank { null }
                ?: o.optString("message").ifBlank { null }
        }.getOrNull()
        throw GenerationException(
            "Provider error ($code): ${msg ?: err.take(300).ifBlank { conn.responseMessage }}",
        )
    }
}

private fun historyJson(history: List<ChatMessage>): JSONArray {
    val arr = JSONArray()
    for (m in history) {
        if (m.role == MessageRole.SYSTEM) continue
        arr.put(
            JSONObject()
                .put("role", if (m.role == MessageRole.USER) "user" else "assistant")
                .put("content", m.content),
        )
    }
    return arr
}

private fun readSse(conn: HttpURLConnection, onFrame: (String) -> Boolean) {
    BufferedReader(InputStreamReader(conn.inputStream, Charsets.UTF_8)).use { reader ->
        while (true) {
            val line = reader.readLine() ?: break
            if (!line.startsWith("data:")) continue
            val data = line.removePrefix("data:").trim()
            if (data.isEmpty()) continue
            if (!onFrame(data)) break
        }
    }
}

private val COMPLETION_TOKEN_MODELS = listOf(
    Regex("""^gpt-5([.-]|$)""", RegexOption.IGNORE_CASE),
    Regex("""^o1([.-]|$)""", RegexOption.IGNORE_CASE),
    Regex("""^o3([.-]|$)""", RegexOption.IGNORE_CASE),
    Regex("""^o4([.-]|$)""", RegexOption.IGNORE_CASE),
)

private fun streamOpenAICompatible(
    settings: AppSettings,
    systemPrompt: String,
    history: List<ChatMessage>,
    azure: Boolean,
    onDelta: (String) -> Unit,
) {
    val base = settings.baseUrl.trim().trimEnd('/')
    val url: String
    val includeModel: Boolean
    var query = ""
    if (azure) {
        if (Regex("""/openai/v\d+""").containsMatchIn(base)) {
            url = "$base/chat/completions"
            includeModel = true
            if (settings.apiVersion.isNotBlank()) query = "?api-version=${settings.apiVersion}"
        } else {
            val deployment = URLEncoder.encode(settings.model, "UTF-8")
            url = "$base/openai/deployments/$deployment/chat/completions"
            includeModel = false
            query = "?api-version=${settings.apiVersion.ifBlank { "2024-10-21" }}"
        }
    } else {
        url = appendVersionedApiPath(base, "/chat/completions")
        includeModel = true
    }
    val headers = mutableMapOf<String, String>()
    if (azure) {
        headers["api-key"] = settings.apiKey
    } else {
        if (settings.apiKey.isNotBlank()) headers["Authorization"] = "Bearer ${settings.apiKey}"
        if (base.contains("openrouter.ai")) {
            headers["HTTP-Referer"] = "https://opendesign.dev"
            headers["X-Title"] = "OpenDesign"
        }
        if (settings.protocol == "aihubmix") headers["APP-Code"] = "DMCY9912"
    }
    val messages = JSONArray()
    if (systemPrompt.isNotEmpty()) {
        messages.put(JSONObject().put("role", "system").put("content", systemPrompt))
    }
    val hist = historyJson(history)
    for (i in 0 until hist.length()) messages.put(hist.getJSONObject(i))

    fun attempt(useCompletionTokens: Boolean): Boolean {
        val body = JSONObject()
            .put("messages", messages)
            .put("stream", true)
        if (includeModel) body.put("model", settings.model)
        body.put(
            if (useCompletionTokens) "max_completion_tokens" else "max_tokens",
            FALLBACK_MAX_TOKENS,
        )
        val conn = openConnection(url + query, headers)
        try {
            postJson(conn, body)
        } catch (e: GenerationException) {
            val msg = e.message.orEmpty()
            if (!useCompletionTokens && msg.contains("unsupported parameter") &&
                msg.contains("max_tokens") && msg.contains("max_completion_tokens")
            ) return false
            throw e
        }
        readSse(conn) { data ->
            if (data == "[DONE]") return@readSse false
            val o = runCatching { JSONObject(data) }.getOrNull() ?: return@readSse true
            val err = o.opt("error")
            if (err != null && err != JSONObject.NULL) {
                val msg = if (err is JSONObject) err.optString("message") else err.toString()
                throw GenerationException(
                    (if (azure) "Azure error: " else "Provider error: ") + msg,
                )
            }
            val choice = o.optJSONArray("choices")?.optJSONObject(0)
            val delta = choice?.optJSONObject("delta")?.optString("content")
                ?.ifEmpty { null }
                ?: choice?.optString("text")?.ifEmpty { null }
            if (delta != null) onDelta(delta)
            true
        }
        return true
    }

    val useCompletion = COMPLETION_TOKEN_MODELS.any { it.containsMatchIn(settings.model) }
    if (!attempt(useCompletion)) attempt(true)
}

private fun streamAnthropic(
    settings: AppSettings,
    systemPrompt: String,
    history: List<ChatMessage>,
    onDelta: (String) -> Unit,
) {
    val url = appendVersionedApiPath(settings.baseUrl, "/messages")
    val body = JSONObject()
        .put("model", settings.model)
        .put("max_tokens", FALLBACK_MAX_TOKENS)
        .put("messages", historyJson(history))
        .put("stream", true)
    if (systemPrompt.isNotEmpty()) body.put("system", systemPrompt)
    val conn = openConnection(
        url,
        mapOf(
            "x-api-key" to settings.apiKey,
            "anthropic-version" to "2023-06-01",
        ),
    )
    postJson(conn, body)
    readSse(conn) { data ->
        val o = runCatching { JSONObject(data) }.getOrNull() ?: return@readSse true
        when (o.optString("type")) {
            "content_block_delta" -> {
                val text = o.optJSONObject("delta")?.optString("text").orEmpty()
                if (text.isNotEmpty()) onDelta(text)
                true
            }
            "message_stop" -> false
            "error" -> throw GenerationException(
                o.optJSONObject("error")?.optString("message")?.ifBlank { null }
                    ?: o.optString("message").ifBlank { null }
                    ?: "Anthropic upstream error",
            )
            else -> true
        }
    }
}

private fun streamGoogle(
    settings: AppSettings,
    systemPrompt: String,
    history: List<ChatMessage>,
    onDelta: (String) -> Unit,
) {
    var base = settings.baseUrl.trim().trimEnd('/')
    base = base.replace(Regex("""/v\d+(beta)?$"""), "")
    val model = settings.model.removePrefix("models/")
    val encoded = URLEncoder.encode(model, "UTF-8")
    val url = "$base/v1beta/models/$encoded:streamGenerateContent?alt=sse"
    val contents = JSONArray()
    for (m in history) {
        if (m.role == MessageRole.SYSTEM) continue
        contents.put(
            JSONObject()
                .put("role", if (m.role == MessageRole.ASSISTANT) "model" else "user")
                .put("parts", JSONArray().put(JSONObject().put("text", m.content))),
        )
    }
    val body = JSONObject()
        .put("contents", contents)
        .put(
            "generationConfig",
            JSONObject().put("maxOutputTokens", FALLBACK_MAX_TOKENS),
        )
    if (systemPrompt.isNotEmpty()) {
        body.put(
            "systemInstruction",
            JSONObject().put(
                "parts",
                JSONArray().put(JSONObject().put("text", systemPrompt)),
            ),
        )
    }
    val conn = openConnection(url, mapOf("x-goog-api-key" to settings.apiKey))
    postJson(conn, body)
    readSse(conn) { data ->
        val o = runCatching { JSONObject(data) }.getOrNull() ?: return@readSse true
        val err = o.optJSONObject("error")
        if (err != null) {
            throw GenerationException("Gemini error: ${err.optString("message")}")
        }
        val blockReason = o.optJSONObject("promptFeedback")?.optString("blockReason").orEmpty()
        if (blockReason.isNotEmpty()) {
            throw GenerationException("Gemini blocked the prompt ($blockReason)")
        }
        val candidate = o.optJSONArray("candidates")?.optJSONObject(0)
        val finish = candidate?.optString("finishReason").orEmpty()
        if (finish.isNotEmpty() &&
            finish !in setOf("STOP", "MAX_TOKENS", "FINISH_REASON_UNSPECIFIED")
        ) {
            throw GenerationException("Gemini stopped the response ($finish)")
        }
        val parts = candidate?.optJSONObject("content")?.optJSONArray("parts")
        if (parts != null) {
            val sb = StringBuilder()
            for (i in 0 until parts.length()) {
                sb.append(parts.optJSONObject(i)?.optString("text").orEmpty())
            }
            if (sb.isNotEmpty()) onDelta(sb.toString())
        }
        true
    }
}

private fun streamOllama(
    settings: AppSettings,
    systemPrompt: String,
    history: List<ChatMessage>,
    onDelta: (String) -> Unit,
) {
    var base = settings.baseUrl.trim().trimEnd('/')
    if (base.endsWith("/api")) base = base.removeSuffix("/api")
    val messages = JSONArray()
    if (systemPrompt.isNotEmpty()) {
        messages.put(JSONObject().put("role", "system").put("content", systemPrompt))
    }
    val hist = historyJson(history)
    for (i in 0 until hist.length()) messages.put(hist.getJSONObject(i))
    val body = JSONObject()
        .put("model", settings.model)
        .put("messages", messages)
        .put("stream", true)
        .put("options", JSONObject().put("num_predict", FALLBACK_MAX_TOKENS))
    val headers = if (settings.apiKey.isNotBlank()) {
        mapOf("Authorization" to "Bearer ${settings.apiKey}")
    } else {
        emptyMap()
    }
    val conn = openConnection("$base/api/chat", headers)
    postJson(conn, body)
    BufferedReader(InputStreamReader(conn.inputStream, Charsets.UTF_8)).use { reader ->
        while (true) {
            val line = reader.readLine() ?: break
            if (line.isBlank()) continue
            val o = runCatching { JSONObject(line) }.getOrNull() ?: continue
            val text = o.optJSONObject("message")?.optString("content").orEmpty()
            if (text.isNotEmpty()) onDelta(text)
            if (o.optBoolean("done")) break
        }
    }
}

/**
 * streamMessage dispatch (providers/anthropic.ts): explicit protocol wins.
 * Blocking — call on Dispatchers.IO. Returns the full assistant text.
 */
fun streamMessage(
    settings: AppSettings,
    systemPrompt: String,
    history: List<ChatMessage>,
    requiresApiKey: Boolean,
    onDelta: (String) -> Unit,
): String {
    if (requiresApiKey && settings.apiKey.isBlank()) {
        throw GenerationException("Missing API key — open Settings and paste one in.")
    }
    if (settings.model.isBlank()) {
        throw GenerationException("Missing model — open Settings and choose one.")
    }
    val full = StringBuilder()
    val collect: (String) -> Unit = { delta ->
        full.append(delta)
        onDelta(delta)
    }
    when (settings.protocol) {
        "anthropic" -> streamAnthropic(settings, systemPrompt, history, collect)
        "google" -> streamGoogle(settings, systemPrompt, history, collect)
        "azure" -> streamOpenAICompatible(settings, systemPrompt, history, azure = true, collect)
        "ollama" -> streamOllama(settings, systemPrompt, history, collect)
        "openai", "senseaudio", "aihubmix" ->
            streamOpenAICompatible(settings, systemPrompt, history, azure = false, collect)
        else -> throw GenerationException("Unsupported protocol: ${settings.protocol}")
    }
    return full.toString()
}
