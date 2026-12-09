package ai.opendesign.android.data

/**
 * Data model ported from upstream (nexu-io/open-design v0.27.3, Apache-2.0):
 * packages/contracts/src/api/projects.ts + registry.ts, apps/web/src/types.ts.
 * Field names follow upstream.
 */

data class DesignSystemEntry(
    val id: String,
    val name: String,
    val category: String,
    val description: String,
    val colors: List<String>,
    val colorTokens: Map<String, String>,
    val designMd: String,
)

data class SkillEntry(
    val id: String,
    val name: String,
    val description: String,
    val category: String?,
    val mode: String?,
    val body: String,
    val triggers: List<String>,
    val emoji: String?,
)

/**
 * ProjectKind from contracts/api/projects.ts:
 * 'prototype' | 'deck' | 'template' | 'other' | 'brand' | 'image' | 'video' | 'audio'.
 * (There are no website/mobile-app/dashboard kinds upstream — those are
 * prototype projects with platform metadata.)
 */
enum class ArtifactKind(val id: String, val label: String) {
    PROTOTYPE("prototype", "Prototype"),
    DECK("deck", "Slide deck"),
    TEMPLATE("template", "From template"),
    OTHER("other", "Other"),
    BRAND("brand", "Create Design System"),
    IMAGE("image", "Image"),
    VIDEO("video", "Video"),
    AUDIO("audio", "Audio");

    companion object {
        fun fromId(id: String?): ArtifactKind = entries.firstOrNull { it.id == id } ?: PROTOTYPE
    }
}

/**
 * Home composer artifact-type pills (apps/web HomeView chip catalog).
 * [kind] is the ProjectKind the pill creates; [intent] mirrors
 * ProjectMetadata.intent where upstream sets one.
 */
data class ComposerPill(
    val id: String,
    val label: String,
    val description: String,
    val kind: ArtifactKind,
    val intent: String? = null,
    val seedPrompt: String? = null,
)

val COMPOSER_PILLS: List<ComposerPill> = listOf(
    ComposerPill("prototype", "Prototype", "Interactive app mockups", ArtifactKind.PROTOTYPE),
    ComposerPill("motion-design", "Motion design", "Animated stories, typography and product films", ArtifactKind.VIDEO, intent = "motion-design"),
    ComposerPill("deck", "Slide deck", "Presentations & pitch decks", ArtifactKind.DECK),
    ComposerPill("image", "Image", "Posters, graphics & art", ArtifactKind.IMAGE),
    ComposerPill("document", "Document", "Resumes, reports & PDFs", ArtifactKind.OTHER, intent = "document"),
    ComposerPill("hyperframes", "HyperFrames", "Motion graphics & loops", ArtifactKind.VIDEO, intent = "hyperframes"),
    ComposerPill("web-clone", "Website clone", "Source-first site reproduction", ArtifactKind.PROTOTYPE, intent = "web-clone", seedPrompt = "Website URL to clone: "),
    ComposerPill("video", "Video", "Clips, reels & promos", ArtifactKind.VIDEO),
    ComposerPill("audio", "Audio", "Voiceovers, music & SFX", ArtifactKind.AUDIO),
    ComposerPill("live-artifact", "Live artifact", "Data-backed live dashboards", ArtifactKind.PROTOTYPE, intent = "live-artifact"),
    ComposerPill("webgl", "WebGL", "Shaders, 3D & generative GPU visuals", ArtifactKind.PROTOTYPE, intent = "webgl-experience"),
)

/** Pills shown inline on Home; the rest live under "More". */
val COMPOSER_PILLS_INLINE: List<ComposerPill> = COMPOSER_PILLS.take(3)
val COMPOSER_PILLS_MORE: List<ComposerPill> = COMPOSER_PILLS.drop(3)

enum class MessageRole { USER, ASSISTANT, SYSTEM }

data class ChatMessage(
    val id: String,
    val role: MessageRole,
    val content: String,
    val createdAt: Long,
    /** Generated artifact HTML attached to an assistant message, if any. */
    val artifactHtml: String? = null,
)

data class Project(
    val id: String,
    val name: String,
    val kind: ArtifactKind,
    val designSystemId: String?,
    val skillId: String?,
    val createdAt: Long,
    val updatedAt: Long,
    val messages: List<ChatMessage> = emptyList(),
    /** Current artifact files: file name -> content (index.html, DESIGN.md, …). */
    val files: Map<String, String> = emptyMap(),
    /** ProjectMetadata.intent (live-artifact, web-clone, document, …). */
    val intent: String? = null,
)

/**
 * BYOK config — mirrors upstream AppConfig projection (state/config.ts):
 * active protocol + key/baseUrl/model. Default = DEFAULT_CONFIG upstream
 * (anthropic, https://api.anthropic.com, claude-sonnet-4-5).
 */
data class AppSettings(
    val protocol: String = "anthropic",
    val apiKey: String = "",
    val model: String = "claude-sonnet-4-5",
    val baseUrl: String = "https://api.anthropic.com",
    val apiVersion: String = "",
    val providerLabel: String = "Anthropic (Claude)",
    val defaultDesignSystemId: String? = null,
    val defaultSkillId: String? = null,
    val customInstructions: String = "",
)
