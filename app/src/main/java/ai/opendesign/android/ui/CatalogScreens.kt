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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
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

private fun formatDate(ms: Long): String =
    SimpleDateFormat("MMM d, yyyy", Locale.US).format(Date(ms))

@Composable
private fun ScreenHeader(title: String, subtitle: String? = null) {
    val t = LocalOdTokens.current
    Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 28.dp)) {
        SectionTitle(title)
        if (subtitle != null) {
            Spacer(Modifier.height(6.dp))
            Text(subtitle, color = t.textMuted, fontSize = 13.sp, lineHeight = 18.sp, fontFamily = AlbertSans, fontWeight = FontWeight.Medium)
        }
    }
}

// ---------------------------------------------------------------------------
// All projects
// ---------------------------------------------------------------------------

@Composable
fun AllProjectsScreen(state: AppState) {
    val t = LocalOdTokens.current
    var query by remember { mutableStateOf("") }
    var kindFilter by remember { mutableStateOf<ArtifactKind?>(null) }
    var sortNewest by remember { mutableStateOf(true) }
    var renameTarget by remember { mutableStateOf<Project?>(null) }
    var deleteTarget by remember { mutableStateOf<Project?>(null) }

    val projects = state.projects
        .filter { query.isBlank() || it.name.contains(query, ignoreCase = true) }
        .filter { kindFilter == null || it.kind == kindFilter }
        .let { if (sortNewest) it.sortedByDescending { p -> p.updatedAt } else it.sortedBy { p -> p.name.lowercase() } }

    Column(Modifier.fillMaxSize().background(t.accentTint)) {
        ScreenHeader("All projects")
        Spacer(Modifier.height(14.dp))
        Row(Modifier.padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
            OdSearchField(query, { query = it }, "Search projects", Modifier.weight(1f))
            Spacer(Modifier.width(8.dp))
            OdGhostButton(if (sortNewest) "Newest first" else "Name", onClick = { sortNewest = !sortNewest })
        }
        Spacer(Modifier.height(10.dp))
        OdPillRow {
            OdPill("Any type", selected = kindFilter == null, onClick = { kindFilter = null })
            listOf(
                ArtifactKind.PROTOTYPE to "Prototype",
                ArtifactKind.DECK to "Slides",
                ArtifactKind.OTHER to "Document",
                ArtifactKind.IMAGE to "Image",
            ).forEach { (kind, label) ->
                OdPill(label, selected = kindFilter == kind, onClick = {
                    kindFilter = if (kindFilter == kind) null else kind
                })
            }
        }
        Spacer(Modifier.height(8.dp))
        if (projects.isEmpty()) {
            EmptyState(
                if (state.projects.isEmpty()) {
                    "No projects yet — type a prompt to start one."
                } else {
                    "No projects match your search."
                },
            )
        } else {
            LazyColumn(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
                items(projects, key = { it.id }) { project ->
                    ProjectRow(
                        project = project,
                        onOpen = { state.openProject(project) },
                        onRename = { renameTarget = project },
                        onDuplicate = {
                            val now = System.currentTimeMillis()
                            val copy = project.copy(
                                id = UUID.randomUUID().toString(),
                                name = project.name + " copy",
                                createdAt = now,
                                updatedAt = now,
                            )
                            state.projectStore.save(copy)
                            state.refreshProjects()
                        },
                        onDelete = { deleteTarget = project },
                    )
                    Spacer(Modifier.height(10.dp))
                }
                item { Spacer(Modifier.height(24.dp)) }
            }
        }
    }

    renameTarget?.let { project ->
        var name by remember(project.id) { mutableStateOf(project.name) }
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            containerColor = t.bg,
            shape = RoundedCornerShape(20.dp),
            title = { Text("Rename project", fontFamily = AlbertSans, fontWeight = FontWeight.SemiBold, color = t.textStrong) },
            text = { OdSearchField(name, { name = it }, "Project name") },
            confirmButton = {
                Text(
                    "Rename", color = t.textStrong, fontFamily = AlbertSans, fontWeight = FontWeight.SemiBold,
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
                    "Cancel", color = t.textMuted, fontFamily = AlbertSans, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.clickable { renameTarget = null }.padding(8.dp),
                )
            },
        )
    }
    deleteTarget?.let { project ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            containerColor = t.bg,
            shape = RoundedCornerShape(20.dp),
            title = { Text("Delete \"${project.name}\"?", fontFamily = AlbertSans, fontWeight = FontWeight.SemiBold, color = t.textStrong) },
            text = {
                Text(
                    "This removes the project from this device.",
                    color = t.textMuted, fontFamily = AlbertSans, fontSize = 13.sp,
                )
            },
            confirmButton = {
                Text(
                    "Delete", color = t.red, fontFamily = AlbertSans, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.clickable {
                        state.projectStore.delete(project.id)
                        state.refreshProjects()
                        deleteTarget = null
                    }.padding(8.dp),
                )
            },
            dismissButton = {
                Text(
                    "Cancel", color = t.textMuted, fontFamily = AlbertSans, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.clickable { deleteTarget = null }.padding(8.dp),
                )
            },
        )
    }
}

@Composable
private fun ProjectRow(
    project: Project,
    onOpen: () -> Unit,
    onRename: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit,
) {
    val t = LocalOdTokens.current
    var menuOpen by remember { mutableStateOf(false) }
    Row(
        Modifier
            .fillMaxWidth()
            .shadow(1.dp, RoundedCornerShape(OdRadius.xxlarge))
            .clip(RoundedCornerShape(OdRadius.xxlarge))
            .background(t.bg)
            .border(1.dp, t.borderSoft, RoundedCornerShape(OdRadius.xxlarge))
            .clickable { onOpen() }
            .padding(horizontal = 17.dp, vertical = 15.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                project.name,
                color = t.textStrong, fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold, fontFamily = AlbertSans,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(3.dp))
            Text(
                "${project.kind.label} · ${formatDate(project.updatedAt)}" +
                    if (project.files.isNotEmpty()) " · ${project.files.size} file(s)" else "",
                color = t.textMuted, fontSize = 12.sp, fontFamily = AlbertSans,
                fontWeight = FontWeight.Medium,
            )
        }
        Box {
            Icon(
                Icons.Filled.MoreVert,
                contentDescription = "More actions",
                tint = t.textSoft,
                modifier = Modifier.size(20.dp).clickable { menuOpen = true },
            )
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                DropdownMenuItem(
                    text = { Text("Rename", fontFamily = AlbertSans, fontSize = 13.sp) },
                    onClick = { menuOpen = false; onRename() },
                )
                DropdownMenuItem(
                    text = { Text("Duplicate project", fontFamily = AlbertSans, fontSize = 13.sp) },
                    onClick = { menuOpen = false; onDuplicate() },
                )
                DropdownMenuItem(
                    text = { Text("Delete", fontFamily = AlbertSans, fontSize = 13.sp, color = t.red) },
                    onClick = { menuOpen = false; onDelete() },
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Design systems (real bundled catalog: 152 systems)
// ---------------------------------------------------------------------------

@Composable
fun DesignSystemsScreen(state: AppState) {
    val t = LocalOdTokens.current
    val context = LocalContext.current
    val systems = remember { Catalog.designSystems(context) }
    var query by remember { mutableStateOf("") }
    var category by remember { mutableStateOf<String?>(null) }
    var detail by remember { mutableStateOf<DesignSystemEntry?>(null) }

    val categories = remember(systems) {
        systems.map { it.category }.filter { it.isNotBlank() }.distinct().sorted()
    }
    val filtered = systems.filter {
        (query.isBlank() || it.name.contains(query, ignoreCase = true) ||
            it.description.contains(query, ignoreCase = true)) &&
            (category == null || it.category == category)
    }

    Column(Modifier.fillMaxSize().background(t.accentTint)) {
        ScreenHeader("Design systems", "${systems.size} official presets bundled from upstream")
        Spacer(Modifier.height(18.dp))
        OdSearchField(
            query, { query = it }, "Search design systems…",
            Modifier.padding(horizontal = 20.dp).fillMaxWidth(),
        )
        Spacer(Modifier.height(10.dp))
        OdPillRow {
            OdPill("All", selected = category == null, onClick = { category = null })
            categories.forEach { cat ->
                OdPill(cat, selected = category == cat, onClick = {
                    category = if (category == cat) null else cat
                })
            }
        }
        Spacer(Modifier.height(14.dp))
        if (filtered.isEmpty()) {
            EmptyState("No design systems match your search.")
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 158.dp),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 28.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(filtered, key = { it.id }) { ds ->
                    DesignSystemCard(
                        ds = ds,
                        isDefault = state.settings.defaultDesignSystemId == ds.id,
                        onClick = { detail = ds },
                    )
                }
            }
        }
    }

    detail?.let { ds ->
        DesignSystemDetailDialog(
            ds = ds,
            isDefault = state.settings.defaultDesignSystemId == ds.id,
            onUse = {
                state.saveSettings(state.settings.copy(defaultDesignSystemId = ds.id))
                detail = null
                state.go(Destination.HOME)
            },
            onSetDefault = {
                state.saveSettings(
                    state.settings.copy(
                        defaultDesignSystemId =
                            if (state.settings.defaultDesignSystemId == ds.id) null else ds.id,
                    ),
                )
            },
            onDismiss = { detail = null },
        )
    }
}

@Composable
private fun DesignSystemCard(ds: DesignSystemEntry, isDefault: Boolean, onClick: () -> Unit) {
    val t = LocalOdTokens.current
    Column(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 176.dp)
            .shadow(1.dp, RoundedCornerShape(OdRadius.xxlarge))
            .clip(RoundedCornerShape(OdRadius.xxlarge))
            .background(t.bg)
            .border(1.dp, t.borderSoft, RoundedCornerShape(OdRadius.xxlarge))
            .clickable { onClick() }
            .padding(16.dp),
    ) {
        ColorSwatches(ds.colors)
        Spacer(Modifier.height(12.dp))
        Text(
            ds.name,
            color = t.textStrong, fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold, fontFamily = AlbertSans,
            maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            ds.category,
            color = t.textSoft, fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold, fontFamily = AlbertSans,
            maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            ds.description,
            color = t.textMuted, fontSize = 12.sp, lineHeight = 16.sp,
            fontFamily = AlbertSans, fontWeight = FontWeight.Medium,
            maxLines = 3, overflow = TextOverflow.Ellipsis,
        )
        if (isDefault) {
            Spacer(Modifier.height(8.dp))
            Box(
                Modifier
                    .clip(RoundedCornerShape(OdRadius.pill))
                    .background(t.brandSurface)
                    .padding(horizontal = 8.dp, vertical = 3.dp),
            ) {
                Text("Chat default", color = t.brandInk, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, fontFamily = AlbertSans)
            }
        }
    }
}

@Composable
private fun DesignSystemDetailDialog(
    ds: DesignSystemEntry,
    isDefault: Boolean,
    onUse: () -> Unit,
    onSetDefault: () -> Unit,
    onDismiss: () -> Unit,
) {
    val t = LocalOdTokens.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = t.bg,
        shape = RoundedCornerShape(20.dp),
        title = {
            Column {
                Text(ds.name, fontFamily = AlbertSans, fontWeight = FontWeight.SemiBold, color = t.textStrong, fontSize = 17.sp)
                Text(ds.category, fontFamily = AlbertSans, color = t.textSoft, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }
        },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                ColorSwatches(ds.colors)
                Spacer(Modifier.height(10.dp))
                Text(ds.description, color = t.text, fontSize = 13.sp, lineHeight = 19.sp, fontFamily = AlbertSans, fontWeight = FontWeight.Medium)
                if (ds.colorTokens.isNotEmpty()) {
                    Spacer(Modifier.height(14.dp))
                    Text("Color tokens", color = t.textStrong, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, fontFamily = AlbertSans)
                    Spacer(Modifier.height(6.dp))
                    ds.colorTokens.entries.take(16).forEach { (name, value) ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            parseHexColor(value)?.let { c ->
                                Box(
                                    Modifier.size(14.dp)
                                        .clip(RoundedCornerShape(OdRadius.medium))
                                        .background(c)
                                        .border(1.dp, t.borderSoft, RoundedCornerShape(OdRadius.medium)),
                                )
                                Spacer(Modifier.width(8.dp))
                            }
                            Text(name, color = t.textMuted, fontSize = 12.sp, fontFamily = JiduMono, modifier = Modifier.weight(1f))
                            Text(value, color = t.text, fontSize = 12.sp, fontFamily = JiduMono)
                        }
                        Spacer(Modifier.height(4.dp))
                    }
                }
                Spacer(Modifier.height(14.dp))
                Text("DESIGN.md", color = t.textStrong, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, fontFamily = AlbertSans)
                Spacer(Modifier.height(6.dp))
                Box(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(OdRadius.large))
                        .background(t.bgPanel)
                        .padding(12.dp),
                ) {
                    Text(
                        ds.designMd.take(6000),
                        color = t.textMuted, fontSize = 11.sp, lineHeight = 15.sp,
                        fontFamily = JiduMono,
                    )
                }
            }
        },
        confirmButton = {
            Text(
                "Use this system", color = t.brandInk, fontFamily = AlbertSans,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.clickable { onUse() }.padding(8.dp),
            )
        },
        dismissButton = {
            Row {
                Text(
                    if (isDefault) "Remove default" else "Default for new chats",
                    color = t.textMuted, fontFamily = AlbertSans, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.clickable { onSetDefault() }.padding(8.dp),
                )
                Text(
                    "Close", color = t.text, fontFamily = AlbertSans, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.clickable { onDismiss() }.padding(8.dp),
                )
            }
        },
    )
}

// ---------------------------------------------------------------------------
// Plugins / Skills (real bundled catalog: 169 skills)
// ---------------------------------------------------------------------------

@Composable
fun PluginsScreen(state: AppState) {
    val t = LocalOdTokens.current
    val context = LocalContext.current
    val skills = remember { Catalog.skills(context) }
    var mode by remember { mutableStateOf("skills") } // suites | skills
    var query by remember { mutableStateOf("") }
    var category by remember { mutableStateOf<String?>(null) }
    var detail by remember { mutableStateOf<SkillEntry?>(null) }

    val categories = remember(skills) {
        skills.mapNotNull { it.category }.filter { it.isNotBlank() }.distinct().sorted()
    }
    val filtered = skills.filter {
        (query.isBlank() || it.name.contains(query, ignoreCase = true) ||
            it.description.contains(query, ignoreCase = true)) &&
            (category == null || it.category == category)
    }

    Column(Modifier.fillMaxSize().background(t.accentTint)) {
        ScreenHeader("Plugins")
        Spacer(Modifier.height(18.dp))
        Row(Modifier.padding(horizontal = 20.dp)) {
            OdPill("Expert suites", selected = mode == "suites", onClick = { mode = "suites" })
            Spacer(Modifier.width(8.dp))
            OdPill("Skills", selected = mode == "skills", onClick = { mode = "skills" })
        }
        Spacer(Modifier.height(12.dp))
        if (mode == "suites") {
            Column(Modifier.padding(horizontal = 20.dp)) {
                Text(
                    "Installed plugins",
                    color = t.textStrong, fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold, fontFamily = AlbertSans,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    "Plugins you imported or installed from marketplace sources.",
                    color = t.textMuted, fontSize = 13.sp, fontFamily = AlbertSans,
                    fontWeight = FontWeight.Medium,
                )
                EmptyState("No installed user plugins yet. Use Create / Import or install an Available entry.")
                Text(
                    "Marketplace sources and team catalogs need the desktop/cloud service and are not available in the Android port. The bundled Skills catalog works fully on-device.",
                    color = t.textSoft, fontSize = 12.sp, lineHeight = 17.sp,
                    fontFamily = AlbertSans, fontWeight = FontWeight.Medium,
                )
            }
        } else {
            OdSearchField(
                query, { query = it }, "Search skills",
                Modifier.padding(horizontal = 20.dp).fillMaxWidth(),
            )
            Spacer(Modifier.height(10.dp))
            OdPillRow {
                OdPill("All", selected = category == null, onClick = { category = null })
                categories.forEach { cat ->
                    OdPill(cat, selected = category == cat, onClick = {
                        category = if (category == cat) null else cat
                    })
                }
            }
            Spacer(Modifier.height(12.dp))
            if (filtered.isEmpty()) {
                EmptyState("No skills match your search.")
            } else {
                LazyColumn(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
                    items(filtered, key = { it.id }) { skill ->
                        SkillRow(
                            skill = skill,
                            active = state.settings.defaultSkillId == skill.id,
                            onClick = { detail = skill },
                        )
                        Spacer(Modifier.height(10.dp))
                    }
                    item { Spacer(Modifier.height(24.dp)) }
                }
            }
        }
    }

    detail?.let { skill ->
        AlertDialog(
            onDismissRequest = { detail = null },
            containerColor = t.bg,
            shape = RoundedCornerShape(20.dp),
            title = {
                Column {
                    Text(
                        (skill.emoji?.let { "$it " } ?: "") + skill.name,
                        fontFamily = AlbertSans, fontWeight = FontWeight.SemiBold,
                        color = t.textStrong, fontSize = 16.sp,
                    )
                    Text(
                        listOfNotNull(skill.category, skill.mode).joinToString(" · "),
                        fontFamily = AlbertSans, color = t.textSoft, fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    Text(skill.description, color = t.text, fontSize = 13.sp, lineHeight = 19.sp, fontFamily = AlbertSans, fontWeight = FontWeight.Medium)
                    if (skill.triggers.isNotEmpty()) {
                        Spacer(Modifier.height(10.dp))
                        Text(
                            "Triggers: " + skill.triggers.joinToString(", "),
                            color = t.textMuted, fontSize = 12.sp, fontFamily = AlbertSans,
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Text("SKILL.md", color = t.textStrong, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, fontFamily = AlbertSans)
                    Spacer(Modifier.height(6.dp))
                    Box(
                        Modifier.fillMaxWidth()
                            .clip(RoundedCornerShape(OdRadius.large))
                            .background(t.bgPanel)
                            .padding(12.dp),
                    ) {
                        Text(
                            skill.body.take(6000),
                            color = t.textMuted, fontSize = 11.sp, lineHeight = 15.sp,
                            fontFamily = JiduMono,
                        )
                    }
                }
            },
            confirmButton = {
                Text(
                    "Use", color = t.brandInk, fontFamily = AlbertSans, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.clickable {
                        state.saveSettings(state.settings.copy(defaultSkillId = skill.id))
                        detail = null
                        state.go(Destination.HOME)
                    }.padding(8.dp),
                )
            },
            dismissButton = {
                Text(
                    "Close", color = t.text, fontFamily = AlbertSans, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.clickable { detail = null }.padding(8.dp),
                )
            },
        )
    }
}

@Composable
private fun SkillRow(skill: SkillEntry, active: Boolean, onClick: () -> Unit) {
    val t = LocalOdTokens.current
    Row(
        Modifier
            .fillMaxWidth()
            .shadow(1.dp, RoundedCornerShape(OdRadius.xxlarge))
            .clip(RoundedCornerShape(OdRadius.xxlarge))
            .background(if (active) t.brandSurface else t.bg)
            .border(1.dp, if (active) t.brandInk.copy(alpha = 0.35f) else t.borderSoft, RoundedCornerShape(OdRadius.xxlarge))
            .clickable { onClick() }
            .padding(horizontal = 17.dp, vertical = 15.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (!skill.emoji.isNullOrBlank()) {
            Text(skill.emoji, fontSize = 20.sp)
            Spacer(Modifier.width(12.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(
                skill.name,
                color = t.textStrong, fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold, fontFamily = AlbertSans,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                skill.description,
                color = t.textMuted, fontSize = 12.sp, lineHeight = 16.sp,
                fontFamily = AlbertSans, fontWeight = FontWeight.Medium,
                maxLines = 2, overflow = TextOverflow.Ellipsis,
            )
            val meta = listOfNotNull(skill.category, skill.mode).joinToString(" · ")
            if (meta.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(meta, color = t.textSoft, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, fontFamily = AlbertSans)
            }
        }
        if (active) {
            Text("Active", color = t.brandInk, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, fontFamily = AlbertSans)
        }
    }
}

// ---------------------------------------------------------------------------
// Community — bundled templates (cloud-published gallery needs the service)
// ---------------------------------------------------------------------------

@Composable
fun CommunityScreen(state: AppState) {
    val t = LocalOdTokens.current
    val context = LocalContext.current
    val skills = remember { Catalog.skills(context) }
    var typeFilter by remember { mutableStateOf<String?>(null) }

    val templates = skills.filter {
        it.mode in setOf("template", "prototype", "deck") &&
            (typeFilter == null || it.mode == typeFilter)
    }

    Column(Modifier.fillMaxSize().background(t.accentTint)) {
        ScreenHeader(
            "Community",
            "Bundled templates from the upstream catalog. Templates published to the community will show up here when connected to the service.",
        )
        Spacer(Modifier.height(14.dp))
        OdPillRow {
            OdPill("All", selected = typeFilter == null, onClick = { typeFilter = null })
            listOf("prototype" to "Prototype", "deck" to "Slide deck", "template" to "Template")
                .forEach { (id, label) ->
                    OdPill(label, selected = typeFilter == id, onClick = {
                        typeFilter = if (typeFilter == id) null else id
                    })
                }
        }
        Spacer(Modifier.height(12.dp))
        if (templates.isEmpty()) {
            EmptyState("No templates yet")
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 158.dp),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 28.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(templates, key = { it.id }) { skill ->
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .shadow(1.dp, RoundedCornerShape(OdRadius.xxlarge))
                            .clip(RoundedCornerShape(OdRadius.xxlarge))
                            .background(t.bg)
                            .border(1.dp, t.borderSoft, RoundedCornerShape(OdRadius.xxlarge))
                            .padding(16.dp),
                    ) {
                        if (!skill.emoji.isNullOrBlank()) {
                            Text(skill.emoji, fontSize = 22.sp)
                            Spacer(Modifier.height(8.dp))
                        }
                        Text(
                            skill.name,
                            color = t.textStrong, fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold, fontFamily = AlbertSans,
                            maxLines = 2, overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            skill.description,
                            color = t.textMuted, fontSize = 12.sp, lineHeight = 16.sp,
                            fontFamily = AlbertSans, fontWeight = FontWeight.Medium,
                            maxLines = 3, overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.height(12.dp))
                        OdPrimaryButton("Try it now", onClick = {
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
                        })
                    }
                }
            }
        }
    }
}
