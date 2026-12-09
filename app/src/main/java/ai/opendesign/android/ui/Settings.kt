package ai.opendesign.android.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ai.opendesign.android.data.Catalog
import ai.opendesign.android.data.KNOWN_PROVIDERS
import ai.opendesign.android.data.PROTOCOL_TABS
import ai.opendesign.android.ui.theme.AlbertSans
import ai.opendesign.android.ui.theme.JiduMono
import ai.opendesign.android.ui.theme.LocalOdTokens
import ai.opendesign.android.ui.theme.OdRadius

/** Settings sections in upstream nav order (SettingsDialog.tsx). */
private data class SettingsSection(val id: String, val title: String, val subtitle: String)

private val SECTIONS = listOf(
    SettingsSection("general", "General", "Language, appearance, notifications, project locations, privacy, and app details."),
    SettingsSection("labs", "Open Design Labs", "Try capabilities before they ship."),
    SettingsSection("execution", "Models & providers", "Choose Local CLI or BYOK."),
    SettingsSection("workspace", "Workspace", "Members, billing, and team spaces"),
    SettingsSection("instructions", "Instructions & rules", "Fixed behavior the assistant should follow"),
    SettingsSection("media", "Media providers", "Connect providers for image, video, audio, and search."),
    SettingsSection("composio", "Connectors", "Local and future data sources that can power live artifacts."),
    SettingsSection("orbit", "Orbit", "Collect connector activity on a schedule and publish the result as a refreshable live artifact."),
    SettingsSection("routines", "Automations", "Scheduled automations that run unattended."),
    SettingsSection("integrations", "OpenDesign MCP", "Expose OpenDesign as an MCP server for your coding agent."),
    SettingsSection("mcpClient", "External MCP", "Add MCP tools from external services (Higgsfield, GitHub, …)."),
    SettingsSection("memory", "Memory", "Saved facts and context for future chats"),
    SettingsSection("designSystems", "Design Systems", "Manage which design systems appear in the home gallery"),
    SettingsSection("privacy", "Privacy", "What data is shared with the OpenDesign team"),
    SettingsSection("about", "About", "Version and runtime details"),
)

@Composable
fun SettingsScreen(state: AppState) {
    val t = LocalOdTokens.current
    var openSection by remember { mutableStateOf<String?>(null) }

    Column(Modifier.fillMaxSize().background(t.accentTint)) {
        if (openSection == null) {
            Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 28.dp)) {
                SectionTitle("Settings")
                Spacer(Modifier.height(6.dp))
                Text("All changes saved", color = t.textMuted, fontSize = 13.sp, fontFamily = AlbertSans, fontWeight = FontWeight.Medium)
            }
            Spacer(Modifier.height(18.dp))
            Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
                SECTIONS.forEach { section ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .shadow(1.dp, RoundedCornerShape(OdRadius.xxlarge))
                            .clip(RoundedCornerShape(OdRadius.xxlarge))
                            .background(t.bg)
                            .border(1.dp, t.borderSoft, RoundedCornerShape(OdRadius.xxlarge))
                            .clickable { openSection = section.id }
                            .padding(horizontal = 17.dp, vertical = 15.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(section.title, color = t.textStrong, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, fontFamily = AlbertSans)
                            Spacer(Modifier.height(2.dp))
                            Text(section.subtitle, color = t.textMuted, fontSize = 12.sp, lineHeight = 16.sp, fontFamily = AlbertSans, fontWeight = FontWeight.Medium)
                        }
                        Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = t.textSoft)
                    }
                    Spacer(Modifier.height(10.dp))
                }
                Spacer(Modifier.height(24.dp))
            }
        } else {
            val section = SECTIONS.first { it.id == openSection }
            Row(
                Modifier.padding(start = 16.dp, end = 20.dp, top = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier
                        .shadow(1.dp, RoundedCornerShape(OdRadius.pill))
                        .clip(RoundedCornerShape(OdRadius.pill))
                        .background(t.bg)
                        .border(1.dp, t.borderSoft, RoundedCornerShape(OdRadius.pill))
                        .clickable { openSection = null }
                        .padding(9.dp),
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = t.text)
                }
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(section.title, color = t.textStrong, fontSize = 20.sp, letterSpacing = (-0.3).sp, fontWeight = FontWeight.SemiBold, fontFamily = AlbertSans)
                    Spacer(Modifier.height(2.dp))
                    Text(section.subtitle, color = t.textMuted, fontSize = 12.sp, fontFamily = AlbertSans, fontWeight = FontWeight.Medium)
                }
            }
            Spacer(Modifier.height(18.dp))
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp),
            ) {
                when (section.id) {
                    "execution" -> ModelsProvidersSection(state)
                    "instructions" -> InstructionsSection(state)
                    "designSystems" -> DesignSystemsSettingsSection(state)
                    "general" -> GeneralSection()
                    "privacy" -> PrivacySection()
                    "about" -> AboutSection()
                    else -> UnavailableSection(section)
                }
                Spacer(Modifier.height(32.dp))
            }
        }
    }
}

@Composable
private fun UnavailableSection(section: SettingsSection) {
    val t = LocalOdTokens.current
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
        color = t.textMuted, fontSize = 13.sp, lineHeight = 19.sp,
        fontFamily = AlbertSans, fontWeight = FontWeight.Medium,
    )
}

@Composable
private fun GeneralSection() {
    val t = LocalOdTokens.current
    SettingsBlock("Language", "Switch the interface language. Saved to this browser.") {
        Text("English", color = t.text, fontSize = 13.sp, fontFamily = AlbertSans, fontWeight = FontWeight.SemiBold)
    }
    SettingsBlock("Appearance", "The app ships light-only, matching upstream.") {
        Text("Light", color = t.text, fontSize = 13.sp, fontFamily = AlbertSans, fontWeight = FontWeight.SemiBold)
    }
    SettingsBlock("Project locations", "Workspace storage roots") {
        Text(
            "Projects are stored on this device in the app's private storage.",
            color = t.textMuted, fontSize = 13.sp, lineHeight = 19.sp,
            fontFamily = AlbertSans, fontWeight = FontWeight.Medium,
        )
    }
}

@Composable
private fun PrivacySection() {
    val t = LocalOdTokens.current
    Text(
        "Your projects, design systems and API key stay on this device. " +
            "Generation requests go directly from the app to the provider you configured " +
            "in Models & providers — there is no OpenDesign server in between. " +
            "Nothing is shared with the OpenDesign team.",
        color = t.textMuted, fontSize = 13.sp, lineHeight = 19.sp,
        fontFamily = AlbertSans, fontWeight = FontWeight.Medium,
    )
}

@Composable
private fun AboutSection() {
    val t = LocalOdTokens.current
    val rows = listOf(
        "App" to "OpenDesign for Android",
        "Version" to "0.27.3-android.3",
        "Upstream" to "nexu-io/open-design v0.27.3 (Apache-2.0)",
        "Package" to "ai.opendesign.android",
        "Execution" to "BYOK (desktop coding-agent CLIs cannot run on Android)",
    )
    rows.forEach { (k, v) ->
        Row(Modifier.fillMaxWidth().padding(vertical = 7.dp)) {
            Text(k, color = t.textMuted, fontSize = 13.sp, fontFamily = AlbertSans, fontWeight = FontWeight.Medium, modifier = Modifier.width(110.dp))
            Text(v, color = t.textStrong, fontSize = 13.sp, fontFamily = AlbertSans, fontWeight = FontWeight.SemiBold)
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
            color = t.textStrong, fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold, fontFamily = AlbertSans,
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
// Models & providers (BYOK)
// ---------------------------------------------------------------------------

@Composable
private fun ModelsProvidersSection(state: AppState) {
    val t = LocalOdTokens.current
    val settings = state.settings
    var providerMenuOpen by remember { mutableStateOf(false) }
    var modelMenuOpen by remember { mutableStateOf(false) }

    Text(
        "Desktop coding-agent CLIs cannot run inside an Android app, so generation " +
            "uses your own API key (BYOK), called directly from this device.",
        color = t.textMuted, fontSize = 13.sp, lineHeight = 19.sp,
        fontFamily = AlbertSans, fontWeight = FontWeight.Medium,
    )
    Spacer(Modifier.height(16.dp))

    // Mode toggle: Local CLI (unavailable on Android) vs API provider
    Row {
        Box(
            Modifier
                .weight(1f)
                .clip(RoundedCornerShape(OdRadius.xlarge))
                .background(t.bgSubtle)
                .padding(horizontal = 10.dp, vertical = 12.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text("Local CLI — desktop only", color = t.textSoft, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, fontFamily = AlbertSans, maxLines = 1, softWrap = false)
        }
        Spacer(Modifier.width(8.dp))
        Box(
            Modifier
                .weight(1f)
                .shadow(1.dp, RoundedCornerShape(OdRadius.xlarge))
                .clip(RoundedCornerShape(OdRadius.xlarge))
                .background(t.brandSurface)
                .border(1.dp, t.brandInk.copy(alpha = 0.35f), RoundedCornerShape(OdRadius.xlarge))
                .padding(horizontal = 10.dp, vertical = 12.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text("API provider (BYOK)", color = t.brandInk, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, fontFamily = AlbertSans, maxLines = 1, softWrap = false)
        }
    }
    Spacer(Modifier.height(20.dp))

    // Protocol tabs
    Text("PROTOCOL", color = t.textSoft, fontSize = 11.sp, letterSpacing = 1.2.sp, fontWeight = FontWeight.SemiBold, fontFamily = AlbertSans)
    Spacer(Modifier.height(8.dp))
    OdPillRow(horizontalPadding = 2.dp) {
        PROTOCOL_TABS.forEach { tab ->
            OdPill(tab.label, selected = settings.protocol == tab.id, onClick = {
                val first = KNOWN_PROVIDERS.firstOrNull { it.protocol == tab.id }
                state.saveSettings(
                    settings.copy(
                        protocol = tab.id,
                        providerLabel = first?.label ?: tab.label,
                        baseUrl = first?.baseUrl ?: tab.defaultBaseUrl,
                        model = first?.preferredModels?.firstOrNull() ?: settings.model,
                    ),
                )
            })
        }
    }
    Spacer(Modifier.height(20.dp))

    // Provider preset
    Text("PROVIDER", color = t.textSoft, fontSize = 11.sp, letterSpacing = 1.2.sp, fontWeight = FontWeight.SemiBold, fontFamily = AlbertSans)
    Spacer(Modifier.height(8.dp))
    Box {
        Row(
            Modifier
                .fillMaxWidth()
                .shadow(1.dp, RoundedCornerShape(14.dp))
                .clip(RoundedCornerShape(14.dp))
                .background(t.bg)
                .border(1.dp, t.borderSoft, RoundedCornerShape(14.dp))
                .clickable { providerMenuOpen = true }
                .padding(horizontal = 15.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(settings.providerLabel, color = t.textStrong, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, fontFamily = AlbertSans, modifier = Modifier.weight(1f))
            Text("⌄", color = t.textMuted, fontSize = 16.sp)
        }
        DropdownMenu(expanded = providerMenuOpen, onDismissRequest = { providerMenuOpen = false }) {
            KNOWN_PROVIDERS.filter { it.protocol == settings.protocol }.forEach { provider ->
                DropdownMenuItem(
                    text = {
                        Column {
                            Text(provider.label, fontFamily = AlbertSans, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = t.textStrong)
                            if (provider.baseUrl.isNotBlank()) {
                                Text(provider.baseUrl, fontFamily = JiduMono, fontSize = 11.sp, color = t.textMuted)
                            }
                        }
                    },
                    onClick = {
                        providerMenuOpen = false
                        state.saveSettings(
                            settings.copy(
                                providerLabel = provider.label,
                                baseUrl = provider.baseUrl,
                                model = provider.preferredModels.firstOrNull() ?: settings.model,
                            ),
                        )
                    },
                )
            }
        }
    }
    Spacer(Modifier.height(16.dp))

    // API key
    val tab = PROTOCOL_TABS.firstOrNull { it.id == settings.protocol }
    Text("API KEY", color = t.textSoft, fontSize = 11.sp, letterSpacing = 1.2.sp, fontWeight = FontWeight.SemiBold, fontFamily = AlbertSans)
    Spacer(Modifier.height(8.dp))
    OdTextField(
        value = settings.apiKey,
        onValueChange = { state.saveSettings(settings.copy(apiKey = it)) },
        placeholder = tab?.keyPlaceholder ?: "API key",
        password = true,
    )
    Spacer(Modifier.height(6.dp))
    Text(
        "Stored only on this device. Sent directly to the provider.",
        color = t.textSoft, fontSize = 12.sp, fontFamily = AlbertSans, fontWeight = FontWeight.Medium,
    )
    Spacer(Modifier.height(16.dp))

    // Base URL (hidden for fixed-origin AIHubMix upstream; kept editable here
    // only when not aihubmix)
    if (settings.protocol != "aihubmix") {
        Text("BASE URL", color = t.textSoft, fontSize = 11.sp, letterSpacing = 1.2.sp, fontWeight = FontWeight.SemiBold, fontFamily = AlbertSans)
        Spacer(Modifier.height(8.dp))
        OdTextField(
            value = settings.baseUrl,
            onValueChange = { state.saveSettings(settings.copy(baseUrl = it)) },
            placeholder = tab?.defaultBaseUrl ?: "https://…",
        )
        Spacer(Modifier.height(16.dp))
    }

    if (settings.protocol == "azure") {
        Text("API VERSION", color = t.textSoft, fontSize = 11.sp, letterSpacing = 1.2.sp, fontWeight = FontWeight.SemiBold, fontFamily = AlbertSans)
        Spacer(Modifier.height(8.dp))
        OdTextField(
            value = settings.apiVersion,
            onValueChange = { state.saveSettings(settings.copy(apiVersion = it)) },
            placeholder = "2024-10-21",
        )
        Spacer(Modifier.height(16.dp))
    }

    // Model
    Text("MODEL", color = t.textSoft, fontSize = 11.sp, letterSpacing = 1.2.sp, fontWeight = FontWeight.SemiBold, fontFamily = AlbertSans)
    Spacer(Modifier.height(8.dp))
    val providerModels = KNOWN_PROVIDERS
        .firstOrNull { it.label == settings.providerLabel }
        ?.preferredModels ?: emptyList()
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
                OdGhostButton("Models ⌄", onClick = { modelMenuOpen = true })
                DropdownMenu(expanded = modelMenuOpen, onDismissRequest = { modelMenuOpen = false }) {
                    providerModels.forEach { model ->
                        DropdownMenuItem(
                            text = { Text(model, fontFamily = JiduMono, fontSize = 12.sp, color = t.textStrong) },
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
}

// ---------------------------------------------------------------------------
// Small form primitives
// ---------------------------------------------------------------------------

@Composable
private fun SettingsBlock(title: String, subtitle: String, content: @Composable () -> Unit) {
    val t = LocalOdTokens.current
    Column(
        Modifier
            .fillMaxWidth()
            .shadow(1.dp, RoundedCornerShape(OdRadius.xxlarge))
            .clip(RoundedCornerShape(OdRadius.xxlarge))
            .background(t.bg)
            .border(1.dp, t.borderSoft, RoundedCornerShape(OdRadius.xxlarge))
            .padding(18.dp),
    ) {
        Text(title, color = t.textStrong, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, fontFamily = AlbertSans)
        Spacer(Modifier.height(2.dp))
        Text(subtitle, color = t.textMuted, fontSize = 12.sp, lineHeight = 16.sp, fontFamily = AlbertSans, fontWeight = FontWeight.Medium)
        Spacer(Modifier.height(12.dp))
        content()
    }
    Spacer(Modifier.height(12.dp))
}

@Composable
fun OdTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    password: Boolean = false,
) {
    val t = LocalOdTokens.current
    Box(
        Modifier
            .fillMaxWidth()
            .shadow(1.dp, RoundedCornerShape(14.dp))
            .clip(RoundedCornerShape(14.dp))
            .background(t.bg)
            .border(1.dp, t.borderSoft, RoundedCornerShape(14.dp))
            .padding(horizontal = 15.dp, vertical = 14.dp),
    ) {
        if (value.isEmpty()) {
            Text(placeholder, color = t.textSoft, fontSize = 13.sp, fontFamily = JiduMono)
        }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            visualTransformation = if (password) PasswordVisualTransformation() else androidx.compose.ui.text.input.VisualTransformation.None,
            textStyle = TextStyle(color = t.textStrong, fontSize = 13.sp, fontFamily = JiduMono),
            cursorBrush = SolidColor(t.accent),
            modifier = Modifier.fillMaxWidth(),
        )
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
            .shadow(1.dp, RoundedCornerShape(14.dp))
            .clip(RoundedCornerShape(14.dp))
            .background(t.bg)
            .border(1.dp, t.borderSoft, RoundedCornerShape(14.dp))
            .padding(horizontal = 15.dp, vertical = 14.dp),
    ) {
        if (value.isEmpty()) {
            Text(placeholder, color = t.textSoft, fontSize = 13.sp, fontFamily = AlbertSans, fontWeight = FontWeight.Medium)
        }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            textStyle = TextStyle(
                color = t.textStrong, fontSize = 13.sp, lineHeight = 19.sp,
                fontFamily = AlbertSans, fontWeight = FontWeight.Medium,
            ),
            cursorBrush = SolidColor(t.accent),
            modifier = Modifier.fillMaxWidth(),
            minLines = minLines,
        )
    }
}
