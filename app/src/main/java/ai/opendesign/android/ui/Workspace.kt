package ai.opendesign.android.ui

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
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Computer
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Tablet
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.platform.LocalContext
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
private enum class Viewport(val label: String, val widthDp: Int?) {
    DESKTOP("Desktop", null),
    TABLET("Tablet 820×1180", 820),
    MOBILE("Mobile 390×844", 390),
}

/**
 * Project workspace (upstream ProjectView): chat pane + file workspace.
 * Phone adaptation: Chat/Preview switch instead of the 460px split.
 * Generation is BYOK (desktop CLIs cannot run on Android).
 */
@Composable
fun WorkspaceScreen(state: AppState, projectId: String) {
    val t = LocalOdTokens.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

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

    val current = project
    if (current == null) {
        Column(Modifier.fillMaxSize().background(t.bg).padding(20.dp)) {
            Text("Project not found.", color = t.textMuted, fontFamily = AlbertSans)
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
                if (extracted != null) pane = WorkspacePane.PREVIEW
            } catch (e: CancellationException) {
                // Stop pressed — keep whatever streamed as a partial message.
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

    // Home composer already added the first user message — start the run.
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

    Column(Modifier.fillMaxSize().background(t.accentTint)) {
        // Header: back, project name, Chat/Preview switch
        Row(
            Modifier.fillMaxWidth().background(t.bg)
                .padding(start = 12.dp, end = 16.dp, top = 14.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier.shadow(1.dp, RoundedCornerShape(OdRadius.pill))
                    .clip(RoundedCornerShape(OdRadius.pill))
                    .background(t.bg)
                    .border(1.dp, t.borderSoft, RoundedCornerShape(OdRadius.pill))
                    .clickable { state.closeProject() }
                    .padding(8.dp),
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = t.text)
            }
            Column(Modifier.weight(1f)) {
                Text(
                    current.name,
                    color = t.textStrong, fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold, fontFamily = AlbertSans,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
                Text(
                    current.kind.label + (Catalog.designSystem(context, current.designSystemId)
                        ?.let { " · ${it.name}" } ?: ""),
                    color = t.textMuted, fontSize = 12.sp,
                    fontFamily = AlbertSans, fontWeight = FontWeight.Medium,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
            Row(
                Modifier.clip(RoundedCornerShape(OdRadius.pill)).background(t.bgSubtle).padding(3.dp),
            ) {
                PaneTab("Chat", pane == WorkspacePane.CHAT) { pane = WorkspacePane.CHAT }
                PaneTab("Preview", pane == WorkspacePane.PREVIEW) { pane = WorkspacePane.PREVIEW }
            }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(t.borderSoft))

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
}

@Composable
private fun PaneTab(label: String, selected: Boolean, onClick: () -> Unit) {
    val t = LocalOdTokens.current
    Box(
        Modifier
            .shadow(if (selected) 1.dp else 0.dp, RoundedCornerShape(OdRadius.pill))
            .clip(RoundedCornerShape(OdRadius.pill))
            .background(if (selected) t.bg else t.bgSubtle)
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 7.dp),
    ) {
        Text(
            label,
            color = if (selected) t.textStrong else t.textMuted,
            fontSize = 13.sp, fontWeight = FontWeight.SemiBold, fontFamily = AlbertSans,
        )
    }
}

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
    onOpenPreview: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val t = LocalOdTokens.current
    val context = LocalContext.current
    val listState = rememberLazyListState()
    val dsName = remember(project.designSystemId) {
        Catalog.designSystem(context, project.designSystemId)?.name
    }

    LaunchedEffect(project.messages.size, streamingText) {
        val count = project.messages.size + if (streamingText != null) 1 else 0
        if (count > 0) listState.animateScrollToItem(count - 1)
    }

    Column(modifier.fillMaxWidth()) {
        if (project.messages.isEmpty() && streamingText == null) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        "Creations will appear here",
                        color = t.textMuted, fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold, fontFamily = AlbertSans,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Describe what you want to generate below.",
                        color = t.textSoft, fontSize = 13.sp, fontFamily = AlbertSans,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 16.dp),
            ) {
                items(project.messages, key = { it.id }) { message ->
                    MessageBubble(message, onOpenPreview)
                    Spacer(Modifier.height(14.dp))
                }
                if (streamingText != null) {
                    item(key = "streaming") {
                        StreamingBubble(streamingText)
                        Spacer(Modifier.height(14.dp))
                    }
                }
            }
        }

        if (error != null) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .clip(RoundedCornerShape(OdRadius.large))
                    .background(t.red.copy(alpha = 0.08f))
                    .border(1.dp, t.red.copy(alpha = 0.3f), RoundedCornerShape(OdRadius.large))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    error,
                    color = t.red, fontSize = 13.sp, lineHeight = 18.sp,
                    fontFamily = AlbertSans, fontWeight = FontWeight.Medium,
                    modifier = Modifier.weight(1f),
                )
                if (error.contains("Settings")) {
                    Spacer(Modifier.width(10.dp))
                    Text(
                        "Open Settings",
                        color = t.red, fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold, fontFamily = AlbertSans,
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
                sendEnabled = draft.isNotBlank() && !sending,
                designSystemLabel = dsName ?: "Style · Auto",
                onPickDesignSystem = onPickDesignSystem,
                executionLabel = "BYOK · ${state.settings.model.ifBlank { "default" }}",
                onExecutionClick = { state.go(Destination.SETTINGS) },
                sending = sending,
                onStop = onStop,
            )
        }
    }
}

@Composable
private fun MessageBubble(message: ChatMessage, onOpenPreview: () -> Unit) {
    val t = LocalOdTokens.current
    Column(Modifier.fillMaxWidth()) {
        Text(
            if (message.role == MessageRole.USER) "You" else "OpenDesign",
            color = t.textSoft, fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold, fontFamily = AlbertSans,
        )
        Spacer(Modifier.height(4.dp))
        if (message.role == MessageRole.USER) {
            Box(
                Modifier
                    .clip(RoundedCornerShape(OdRadius.xxlarge))
                    .background(t.bgSubtle)
                    .padding(horizontal = 15.dp, vertical = 11.dp),
            ) {
                Text(
                    message.content,
                    color = t.textStrong, fontSize = 13.sp, lineHeight = 19.sp,
                    fontFamily = AlbertSans, fontWeight = FontWeight.Medium,
                )
            }
        } else {
            Text(
                message.content,
                color = t.text, fontSize = 13.sp, lineHeight = 20.sp,
                fontFamily = AlbertSans, fontWeight = FontWeight.Medium,
            )
            if (message.artifactHtml != null) {
                Spacer(Modifier.height(10.dp))
                Row(
                    Modifier
                        .clip(RoundedCornerShape(OdRadius.xlarge))
                        .border(1.dp, t.borderSoft, RoundedCornerShape(OdRadius.xlarge))
                        .clickable { onOpenPreview() }
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Filled.Visibility, contentDescription = null, tint = t.brandInk, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text("HTML page", color = t.textStrong, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, fontFamily = AlbertSans)
                        Text("Open preview", color = t.textMuted, fontSize = 12.sp, fontFamily = AlbertSans, fontWeight = FontWeight.Medium)
                    }
                }
            }
        }
    }
}

@Composable
private fun StreamingBubble(text: String) {
    val t = LocalOdTokens.current
    val split = remember(text) { splitStreamingArtifact(text) }
    Column(Modifier.fillMaxWidth()) {
        Text(
            "OpenDesign",
            color = t.textSoft, fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold, fontFamily = AlbertSans,
        )
        Spacer(Modifier.height(4.dp))
        if (split.head.isNotBlank()) {
            Text(
                split.head,
                color = t.text, fontSize = 13.sp, lineHeight = 20.sp,
                fontFamily = AlbertSans, fontWeight = FontWeight.Medium,
            )
            Spacer(Modifier.height(8.dp))
        }
        if (split.liveHtml != null) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(OdRadius.xlarge))
                    .background(t.bgPanel)
                    .border(1.dp, t.borderSoft, RoundedCornerShape(OdRadius.xlarge))
                    .padding(14.dp),
            ) {
                Column {
                    Text(
                        "Generating ${split.liveTitle.ifBlank { "artifact" }}…",
                        color = t.brandInk, fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold, fontFamily = AlbertSans,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "${split.liveHtml.length} characters received",
                        color = t.textMuted, fontSize = 12.sp, fontFamily = JiduMono,
                    )
                }
            }
        } else if (split.head.isBlank()) {
            Text(
                "Thinking…",
                color = t.textMuted, fontSize = 13.sp,
                fontFamily = AlbertSans, fontWeight = FontWeight.Medium,
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Preview pane: file tabs, Preview/Code, viewport switcher, export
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
    var exportOpen by remember { mutableStateOf(false) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    val liveHtml = remember(streamingText) {
        streamingText?.let { splitStreamingArtifact(it).liveHtml }
    }
    val activeContent = activeFile?.let { project.files[it] }
    val previewHtml = liveHtml ?: activeContent?.takeIf { activeFile?.endsWith(".html") == true }

    Column(modifier.fillMaxWidth()) {
        // File tab bar
        Row(
            Modifier.fillMaxWidth().background(t.bg).horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (fileNames.isEmpty()) {
                Text(
                    "Design Files — creations will appear here",
                    color = t.textMuted, fontSize = 13.sp,
                    fontFamily = AlbertSans, fontWeight = FontWeight.Medium,
                )
            }
            fileNames.forEach { name ->
                val selected = name == activeFile
                Box(
                    Modifier
                        .shadow(if (selected) 1.dp else 0.dp, RoundedCornerShape(10.dp))
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (selected) t.bgSubtle else t.bg)
                        .clickable { activeFile = name }
                        .padding(horizontal = 13.dp, vertical = 8.dp),
                ) {
                    Text(
                        name,
                        color = if (selected) t.textStrong else t.textMuted,
                        fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                        fontFamily = JiduMono,
                    )
                }
                Spacer(Modifier.width(4.dp))
            }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(t.borderSoft))

        // Toolbar: Preview/Code, viewport, export
        Row(
            Modifier.fillMaxWidth().background(t.bg).padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                Modifier.clip(RoundedCornerShape(OdRadius.pill)).background(t.bgSubtle).padding(3.dp),
            ) {
                PaneTab("Preview", !codeMode) { codeMode = false }
                PaneTab("Code", codeMode) { codeMode = true }
            }
            Spacer(Modifier.width(8.dp))
            ViewportButton(Icons.Filled.Computer, "Desktop", viewport == Viewport.DESKTOP) {
                viewport = Viewport.DESKTOP
            }
            ViewportButton(Icons.Filled.Tablet, "Tablet 820×1180", viewport == Viewport.TABLET) {
                viewport = Viewport.TABLET
            }
            ViewportButton(Icons.Filled.PhoneAndroid, "Mobile 390×844", viewport == Viewport.MOBILE) {
                viewport = Viewport.MOBILE
            }
            Spacer(Modifier.weight(1f))
            Box {
                OdGhostButton("Export ⌄", onClick = { exportOpen = true })
                DropdownMenu(expanded = exportOpen, onDismissRequest = { exportOpen = false }) {
                    DropdownMenuItem(
                        text = { Text("Export as standalone HTML", fontFamily = AlbertSans, fontSize = 13.sp) },
                        onClick = {
                            exportOpen = false
                            activeFile?.let { name ->
                                project.files[name]?.let { shareTextFile(context, name, it, "text/html") }
                            }
                        },
                    )
                    DropdownMenuItem(
                        text = { Text("Export as PDF", fontFamily = AlbertSans, fontSize = 13.sp) },
                        onClick = {
                            exportOpen = false
                            webViewRef?.let { printPdf(context, it, project.name) }
                        },
                    )
                    DropdownMenuItem(
                        text = { Text("Export as image", fontFamily = AlbertSans, fontSize = 13.sp) },
                        onClick = {
                            exportOpen = false
                            webViewRef?.let { shareWebViewImage(context, it, project.name) }
                        },
                    )
                    DropdownMenuItem(
                        text = { Text("Download as .zip", fontFamily = AlbertSans, fontSize = 13.sp) },
                        onClick = {
                            exportOpen = false
                            shareZip(context, project)
                        },
                    )
                }
            }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(t.borderSoft))

        Box(Modifier.weight(1f).fillMaxWidth().background(t.bgPanel)) {
            when {
                codeMode && activeFile != null && activeContent != null -> {
                    CodeEditor(
                        fileName = activeFile!!,
                        content = activeContent,
                        onSave = { onSaveFile(activeFile!!, it) },
                    )
                }
                previewHtml != null -> {
                    val widthMod = viewport.widthDp?.let { Modifier.width(it.dp) } ?: Modifier.fillMaxWidth()
                    Box(
                        Modifier.fillMaxSize().horizontalScroll(rememberScrollState()),
                        contentAlignment = Alignment.TopCenter,
                    ) {
                        AndroidView(
                            factory = { ctx ->
                                WebView(ctx).apply {
                                    settings.javaScriptEnabled = true
                                    settings.domStorageEnabled = true
                                    settings.loadWithOverviewMode = true
                                    settings.useWideViewPort = true
                                    webViewClient = WebViewClient()
                                    webViewRef = this
                                }
                            },
                            update = { webView ->
                                webViewRef = webView
                                val tag = previewHtml.hashCode()
                                if (webView.tag != tag) {
                                    webView.tag = tag
                                    webView.loadDataWithBaseURL(
                                        "https://opendesign.local/",
                                        previewHtml,
                                        "text/html",
                                        "UTF-8",
                                        null,
                                    )
                                }
                            },
                            modifier = widthMod.fillMaxSize().background(t.bg),
                        )
                    }
                }
                activeContent != null -> {
                    Column(
                        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
                    ) {
                        Text(
                            activeContent,
                            color = t.text, fontSize = 12.sp, lineHeight = 17.sp,
                            fontFamily = JiduMono,
                        )
                    }
                }
                else -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Filled.Code, contentDescription = null, tint = t.textFaint, modifier = Modifier.size(36.dp))
                            Spacer(Modifier.height(10.dp))
                            Text(
                                "Open a file from Design Files",
                                color = t.textMuted, fontSize = 13.sp,
                                fontFamily = AlbertSans, fontWeight = FontWeight.Medium,
                            )
                            Text(
                                "Generated artifacts will preview here.",
                                color = t.textSoft, fontSize = 12.sp,
                                fontFamily = AlbertSans, fontWeight = FontWeight.Medium,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ViewportButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val t = LocalOdTokens.current
    Box(
        Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) t.bgSubtle else t.bg)
            .clickable { onClick() }
            .padding(9.dp),
    ) {
        Icon(
            icon,
            contentDescription = description,
            tint = if (selected) t.textStrong else t.textMuted,
            modifier = Modifier.size(18.dp),
        )
    }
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
            Text(fileName, color = t.textMuted, fontSize = 12.sp, fontFamily = JiduMono, modifier = Modifier.weight(1f))
            if (text != content) {
                OdPrimaryButton("Save", onClick = { onSave(text) })
            }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(t.borderSoft))
        androidx.compose.foundation.text.BasicTextField(
            value = text,
            onValueChange = { text = it },
            textStyle = androidx.compose.ui.text.TextStyle(
                color = t.text, fontSize = 12.sp, lineHeight = 17.sp, fontFamily = JiduMono,
            ),
            cursorBrush = androidx.compose.ui.graphics.SolidColor(t.accent),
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
