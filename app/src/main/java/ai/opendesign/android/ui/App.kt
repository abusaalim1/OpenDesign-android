package ai.opendesign.android.ui

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ai.opendesign.android.data.AppSettings
import ai.opendesign.android.data.Catalog
import ai.opendesign.android.data.Project
import ai.opendesign.android.data.ProjectStore
import ai.opendesign.android.data.SettingsStore
import ai.opendesign.android.ui.theme.AlbertSans
import ai.opendesign.android.ui.theme.LocalOdTokens
import ai.opendesign.android.ui.theme.OdRadius

/**
 * Top-level destinations in upstream nav-rail order, with the exact Remix
 * glyphs desktop uses (EntryNavRail: home-5-line, global-line, file-line,
 * palette-line, puzzle-line, settings-3-line).
 */
enum class Destination(val label: String, val shortLabel: String, val glyph: String) {
    HOME("Home", "Home", OdGlyph.HOME),
    COMMUNITY("Community", "Community", OdGlyph.GLOBE),
    ALL_PROJECTS("All projects", "Projects", OdGlyph.FILE),
    DESIGN_SYSTEMS("Design systems", "Design", OdGlyph.PALETTE),
    PLUGINS("Plugins", "Plugins", OdGlyph.PUZZLE),
    SETTINGS("Settings", "Settings", OdGlyph.SETTINGS),
}

/**
 * App state holder. Upstream keeps this in the web app + daemon; on Android
 * it is local state backed by ProjectStore/SettingsStore (filesDir +
 * SharedPreferences, nothing leaves the device except BYOK calls).
 */
class AppState(context: Context) {
    val projectStore = ProjectStore(context)
    private val settingsStore = SettingsStore(context)

    var destination by mutableStateOf(Destination.HOME)
    var openProjectId by mutableStateOf<String?>(null)
    var settings by mutableStateOf(settingsStore.load())
    var projects by mutableStateOf(projectStore.list())
    /** Bumped after project writes so lists/workspace re-read. */
    var projectsVersion by mutableStateOf(0)

    fun saveSettings(next: AppSettings) {
        settings = next
        settingsStore.save(next)
    }

    fun refreshProjects() {
        projects = projectStore.list()
        projectsVersion++
    }

    fun openProject(project: Project) {
        openProjectId = project.id
    }

    fun closeProject() {
        openProjectId = null
        refreshProjects()
    }

    fun go(dest: Destination) {
        destination = dest
        openProjectId = null
    }
}

@Composable
fun rememberAppState(): AppState {
    val context = LocalContext.current
    return remember { AppState(context.applicationContext) }
}

/**
 * Desktop shell (EntryShell): flat white ground, 236px rail with no panel,
 * one main card (#fcfaf9, radius 16) holding the screen. Phone adaptation:
 * rail collapses to a bottom nav in the same visual language; the main
 * card keeps its inset. Workspace replaces the entry shell entirely
 * (desktop project route has no entry rail).
 */
@Composable
fun OpenDesignApp(state: AppState) {
    val t = LocalOdTokens.current
    val wide = LocalConfiguration.current.screenWidthDp >= 600
    Box(Modifier.fillMaxSize().background(t.bg)) {
        if (state.openProjectId != null) {
            WorkspaceScreen(state, state.openProjectId!!)
        } else if (wide) {
            Row(Modifier.fillMaxSize()) {
                NavRail(state)
                MainCard(Modifier.weight(1f).fillMaxHeight()) { Content(state) }
            }
        } else {
            Column(Modifier.fillMaxSize()) {
                MainCard(Modifier.weight(1f).fillMaxWidth()) { Content(state) }
                BottomNav(state)
            }
        }
    }
}

/** The one card on screen: #fcfaf9, radius 16, margin 0 12 12 0 desktop. */
@Composable
private fun MainCard(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val t = LocalOdTokens.current
    val wide = LocalConfiguration.current.screenWidthDp >= 600
    Box(
        modifier
            .padding(
                start = if (wide) 0.dp else 8.dp,
                end = if (wide) 12.dp else 8.dp,
                bottom = 8.dp,
            )
            .shadow(1.dp, RoundedCornerShape(OdRadius.xxlarge))
            .clip(RoundedCornerShape(OdRadius.xxlarge))
            .background(t.mainCard),
    ) {
        content()
    }
}

@Composable
private fun Content(state: AppState) {
    when (state.destination) {
        Destination.HOME -> HomeScreen(state)
        Destination.COMMUNITY -> CommunityScreen(state)
        Destination.ALL_PROJECTS -> AllProjectsScreen(state)
        Destination.DESIGN_SYSTEMS -> DesignSystemsScreen(state)
        Destination.PLUGINS -> PluginsScreen(state)
        Destination.SETTINGS -> SettingsScreen(state)
    }
}

/**
 * Upstream rail (EntryNavRail): 236px track, 212px row column inset 12px,
 * flat on the ground — no panel, border, radius or shadow. Rows 38px,
 * padding 10/10/10/16, radius 12, icon 18, gap 9, label 13/600; quiet ink
 * #5c5c5c, active fill rgba(32,32,32,.10) with ink #121212. Hairline
 * (material-separator) before All projects; Recent projects under Settings.
 * Workspace switcher / account dock are cloud chrome — absent signed-out,
 * exactly like desktop local mode.
 */
@Composable
private fun NavRail(state: AppState) {
    val t = LocalOdTokens.current
    var recentsOpen by remember { mutableStateOf(true) }
    Column(
        Modifier
            .width(236.dp)
            .fillMaxHeight()
            .padding(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 8.dp),
    ) {
        Destination.entries.forEach { dest ->
            if (dest == Destination.ALL_PROJECTS) {
                Spacer(Modifier.height(10.dp))
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(t.separator),
                )
                Spacer(Modifier.height(10.dp))
            }
            val selected = state.destination == dest
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(38.dp)
                    .clip(RoundedCornerShape(OdRadius.xlarge))
                    .background(if (selected) t.railFill else t.bg.copy(alpha = 0f))
                    .clickable { state.go(dest) }
                    .padding(start = 16.dp, end = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OdIcon(
                    dest.glyph,
                    contentDescription = null,
                    tint = if (selected) t.inkActive else t.textMuted,
                    size = 18.dp,
                )
                Spacer(Modifier.width(9.dp))
                Text(
                    dest.label,
                    color = if (selected) t.inkActive else t.textMuted,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = AlbertSans,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.height(2.dp))
        }

        if (state.projects.isNotEmpty()) {
            Spacer(Modifier.height(14.dp))
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(38.dp)
                    .clip(RoundedCornerShape(OdRadius.xlarge))
                    .clickable { recentsOpen = !recentsOpen }
                    .padding(start = 16.dp, end = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "Recent projects",
                    color = t.textMuted,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    fontFamily = AlbertSans,
                    modifier = Modifier.weight(1f),
                )
                OdIcon(
                    if (recentsOpen) OdGlyph.CHEVRON_DOWN else OdGlyph.CHEVRON_RIGHT,
                    contentDescription = null,
                    tint = t.textSoft,
                    size = 14.dp,
                )
            }
            if (recentsOpen) {
                Spacer(Modifier.height(2.dp))
                state.projects.take(11).forEach { project ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .height(38.dp)
                            .clip(RoundedCornerShape(OdRadius.xlarge))
                            .clickable { state.openProject(project) }
                            .padding(start = 16.dp, end = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OdIcon(
                            OdGlyph.FOLDER,
                            contentDescription = null,
                            tint = t.textMuted,
                            size = 16.dp,
                        )
                        Spacer(Modifier.width(9.dp))
                        Text(
                            project.name,
                            color = t.textMuted,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            fontFamily = AlbertSans,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Spacer(Modifier.height(2.dp))
                }
            }
        }
    }
}

/**
 * Phone adaptation of the rail: same glyphs, same quiet/active ink, active
 * item gets the rail's 10% fill as a pill behind the icon. No Material
 * filled icons, no black disc.
 */
@Composable
private fun BottomNav(state: AppState) {
    val t = LocalOdTokens.current
    Column(Modifier.background(t.bg)) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(t.separator))
        Row(
            Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 4.dp, vertical = 6.dp),
        ) {
            Destination.entries.forEach { dest ->
                val selected = state.destination == dest
                Column(
                    Modifier
                        .weight(1f)
                        .clickable { state.go(dest) }
                        .padding(vertical = 2.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        Modifier
                            .width(52.dp)
                            .height(30.dp)
                            .clip(RoundedCornerShape(OdRadius.pill))
                            .background(if (selected) t.railFill else t.bg.copy(alpha = 0f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        OdIcon(
                            dest.glyph,
                            contentDescription = dest.label,
                            tint = if (selected) t.inkActive else t.textMuted,
                            size = 20.dp,
                        )
                    }
                    Spacer(Modifier.height(3.dp))
                    Text(
                        dest.shortLabel,
                        color = if (selected) t.inkActive else t.textMuted,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = AlbertSans,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }
    }
}

/** Design-system picker shared by Home + Workspace composers. */
@Composable
fun DesignSystemPickerDialog(
    state: AppState,
    selectedId: String?,
    onPick: (String?) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val systems = remember { Catalog.designSystems(context) }
    var query by remember { mutableStateOf("") }
    val t = LocalOdTokens.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = t.bg,
        shape = RoundedCornerShape(OdRadius.xxlarge),
        title = {
            Text(
                "Design system",
                color = t.textStrong,
                fontFamily = AlbertSans,
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp,
            )
        },
        text = {
            Column {
                OdSearchField(query, { query = it }, "Search design systems")
                Spacer(Modifier.height(10.dp))
                LazyColumn(Modifier.height(420.dp)) {
                    item {
                        PickerRow(
                            title = "No design system",
                            subtitle = "The model freely improvises the visual style from your prompt.",
                            selected = selectedId == null,
                        ) { onPick(null) }
                    }
                    val filtered = systems.filter {
                        query.isBlank() ||
                            it.name.contains(query, ignoreCase = true) ||
                            it.category.contains(query, ignoreCase = true)
                    }
                    item {
                        Text(
                            "Official presets",
                            color = t.textSoft,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = AlbertSans,
                            modifier = Modifier.padding(vertical = 8.dp),
                        )
                    }
                    items(filtered.size) { i ->
                        val ds = filtered[i]
                        PickerRow(
                            title = ds.name,
                            subtitle = ds.category,
                            selected = selectedId == ds.id,
                            colors = ds.colors,
                        ) { onPick(ds.id) }
                    }
                }
            }
        },
        confirmButton = {
            Text(
                "Clear",
                color = t.textMuted,
                fontFamily = AlbertSans,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp,
                modifier = Modifier.clickable { onPick(null) }.padding(8.dp),
            )
        },
        dismissButton = {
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

@Composable
private fun PickerRow(
    title: String,
    subtitle: String,
    selected: Boolean,
    colors: List<String> = emptyList(),
    onClick: () -> Unit,
) {
    val t = LocalOdTokens.current
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(OdRadius.large))
            .background(if (selected) t.brandSurface else t.bg.copy(alpha = 0f))
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                title,
                color = if (selected) t.brandInk else t.textStrong,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                fontFamily = AlbertSans,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (subtitle.isNotBlank()) {
                Text(
                    subtitle,
                    color = t.textMuted,
                    fontSize = 12.sp,
                    fontFamily = AlbertSans,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (colors.isNotEmpty()) {
            ColorSwatches(colors.take(4))
            Spacer(Modifier.width(8.dp))
        }
        if (selected) {
            OdIcon(OdGlyph.CHECK, contentDescription = null, tint = t.brandInk, size = 16.dp)
        }
    }
}
