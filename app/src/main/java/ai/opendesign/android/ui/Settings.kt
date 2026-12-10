package ai.opendesign.android.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ai.opendesign.android.data.Catalog
import ai.opendesign.android.data.KNOWN_PROVIDERS
import ai.opendesign.android.data.PROTOCOL_TABS
import ai.opendesign.android.ui.theme.AlbertSans
import ai.opendesign.android.ui.theme.JiduMono
import ai.opendesign.android.ui.theme.LocalOdTokens
import ai.opendesign.android.ui.theme.OdRadius

/**
 * Settings page (desktop SettingsDialog page presentation): 272px nav
 * sidebar + white content card (radius 12, 1px #ededed, padding 32/24/24).
 * Phone adaptation: nav list → section page, same rows and card.
 */
private data class SettingsSection(
    val id: String,
    val title: String,
    val subtitle: String,
    val glyph: String,
)

private val SECTIONS = listOf(
    SettingsSection("execution", "Models & providers", "Choose Local CLI or BYOK.", OdGlyph.SLIDERS),
    SettingsSection(
        "general",
        "General",
        "Language, appearance, notifications, project locations, privacy, and app details.",
        OdGlyph.SETTINGS,
    ),
    SettingsSection("labs", "Open Design Labs", "Try capabilities before they ship.", OdGlyph.SPARKLING),
    SettingsSection("instructions", "Instructions & rules", "Fixed behavior the assistant should follow", OdGlyph.EDIT),
    SettingsSection("memory", "Memory", "Saved facts and context for future chats", OdGlyph.BRAIN),
    SettingsSection("media", "Media providers", "Connect providers for image, video, audio, and search.", OdGlyph.IMAGE),
    SettingsSection("integrations", "OpenDesign MCP", "Expose OpenDesign as an MCP server for your coding agent.", OdGlyph.PUZZLE),
    SettingsSection("privacy", "Privacy", "What data is shared with the OpenDesign team", OdGlyph.EYE),
    SettingsSection("about", "About", "Version and runtime details", OdGlyph.SETTINGS),
    SettingsSection("workspace", "Workspace", "Members, billing, and team spaces", OdGlyph.TEAM),
    SettingsSection(
        "composio",
        "Connectors",
        "Local and future data sources that can power live artifacts.",
        OdGlyph.PLUG,
    ),
    SettingsSection(
        "orbit",
        "Orbit",
        "Collect connector activity on a schedule and publish the result as a refreshable live artifact.",
        OdGlyph.PLANET,
    ),
    SettingsSection("routines", "Automations", "Scheduled automations that run unattended.", OdGlyph.REPEAT),
    SettingsSection("mcpClient", "External MCP", "Add MCP tools from external services (Higgsfield, GitHub, …).", OdGlyph.PLUG),
    SettingsSection(
        "designSystems",
        "Design Systems",
        "Manage which design systems appear in the home gallery",
        OdGlyph.PALETTE,
    ),
)

@Composable
fun SettingsScreen(state: AppState) {
    val wide = LocalConfiguration.current.screenWidthDp >= 760
    var openSection by remember { mutableStateOf(if (wide) "execution" else null as String?) }

    if (wide) {
        Row(Modifier.fillMaxSize()) {
            SettingsNav(
                state = state,
                openSection = openSection,
                onOpen = { openSection = it },
                modifier = Modifier.width(272.dp).fillMaxHeight(),
            )
            SettingsContentCard(state, openSection ?: "execution", Modifier.weight(1f).fillMaxHeight())
        }
    } else if (openSection == null) {
        SettingsNav(
            state = state,
            openSection = null,
            onOpen = { openSection = it },
            modifier = Modifier.fillMaxSize(),
        )
    } else {
        Column(Modifier.fillMaxSize()) {
            SettingsBackRow("Settings") { openSection = null }
            SettingsContentCard(state, openSection!!, Modifier.weight(1f).fillMaxWidth())
        }
    }
}

@Composable
private fun SettingsNav(
    state: AppState,
    openSection: String?,
    onOpen: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val t = LocalOdTokens.current
    Column(
        modifier
            .verticalScroll(rememberScrollState())
            .padding(start = 10.dp, end = 0.dp, top = 12.dp, bottom = 18.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Row(
            Modifier
                .clip(RoundedCornerShape(OdRadius.large))
                .clickable { state.go(Destination.HOME) }
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OdIcon(OdGlyph.ARROW_LEFT, contentDescription = null, tint = t.textMuted, size = 15.dp)
            Text(
                "Back to home",
                color = t.textMuted,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                fontFamily = AlbertSans,
            )
        }
        Spacer(Modifier.height(12.dp))
        SECTIONS.forEach { section ->
            val selected = openSection == section.id
            val ink = if (selected) t.accent else Color(0xFFA0A0A0)
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(OdRadius.large))
                    .background(if (selected) t.bgSubtle else Color.Transparent)
                    .clickable { onOpen(section.id) }
                    .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OdIcon(section.glyph, contentDescription = null, tint = ink, size = 18.dp)
                Text(
                    section.title,
                    color = ink,
                    fontSize = 13.sp,
                    lineHeight = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = AlbertSans,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun SettingsBackRow(label: String, onBack: () -> Unit) {
    val t = LocalOdTokens.current
    Row(
        Modifier
            .padding(start = 10.dp, top = 12.dp)
            .clip(RoundedCornerShape(OdRadius.large))
            .clickable { onBack() }
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        OdIcon(OdGlyph.ARROW_LEFT, contentDescription = "Back", tint = t.textMuted, size = 15.dp)
        Text(
            label,
            color = t.textMuted,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            fontFamily = AlbertSans,
        )
    }
}

@Composable
private fun SettingsContentCard(state: AppState, sectionId: String, modifier: Modifier = Modifier) {
    val t = LocalOdTokens.current
    val section = SECTIONS.first { it.id == sectionId }
    Column(
        modifier
            .padding(horizontal = 12.dp, vertical = 12.dp)
            .clip(RoundedCornerShape(OdRadius.xlarge))
            .background(t.bg)
            .border(1.dp, t.borderSoft, RoundedCornerShape(OdRadius.xlarge))
            .verticalScroll(rememberScrollState())
            .padding(start = 24.dp, end = 24.dp, top = 32.dp, bottom = 24.dp),
    ) {
        Text(
            section.title,
            color = t.text,
            fontSize = 20.sp,
            lineHeight = 25.sp,
            letterSpacing = (-0.3).sp,
            fontWeight = FontWeight.SemiBold,
            fontFamily = AlbertSans,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            section.subtitle,
            color = t.textMuted,
            fontSize = 13.sp,
            lineHeight = 20.sp,
            fontWeight = FontWeight.Medium,
            fontFamily = AlbertSans,
        )
        Spacer(Modifier.height(18.dp))
        when (section.id) {
            "execution" -> ModelsProvidersSection(state)
            "instructions" -> InstructionsSection(state)
            "designSystems" -> DesignSystemsSettingsSection(state)
            "general" -> GeneralSection()
            "privacy" -> PrivacySection()
            "about" -> AboutSection()
            else -> UnavailableSection(section)
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun UnavailableSection(section: SettingsSection) {
    val t = LocalOdTokens.current
    SettingsBlock(section.title, section.subtitle) {
        Text(
            when (section.id) {
                "workspace" -> "Team workspaces, members and billing need the OpenDesign cloud service and are not available in the Android port."
                "integrations", "mcpClient" -> "MCP servers run on a desktop machine. They cannot run inside the Android app."
                "orbit", "routines" -> "Scheduled runs need the desktop daemon. They cannot run inside the Android app."
                "media" -> "Media generation providers are configured on desktop. In the Android port, image/video/audio briefs generate an HTML artifact with your BYOK model."
                "composio" -> "Connectors need the desktop daemon and are not available in the Android port."
                "memory" -> "Personal memory is extracted by the desktop daemon. Use Instructions & rules for fixed behavior on Android."
                "labs" -> "No lab capabilities are enabled in this build."
                else -> "Not available in the Android port."
            },
            color = t.textMuted,
            fontSize = 13.sp,
            lineHeight = 19.sp,
            fontFamily = AlbertSans,
            fontWeight = FontWeight.Medium,
        )
    }
}

@Composable
private fun GeneralSection() {
    val t = LocalOdTokens.current
    // Language block (General select: 48px, radius 8, #f0f0f0 fill).
    Text(
        "Language",
        color = t.textStrong,
        fontSize = 16.sp,
        fontWeight = FontWeight.SemiBold,
        fontFamily = AlbertSans,
    )
    Spacer(Modifier.height(12.dp))
    Row(
        Modifier
            .height(48.dp)
            .clip(RoundedCornerShape(OdRadius.large))
            .background(Color(0xFFF0F0F0))
            .padding(start = 16.dp, end = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        Text(
            "English · en",
            color = t.text,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            fontFamily = AlbertSans,
        )
        OdIcon(OdGlyph.CHEVRON_DOWN, contentDescription = null, tint = t.textMuted, size = 14.dp)
    }
    Spacer(Modifier.height(24.dp))
    Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0xFFE5E5E5)))
    Spacer(Modifier.height(24.dp))

    Text(
        "Appearance",
        color = t.textStrong,
        fontSize = 16.sp,
        fontWeight = FontWeight.SemiBold,
        fontFamily = AlbertSans,
    )
    Spacer(Modifier.height(6.dp))
    Text(
        "The app ships light-only, matching upstream.",
        color = t.textMuted,
        fontSize = 13.sp,
        fontWeight = FontWeight.Medium,
        fontFamily = AlbertSans,
    )
    Spacer(Modifier.height(12.dp))
    Row(
        Modifier
            .height(36.dp)
            .clip(RoundedCornerShape(OdRadius.pill))
            .background(t.bgSubtle)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        Box(
            Modifier
                .size(8.dp)
                .clip(RoundedCornerShape(OdRadius.pill))
                .background(t.green),
        )
        Text(
            "Light",
            color = t.textStrong,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            fontFamily = AlbertSans,
        )
    }
    Spacer(Modifier.height(24.dp))
    Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0xFFE5E5E5)))
    Spacer(Modifier.height(24.dp))

    Text(
        "Project locations",
        color = t.textStrong,
        fontSize = 16.sp,
        fontWeight = FontWeight.SemiBold,
        fontFamily = AlbertSans,
    )
    Spacer(Modifier.height(6.dp))
    Text(
        "Workspace storage roots",
        color = t.textMuted,
        fontSize = 13.sp,
        fontWeight = FontWeight.Medium,
        fontFamily = AlbertSans,
    )
    Spacer(Modifier.height(12.dp))
    Row(
        Modifier.fillMaxWidth().padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                "On this device",
                color = t.textStrong,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                fontFamily = AlbertSans,
            )
            Text(
                "App private storage",
                color = t.textMuted,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                fontFamily = JiduMono,
            )
        }
        Box(
            Modifier
                .clip(RoundedCornerShape(OdRadius.pill))
                .background(t.bgSubtle)
                .border(1.dp, t.accent, RoundedCornerShape(OdRadius.pill))
                .padding(horizontal = 10.dp, vertical = 4.dp),
        ) {
            Text(
                "default location",
                color = t.accent,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                fontFamily = AlbertSans,
            )
        }
    }
}

@Composable
private fun PrivacySection() {
    val t = LocalOdTokens.current
    SettingsBlock("Privacy", "What data is shared with the OpenDesign team") {
        Text(
            "Your projects, design systems and API key stay on this device. " +
                "Generation requests go directly from the app to the provider you configured " +
                "in Models & providers — there is no OpenDesign server in between. " +
                "Nothing is shared with the OpenDesign team.",
            color = t.textMuted,
            fontSize = 13.sp,
            lineHeight = 19.sp,
            fontFamily = AlbertSans,
            fontWeight = FontWeight.Medium,
        )
    }
}

@Composable
private fun AboutSection() {
    val t = LocalOdTokens.current
    SettingsBlock("About", "Version and runtime details") {
        val rows = listOf(
            "App" to "OpenDesign for Android",
            "Version" to "0.27.3-android.4",
            "Upstream" to "nexu-io/open-design v0.27.3 (Apache-2.0)",
            "Package" to "ai.opendesign.android",
            "Execution" to "BYOK (desktop coding-agent CLIs cannot run on Android)",
        )
        rows.forEach { (key, value) ->
            Row(Modifier.fillMaxWidth().padding(vertical = 7.dp)) {
                Text(
                    key,
                    color = t.textMuted,
                    fontSize = 13.sp,
                    fontFamily = AlbertSans,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.width(110.dp),
                )
                Text(
                    value,
                    color = t.textStrong,
                    fontSize = 13.sp,
                    fontFamily = AlbertSans,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun InstructionsSection(state: AppState) {
    var text by remember { mutableStateOf(state.settings.customInstructions) }
    SettingsBlock("Custom instructions", "Fixed behavior the assistant should follow in every project.") {
        OdTextArea(
            value = text,
            onValueChange = { text = it },
            placeholder = "e.g. Always use metric units. Prefer warm palettes.",
            minLines = 5,
        )
        Spacer(Modifier.height(12.dp))
        OdPrimaryButton("Save", onClick = {
            state.saveSettings(state.settings.copy(customInstructions = text))
        })
    }
}

@Composable
private fun DesignSystemsSettingsSection(state: AppState) {
    val context = LocalContext.current
    val t = LocalOdTokens.current
    val systems = remember { Catalog.designSystems(context) }
    var pickerOpen by remember { mutableStateOf(false) }
    val current = systems.firstOrNull { it.id == state.settings.defaultDesignSystemId }
    SettingsBlock("Chat default", "Design system applied to new chats.") {
        Text(
            current?.name ?: "No design system — Auto",
            color = t.textStrong,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            fontFamily = AlbertSans,
        )
        Spacer(Modifier.height(12.dp))
        OdGhostButton("Choose design system", onClick = { pickerOpen = true })
    }
    if (pickerOpen) {
        DesignSystemPickerDialog(
            state = state,
            selectedId = state.settings.defaultDesignSystemId,
            onPick = {
                state.saveSettings(state.settings.copy(defaultDesignSystemId = it))
                pickerOpen = false
            },
            onDismiss = { pickerOpen = false },
        )
    }
}

// ---------------------------------------------------------------------------
// Models & providers (BYOK) — seg control, provider chips, BYOK card.
// ---------------------------------------------------------------------------

@Composable
private fun ModelsProvidersSection(state: AppState) {
    val t = LocalOdTokens.current
    val settings = state.settings
    var providerMenuOpen by remember { mutableStateOf(false) }
    var modelMenuOpen by remember { mutableStateOf(false) }
    var localCliNote by remember { mutableStateOf(false) }
    var testStatus by remember { mutableStateOf<String?>(null) }

    val tab = PROTOCOL_TABS.firstOrNull { it.id == settings.protocol }
    val provider = KNOWN_PROVIDERS.firstOrNull { it.label == settings.providerLabel }
    val requiresKey = provider?.requiresApiKey ?: true

    // Mode seg control: Local CLI | API providers.
    Row(
        Modifier
            .fillMaxWidth()
            .height(42.dp)
            .clip(RoundedCornerShape(OdRadius.pill))
            .background(t.bgSubtle)
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Box(
            Modifier
                .weight(1f)
                .fillMaxHeight()
                .clip(RoundedCornerShape(OdRadius.pill))
                .clickable { localCliNote = true },
            contentAlignment = Alignment.Center,
        ) {
            Text(
                "Local CLI",
                color = t.textSoft,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                fontFamily = AlbertSans,
            )
        }
        Box(
            Modifier
                .weight(1f)
                .fillMaxHeight()
                .shadow(1.dp, RoundedCornerShape(OdRadius.pill))
                .clip(RoundedCornerShape(OdRadius.pill))
                .background(if (settings.apiKey.isNotBlank() || !requiresKey) Color(0xFFF5FFEE) else t.bgPanel)
                .clickable { localCliNote = false },
            contentAlignment = Alignment.Center,
        ) {
            Text(
                "API providers",
                color = if (settings.apiKey.isNotBlank() || !requiresKey) Color(0xFF06914B) else t.text,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                fontFamily = AlbertSans,
            )
        }
    }
    if (localCliNote) {
        Spacer(Modifier.height(12.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(OdRadius.medium))
                .background(Color(0xFFF7F7F7))
                .border(1.dp, t.borderSoft, RoundedCornerShape(OdRadius.medium))
                .padding(horizontal = 10.dp, vertical = 7.dp),
        ) {
            Text(
                "Desktop coding-agent CLIs cannot run inside an Android app. " +
                    "Generation uses your own API key (BYOK), called directly from this device.",
                color = t.textStrong,
                fontSize = 12.sp,
                lineHeight = 17.sp,
                fontFamily = AlbertSans,
                fontWeight = FontWeight.Medium,
            )
        }
    }
    Spacer(Modifier.height(18.dp))

    // Provider chips (33 presets; protocol follows the chip).
    FlowRow(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        KNOWN_PROVIDERS.forEach { preset ->
            val selected = settings.providerLabel == preset.label
            Box(
                Modifier
                    .then(
                        if (selected) {
                            Modifier.shadow(2.dp, RoundedCornerShape(OdRadius.pill))
                        } else {
                            Modifier
                        },
                    )
                    .clip(RoundedCornerShape(OdRadius.pill))
                    .background(if (selected) t.accent else Color.Transparent)
                    .border(
                        1.dp,
                        if (selected) Color(0xFF323232) else t.border,
                        RoundedCornerShape(OdRadius.pill),
                    )
                    .clickable {
                        testStatus = null
                        state.saveSettings(
                            settings.copy(
                                protocol = preset.protocol,
                                providerLabel = preset.label,
                                baseUrl = preset.baseUrl,
                                model = preset.preferredModels.firstOrNull() ?: settings.model,
                            ),
                        )
                    }
                    .padding(horizontal = 12.dp, vertical = 4.dp),
            ) {
                Text(
                    preset.label,
                    color = if (selected) Color.White else t.textMuted,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = AlbertSans,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
    }
    Spacer(Modifier.height(18.dp))

    // BYOK card.
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(OdRadius.medium))
            .background(t.bgPanel)
            .padding(16.dp),
    ) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f),
            ) {
                Text(
                    when (settings.protocol) {
                        "anthropic" -> "Anthropic API"
                        "openai" -> "OpenAI API"
                        "azure" -> "Azure OpenAI"
                        "google" -> "Google Gemini"
                        "ollama" -> "Ollama Cloud API"
                        "senseaudio" -> "SenseAudio API"
                        "aihubmix" -> "AIHubMix API"
                        else -> tab?.label ?: "API provider"
                    },
                    color = t.textStrong,
                    fontSize = 13.sp,
                    letterSpacing = 0.13.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = AlbertSans,
                )
                OdIcon(OdGlyph.INFO, contentDescription = null, tint = t.textMuted, size = 13.dp)
            }
            if (testStatus != null) {
                Text(
                    testStatus!!,
                    color = if (testStatus!!.startsWith("Ready")) t.green else t.red,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    fontFamily = AlbertSans,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(12.dp))
            }
            Box(
                Modifier
                    .height(32.dp)
                    .clip(RoundedCornerShape(OdRadius.pill))
                    .background(t.accent)
                    .clickable {
                        testStatus = when {
                            requiresKey && settings.apiKey.isBlank() -> "API key required"
                            settings.model.isBlank() -> "Model required"
                            settings.protocol != "aihubmix" && settings.baseUrl.isBlank() ->
                                "Base URL required"
                            else -> "Ready — configuration complete"
                        }
                    }
                    .padding(horizontal = 16.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    "Test",
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = AlbertSans,
                )
            }
        }
        Spacer(Modifier.height(16.dp))

        FieldLabel("Provider preset")
        Box {
            SelectTrigger(settings.providerLabel) { providerMenuOpen = true }
            DropdownMenu(expanded = providerMenuOpen, onDismissRequest = { providerMenuOpen = false }) {
                KNOWN_PROVIDERS.filter { it.protocol == settings.protocol }.forEach { preset ->
                    DropdownMenuItem(
                        text = {
                            Column {
                                Text(
                                    preset.label,
                                    fontFamily = AlbertSans,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.sp,
                                    color = t.textStrong,
                                )
                                if (preset.baseUrl.isNotBlank()) {
                                    Text(
                                        preset.baseUrl,
                                        fontFamily = JiduMono,
                                        fontSize = 11.sp,
                                        color = t.textMuted,
                                    )
                                }
                            }
                        },
                        onClick = {
                            providerMenuOpen = false
                            state.saveSettings(
                                settings.copy(
                                    providerLabel = preset.label,
                                    baseUrl = preset.baseUrl,
                                    model = preset.preferredModels.firstOrNull() ?: settings.model,
                                ),
                            )
                        },
                    )
                }
            }
        }
        Spacer(Modifier.height(14.dp))

        FieldLabel("API key", required = requiresKey)
        OdTextField(
            value = settings.apiKey,
            onValueChange = { state.saveSettings(settings.copy(apiKey = it)) },
            placeholder = tab?.keyPlaceholder ?: "API key",
            password = true,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            "Stored locally on this device.",
            color = t.textMuted,
            fontSize = 12.sp,
            fontFamily = AlbertSans,
            fontWeight = FontWeight.Medium,
        )

        if (settings.protocol != "aihubmix") {
            Spacer(Modifier.height(14.dp))
            FieldLabel("Base URL", required = true)
            OdTextField(
                value = settings.baseUrl,
                onValueChange = { state.saveSettings(settings.copy(baseUrl = it)) },
                placeholder = tab?.defaultBaseUrl ?: "https://…",
            )
        }

        if (settings.protocol == "azure") {
            Spacer(Modifier.height(14.dp))
            FieldLabel("API version")
            OdTextField(
                value = settings.apiVersion,
                onValueChange = { state.saveSettings(settings.copy(apiVersion = it)) },
                placeholder = "2024-10-21",
            )
        }

        Spacer(Modifier.height(14.dp))
        FieldLabel(if (settings.protocol == "azure") "Deployment" else "Model", required = true)
        val providerModels = provider?.preferredModels ?: emptyList()
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) {
                OdTextField(
                    value = settings.model,
                    onValueChange = { state.saveSettings(settings.copy(model = it)) },
                    placeholder = if (settings.protocol == "azure") "Deployment name" else "Model id",
                )
            }
            if (providerModels.isNotEmpty()) {
                Spacer(Modifier.width(8.dp))
                Box {
                    Row(
                        Modifier
                            .height(40.dp)
                            .clip(RoundedCornerShape(OdRadius.medium))
                            .border(1.dp, t.border, RoundedCornerShape(OdRadius.medium))
                            .clickable { modelMenuOpen = true }
                            .padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            "Models",
                            color = t.text,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = AlbertSans,
                        )
                        OdIcon(OdGlyph.CHEVRON_DOWN, contentDescription = null, tint = t.textSoft, size = 13.dp)
                    }
                    DropdownMenu(expanded = modelMenuOpen, onDismissRequest = { modelMenuOpen = false }) {
                        providerModels.forEach { model ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        model,
                                        fontFamily = JiduMono,
                                        fontSize = 12.sp,
                                        color = t.textStrong,
                                    )
                                },
                                onClick = {
                                    modelMenuOpen = false
                                    state.saveSettings(settings.copy(model = model))
                                },
                            )
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            "These are suggested models for this protocol. Type any model id to use a custom one.",
            color = t.textMuted,
            fontSize = 12.sp,
            lineHeight = 17.sp,
            fontFamily = AlbertSans,
            fontWeight = FontWeight.Medium,
        )
    }
}

@Composable
private fun FieldLabel(label: String, required: Boolean = false) {
    val t = LocalOdTokens.current
    Row(Modifier.padding(bottom = 4.dp)) {
        Text(
            label,
            color = t.text,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            fontFamily = AlbertSans,
        )
        if (required) {
            Text(
                " *",
                color = t.red,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = AlbertSans,
            )
        }
    }
}

@Composable
private fun SelectTrigger(value: String, onClick: () -> Unit) {
    val t = LocalOdTokens.current
    Row(
        Modifier
            .fillMaxWidth()
            .height(40.dp)
            .clip(RoundedCornerShape(OdRadius.medium))
            .background(t.bgPanel)
            .border(1.dp, t.border, RoundedCornerShape(OdRadius.medium))
            .clickable { onClick() }
            .padding(start = 12.dp, end = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            value,
            color = t.text,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            fontFamily = AlbertSans,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        OdIcon(OdGlyph.CHEVRON_DOWN, contentDescription = null, tint = Color(0xFF74716B), size = 13.dp)
    }
}

// ---------------------------------------------------------------------------
// Shared settings primitives — section card + primitive inputs (radius 4).
// ---------------------------------------------------------------------------

@Composable
private fun SettingsBlock(title: String, subtitle: String, content: @Composable () -> Unit) {
    val t = LocalOdTokens.current
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(OdRadius.medium))
            .background(t.bgPanel)
            .padding(16.dp),
    ) {
        Text(
            title,
            color = t.textStrong,
            fontSize = 13.sp,
            letterSpacing = 0.13.sp,
            fontWeight = FontWeight.SemiBold,
            fontFamily = AlbertSans,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            subtitle,
            color = t.textMuted,
            fontSize = 12.sp,
            lineHeight = 17.sp,
            fontFamily = AlbertSans,
            fontWeight = FontWeight.Medium,
        )
        Spacer(Modifier.height(12.dp))
        content()
    }
    Spacer(Modifier.height(12.dp))
}

/** BYOK text box: height 40, padding 0 12, 14px, #fafafa, 1px #dbdbdb, radius 4. */
@Composable
fun OdTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    password: Boolean = false,
) {
    val t = LocalOdTokens.current
    var visible by remember { mutableStateOf(false) }
    Row(
        Modifier
            .fillMaxWidth()
            .height(40.dp)
            .clip(RoundedCornerShape(OdRadius.medium))
            .background(t.bgPanel)
            .border(1.dp, t.border, RoundedCornerShape(OdRadius.medium))
            .padding(start = 12.dp, end = if (password) 6.dp else 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.weight(1f)) {
            if (value.isEmpty()) {
                Text(
                    placeholder,
                    color = t.textFaint,
                    fontSize = 14.sp,
                    fontFamily = AlbertSans,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                visualTransformation = if (password && !visible) {
                    PasswordVisualTransformation()
                } else {
                    VisualTransformation.None
                },
                textStyle = TextStyle(
                    color = t.text,
                    fontSize = 14.sp,
                    fontFamily = AlbertSans,
                    fontWeight = FontWeight.Medium,
                ),
                cursorBrush = SolidColor(t.accent),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (password) {
            Box(
                Modifier
                    .height(28.dp)
                    .clip(RoundedCornerShape(OdRadius.medium))
                    .clickable { visible = !visible }
                    .padding(horizontal = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    if (visible) "Hide" else "Show",
                    color = t.text,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = AlbertSans,
                )
            }
        }
    }
}

@Composable
fun OdTextArea(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    minLines: Int = 4,
) {
    val t = LocalOdTokens.current
    Box(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(OdRadius.medium))
            .background(t.bgPanel)
            .border(1.dp, t.border, RoundedCornerShape(OdRadius.medium))
            .padding(horizontal = 10.dp, vertical = 8.dp),
    ) {
        if (value.isEmpty()) {
            Text(
                placeholder,
                color = t.textFaint,
                fontSize = 13.sp,
                fontFamily = AlbertSans,
                fontWeight = FontWeight.Medium,
            )
        }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            textStyle = TextStyle(
                color = t.text,
                fontSize = 13.sp,
                lineHeight = 19.sp,
                fontFamily = AlbertSans,
                fontWeight = FontWeight.Medium,
            ),
            cursorBrush = SolidColor(t.accent),
            modifier = Modifier.fillMaxWidth(),
            minLines = minLines,
        )
    }
}
