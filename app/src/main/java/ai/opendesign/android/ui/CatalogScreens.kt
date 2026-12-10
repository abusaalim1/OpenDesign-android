package ai.opendesign.android.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ai.opendesign.android.data.ArtifactKind
import ai.opendesign.android.data.Catalog
import ai.opendesign.android.data.DesignSystemEntry
import ai.opendesign.android.data.Project
import ai.opendesign.android.data.SkillEntry
import ai.opendesign.android.ui.theme.AlbertSans
import ai.opendesign.android.ui.theme.JiduMono
import ai.opendesign.android.ui.theme.LocalOdTokens
import ai.opendesign.android.ui.theme.OdRadius
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

/**
 * Catalog screens measured from desktop (desktop-spec/catalog.md):
 * plain-text scope pills, surfaceless 16:9 cards, master–detail design
 * systems, plugin rows with monogram tiles, green Community type tabs.
 * Phone adaptations only where the desktop grid cannot fit.
 */

private fun formatDate(ms: Long): String =
    SimpleDateFormat("MMM d, yyyy", Locale.US).format(Date(ms))

@Composable
private fun PageHeader(
    title: String,
    titleSize: Int = 20,
    action: @Composable (() -> Unit)? = null,
) {
    val t = LocalOdTokens.current
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            title,
            color = t.textStrong,
            fontSize = titleSize.sp,
            lineHeight = (titleSize * 1.25f).sp,
            letterSpacing = (-0.2).sp,
            fontWeight = FontWeight.SemiBold,
            fontFamily = AlbertSans,
            modifier = Modifier.weight(1f),
        )
        if (action != null) {
            Spacer(Modifier.width(16.dp))
            action()
        }
    }
}

/** Plain text pill, no track (DS scopes / plugin scopes / categories). */
@Composable
private fun TextPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    height: Int = 34,
    fontSize: Int = 14,
    horizontalPadding: Int = 14,
    count: Int? = null,
    activeShadow: Boolean = false,
) {
    val t = LocalOdTokens.current
    Row(
        Modifier
            .height(height.dp)
            .then(
                if (selected && activeShadow) {
                    Modifier.shadow(1.dp, RoundedCornerShape(OdRadius.pill))
                } else {
                    Modifier
                },
            )
            .clip(RoundedCornerShape(OdRadius.pill))
            .background(if (selected) t.bg else Color.Transparent)
            .clickable { onClick() }
            .padding(horizontal = horizontalPadding.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            label,
            color = if (selected) t.accent else t.textMuted,
            fontSize = fontSize.sp,
            fontWeight = FontWeight.SemiBold,
            fontFamily = AlbertSans,
            maxLines = 1,
            softWrap = false,
        )
        if (count != null) {
            Text(
                count.toString(),
                color = if (selected) t.accent else t.textFaint,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                fontFamily = AlbertSans,
            )
        }
    }
}

@Composable
private fun MenuItemText(label: String, color: Color? = null, glyph: String? = null) {
    val t = LocalOdTokens.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(9.dp),
    ) {
        if (glyph != null) {
            OdIcon(glyph, contentDescription = null, tint = t.textMuted, size = 16.dp)
        }
        Text(
            label,
            fontFamily = AlbertSans,
            fontWeight = FontWeight.Medium,
            fontSize = 13.sp,
            color = color ?: t.text,
        )
    }
}

@Composable
private fun InfoDialog(title: String, body: String, onDismiss: () -> Unit) {
    val t = LocalOdTokens.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = t.bg,
        shape = RoundedCornerShape(OdRadius.xlarge),
        title = {
            Text(
                title,
                fontFamily = AlbertSans,
                fontWeight = FontWeight.SemiBold,
                color = t.textStrong,
                fontSize = 16.sp,
            )
        },
        text = {
            Text(
                body,
                color = t.textMuted,
                fontSize = 13.sp,
                lineHeight = 19.sp,
                fontFamily = AlbertSans,
                fontWeight = FontWeight.Medium,
            )
        },
        confirmButton = {
            Text(
                "Close",
                color = t.textStrong,
                fontFamily = AlbertSans,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp,
                modifier = Modifier.clickable { onDismiss() }.padding(8.dp),
            )
        },
    )
}

// ---------------------------------------------------------------------------
// All projects — RecentProjectsStrip: 24px title, collection text pills,
// kind filter + display menu, surfaceless 16:9 cover cards.
// ---------------------------------------------------------------------------

@Composable
fun AllProjectsScreen(state: AppState) {
    val t = LocalOdTokens.current
    val wide = LocalConfiguration.current.screenWidthDp >= 600
    var query by remember { mutableStateOf("") }
    var searchOpen by remember { mutableStateOf(false) }
    var collection by remember { mutableStateOf("recent") }
    var kindFilter by remember { mutableStateOf<ArtifactKind?>(null) }
    var kindMenuOpen by remember { mutableStateOf(false) }
    var displayMenuOpen by remember { mutableStateOf(false) }
    var sortMode by remember { mutableStateOf("newest") }
    var renameTarget by remember { mutableStateOf<Project?>(null) }
    var deleteTarget by remember { mutableStateOf<Project?>(null) }

    val kindOptions = listOf(
        null to "Any type",
        ArtifactKind.PROTOTYPE to "Prototype",
        ArtifactKind.DECK to "Slides",
        ArtifactKind.OTHER to "Document",
        ArtifactKind.IMAGE to "Image",
        ArtifactKind.VIDEO to "Video",
        ArtifactKind.AUDIO to "Audio",
        ArtifactKind.TEMPLATE to "Template",
        ArtifactKind.BRAND to "Design System",
    )

    val projects = state.projects
        .filter { query.isBlank() || it.name.contains(query, ignoreCase = true) }
        .filter { kindFilter == null || it.kind == kindFilter }
        .let { list ->
            when (sortMode) {
                "oldest" -> list.sortedBy { it.updatedAt }
                "name" -> list.sortedBy { it.name.lowercase() }
                else -> list.sortedByDescending { it.updatedAt }
            }
        }

    Column(
        Modifier
            .fillMaxSize()
            .padding(start = if (wide) 24.dp else 16.dp, end = if (wide) 24.dp else 16.dp, top = 24.dp),
    ) {
        PageHeader("All projects", titleSize = 24)
        Spacer(Modifier.height(24.dp))

        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            // Collection tabs: hover = selected grey pill, 39px.
            listOf("recent" to "Recently viewed", "personal" to "Personal projects").forEach { (id, label) ->
                val selected = collection == id
                Box(
                    Modifier
                        .height(39.dp)
                        .clip(RoundedCornerShape(OdRadius.pill))
                        .background(if (selected) t.bgSubtle else Color.Transparent)
                        .clickable { collection = id }
                        .padding(horizontal = 12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        label,
                        color = if (selected) t.textStrong else t.textMuted,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = AlbertSans,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
            Spacer(Modifier.weight(1f))
            // Search is a phone feature-preservation adaptation (desktop has
            // no search here); collapsed to a 39px circle like the display btn.
            Box(
                Modifier
                    .size(39.dp)
                    .clip(CircleShape)
                    .border(1.dp, t.border, CircleShape)
                    .background(if (searchOpen) t.bgSubtle else Color.Transparent)
                    .clickable { searchOpen = !searchOpen },
                contentAlignment = Alignment.Center,
            ) {
                OdIcon(OdGlyph.SEARCH, contentDescription = "Search projects", tint = t.textMuted, size = 16.dp)
            }
            Spacer(Modifier.width(8.dp))
            Box {
                Row(
                    Modifier
                        .height(39.dp)
                        .clip(RoundedCornerShape(OdRadius.pill))
                        .border(1.dp, t.border, RoundedCornerShape(OdRadius.pill))
                        .clickable { kindMenuOpen = true }
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        kindOptions.first { it.first == kindFilter }.second,
                        color = t.text,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = AlbertSans,
                        maxLines = 1,
                        softWrap = false,
                    )
                    OdIcon(OdGlyph.CHEVRON_DOWN, contentDescription = null, tint = t.textSoft, size = 13.dp)
                }
                DropdownMenu(expanded = kindMenuOpen, onDismissRequest = { kindMenuOpen = false }) {
                    kindOptions.forEach { (kind, label) ->
                        DropdownMenuItem(
                            text = { MenuItemText(label) },
                            onClick = {
                                kindFilter = kind
                                kindMenuOpen = false
                            },
                        )
                    }
                }
            }
            Spacer(Modifier.width(8.dp))
            Box {
                Box(
                    Modifier
                        .size(39.dp)
                        .clip(CircleShape)
                        .border(1.dp, t.border, CircleShape)
                        .background(if (displayMenuOpen) t.bgSubtle else Color.Transparent)
                        .clickable { displayMenuOpen = true },
                    contentAlignment = Alignment.Center,
                ) {
                    OdIcon(OdGlyph.MORE_H, contentDescription = "Display options", tint = t.textMuted, size = 16.dp)
                }
                DropdownMenu(expanded = displayMenuOpen, onDismissRequest = { displayMenuOpen = false }) {
                    listOf(
                        "newest" to "Newest first",
                        "oldest" to "Oldest first",
                        "name" to "Name",
                    ).forEach { (id, label) ->
                        DropdownMenuItem(
                            text = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    if (sortMode == id) {
                                        OdIcon(OdGlyph.CHECK, contentDescription = null, tint = t.accent, size = 13.dp)
                                    } else {
                                        Spacer(Modifier.width(13.dp))
                                    }
                                    MenuItemText(label)
                                }
                            },
                            onClick = {
                                sortMode = id
                                displayMenuOpen = false
                            },
                        )
                    }
                }
            }
        }

        if (searchOpen) {
            Spacer(Modifier.height(12.dp))
            OdSearchField(query, { query = it }, "Search projects", Modifier.fillMaxWidth())
        }
        Spacer(Modifier.height(12.dp))

        if (projects.isEmpty()) {
            EmptyState(
                if (state.projects.isEmpty()) {
                    "No projects yet — type a prompt on Home to start one."
                } else {
                    "No projects match your search."
                },
            )
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(if (wide) 4 else 2),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 48.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                items(projects, key = { it.id }) { project ->
                    ProjectCard(
                        project = project,
                        onOpen = { state.openProject(project) },
                        onRename = { renameTarget = project },
                        onDuplicate = {
                            val now = System.currentTimeMillis()
                            state.projectStore.save(
                                project.copy(
                                    id = UUID.randomUUID().toString(),
                                    name = project.name + " copy",
                                    createdAt = now,
                                    updatedAt = now,
                                ),
                            )
                            state.refreshProjects()
                        },
                        onDelete = { deleteTarget = project },
                    )
                }
            }
        }
    }

    renameTarget?.let { project ->
        var name by remember(project.id) { mutableStateOf(project.name) }
        AlertDialog(
            onDismissRequest = { renameTarget = null },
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
                        if (name.isNotBlank()) {
                            state.projectStore.save(
                                project.copy(name = name.trim(), updatedAt = System.currentTimeMillis()),
                            )
                            state.refreshProjects()
                        }
                        renameTarget = null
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
                    modifier = Modifier.clickable { renameTarget = null }.padding(8.dp),
                )
            },
        )
    }
    deleteTarget?.let { project ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            containerColor = t.bg,
            shape = RoundedCornerShape(OdRadius.xlarge),
            title = {
                Text(
                    "Delete \"${project.name}\"?",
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
                        state.projectStore.delete(project.id)
                        state.refreshProjects()
                        deleteTarget = null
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
                    modifier = Modifier.clickable { deleteTarget = null }.padding(8.dp),
                )
            },
        )
    }
}

@Composable
private fun ProjectCard(
    project: Project,
    onOpen: () -> Unit,
    onRename: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit,
) {
    val t = LocalOdTokens.current
    var menuOpen by remember { mutableStateOf(false) }
    val coverIndex = remember(project.id) {
        (project.id.hashCode() and 0x7fffffff) % 12
    }
    Column(Modifier.fillMaxWidth()) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(OdRadius.xxlarge))
                .background(
                    Brush.linearGradient(listOf(t.bgSubtle, t.bgPanel)),
                )
                .border(
                    1.dp,
                    Color(0x14494949),
                    RoundedCornerShape(OdRadius.xxlarge),
                )
                .clickable { onOpen() },
        ) {
            if (project.files.isNotEmpty()) {
                AssetImage(
                    path = "mock-covers/cover-$coverIndex.jpg",
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                )
            } else {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        project.name.trim().take(1).uppercase().ifBlank { "O" },
                        color = t.textSoft,
                        fontSize = 32.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = AlbertSans,
                        letterSpacing = (-0.64).sp,
                    )
                }
            }
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp),
            ) {
                Box(
                    Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(t.bgPanel)
                        .clickable { menuOpen = true },
                    contentAlignment = Alignment.Center,
                ) {
                    OdIcon(OdGlyph.MORE_H, contentDescription = "More actions", tint = t.textMuted, size = 14.dp)
                }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    DropdownMenuItem(
                        text = { MenuItemText("Rename", glyph = OdGlyph.EDIT) },
                        onClick = { menuOpen = false; onRename() },
                    )
                    DropdownMenuItem(
                        text = { MenuItemText("Duplicate project", glyph = OdGlyph.COPY) },
                        onClick = { menuOpen = false; onDuplicate() },
                    )
                    DropdownMenuItem(
                        text = { MenuItemText("Delete", color = t.red, glyph = OdGlyph.DELETE) },
                        onClick = { menuOpen = false; onDelete() },
                    )
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            project.name,
            color = t.text,
            fontSize = 13.sp,
            lineHeight = 16.sp,
            fontWeight = FontWeight.SemiBold,
            fontFamily = AlbertSans,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.clickable { onOpen() },
        )
        Spacer(Modifier.height(4.dp))
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .size(16.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF1A1917)),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    "O",
                    color = Color.White,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = AlbertSans,
                )
            }
            Spacer(Modifier.width(4.dp))
            Text(
                formatDate(project.updatedAt),
                color = t.textSoft,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                fontFamily = AlbertSans,
                maxLines = 1,
                modifier = Modifier.weight(1f),
            )
            Row(
                Modifier
                    .clip(RoundedCornerShape(OdRadius.pill))
                    .background(t.bgSubtle)
                    .padding(horizontal = 7.dp, vertical = 1.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                OdIcon(
                    when (project.kind) {
                        ArtifactKind.DECK -> OdGlyph.KEYNOTE
                        ArtifactKind.IMAGE -> OdGlyph.IMAGE
                        ArtifactKind.VIDEO -> OdGlyph.VIDEO
                        ArtifactKind.AUDIO -> OdGlyph.MUSIC
                        ArtifactKind.BRAND -> OdGlyph.PALETTE
                        ArtifactKind.TEMPLATE -> OdGlyph.STACK
                        ArtifactKind.OTHER -> OdGlyph.FILE_TEXT
                        ArtifactKind.PROTOTYPE -> OdGlyph.ARTBOARD
                    },
                    contentDescription = null,
                    tint = t.textStrong,
                    size = 12.dp,
                )
                Text(
                    when (project.kind) {
                        ArtifactKind.DECK -> "Slides"
                        ArtifactKind.OTHER -> "Document"
                        else -> project.kind.label
                    },
                    color = t.textStrong,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = AlbertSans,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Design systems — master–detail (304px list | detail on wide; list →
// full-surface detail on phone, same components).
// ---------------------------------------------------------------------------

@Composable
fun DesignSystemsScreen(state: AppState) {
    val t = LocalOdTokens.current
    val context = LocalContext.current
    val wide = LocalConfiguration.current.screenWidthDp >= 600
    val systems = remember { Catalog.designSystems(context) }
    var scope by remember { mutableStateOf("official") }
    var query by remember { mutableStateOf("") }
    var category by remember { mutableStateOf<String?>(null) }
    var categoryMenuOpen by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf<DesignSystemEntry?>(null) }
    var detailOpen by remember { mutableStateOf(false) }
    var createInfoOpen by remember { mutableStateOf(false) }

    val categories = remember(systems) {
        systems.map { it.category }.filter { it.isNotBlank() }.distinct().sorted()
    }
    val filtered = systems.filter {
        (query.isBlank() || it.name.contains(query, ignoreCase = true) ||
            it.description.contains(query, ignoreCase = true) ||
            it.category.contains(query, ignoreCase = true)) &&
            (category == null || it.category == category)
    }
    val detail = selected ?: filtered.firstOrNull()

    if (!wide && detailOpen && detail != null) {
        DesignSystemDetail(
            ds = detail,
            isDefault = state.settings.defaultDesignSystemId == detail.id,
            onBack = { detailOpen = false },
            onUse = {
                state.saveSettings(state.settings.copy(defaultDesignSystemId = detail.id))
                state.go(Destination.HOME)
            },
            onToggleDefault = {
                state.saveSettings(
                    state.settings.copy(
                        defaultDesignSystemId =
                            if (state.settings.defaultDesignSystemId == detail.id) null else detail.id,
                    ),
                )
            },
        )
        return
    }

    Column(
        Modifier
            .fillMaxSize()
            .padding(start = if (wide) 24.dp else 16.dp, end = if (wide) 24.dp else 16.dp, top = 24.dp),
    ) {
        PageHeader("Design systems") {
            // + Create: primary pill, min-width 104, height 36.
            Row(
                Modifier
                    .height(36.dp)
                    .clip(RoundedCornerShape(OdRadius.pill))
                    .background(t.textStrong)
                    .clickable { createInfoOpen = true }
                    .padding(horizontal = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OdIcon(OdGlyph.PLUS, contentDescription = null, tint = t.bg, size = 15.dp)
                Text(
                    "Create",
                    color = t.bg,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = AlbertSans,
                )
            }
        }
        Spacer(Modifier.height(16.dp))

        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            TextPill("Your systems", scope == "yours", { scope = "yours" }, count = 0)
            TextPill("Official presets", scope == "official", { scope = "official" }, count = systems.size)
        }
        Spacer(Modifier.height(12.dp))
        // Search pill (desktop expands from a 36px circle; phone shows it open).
        Row(
            Modifier
                .fillMaxWidth()
                .height(36.dp)
                .clip(RoundedCornerShape(OdRadius.pill))
                .background(t.bg)
                .border(1.dp, t.border, RoundedCornerShape(OdRadius.pill))
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OdIcon(OdGlyph.SEARCH, contentDescription = null, tint = t.textMuted, size = 15.dp)
            Spacer(Modifier.width(8.dp))
            Box(Modifier.weight(1f)) {
                if (query.isEmpty()) {
                    Text(
                        "Search design systems…",
                        color = t.textFaint,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        fontFamily = AlbertSans,
                        maxLines = 1,
                    )
                }
                androidx.compose.foundation.text.BasicTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    textStyle = androidx.compose.ui.text.TextStyle(
                        color = t.text,
                        fontSize = 13.sp,
                        fontFamily = AlbertSans,
                        fontWeight = FontWeight.Medium,
                    ),
                    cursorBrush = androidx.compose.ui.graphics.SolidColor(t.accent),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (query.isNotEmpty()) {
                OdIcon(
                    OdGlyph.CLOSE,
                    contentDescription = "Clear",
                    tint = t.textSoft,
                    size = 14.dp,
                    modifier = Modifier.clickable { query = "" }.padding(4.dp),
                )
            }
        }

        if (scope == "yours") {
            EmptyState("No design systems of your own yet. Official presets work fully on-device.")
        } else {
            Spacer(Modifier.height(12.dp))
            Box {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = 32.dp)
                        .clip(RoundedCornerShape(OdRadius.medium))
                        .border(1.dp, t.border, RoundedCornerShape(OdRadius.medium))
                        .clickable { categoryMenuOpen = true }
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        category ?: "All categories",
                        color = t.text,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        fontFamily = AlbertSans,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    OdIcon(OdGlyph.CHEVRON_DOWN, contentDescription = null, tint = t.textSoft, size = 13.dp)
                }
                DropdownMenu(expanded = categoryMenuOpen, onDismissRequest = { categoryMenuOpen = false }) {
                    DropdownMenuItem(
                        text = { MenuItemText("All categories") },
                        onClick = { category = null; categoryMenuOpen = false },
                    )
                    categories.forEach { cat ->
                        DropdownMenuItem(
                            text = { MenuItemText(cat) },
                            onClick = { category = cat; categoryMenuOpen = false },
                        )
                    }
                }
            }
            Spacer(Modifier.height(12.dp))

            if (filtered.isEmpty()) {
                EmptyState("No design systems match your search.")
            } else if (wide) {
                Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                    LazyColumn(Modifier.width(304.dp).fillMaxHeight()) {
                        items(filtered, key = { it.id }) { ds ->
                            DesignSystemRow(
                                ds = ds,
                                active = detail?.id == ds.id,
                                isDefault = state.settings.defaultDesignSystemId == ds.id,
                                onClick = { selected = ds },
                            )
                            Spacer(Modifier.height(8.dp))
                        }
                        item { Spacer(Modifier.height(48.dp)) }
                    }
                    if (detail != null) {
                        Box(Modifier.weight(1f).fillMaxHeight()) {
                            DesignSystemDetail(
                                ds = detail,
                                isDefault = state.settings.defaultDesignSystemId == detail.id,
                                onBack = null,
                                onUse = {
                                    state.saveSettings(
                                        state.settings.copy(defaultDesignSystemId = detail.id),
                                    )
                                    state.go(Destination.HOME)
                                },
                                onToggleDefault = {
                                    state.saveSettings(
                                        state.settings.copy(
                                            defaultDesignSystemId =
                                                if (state.settings.defaultDesignSystemId == detail.id) {
                                                    null
                                                } else {
                                                    detail.id
                                                },
                                        ),
                                    )
                                },
                            )
                        }
                    }
                }
            } else {
                LazyColumn(Modifier.fillMaxSize()) {
                    items(filtered, key = { it.id }) { ds ->
                        DesignSystemRow(
                            ds = ds,
                            active = selected?.id == ds.id,
                            isDefault = state.settings.defaultDesignSystemId == ds.id,
                            onClick = {
                                selected = ds
                                detailOpen = true
                            },
                        )
                        Spacer(Modifier.height(8.dp))
                    }
                    item { Spacer(Modifier.height(48.dp)) }
                }
            }
        }
    }

    if (createInfoOpen) {
        InfoDialog(
            title = "Create design system",
            body = "Custom design systems are authored with the desktop agent. " +
                "On Android, pick one of the ${systems.size} official presets — " +
                "it applies to new chats from Home and the workspace composer.",
            onDismiss = { createInfoOpen = false },
        )
    }
}

@Composable
private fun DesignSystemRow(
    ds: DesignSystemEntry,
    active: Boolean,
    isDefault: Boolean,
    onClick: () -> Unit,
) {
    val t = LocalOdTokens.current
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(OdRadius.large))
            .background(if (active) t.bg else Color.Transparent)
            .border(
                1.dp,
                if (active) t.border else Color.Transparent,
                RoundedCornerShape(OdRadius.large),
            )
            .clickable { onClick() }
            .padding(horizontal = 6.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // 40×40 thumb, radius 4: swatch strip of the system's colours.
        Row(
            Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(OdRadius.medium))
                .background(t.bg)
                .border(1.dp, t.border, RoundedCornerShape(OdRadius.medium)),
        ) {
            val swatches = ds.colors.mapNotNull { parseHexColor(it) }.take(4)
            if (swatches.isEmpty()) {
                Box(
                    Modifier.fillMaxSize().background(t.bgMuted),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        ds.name.take(1).uppercase(),
                        color = t.textSoft,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = AlbertSans,
                    )
                }
            } else {
                swatches.forEach { color ->
                    Box(Modifier.weight(1f).fillMaxHeight().background(color))
                }
            }
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    ds.name,
                    color = t.textStrong,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = AlbertSans,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (isDefault) {
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(OdRadius.pill))
                            .background(t.accentTint)
                            .padding(horizontal = 7.dp, vertical = 1.dp),
                    ) {
                        Text(
                            "CHAT DEFAULT",
                            color = t.accent,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = AlbertSans,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
            }
            Text(
                ds.category.ifBlank { "Official preset" },
                color = t.textMuted,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                fontFamily = AlbertSans,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Box(
            Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(t.green),
        )
    }
}

@Composable
private fun DesignSystemDetail(
    ds: DesignSystemEntry,
    isDefault: Boolean,
    onBack: (() -> Unit)?,
    onUse: () -> Unit,
    onToggleDefault: () -> Unit,
) {
    val t = LocalOdTokens.current
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 16.dp),
    ) {
        if (onBack != null) {
            Row(
                Modifier
                    .clip(RoundedCornerShape(OdRadius.pill))
                    .clickable { onBack() }
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                OdIcon(OdGlyph.ARROW_LEFT, contentDescription = "Back", tint = t.textMuted, size = 15.dp)
                Text(
                    "Design systems",
                    color = t.textMuted,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = AlbertSans,
                )
            }
            Spacer(Modifier.height(12.dp))
        }
        Text(
            ds.name,
            color = t.textStrong,
            fontSize = 20.sp,
            lineHeight = 24.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = AlbertSans,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            ds.category,
            color = t.textMuted,
            fontSize = 14.sp,
            lineHeight = 21.sp,
            fontWeight = FontWeight.Medium,
            fontFamily = AlbertSans,
        )
        Spacer(Modifier.height(14.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Edit-with-agent style action: black, radius 4, height 34.
            Row(
                Modifier
                    .height(34.dp)
                    .clip(RoundedCornerShape(OdRadius.medium))
                    .background(t.textStrong)
                    .clickable { onUse() }
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                OdIcon(OdGlyph.SPARKLING, contentDescription = null, tint = t.bg, size = 14.dp)
                Text(
                    "Use this system",
                    color = t.bg,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = AlbertSans,
                )
            }
            // Published-style grey toggle pill (never green).
            Row(
                Modifier
                    .height(34.dp)
                    .clip(RoundedCornerShape(OdRadius.pill))
                    .background(t.bgSubtle)
                    .border(1.dp, if (isDefault) t.borderSelected else t.border, RoundedCornerShape(OdRadius.pill))
                    .clickable { onToggleDefault() }
                    .padding(horizontal = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    Modifier
                        .size(width = 28.dp, height = 16.dp)
                        .clip(RoundedCornerShape(OdRadius.pill))
                        .background(if (isDefault) t.borderSelected else t.borderStrong),
                ) {
                    Box(
                        Modifier
                            .align(if (isDefault) Alignment.CenterEnd else Alignment.CenterStart)
                            .padding(horizontal = 2.dp)
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(Color.White),
                    )
                }
                Text(
                    if (isDefault) "Chat default" else "Set default",
                    color = if (isDefault) t.text else t.textMuted,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = AlbertSans,
                )
            }
        }

        Spacer(Modifier.height(20.dp))
        DetailSection("Identity") {
            Text(
                ds.description.ifBlank { "Official preset from the upstream catalog." },
                color = t.text,
                fontSize = 14.sp,
                lineHeight = 22.sp,
                fontWeight = FontWeight.Medium,
                fontFamily = AlbertSans,
            )
        }
        DetailSection("Logo") {
            Box(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 158.dp)
                    .clip(RoundedCornerShape(OdRadius.large))
                    .background(t.bg)
                    .border(1.dp, t.border, RoundedCornerShape(OdRadius.large))
                    .padding(28.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    ColorSwatches(ds.colors, size = 34.dp)
                    Spacer(Modifier.height(14.dp))
                    Text(
                        ds.name,
                        color = t.textStrong,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = AlbertSans,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
        DetailSection("Typography") {
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(OdRadius.large))
                    .background(t.bgPanel)
                    .border(1.dp, t.border, RoundedCornerShape(OdRadius.large)),
            ) {
                Box(
                    Modifier.fillMaxWidth().height(104.dp).background(t.bg),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        "Ag",
                        color = t.textStrong,
                        fontSize = 52.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = AlbertSans,
                    )
                }
                Column(Modifier.padding(start = 12.dp, end = 12.dp, top = 9.dp, bottom = 11.dp)) {
                    Text(
                        "Albert Sans",
                        color = t.textStrong,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = AlbertSans,
                    )
                    Text(
                        "SANS",
                        color = t.textFaint,
                        fontSize = 12.sp,
                        letterSpacing = 0.72.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = AlbertSans,
                    )
                }
            }
        }
        if (ds.colors.isNotEmpty()) {
            DetailSection("Palette") {
                val rows = ds.colors.chunked(2)
                rows.forEach { rowColors ->
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        rowColors.forEach { hex ->
                            val color = parseHexColor(hex) ?: t.bgSubtle
                            Column(
                                Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(OdRadius.large))
                                    .background(t.bgPanel)
                                    .border(1.dp, t.border, RoundedCornerShape(OdRadius.large)),
                            ) {
                                Box(
                                    Modifier
                                        .fillMaxWidth()
                                        .height(84.dp)
                                        .background(color)
                                        .padding(8.dp),
                                    contentAlignment = Alignment.BottomStart,
                                ) {
                                    Text(
                                        hex.uppercase(),
                                        color = Color.White,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        fontFamily = JiduMono,
                                    )
                                }
                                Column(Modifier.padding(start = 11.dp, end = 11.dp, top = 9.dp, bottom = 12.dp)) {
                                    Text(
                                        hex.uppercase(),
                                        color = t.textStrong,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        fontFamily = AlbertSans,
                                    )
                                    Text(
                                        "Color",
                                        color = t.textFaint,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        fontFamily = AlbertSans,
                                    )
                                }
                            }
                        }
                        if (rowColors.size == 1) Spacer(Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(12.dp))
                }
            }
        }
        if (ds.colorTokens.isNotEmpty()) {
            DetailSection("Color tokens") {
                ds.colorTokens.entries.take(24).forEach { (name, value) ->
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        parseHexColor(value)?.let { c ->
                            Box(
                                Modifier
                                    .size(26.dp)
                                    .clip(RoundedCornerShape(OdRadius.small))
                                    .background(c)
                                    .border(1.dp, t.borderSoft, RoundedCornerShape(OdRadius.small)),
                            )
                            Spacer(Modifier.width(8.dp))
                        }
                        Text(
                            name,
                            color = t.textStrong,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = AlbertSans,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            value,
                            color = t.textFaint,
                            fontSize = 12.sp,
                            fontFamily = JiduMono,
                        )
                    }
                }
            }
        }
        DetailSection("DESIGN.md") {
            Box(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(OdRadius.large))
                    .background(t.bgPanel)
                    .padding(16.dp),
            ) {
                Text(
                    ds.designMd.take(12000),
                    color = t.text,
                    fontSize = 12.sp,
                    lineHeight = 19.sp,
                    fontFamily = JiduMono,
                )
            }
        }
        Spacer(Modifier.height(48.dp))
    }
}

@Composable
private fun DetailSection(title: String, content: @Composable () -> Unit) {
    val t = LocalOdTokens.current
    Column(Modifier.fillMaxWidth().padding(vertical = 12.dp)) {
        Text(
            title.uppercase(),
            color = t.textMuted,
            fontSize = 12.sp,
            letterSpacing = 0.6.sp,
            fontWeight = FontWeight.SemiBold,
            fontFamily = AlbertSans,
        )
        Spacer(Modifier.height(8.dp))
        content()
    }
}

// ---------------------------------------------------------------------------
// Plugins / Skills — segmented Expert suites | Skills, scope text pills,
// category text pills, monogram rows with Try it.
// ---------------------------------------------------------------------------

@Composable
fun PluginsScreen(state: AppState) {
    val t = LocalOdTokens.current
    val context = LocalContext.current
    val wide = LocalConfiguration.current.screenWidthDp >= 600
    val skills = remember { Catalog.skills(context) }
    var mode by remember { mutableStateOf("skills") }
    var scope by remember { mutableStateOf("official") }
    var query by remember { mutableStateOf("") }
    var category by remember { mutableStateOf<String?>(null) }
    var detail by remember { mutableStateOf<SkillEntry?>(null) }
    var addInfoOpen by remember { mutableStateOf(false) }

    val categories = remember(skills) {
        skills.mapNotNull { it.category }.filter { it.isNotBlank() }.distinct().sorted()
    }
    val filtered = if (scope == "personal") {
        emptyList()
    } else {
        skills.filter {
            (query.isBlank() || it.name.contains(query, ignoreCase = true) ||
                it.description.contains(query, ignoreCase = true)) &&
                (category == null || it.category == category)
        }
    }

    if (detail != null) {
        SkillDetail(
            skill = detail!!,
            active = state.settings.defaultSkillId == detail!!.id,
            onBack = { detail = null },
            onUse = {
                state.saveSettings(state.settings.copy(defaultSkillId = detail!!.id))
                detail = null
                state.go(Destination.HOME)
            },
        )
        return
    }

    Column(
        Modifier
            .fillMaxSize()
            .padding(start = if (wide) 24.dp else 16.dp, end = if (wide) 24.dp else 16.dp, top = 24.dp),
    ) {
        PageHeader("Plugins") {
            OdAddButton("Add", onClick = { addInfoOpen = true })
        }
        Spacer(Modifier.height(18.dp))

        // Segmented: text-4% track, white active thumb with lift shadow.
        Row(
            Modifier
                .clip(RoundedCornerShape(OdRadius.pill))
                .background(Color(0x0A494949))
                .border(1.dp, Color(0x14494949), RoundedCornerShape(OdRadius.pill))
                .padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            listOf("suites" to "Expert suites", "skills" to "Skills").forEach { (id, label) ->
                val selected = mode == id
                Box(
                    Modifier
                        .height(30.dp)
                        .then(
                            if (selected) {
                                Modifier.shadow(1.dp, RoundedCornerShape(OdRadius.pill))
                            } else {
                                Modifier
                            },
                        )
                        .clip(RoundedCornerShape(OdRadius.pill))
                        .background(if (selected) t.bg else Color.Transparent)
                        .clickable { mode = id }
                        .padding(horizontal = 14.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        label,
                        color = if (selected) t.textStrong else t.textMuted,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = AlbertSans,
                    )
                }
            }
        }
        Spacer(Modifier.height(14.dp))

        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            TextPill(
                "OpenDesign official",
                scope == "official",
                { scope = "official" },
                height = 32,
                fontSize = 13,
                horizontalPadding = 12,
                activeShadow = true,
            )
            TextPill(
                "Personal",
                scope == "personal",
                { scope = "personal" },
                height = 32,
                fontSize = 13,
                horizontalPadding = 12,
                activeShadow = true,
            )
        }
        Spacer(Modifier.height(12.dp))
        OdSearchField(
            query,
            { query = it },
            if (mode == "suites") "Search expert suites" else "Search skills",
            Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(12.dp))

        if (mode == "suites") {
            DashedEmpty(
                title = "No installed expert suites yet",
                body = "Marketplace sources and team catalogs need the desktop/cloud " +
                    "service. The bundled Skills catalog works fully on-device.",
            )
        } else {
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(start = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextPill(
                    "All",
                    category == null,
                    { category = null },
                    height = 26,
                    fontSize = 12,
                    horizontalPadding = 10,
                    activeShadow = true,
                )
                categories.forEach { cat ->
                    TextPill(
                        cat,
                        category == cat,
                        { category = if (category == cat) null else cat },
                        height = 26,
                        fontSize = 12,
                        horizontalPadding = 10,
                        activeShadow = true,
                    )
                }
            }
            Spacer(Modifier.height(18.dp))
            when {
                scope == "personal" -> DashedEmpty(
                    title = "No personal skills yet",
                    body = "Skills you create on desktop will appear here. " +
                        "Official skills are bundled and ready to use.",
                )
                filtered.isEmpty() -> DashedEmpty(
                    title = "No skills match",
                    body = "Try a different search or category.",
                )
                else -> LazyVerticalGrid(
                    columns = GridCells.Fixed(if (wide) 2 else 1),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 48.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(filtered, key = { it.id }) { skill ->
                        SkillCard(
                            skill = skill,
                            active = state.settings.defaultSkillId == skill.id,
                            onOpen = { detail = skill },
                            onTry = {
                                state.saveSettings(
                                    state.settings.copy(defaultSkillId = skill.id),
                                )
                                state.go(Destination.HOME)
                            },
                        )
                    }
                }
            }
        }
    }

    if (addInfoOpen) {
        InfoDialog(
            title = "Add plugin",
            body = "Importing plugins and marketplace installs need the desktop " +
                "daemon. All ${skills.size} bundled skills work on-device from " +
                "the Skills tab.",
            onDismiss = { addInfoOpen = false },
        )
    }
}

@Composable
private fun DashedEmpty(title: String, body: String) {
    val t = LocalOdTokens.current
    Column(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 160.dp)
            .clip(RoundedCornerShape(OdRadius.xlarge))
            .background(Color(0x05494949))
            .border(1.dp, t.border, RoundedCornerShape(OdRadius.xlarge))
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            title,
            color = t.textStrong,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            fontFamily = AlbertSans,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            body,
            color = t.textMuted,
            fontSize = 12.sp,
            lineHeight = 17.sp,
            fontWeight = FontWeight.Medium,
            fontFamily = AlbertSans,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun SkillCard(
    skill: SkillEntry,
    active: Boolean,
    onOpen: () -> Unit,
    onTry: () -> Unit,
) {
    val t = LocalOdTokens.current
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 76.dp)
            .clip(RoundedCornerShape(OdRadius.xlarge))
            .background(Color(0xFFFCFCFC))
            .border(1.dp, t.border, RoundedCornerShape(OdRadius.xlarge))
            .clickable { onOpen() }
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        MonogramTile(skill.name, size = 36.dp)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    skill.name,
                    color = t.textStrong,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = AlbertSans,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (active) {
                    Box(
                        Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(t.green),
                    )
                }
            }
            Text(
                skill.description,
                color = t.textMuted,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                fontFamily = AlbertSans,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            val meta = listOfNotNull(skill.category, skill.mode).joinToString(" · ")
            if (meta.isNotBlank()) {
                Text(
                    meta,
                    color = t.textSoft,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = AlbertSans,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        OdTryButton(if (active) "Active" else "Try it", onClick = { if (active) onOpen() else onTry() })
    }
}

@Composable
private fun SkillDetail(
    skill: SkillEntry,
    active: Boolean,
    onBack: () -> Unit,
    onUse: () -> Unit,
) {
    val t = LocalOdTokens.current
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 20.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .clickable { onBack() },
                contentAlignment = Alignment.Center,
            ) {
                OdIcon(OdGlyph.ARROW_LEFT, contentDescription = "Back", tint = t.textStrong, size = 18.dp)
            }
            Spacer(Modifier.weight(1f))
            Box(
                Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .clickable { onBack() },
                contentAlignment = Alignment.Center,
            ) {
                OdIcon(OdGlyph.CLOSE, contentDescription = "Close", tint = t.textStrong, size = 18.dp)
            }
        }
        Spacer(Modifier.height(20.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            MonogramTile(skill.name, size = 72.dp)
            Column(Modifier.weight(1f)) {
                Text(
                    skill.name,
                    color = t.textStrong,
                    fontSize = 28.sp,
                    lineHeight = 31.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = AlbertSans,
                )
                val meta = listOfNotNull(skill.category, skill.mode).joinToString(" · ")
                if (meta.isNotBlank()) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        meta,
                        color = t.textFaint,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = AlbertSans,
                    )
                }
            }
        }
        Spacer(Modifier.height(20.dp))
        Row(
            Modifier
                .height(38.dp)
                .clip(RoundedCornerShape(OdRadius.pill))
                .background(t.textStrong)
                .clickable { onUse() }
                .padding(horizontal = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                if (active) "Active — use again" else "Use",
                color = t.bg,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = AlbertSans,
            )
        }
        Spacer(Modifier.height(24.dp))
        Text(
            skill.description,
            color = t.textMuted,
            fontSize = 16.sp,
            lineHeight = 26.sp,
            fontWeight = FontWeight.SemiBold,
            fontFamily = AlbertSans,
        )
        if (skill.triggers.isNotEmpty()) {
            Spacer(Modifier.height(16.dp))
            Text(
                "Triggers: " + skill.triggers.joinToString(", "),
                color = t.textMuted,
                fontSize = 13.sp,
                lineHeight = 19.sp,
                fontWeight = FontWeight.Medium,
                fontFamily = AlbertSans,
            )
        }
        Spacer(Modifier.height(24.dp))
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(OdRadius.xlarge))
                .background(t.bg)
                .border(1.dp, t.borderSoft, RoundedCornerShape(OdRadius.xlarge))
                .padding(20.dp),
        ) {
            Text(
                "SKILL.md",
                color = t.textStrong,
                fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold,
                fontFamily = AlbertSans,
            )
            Spacer(Modifier.height(14.dp))
            Text(
                skill.body.take(12000),
                color = t.text,
                fontSize = 13.sp,
                lineHeight = 20.sp,
                fontFamily = JiduMono,
            )
        }
        Spacer(Modifier.height(48.dp))
    }
}

// ---------------------------------------------------------------------------
// Community — outlined type pills (green selected), surfaceless 16:9 cards,
// dark translucent Try it now overlay (always visible on touch).
// ---------------------------------------------------------------------------

private data class CommunityType(val id: String, val label: String, val glyph: String, val mode: String?)

private val COMMUNITY_INLINE = listOf(
    CommunityType("prototype", "Prototype", OdGlyph.ARTBOARD, "prototype"),
    CommunityType("motion", "Motion design", OdGlyph.VIDEO_AI, null),
    CommunityType("slides", "Slides", OdGlyph.KEYNOTE, "deck"),
    CommunityType("document", "Document", OdGlyph.FILE_TEXT, "template"),
    CommunityType("image", "Image", OdGlyph.IMAGE, null),
)
private val COMMUNITY_MORE = listOf(
    CommunityType("hyperframes", "HyperFrames", OdGlyph.PLANET, null),
    CommunityType("webgl", "WebGL", OdGlyph.SPARKLING, null),
    CommunityType("live", "Live Artifact", OdGlyph.BAR_CHART, null),
    CommunityType("video", "Video", OdGlyph.VIDEO, null),
    CommunityType("audio", "Audio", OdGlyph.MUSIC, null),
)

@Composable
fun CommunityScreen(state: AppState) {
    val t = LocalOdTokens.current
    val context = LocalContext.current
    val wide = LocalConfiguration.current.screenWidthDp >= 600
    val skills = remember { Catalog.skills(context) }
    var type by remember { mutableStateOf(COMMUNITY_INLINE[0]) }
    var moreOpen by remember { mutableStateOf(false) }
    var detail by remember { mutableStateOf<SkillEntry?>(null) }

    val templates = if (type.mode == null) {
        emptyList()
    } else {
        skills.filter { it.mode == type.mode }
    }

    fun tryTemplate(skill: SkillEntry) {
        val kind = when (skill.mode) {
            "deck" -> ArtifactKind.DECK
            "template" -> ArtifactKind.TEMPLATE
            else -> ArtifactKind.PROTOTYPE
        }
        val project = state.projectStore.newProject(
            name = skill.name,
            kind = kind,
            designSystemId = state.settings.defaultDesignSystemId,
            skillId = skill.id,
        )
        state.refreshProjects()
        state.openProject(project)
    }

    Column(
        Modifier
            .fillMaxSize()
            .padding(start = if (wide) 24.dp else 16.dp, end = if (wide) 24.dp else 16.dp, top = 24.dp),
    ) {
        PageHeader("Community")
        Spacer(Modifier.height(18.dp))

        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val inlineTypes = if (COMMUNITY_MORE.any { it.id == type.id }) {
                COMMUNITY_INLINE + type
            } else {
                COMMUNITY_INLINE
            }
            inlineTypes.forEach { option ->
                CommunityTypePill(option, selected = type.id == option.id) { type = option }
            }
            Box {
                Row(
                    Modifier
                        .height(32.dp)
                        .clip(RoundedCornerShape(OdRadius.pill))
                        .border(
                            1.dp,
                            Color(0x33494949),
                            RoundedCornerShape(OdRadius.pill),
                        )
                        .clickable { moreOpen = true }
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        "More",
                        color = t.textStrong,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        fontFamily = AlbertSans,
                    )
                    OdIcon(OdGlyph.CHEVRON_DOWN, contentDescription = null, tint = t.textStrong, size = 14.dp)
                }
                DropdownMenu(expanded = moreOpen, onDismissRequest = { moreOpen = false }) {
                    COMMUNITY_MORE.filter { it.id != type.id }.forEach { option ->
                        DropdownMenuItem(
                            text = { MenuItemText(option.label, glyph = option.glyph) },
                            onClick = {
                                type = option
                                moreOpen = false
                            },
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(18.dp))

        if (templates.isEmpty()) {
            Column(
                Modifier.fillMaxWidth().padding(vertical = 56.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    "No ${type.label} templates yet",
                    color = t.textStrong,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = AlbertSans,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    "Templates published to the community will show up here.",
                    color = t.textMuted,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    fontFamily = AlbertSans,
                    textAlign = TextAlign.Center,
                )
            }
        } else {
            LazyVerticalGrid(
                columns = if (wide) GridCells.Adaptive(minSize = 300.dp) else GridCells.Fixed(1),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 72.dp),
                horizontalArrangement = Arrangement.spacedBy(20.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                items(templates, key = { it.id }) { skill ->
                    CommunityCard(
                        skill = skill,
                        typeLabel = type.label,
                        onOpen = { detail = skill },
                        onTry = { tryTemplate(skill) },
                    )
                }
            }
        }
    }

    detail?.let { skill ->
        AlertDialog(
            onDismissRequest = { detail = null },
            containerColor = t.bgPanel,
            shape = RoundedCornerShape(OdRadius.xlarge),
            title = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        skill.name,
                        fontFamily = AlbertSans,
                        fontWeight = FontWeight.Bold,
                        color = t.text,
                        fontSize = 20.sp,
                        lineHeight = 24.sp,
                    )
                    Text(
                        listOfNotNull(skill.category, skill.mode).joinToString(" · "),
                        fontFamily = AlbertSans,
                        color = t.textMuted,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                    )
                }
            },
            text = {
                Text(
                    skill.description,
                    color = t.textMuted,
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                    fontFamily = AlbertSans,
                    fontWeight = FontWeight.Medium,
                )
            },
            confirmButton = {
                Text(
                    "Try it now",
                    color = t.brandInk,
                    fontFamily = AlbertSans,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    modifier = Modifier.clickable {
                        detail = null
                        tryTemplate(skill)
                    }.padding(8.dp),
                )
            },
            dismissButton = {
                Text(
                    "Close",
                    color = t.text,
                    fontFamily = AlbertSans,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    modifier = Modifier.clickable { detail = null }.padding(8.dp),
                )
            },
        )
    }
}

@Composable
private fun CommunityTypePill(option: CommunityType, selected: Boolean, onClick: () -> Unit) {
    val t = LocalOdTokens.current
    Row(
        Modifier
            .height(32.dp)
            .clip(RoundedCornerShape(OdRadius.pill))
            .background(if (selected) t.brandSurface else Color.Transparent)
            .border(
                1.dp,
                if (selected) Color(0x38007106) else Color(0x33494949),
                RoundedCornerShape(OdRadius.pill),
            )
            .clickable { onClick() }
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        OdIcon(
            option.glyph,
            contentDescription = null,
            tint = if (selected) t.brandInk else t.textStrong,
            size = 14.dp,
        )
        Text(
            option.label,
            color = if (selected) t.brandInk else t.textStrong,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            fontFamily = AlbertSans,
            maxLines = 1,
            softWrap = false,
        )
    }
}

@Composable
private fun CommunityCard(
    skill: SkillEntry,
    typeLabel: String,
    onOpen: () -> Unit,
    onTry: () -> Unit,
) {
    val t = LocalOdTokens.current
    val thumbs = when (skill.mode) {
        "deck" -> listOf(
            "community-templates/pitch-deck.webp",
            "community-templates/social-carousel.jpg",
        )
        "template" -> listOf(
            "community-templates/blog-post.webp",
            "community-templates/social-carousel.jpg",
            "community-templates/wireframe-sketch.webp",
        )
        else -> listOf(
            "community-templates/open-design-landing.webp",
            "community-templates/kanban-board.webp",
            "community-templates/dashboard.webp",
            "community-templates/mobile-flow.webp",
            "community-templates/workspace-cover.webp",
        )
    }
    val thumb = thumbs[(skill.id.hashCode() and 0x7fffffff) % thumbs.size]
    Column(Modifier.fillMaxWidth()) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(OdRadius.xxlarge))
                .background(t.bgSubtle)
                .border(1.dp, Color(0x14494949), RoundedCornerShape(OdRadius.xxlarge))
                .clickable { onOpen() },
        ) {
            AssetImage(
                path = thumb,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
            Box(
                Modifier
                    .align(Alignment.BottomEnd)
                    .padding(8.dp)
                    .height(30.dp)
                    .clip(RoundedCornerShape(OdRadius.pill))
                    .background(Color(0x8C000000))
                    .clickable { onTry() }
                    .padding(horizontal = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    "Try it now",
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = AlbertSans,
                )
            }
        }
        Column(Modifier.padding(start = 8.dp, end = 8.dp, top = 8.dp)) {
            Text(
                skill.name,
                color = t.text,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                fontFamily = AlbertSans,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.clickable { onOpen() },
            )
            Spacer(Modifier.height(4.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(
                    Modifier
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(t.bgSubtle),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        "O",
                        color = t.textMuted,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = AlbertSans,
                    )
                }
                Text(
                    "OpenDesign · $typeLabel" +
                        (skill.category?.let { " · $it" } ?: ""),
                    color = t.textMuted,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    fontFamily = AlbertSans,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
