package ai.opendesign.android.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.print.PrintManager
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.FileProvider
import ai.opendesign.android.data.Catalog
import ai.opendesign.android.data.ChatMessage
import ai.opendesign.android.data.KNOWN_PROVIDERS
import ai.opendesign.android.data.MessageRole
import ai.opendesign.android.data.Project
import ai.opendesign.android.gen.GenerationException
import ai.opendesign.android.gen.composeSystemPrompt
import ai.opendesign.android.gen.extractArtifact
import ai.opendesign.android.gen.splitStreamingArtifact
import ai.opendesign.android.gen.streamMessage
import ai.opendesign.android.ui.theme.AlbertSans
import ai.opendesign.android.ui.theme.JiduMono
import ai.opendesign.android.ui.theme.LocalOdTokens
import ai.opendesign.android.ui.theme.OdRadius
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.coroutines.coroutineContext

private enum class WorkspacePane { CHAT, PREVIEW }

private enum class Viewport(val label: String, val glyph: String, val widthDp: Int?, val heightDp: Int?) {
    DESKTOP("Desktop", OdGlyph.COMPUTER, null, null),
    TABLET("Tablet", OdGlyph.TABLET, 820, 1180),
    MOBILE("Mobile", OdGlyph.SMARTPHONE, 390, 844),
}

/**
 * Project workspace (desktop ProjectView): transparent chat column +
 * white preview card. Phone adaptation: Chat/Preview segmented switch in
 * the 48px dock header; wide screens keep the desktop split.
 * Generation is BYOK (desktop CLIs cannot run on Android).
 */
@Composable
fun WorkspaceScreen(state: AppState, projectId: String) {
    val t = LocalOdTokens.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val wide = LocalConfiguration.current.screenWidthDp >= 900

    var project by remember(projectId, state.projectsVersion) {
        mutableStateOf(state.projectStore.load(projectId))
    }
    var pane by remember { mutableStateOf(WorkspacePane.CHAT) }
    var draft by remember { mutableStateOf("") }
    var streamingText by remember { mutableStateOf<String?>(null) }
    var generationJob by remember { mutableStateOf<Job?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var dsPickerOpen by remember { mutableStateOf(false) }
    var autoStarted by remember(projectId) { mutableStateOf(false) }
    var projectMenuOpen by remember { mutableStateOf(false) }
    var renameOpen by remember { mutableStateOf(false) }
    var deleteOpen by remember { mutableStateOf(false) }

    val current = project
    if (current == null) {
        Column(Modifier.fillMaxSize().background(t.bg).padding(20.dp)) {
            Text("Project not found.", color = t.textMuted, fontFamily = AlbertSans, fontWeight = FontWeight.Medium)
            Spacer(Modifier.height(12.dp))
            OdGhostButton("Back", onClick = { state.closeProject() })
        }
        return
    }

    fun persist(next: Project) {
        val stamped = next.copy(updatedAt = System.currentTimeMillis())
        state.projectStore.save(stamped)
        project = stamped
    }

    fun runGeneration(base: Project) {
        if (generationJob?.isActive == true) return
        error = null
        streamingText = ""
        generationJob = scope.launch {
            try {
                val ds = Catalog.designSystem(context, base.designSystemId)
                val skill = Catalog.skill(context, base.skillId)
                val systemPrompt = withContext(Dispatchers.IO) {
                    composeSystemPrompt(
                        context, base, ds, skill, state.settings.customInstructions,
                    )
                }
                val requiresKey = KNOWN_PROVIDERS
                    .firstOrNull { it.label == state.settings.providerLabel }
                    ?.requiresApiKey ?: true
                val history = base.messages.filter { it.role != MessageRole.SYSTEM }
                val full = withContext(Dispatchers.IO) {
                    streamMessage(state.settings, systemPrompt, history, requiresKey) { delta ->
                        scope.launch(Dispatchers.Main) {
                            streamingText = (streamingText ?: "") + delta
                        }
                    }
                }
                coroutineContext.ensureActive()
                val extracted = extractArtifact(full)
                val assistant = ChatMessage(
                    id = UUID.randomUUID().toString(),
                    role = MessageRole.ASSISTANT,
                    content = extracted?.chatText?.ifBlank { "Done — the artifact is in the preview." }
                        ?: full,
                    createdAt = System.currentTimeMillis(),
                    artifactHtml = extracted?.html,
                )
                var files = base.files
                if (extracted != null) {
                    val fileName = when {
                        extracted.identifier.isNotBlank() ->
                            extracted.identifier.lowercase().replace(Regex("[^a-z0-9-]"), "-") + ".html"
                        base.kind.id == "deck" -> "deck.html"
                        else -> "index.html"
                    }
                    files = files + (fileName to extracted.html)
                    if (ds != null && "DESIGN.md" !in files) {
                        files = files + ("DESIGN.md" to ds.designMd)
                    }
                }
                persist(base.copy(messages = base.messages + assistant, files = files))
                if (extracted != null && !wide) pane = WorkspacePane.PREVIEW
            } catch (e: CancellationException) {
                val partial = streamingText.orEmpty()
                if (partial.isNotBlank()) {
                    persist(
                        base.copy(
                            messages = base.messages + ChatMessage(
                                id = UUID.randomUUID().toString(),
                                role = MessageRole.ASSISTANT,
                                content = partial,
                                createdAt = System.currentTimeMillis(),
                            ),
                        ),
                    )
                }
            } catch (e: GenerationException) {
                error = e.message
            } catch (e: Exception) {
                error = e.message ?: "Generation failed."
            } finally {
                streamingText = null
                generationJob = null
            }
        }
    }

    fun send() {
        val text = draft.trim()
        if (text.isEmpty() || generationJob?.isActive == true) return
        draft = ""
        val withUser = current.copy(
            messages = current.messages + ChatMessage(
                id = UUID.randomUUID().toString(),
                role = MessageRole.USER,
                content = text,
                createdAt = System.currentTimeMillis(),
            ),
        )
        persist(withUser)
        runGeneration(withUser)
    }

    LaunchedEffect(projectId) {
        if (!autoStarted &&
            current.messages.size == 1 &&
            current.messages[0].role == MessageRole.USER &&
            current.files.isEmpty()
        ) {
            autoStarted = true
            runGeneration(current)
        }
    }

    Column(Modifier.fillMaxSize().background(t.bg)) {
        // Dock header 48px: back · folder + project name + chevron · switch.
        Row(
            Modifier
                .fillMaxWidth()
                .height(52.dp)
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .clickable { state.closeProject() },
                contentAlignment = Alignment.Center,
            ) {
                OdIcon(OdGlyph.ARROW_LEFT, contentDescription = "Back", tint = t.textMuted, size = 18.dp)
            }
            Box(Modifier.weight(1f)) {
                Row(
                    Modifier
                        .clip(RoundedCornerShape(OdRadius.large))
                        .clickable { projectMenuOpen = true }
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    OdIcon(OdGlyph.FOLDER, contentDescription = null, tint = t.textMuted, size = 14.dp)
                    Column(Modifier.weight(1f, fill = false)) {
                        Text(
                            current.name,
                            color = t.textStrong,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = AlbertSans,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            current.kind.label + (Catalog.designSystem(context, current.designSystemId)
                                ?.let { " · ${it.name}" } ?: ""),
                            color = t.textSoft,
                            fontSize = 12.sp,
                            fontFamily = AlbertSans,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    OdIcon(OdGlyph.CHEVRON_DOWN, contentDescription = null, tint = t.textSoft, size = 13.dp)
                }
                DropdownMenu(expanded = projectMenuOpen, onDismissRequest = { projectMenuOpen = false }) {
                    DropdownMenuItem(
                        text = { WorkspaceMenuText("Rename", OdGlyph.EDIT) },
                        onClick = { projectMenuOpen = false; renameOpen = true },
                    )
                    DropdownMenuItem(
                        text = { WorkspaceMenuText("Duplicate project", OdGlyph.COPY) },
                        onClick = {
                            projectMenuOpen = false
                            val now = System.currentTimeMillis()
                            state.projectStore.save(
                                current.copy(
                                    id = UUID.randomUUID().toString(),
                                    name = current.name + " copy",
                                    createdAt = now,
                                    updatedAt = now,
                                ),
                            )
                            state.refreshProjects()
                        },
                    )
                    DropdownMenuItem(
                        text = { WorkspaceMenuText("All projects", OdGlyph.FILE) },
                        onClick = {
                            projectMenuOpen = false
                            state.closeProject()
                            state.go(Destination.ALL_PROJECTS)
                        },
                    )
                    DropdownMenuItem(
                        text = { WorkspaceMenuText("Delete", OdGlyph.DELETE, color = t.red) },
                        onClick = { projectMenuOpen = false; deleteOpen = true },
                    )
                }
            }
            if (!wide) {
                OdSegmented(
                    options = listOf("Chat" to OdGlyph.CHAT, "Preview" to OdGlyph.EYE),
                    selectedIndex = if (pane == WorkspacePane.CHAT) 0 else 1,
                    onSelect = { pane = if (it == 0) WorkspacePane.CHAT else WorkspacePane.PREVIEW },
                )
            }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(t.separator))

        if (wide) {
            Row(Modifier.weight(1f).fillMaxWidth()) {
                ChatPane(
                    state = state,
                    project = current,
                    draft = draft,
                    onDraftChange = { draft = it },
                    onSend = { send() },
                    streamingText = streamingText,
                    sending = generationJob?.isActive == true,
                    onStop = { generationJob?.cancel() },
                    error = error,
                    onPickDesignSystem = { dsPickerOpen = true },
                    onClearSkill = { persist(current.copy(skillId = null)) },
                    onOpenPreview = { },
                    modifier = Modifier.width(420.dp).fillMaxHeight(),
                )
                PreviewPane(
                    project = current,
                    streamingText = streamingText,
                    onSaveFile = { name, content ->
                        persist(current.copy(files = current.files + (name to content)))
                    },
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                )
            }
        } else {
            when (pane) {
                WorkspacePane.CHAT -> ChatPane(
                    state = state,
                    project = current,
                    draft = draft,
                    onDraftChange = { draft = it },
                    onSend = { send() },
                    streamingText = streamingText,
                    sending = generationJob?.isActive == true,
                    onStop = { generationJob?.cancel() },
                    error = error,
                    onPickDesignSystem = { dsPickerOpen = true },
                    onClearSkill = { persist(current.copy(skillId = null)) },
                    onOpenPreview = { pane = WorkspacePane.PREVIEW },
                    modifier = Modifier.weight(1f),
                )
                WorkspacePane.PREVIEW -> PreviewPane(
                    project = current,
                    streamingText = streamingText,
                    onSaveFile = { name, content ->
                        persist(current.copy(files = current.files + (name to content)))
                    },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }

    if (dsPickerOpen) {
        DesignSystemPickerDialog(
            state = state,
            selectedId = current.designSystemId,
            onPick = {
                persist(current.copy(designSystemId = it))
                dsPickerOpen = false
            },
            onDismiss = { dsPickerOpen = false },
        )
    }
    if (renameOpen) {
        var name by remember(current.id) { mutableStateOf(current.name) }
        AlertDialog(
            onDismissRequest = { renameOpen = false },
            containerColor = t.bg,
            shape = RoundedCornerShape(OdRadius.xlarge),
            title = {
                Text(
                    "Rename project",
                    fontFamily = AlbertSans,
                    fontWeight = FontWeight.SemiBold,
                    color = t.textStrong,
                    fontSize = 16.sp,
                )
            },
            text = { OdSearchField(name, { name = it }, "Project name") },
            confirmButton = {
                Text(
                    "Rename",
                    color = t.textStrong,
                    fontFamily = AlbertSans,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    modifier = Modifier.clickable {
                        if (name.isNotBlank()) persist(current.copy(name = name.trim()))
                        renameOpen = false
                    }.padding(8.dp),
                )
            },
            dismissButton = {
                Text(
                    "Cancel",
                    color = t.textMuted,
                    fontFamily = AlbertSans,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    modifier = Modifier.clickable { renameOpen = false }.padding(8.dp),
                )
            },
        )
    }
    if (deleteOpen) {
        AlertDialog(
            onDismissRequest = { deleteOpen = false },
            containerColor = t.bg,
            shape = RoundedCornerShape(OdRadius.xlarge),
            title = {
                Text(
                    "Delete \"${current.name}\"?",
                    fontFamily = AlbertSans,
                    fontWeight = FontWeight.SemiBold,
                    color = t.textStrong,
                    fontSize = 16.sp,
                )
            },
            text = {
                Text(
                    "This removes the project from this device.",
                    color = t.textMuted,
                    fontFamily = AlbertSans,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                )
            },
            confirmButton = {
                Text(
                    "Delete",
                    color = t.red,
                    fontFamily = AlbertSans,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    modifier = Modifier.clickable {
                        deleteOpen = false
                        state.projectStore.delete(current.id)
                        state.closeProject()
                    }.padding(8.dp),
                )
            },
            dismissButton = {
                Text(
                    "Cancel",
                    color = t.textMuted,
                    fontFamily = AlbertSans,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    modifier = Modifier.clickable { deleteOpen = false }.padding(8.dp),
                )
            },
        )
    }
}

@Composable
private fun WorkspaceMenuText(label: String, glyph: String, color: Color? = null) {
    val t = LocalOdTokens.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(9.dp),
    ) {
        OdIcon(glyph, contentDescription = null, tint = color ?: t.textMuted, size = 16.dp)
        Text(
            label,
            fontFamily = AlbertSans,
            fontWeight = FontWeight.Medium,
            fontSize = 13.sp,
            color = color ?: t.text,
        )
    }
}

// ---------------------------------------------------------------------------
// Chat pane
// ---------------------------------------------------------------------------

@Composable
private fun ChatPane(
    state: AppState,
    project: Project,
    draft: String,
    onDraftChange: (String) -> Unit,
    onSend: () -> Unit,
    streamingText: String?,
    sending: Boolean,
    onStop: () -> Unit,
    error: String?,
    onPickDesignSystem: () -> Unit,
    onClearSkill: () -> Unit,
    onOpenPreview: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val t = LocalOdTokens.current
    val context = LocalContext.current
    val listState = rememberLazyListState()
    val dsName = remember(project.designSystemId) {
        Catalog.designSystem(context, project.designSystemId)?.name
    }
    val skillName = remember(project.skillId) {
        Catalog.skill(context, project.skillId)?.name
    }
    val requiresKey = KNOWN_PROVIDERS
        .firstOrNull { it.label == state.settings.providerLabel }
        ?.requiresApiKey ?: true

    LaunchedEffect(project.messages.size, streamingText) {
        val count = project.messages.size + if (streamingText != null) 1 else 0
        if (count > 0) listState.animateScrollToItem(count - 1)
    }

    Column(modifier.fillMaxWidth().background(t.bg)) {
        if (project.messages.isEmpty() && streamingText == null) {
            Box(Modifier.weight(1f).fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    AssetImage(
                        path = "brand/logo-mark.png",
                        contentDescription = null,
                        modifier = Modifier.size(44.dp),
                        contentScale = ContentScale.Fit,
                    )
                    Spacer(Modifier.height(14.dp))
                    Text(
                        "Creations will appear here",
                        color = t.textStrong,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = AlbertSans,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Describe what you want to generate below.",
                        color = t.textMuted,
                        fontSize = 13.sp,
                        fontFamily = AlbertSans,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(
                    start = 18.dp,
                    end = 18.dp,
                    top = 18.dp,
                    bottom = 20.dp,
                ),
            ) {
                itemsIndexed(project.messages, key = { _, message -> message.id }) { index, message ->
                    val previousRole = project.messages.getOrNull(index - 1)?.role
                    MessageBlock(
                        message = message,
                        showRole = message.role == MessageRole.ASSISTANT &&
                            previousRole != MessageRole.ASSISTANT,
                        onOpenPreview = onOpenPreview,
                    )
                    Spacer(Modifier.height(if (index == project.messages.lastIndex && streamingText == null) 0.dp else 24.dp))
                }
                if (streamingText != null) {
                    item(key = "streaming") {
                        StreamingBlock(streamingText)
                    }
                }
            }
        }

        if (error != null) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 6.dp)
                    .clip(RoundedCornerShape(OdRadius.medium))
                    .background(Color(0xFFF9E8E8))
                    .border(1.dp, Color(0xFFE0B6B6), RoundedCornerShape(OdRadius.medium))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    error,
                    color = t.red,
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                    fontFamily = AlbertSans,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.weight(1f),
                )
                if (error.contains("Settings", ignoreCase = true)) {
                    Spacer(Modifier.width(10.dp))
                    Text(
                        "Open Settings",
                        color = t.red,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = AlbertSans,
                        modifier = Modifier.clickable { state.go(Destination.SETTINGS) },
                    )
                }
            }
        }

        Box(Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
            OdComposer(
                value = draft,
                onValueChange = onDraftChange,
                onSend = onSend,
                placeholder = "Describe what you want to generate…",
                designSystemName = dsName,
                onPickDesignSystem = onPickDesignSystem,
                onClearDesignSystem = onPickDesignSystem,
                modelLabel = shortModelLabel(state.settings.model),
                modelConnected = !requiresKey || state.settings.apiKey.isNotBlank(),
                onModelClick = { state.go(Destination.SETTINGS) },
                contextChip = skillName?.let { "Skill: $it" },
                onClearContextChip = onClearSkill,
                sending = sending,
                onStop = onStop,
                plusMenu = listOf(
                    PlusMenuItem(OdGlyph.PALETTE, "Design system") { onPickDesignSystem() },
                    PlusMenuItem(OdGlyph.PUZZLE, "Skills") { state.go(Destination.PLUGINS) },
                    PlusMenuItem(OdGlyph.GLOBE, "Community templates") {
                        state.go(Destination.COMMUNITY)
                    },
                ),
            )
        }
    }
}

@Composable
private fun AssistantRoleRow() {
    val t = LocalOdTokens.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        AssetImage(
            path = "brand/logo-mark.png",
            contentDescription = null,
            modifier = Modifier.size(20.dp),
            contentScale = ContentScale.Fit,
        )
        Text(
            "OpenDesign",
            color = t.textStrong,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            fontFamily = AlbertSans,
        )
    }
}

@Composable
private fun MessageBlock(
    message: ChatMessage,
    showRole: Boolean,
    onOpenPreview: () -> Unit,
) {
    val t = LocalOdTokens.current
    val context = LocalContext.current
    val reactions = remember { mutableStateMapOf<String, String>() }
    if (message.role == MessageRole.USER) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            Box(
                Modifier
                    .widthIn(max = 320.dp)
                    .clip(
                        RoundedCornerShape(
                            topStart = 12.dp,
                            topEnd = 12.dp,
                            bottomEnd = 4.dp,
                            bottomStart = 12.dp,
                        ),
                    )
                    .background(t.userBubble)
                    .padding(horizontal = 13.dp, vertical = 9.dp),
            ) {
                Text(
                    message.content,
                    color = Color.White,
                    fontSize = 13.sp,
                    lineHeight = 22.sp,
                    fontFamily = AlbertSans,
                    fontWeight = FontWeight.Medium,
                )
            }
        }
        return
    }

    Column(Modifier.fillMaxWidth()) {
        if (showRole) {
            AssistantRoleRow()
            Spacer(Modifier.height(10.dp))
        }
        Text(
            message.content,
            color = t.textStrong,
            fontSize = 13.sp,
            lineHeight = 22.sp,
            fontFamily = AlbertSans,
            fontWeight = FontWeight.Medium,
        )
        if (message.artifactHtml != null) {
            Spacer(Modifier.height(12.dp))
            ArtifactCard(
                html = message.artifactHtml,
                onOpenPreview = onOpenPreview,
            )
        }
        Spacer(Modifier.height(10.dp))
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            val reaction = reactions[message.id]
            MessageFooterButton(
                glyph = OdGlyph.THUMB_UP,
                description = "Good response",
                active = reaction == "up",
            ) { reactions[message.id] = if (reaction == "up") "" else "up" }
            MessageFooterButton(
                glyph = OdGlyph.THUMB_DOWN,
                description = "Bad response",
                active = reaction == "down",
            ) { reactions[message.id] = if (reaction == "down") "" else "down" }
            MessageFooterButton(
                glyph = OdGlyph.COPY,
                description = "Copy",
                active = false,
            ) {
                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                clipboard.setPrimaryClip(ClipData.newPlainText("OpenDesign", message.content))
            }
            Spacer(Modifier.weight(1f))
            Text(
                SimpleDateFormat("h:mm a", Locale.US).format(Date(message.createdAt)),
                color = Color(0xFFA3A3A3),
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                fontFamily = AlbertSans,
            )
        }
    }
}

@Composable
private fun MessageFooterButton(
    glyph: String,
    description: String,
    active: Boolean,
    onClick: () -> Unit,
) {
    val t = LocalOdTokens.current
    Box(
        Modifier
            .size(26.dp)
            .clip(RoundedCornerShape(OdRadius.large))
            .background(if (active) t.bgSubtle else Color.Transparent)
            .clickable { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        OdIcon(
            glyph,
            contentDescription = description,
            tint = if (active) t.textStrong else Color(0xFFA3A3A3),
            size = 15.dp,
        )
    }
}

@Composable
private fun ArtifactCard(html: String, onOpenPreview: () -> Unit) {
    val t = LocalOdTokens.current
    val context = LocalContext.current
    val coverIndex = remember(html) { (html.hashCode() and 0x7fffffff) % 12 }
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(OdRadius.xlarge))
            .background(t.bg)
            .border(1.dp, t.border, RoundedCornerShape(OdRadius.xlarge)),
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 10f)
                .background(t.bgSubtle)
                .clickable { onOpenPreview() },
        ) {
            AssetImage(
                path = "mock-covers/cover-$coverIndex.jpg",
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
            Box(
                Modifier
                    .align(Alignment.BottomStart)
                    .padding(10.dp)
                    .clip(RoundedCornerShape(OdRadius.pill))
                    .background(Color(0x8C000000))
                    .padding(horizontal = 9.dp, vertical = 3.dp),
            ) {
                Text(
                    "HTML page",
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = AlbertSans,
                )
            }
        }
        Row(
            Modifier.fillMaxWidth().padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ArtifactPill("Publish", OdGlyph.SHARE) {
                shareTextFile(context, "index.html", html, "text/html")
            }
            ArtifactPill("Export", OdGlyph.DOWNLOAD) { onOpenPreview() }
            Spacer(Modifier.weight(1f))
            Text(
                "Open preview",
                color = t.textMuted,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                fontFamily = AlbertSans,
                modifier = Modifier.clickable { onOpenPreview() }.padding(6.dp),
            )
        }
    }
}

@Composable
private fun ArtifactPill(label: String, glyph: String, onClick: () -> Unit) {
    Row(
        Modifier
            .height(28.dp)
            .clip(RoundedCornerShape(OdRadius.pill))
            .background(Color(0xFF353535))
            .clickable { onClick() }
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        OdIcon(glyph, contentDescription = null, tint = Color.White, size = 13.dp)
        Text(
            label,
            color = Color.White,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            fontFamily = AlbertSans,
        )
    }
}

@Composable
private fun StreamingBlock(text: String) {
    val t = LocalOdTokens.current
    val split = remember(text) { splitStreamingArtifact(text) }
    Column(Modifier.fillMaxWidth()) {
        AssistantRoleRow()
        Spacer(Modifier.height(10.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            Box(
                Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(t.green),
            )
            Text(
                "Working",
                color = t.textMuted,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                fontFamily = AlbertSans,
            )
        }
        if (split.head.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            Text(
                split.head,
                color = t.textStrong,
                fontSize = 13.sp,
                lineHeight = 22.sp,
                fontFamily = AlbertSans,
                fontWeight = FontWeight.Medium,
            )
        }
        if (split.liveHtml != null) {
            Spacer(Modifier.height(12.dp))
            Box(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(OdRadius.xlarge))
                    .background(t.bgPanel)
                    .border(1.dp, t.border, RoundedCornerShape(OdRadius.xlarge))
                    .padding(14.dp),
            ) {
                Column {
                    Text(
                        "Generating ${split.liveTitle.ifBlank { "artifact" }}…",
                        color = t.textStrong,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = AlbertSans,
                    )
                    Spacer(Modifier.height(5.dp))
                    Text(
                        "${split.liveHtml.length} characters received",
                        color = t.textMuted,
                        fontSize = 12.sp,
                        fontFamily = JiduMono,
                    )
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Preview pane — white card radius 12, tabs bar, toolbar, canvas.
// ---------------------------------------------------------------------------

@Composable
private fun PreviewPane(
    project: Project,
    streamingText: String?,
    onSaveFile: (String, String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val t = LocalOdTokens.current
    val context = LocalContext.current
    val fileNames = project.files.keys.sortedWith(
        compareBy({ if (it.endsWith(".html")) 0 else 1 }, { it }),
    )
    var activeFile by remember(project.id, fileNames) {
        mutableStateOf(fileNames.firstOrNull { it.endsWith(".html") } ?: fileNames.firstOrNull())
    }
    var codeMode by remember { mutableStateOf(false) }
    var viewport by remember { mutableStateOf(Viewport.MOBILE) }
    var viewportMenuOpen by remember { mutableStateOf(false) }
    var exportOpen by remember { mutableStateOf(false) }
    var zoomMenuOpen by remember { mutableStateOf(false) }
    var zoom by remember { mutableIntStateOf(100) }
    var reloadKey by remember { mutableIntStateOf(0) }
    var newFileOpen by remember { mutableStateOf(false) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    val liveHtml = remember(streamingText) {
        streamingText?.let { splitStreamingArtifact(it).liveHtml }
    }
    val activeContent = activeFile?.let { project.files[it] }
    val previewHtml = liveHtml ?: activeContent?.takeIf { activeFile?.endsWith(".html") == true }

    Column(
        modifier
            .padding(8.dp)
            .shadow(1.dp, RoundedCornerShape(OdRadius.xlarge))
            .clip(RoundedCornerShape(OdRadius.xlarge))
            .background(t.bg)
            .border(1.dp, t.borderSoft, RoundedCornerShape(OdRadius.xlarge)),
    ) {
        // Tabs bar 44px.
        Row(
            Modifier
                .fillMaxWidth()
                .height(44.dp)
                .padding(horizontal = 14.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                if (fileNames.isEmpty()) {
                    Text(
                        "Design Files",
                        color = t.textMuted,
                        fontSize = 13.sp,
                        fontFamily = AlbertSans,
                        fontWeight = FontWeight.Medium,
                    )
                }
                fileNames.forEach { name ->
                    val selected = name == activeFile
                    Row(
                        Modifier
                            .height(30.dp)
                            .clip(RoundedCornerShape(OdRadius.xlarge))
                            .background(if (selected) t.bgSubtle else Color.Transparent)
                            .clickable { activeFile = name }
                            .padding(horizontal = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        OdIcon(
                            if (name.endsWith(".html")) OdGlyph.FILE_CODE else OdGlyph.FILE_TEXT,
                            contentDescription = null,
                            tint = if (selected) t.textStrong else t.textSoft,
                            size = 13.dp,
                        )
                        Text(
                            name,
                            color = if (selected) t.textStrong else t.textMuted,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = JiduMono,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
                Box(
                    Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .clickable { newFileOpen = true },
                    contentAlignment = Alignment.Center,
                ) {
                    OdIcon(OdGlyph.PLUS, contentDescription = "New file", tint = t.textMuted, size = 15.dp)
                }
            }
            Spacer(Modifier.width(8.dp))
            // Share dark primary / Export quiet — 30px, radius 7, borderless.
            Row(
                Modifier
                    .height(30.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .background(t.shareGround)
                    .clickable {
                        activeFile?.let { name ->
                            project.files[name]?.let {
                                shareTextFile(
                                    context,
                                    name,
                                    it,
                                    if (name.endsWith(".html")) "text/html" else "text/plain",
                                )
                            }
                        }
                    }
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                OdIcon(OdGlyph.SHARE, contentDescription = null, tint = Color.White, size = 13.dp)
                Text(
                    "Share",
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    fontFamily = AlbertSans,
                )
            }
            Spacer(Modifier.width(6.dp))
            Box {
                Row(
                    Modifier
                        .height(30.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .background(t.exportGround)
                        .clickable { exportOpen = true }
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    OdIcon(OdGlyph.DOWNLOAD, contentDescription = null, tint = t.exportInk, size = 13.dp)
                    Text(
                        "Export",
                        color = t.exportInk,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        fontFamily = AlbertSans,
                    )
                }
                DropdownMenu(expanded = exportOpen, onDismissRequest = { exportOpen = false }) {
                    DropdownMenuItem(
                        text = { WorkspaceMenuText("Export as standalone HTML", OdGlyph.FILE_CODE) },
                        onClick = {
                            exportOpen = false
                            activeFile?.let { name ->
                                project.files[name]?.let { shareTextFile(context, name, it, "text/html") }
                            }
                        },
                    )
                    DropdownMenuItem(
                        text = { WorkspaceMenuText("Export as PDF", OdGlyph.FILE_TEXT) },
                        onClick = {
                            exportOpen = false
                            webViewRef?.let { printPdf(context, it, project.name) }
                        },
                    )
                    DropdownMenuItem(
                        text = { WorkspaceMenuText("Export as image", OdGlyph.IMAGE) },
                        onClick = {
                            exportOpen = false
                            webViewRef?.let { shareWebViewImage(context, it, project.name) }
                        },
                    )
                    DropdownMenuItem(
                        text = { WorkspaceMenuText("Download as .zip", OdGlyph.DOWNLOAD) },
                        onClick = {
                            exportOpen = false
                            shareZip(context, project)
                        },
                    )
                }
            }
        }

        // Toolbar 44px.
        Row(
            Modifier
                .fillMaxWidth()
                .height(44.dp)
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                Modifier
                    .size(30.dp)
                    .clip(RoundedCornerShape(OdRadius.large))
                    .clickable { reloadKey++ },
                contentAlignment = Alignment.Center,
            ) {
                OdIcon(OdGlyph.REFRESH, contentDescription = "Reload", tint = t.textMuted, size = 15.dp)
            }
            OdSegmented(
                options = listOf("Preview" to OdGlyph.EYE, "Code" to OdGlyph.CODE),
                selectedIndex = if (codeMode) 1 else 0,
                onSelect = { codeMode = it == 1 },
            )
            Box {
                Row(
                    Modifier
                        .height(32.dp)
                        .clip(RoundedCornerShape(OdRadius.large))
                        .clickable { viewportMenuOpen = true }
                        .padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    OdIcon(viewport.glyph, contentDescription = null, tint = t.textMuted, size = 15.dp)
                    Text(
                        viewport.label,
                        color = t.text,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = AlbertSans,
                    )
                    OdIcon(OdGlyph.CHEVRON_DOWN, contentDescription = null, tint = t.textSoft, size = 12.dp)
                }
                DropdownMenu(expanded = viewportMenuOpen, onDismissRequest = { viewportMenuOpen = false }) {
                    Viewport.entries.forEach { option ->
                        DropdownMenuItem(
                            text = {
                                WorkspaceMenuText(
                                    when (option) {
                                        Viewport.DESKTOP -> "Desktop"
                                        Viewport.TABLET -> "Tablet 820×1180"
                                        Viewport.MOBILE -> "Mobile 390×844"
                                    },
                                    option.glyph,
                                )
                            },
                            onClick = {
                                viewport = option
                                viewportMenuOpen = false
                            },
                        )
                    }
                }
            }
            Spacer(Modifier.weight(1f))
            Box {
                Text(
                    "$zoom%",
                    color = t.textMuted,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = AlbertSans,
                    modifier = Modifier
                        .clip(RoundedCornerShape(OdRadius.large))
                        .clickable { zoomMenuOpen = true }
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                )
                DropdownMenu(expanded = zoomMenuOpen, onDismissRequest = { zoomMenuOpen = false }) {
                    listOf(50, 75, 100, 125, 150).forEach { value ->
                        DropdownMenuItem(
                            text = { WorkspaceMenuText("$value%", OdGlyph.SEARCH) },
                            onClick = {
                                zoom = value
                                zoomMenuOpen = false
                            },
                        )
                    }
                }
            }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(t.borderSoft))

        Box(Modifier.weight(1f).fillMaxWidth()) {
            when {
                codeMode && activeFile != null && activeContent != null -> {
                    CodeEditor(
                        fileName = activeFile!!,
                        content = activeContent,
                        onSave = { onSaveFile(activeFile!!, it) },
                    )
                }
                previewHtml != null -> {
                    PreviewCanvas(
                        html = previewHtml,
                        viewport = viewport,
                        zoom = zoom,
                        reloadKey = reloadKey,
                        onWebView = { webViewRef = it },
                    )
                }
                activeContent != null -> {
                    Column(
                        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
                    ) {
                        Text(
                            activeContent,
                            color = t.text,
                            fontSize = 12.sp,
                            lineHeight = 17.sp,
                            fontFamily = JiduMono,
                        )
                    }
                }
                else -> {
                    Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            OdIcon(OdGlyph.CODE, contentDescription = null, tint = t.textFaint, size = 36.dp)
                            Spacer(Modifier.height(10.dp))
                            Text(
                                "Open a file from Design Files",
                                color = t.textMuted,
                                fontSize = 13.sp,
                                fontFamily = AlbertSans,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Spacer(Modifier.height(3.dp))
                            Text(
                                "Generated artifacts will preview here.",
                                color = t.textSoft,
                                fontSize = 12.sp,
                                fontFamily = AlbertSans,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                    }
                }
            }
        }
    }

    if (newFileOpen) {
        var fileName by remember { mutableStateOf("untitled.html") }
        AlertDialog(
            onDismissRequest = { newFileOpen = false },
            containerColor = t.bg,
            shape = RoundedCornerShape(OdRadius.xlarge),
            title = {
                Text(
                    "New file",
                    fontFamily = AlbertSans,
                    fontWeight = FontWeight.SemiBold,
                    color = t.textStrong,
                    fontSize = 16.sp,
                )
            },
            text = { OdSearchField(fileName, { fileName = it }, "File name") },
            confirmButton = {
                Text(
                    "Create",
                    color = t.textStrong,
                    fontFamily = AlbertSans,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    modifier = Modifier.clickable {
                        val name = fileName.trim().ifBlank { "untitled.html" }
                        if (name !in project.files) {
                            onSaveFile(
                                name,
                                if (name.endsWith(".html")) {
                                    "<!doctype html>\n<html>\n<head><meta charset=\"utf-8\"><title>$name</title></head>\n<body>\n</body>\n</html>\n"
                                } else {
                                    ""
                                },
                            )
                        }
                        activeFile = name
                        codeMode = true
                        newFileOpen = false
                    }.padding(8.dp),
                )
            },
            dismissButton = {
                Text(
                    "Cancel",
                    color = t.textMuted,
                    fontFamily = AlbertSans,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    modifier = Modifier.clickable { newFileOpen = false }.padding(8.dp),
                )
            },
        )
    }
}

@Composable
private fun PreviewCanvas(
    html: String,
    viewport: Viewport,
    zoom: Int,
    reloadKey: Int,
    onWebView: (WebView) -> Unit,
) {
    val t = LocalOdTokens.current
    if (viewport == Viewport.DESKTOP) {
        // Desktop canvas is flush edge-to-edge.
        ArtifactWebView(html, zoom, reloadKey, onWebView, Modifier.fillMaxSize().background(t.bg))
        return
    }
    // Tablet/Mobile: checkerboard stage, framed device.
    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .drawBehind {
                val cell = 12.dp.toPx()
                var y = 0f
                var row = 0
                while (y < size.height) {
                    var x = 0f
                    var col = 0
                    while (x < size.width) {
                        if ((row + col) % 2 == 0) {
                            drawRect(
                                color = Color(0xFFEDEDED),
                                topLeft = Offset(x, y),
                                size = Size(cell, cell),
                            )
                        }
                        x += cell
                        col++
                    }
                    y += cell
                    row++
                }
            }
            .padding(24.dp),
        contentAlignment = Alignment.TopCenter,
    ) {
        val targetWidth = viewport.widthDp!!.dp
        val targetHeight = viewport.heightDp!!.dp
        val frameWidth = minOf(targetWidth, maxWidth)
        val frameHeight = minOf(frameWidth * (targetHeight.value / targetWidth.value), maxHeight)
        val radius = if (viewport == Viewport.MOBILE) 28.dp else 18.dp
        Box(
            Modifier
                .width(frameWidth)
                .height(frameHeight)
                .shadow(18.dp, RoundedCornerShape(radius))
                .clip(RoundedCornerShape(radius))
                .background(t.bg)
                .border(1.dp, t.border, RoundedCornerShape(radius)),
        ) {
            ArtifactWebView(html, zoom, reloadKey, onWebView, Modifier.fillMaxSize())
        }
    }
}

@Composable
private fun ArtifactWebView(
    html: String,
    zoom: Int,
    reloadKey: Int,
    onWebView: (WebView) -> Unit,
    modifier: Modifier = Modifier,
) {
    AndroidView(
        factory = { ctx ->
            WebView(ctx).apply {
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                settings.loadWithOverviewMode = true
                settings.useWideViewPort = true
                webViewClient = WebViewClient()
                onWebView(this)
            }
        },
        update = { webView ->
            onWebView(webView)
            webView.settings.textZoom = zoom
            val tag = html.hashCode() * 31 + reloadKey
            if (webView.tag != tag) {
                webView.tag = tag
                webView.loadDataWithBaseURL(
                    "https://opendesign.local/",
                    html,
                    "text/html",
                    "UTF-8",
                    null,
                )
            }
        },
        modifier = modifier,
    )
}

@Composable
private fun CodeEditor(fileName: String, content: String, onSave: (String) -> Unit) {
    val t = LocalOdTokens.current
    var text by remember(fileName, content) { mutableStateOf(content) }
    Column(Modifier.fillMaxSize().background(t.bg)) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                fileName,
                color = t.textMuted,
                fontSize = 12.sp,
                fontFamily = JiduMono,
                modifier = Modifier.weight(1f),
            )
            if (text != content) {
                OdPrimaryButton("Save", onClick = { onSave(text) })
            }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(t.borderSoft))
        BasicTextField(
            value = text,
            onValueChange = { text = it },
            textStyle = TextStyle(
                color = t.text,
                fontSize = 12.sp,
                lineHeight = 17.sp,
                fontFamily = JiduMono,
            ),
            cursorBrush = SolidColor(t.accent),
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(14.dp),
        )
    }
}

// ---------------------------------------------------------------------------
// Export helpers (standalone HTML / PDF / image / zip)
// ---------------------------------------------------------------------------

private fun shareFile(context: Context, file: File, mime: String) {
    val uri = FileProvider.getUriForFile(context, "ai.opendesign.android.files", file)
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = mime
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(intent, "Export"))
}

private fun shareTextFile(context: Context, name: String, content: String, mime: String) {
    val dir = File(context.cacheDir, "exports").apply { mkdirs() }
    val file = File(dir, name)
    file.writeText(content)
    shareFile(context, file, mime)
}

private fun shareZip(context: Context, project: Project) {
    val dir = File(context.cacheDir, "exports").apply { mkdirs() }
    val safeName = project.name.lowercase().replace(Regex("[^a-z0-9]+"), "-").trim('-')
        .ifBlank { "opendesign-project" }
    val file = File(dir, "$safeName.zip")
    ZipOutputStream(FileOutputStream(file)).use { zip ->
        for ((name, content) in project.files) {
            zip.putNextEntry(ZipEntry(name))
            zip.write(content.toByteArray(Charsets.UTF_8))
            zip.closeEntry()
        }
    }
    shareFile(context, file, "application/zip")
}

private fun printPdf(context: Context, webView: WebView, jobName: String) {
    val printManager = context.getSystemService(Context.PRINT_SERVICE) as PrintManager
    val adapter = webView.createPrintDocumentAdapter(jobName)
    printManager.print(jobName, adapter, null)
}

private fun shareWebViewImage(context: Context, webView: WebView, name: String) {
    val width = webView.width.coerceAtLeast(1)
    val height = webView.height.coerceAtLeast(1)
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    webView.draw(canvas)
    val dir = File(context.cacheDir, "exports").apply { mkdirs() }
    val safeName = name.lowercase().replace(Regex("[^a-z0-9]+"), "-").trim('-')
        .ifBlank { "opendesign" }
    val file = File(dir, "$safeName.png")
    FileOutputStream(file).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    shareFile(context, file, "image/png")
}
