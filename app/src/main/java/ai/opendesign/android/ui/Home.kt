package ai.opendesign.android.ui

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ai.opendesign.android.data.COMPOSER_PILLS
import ai.opendesign.android.data.COMPOSER_PILLS_INLINE
import ai.opendesign.android.data.COMPOSER_PILLS_MORE
import ai.opendesign.android.data.Catalog
import ai.opendesign.android.data.ChatMessage
import ai.opendesign.android.data.ComposerPill
import ai.opendesign.android.data.KNOWN_PROVIDERS
import ai.opendesign.android.data.MessageRole
import ai.opendesign.android.ui.theme.AlbertSans
import ai.opendesign.android.ui.theme.LocalOdTokens
import ai.opendesign.android.ui.theme.OdRadius
import java.util.UUID
import kotlinx.coroutines.delay

private val CAROUSEL_SCENARIOS = listOf(
    "Draft a one-page project brief",
    "Turn my notes into a presentation",
    "Mock up a signup flow",
    "Improve an existing project brief",
    "Create a loading animation",
    "Design slides for a team update",
    "Prototype a dashboard for tracking orders",
    "Lay out a product detail page",
    "Outline a case study",
    "Design a short intro for a landing page",
    "Make a pitch deck for a new product",
    "Describe an app idea",
    "Sketch a landing page layout",
)

private data class ExamplePreset(val title: String, val prompt: String, val thumb: String)

private fun examplesFor(pill: ComposerPill?): List<ExamplePreset> = when (pill?.id) {
    "deck" -> listOf(
        ExamplePreset(
            "Pitch Deck",
            "Make a pitch deck for a new product",
            "community-templates/pitch-deck.webp",
        ),
        ExamplePreset(
            "Team Update Slides",
            "Design slides for a team update",
            "community-templates/social-carousel.jpg",
        ),
        ExamplePreset(
            "New Hire Onboarding Guide",
            "Create a new hire onboarding guide with a first-week schedule, team introductions, learning tasks, and an equipment checklist",
            "community-templates/blog-post.webp",
        ),
        ExamplePreset(
            "Case Study",
            "Outline a case study",
            "community-templates/wireframe-greybox.webp",
        ),
    )
    "motion-design", "hyperframes", "video" -> listOf(
        ExamplePreset(
            "HyperFrames Loop",
            "Create a seamless motion graphics loop for a product launch",
            "community-templates/hyperframes.webp",
        ),
        ExamplePreset(
            "Social Carousel",
            "Design an animated social carousel for a new feature",
            "community-templates/social-carousel.jpg",
        ),
        ExamplePreset(
            "Product Intro",
            "Design a short intro for a landing page",
            "community-templates/workspace-cover.webp",
        ),
        ExamplePreset(
            "Loading Animation",
            "Create a loading animation",
            "community-templates/live-artifact.webp",
        ),
    )
    "image" -> listOf(
        ExamplePreset(
            "Social Carousel",
            "Design a social carousel announcing a product launch",
            "community-templates/social-carousel.jpg",
        ),
        ExamplePreset(
            "Landing Hero",
            "Design a landing page hero image for a coffee subscription",
            "community-templates/open-design-landing.webp",
        ),
        ExamplePreset(
            "Dashboard Graphic",
            "Create a clean dashboard graphic for a presentation",
            "community-templates/dashboard.webp",
        ),
        ExamplePreset(
            "Board Visual",
            "Create a kanban board visual for a team update",
            "community-templates/kanban-board.webp",
        ),
    )
    "document", "audio" -> listOf(
        ExamplePreset(
            "Blog Post",
            "Turn my notes into a polished blog post",
            "community-templates/blog-post.webp",
        ),
        ExamplePreset(
            "Project Brief",
            "Draft a one-page project brief",
            "community-templates/wireframe-sketch.webp",
        ),
        ExamplePreset(
            "Case Study",
            "Outline a case study",
            "community-templates/wireframe-greybox.webp",
        ),
        ExamplePreset(
            "Onboarding Guide",
            "Create a new hire onboarding guide with a first-week schedule and equipment checklist",
            "community-templates/blog-post.webp",
        ),
    )
    else -> listOf(
        ExamplePreset(
            "Luxury Property Website",
            "Design a website for a luxury residential development, showcasing its character through large architectural photos and spacious layouts",
            "community-templates/open-design-landing.webp",
        ),
        ExamplePreset(
            "Gamified Habit App",
            "Design a mobile app that turns daily habits into quests, tracking progress with experience points, levels, and daily streaks",
            "community-templates/mobile-flow.webp",
        ),
        ExamplePreset(
            "Kanban Board",
            "Prototype a kanban board with drag-and-drop columns for tracking team tasks",
            "community-templates/kanban-board.webp",
        ),
        ExamplePreset(
            "Orders Dashboard",
            "Prototype a dashboard for tracking orders",
            "community-templates/dashboard.webp",
        ),
    )
}

private fun glyphForPill(pill: ComposerPill): String = when (pill.id) {
    "prototype" -> OdGlyph.ARTBOARD
    "motion-design" -> OdGlyph.VIDEO_AI
    "deck" -> OdGlyph.KEYNOTE
    "image" -> OdGlyph.IMAGE
    "document" -> OdGlyph.FILE_TEXT
    "hyperframes" -> OdGlyph.PLANET
    "web-clone" -> OdGlyph.GLOBE
    "video" -> OdGlyph.VIDEO
    "audio" -> OdGlyph.MUSIC
    "live-artifact" -> OdGlyph.BAR_CHART
    "webgl" -> OdGlyph.SPARKLING
    else -> OdGlyph.SPARKLING
}

/**
 * Desktop Home (HomeView/HomeHero): Georgia headline, "Good work starts
 * here", grey composer tray wrapping the white input card, working-directory
 * row on the tray, then EITHER the artifact-type pills (nothing picked) OR
 * example rows (type picked). No logo lockup, no dot grid, no stat cards.
 */
@Composable
fun HomeScreen(state: AppState) {
    val t = LocalOdTokens.current
    val context = LocalContext.current
    val wide = LocalConfiguration.current.screenWidthDp >= 600
    var prompt by remember { mutableStateOf("") }
    var pill by remember { mutableStateOf<ComposerPill?>(null) }
    var moreOpen by remember { mutableStateOf(false) }
    var typeMenuOpen by remember { mutableStateOf(false) }
    var dsPickerOpen by remember { mutableStateOf(false) }
    var workingDirOpen by remember { mutableStateOf(false) }
    var dsId by remember { mutableStateOf(state.settings.defaultDesignSystemId) }
    var error by remember { mutableStateOf<String?>(null) }

    val dsName = remember(dsId) { Catalog.designSystem(context, dsId)?.name }
    val skillName = remember(state.settings.defaultSkillId) {
        Catalog.skill(context, state.settings.defaultSkillId)?.name
    }
    val requiresKey = KNOWN_PROVIDERS
        .firstOrNull { it.label == state.settings.providerLabel }
        ?.requiresApiKey ?: true
    val modelConnected = !requiresKey || state.settings.apiKey.isNotBlank()

    // Placeholder typewriter carousel (13 desktop scenarios; narrows by type).
    val scenarios = remember(pill?.id) {
        if (pill == null) CAROUSEL_SCENARIOS else examplesFor(pill).map { it.prompt }
    }
    var scenarioIndex by remember(scenarios) { mutableIntStateOf(0) }
    var typedCount by remember(scenarios) { mutableIntStateOf(0) }
    LaunchedEffect(scenarios, prompt) {
        if (prompt.isNotEmpty()) return@LaunchedEffect
        while (true) {
            val current = scenarios[scenarioIndex % scenarios.size]
            for (i in 0..current.length) {
                typedCount = i
                delay(34)
            }
            delay(1800)
            for (i in current.length downTo 0) {
                typedCount = i
                delay(14)
            }
            delay(260)
            scenarioIndex = (scenarioIndex + 1) % scenarios.size
        }
    }
    val currentScenario = scenarios[scenarioIndex % scenarios.size]
    val placeholder = if (prompt.isEmpty()) {
        currentScenario.take(typedCount.coerceAtMost(currentScenario.length)) + "▏"
    } else {
        "Describe what you want to generate…"
    }

    fun pickPill(next: ComposerPill?) {
        pill = next
        next?.seedPrompt?.let { if (prompt.isBlank()) prompt = it }
    }

    fun submit() {
        // Desktop: Send with an empty composer submits the shown scenario.
        val text = prompt.trim().ifBlank { currentScenario }
        if (text.isEmpty()) return
        val chosen = pill ?: COMPOSER_PILLS_INLINE[0]
        runCatching {
            val name = text.lineSequence().first().take(48).ifBlank { chosen.label }
            val project = state.projectStore.newProject(
                name = name,
                kind = chosen.kind,
                designSystemId = dsId,
                skillId = state.settings.defaultSkillId,
                intent = chosen.intent,
            )
            val withMessage = project.copy(
                messages = listOf(
                    ChatMessage(
                        id = UUID.randomUUID().toString(),
                        role = MessageRole.USER,
                        content = text,
                        createdAt = System.currentTimeMillis(),
                    ),
                ),
                updatedAt = System.currentTimeMillis(),
            )
            state.projectStore.save(withMessage)
            state.refreshProjects()
            state.openProject(withMessage)
        }.onFailure {
            error = "Failed to start the run. Try again."
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = if (wide) 24.dp else 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(if (state.projects.isEmpty()) 92.dp else 56.dp))

        // Georgia 32/600 headline; picked type gets the green gradient plate
        // + breathing caret (desktop identity detail).
        if (pill == null) {
            Text(
                "What would you like to create?",
                color = Color.Black,
                fontSize = 32.sp,
                lineHeight = 40.sp,
                letterSpacing = (-0.64).sp,
                fontWeight = FontWeight.SemiBold,
                fontFamily = FontFamily.Serif,
                textAlign = TextAlign.Center,
            )
        } else {
            val transition = rememberInfiniteTransition(label = "caret")
            val caretAlpha by transition.animateFloat(
                initialValue = 1f,
                targetValue = 0.15f,
                animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
                label = "caretAlpha",
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    buildAnnotatedString {
                        append("Let's create ")
                        withStyle(
                            SpanStyle(
                                brush = Brush.verticalGradient(
                                    0f to Color.Transparent,
                                    0.55f to Color.Transparent,
                                    1f to Color(0xFF00FF08).copy(alpha = 0.5f),
                                ),
                            ),
                        ) {
                            append(pill!!.label)
                        }
                    },
                    color = Color.Black,
                    fontSize = 32.sp,
                    lineHeight = 40.sp,
                    letterSpacing = (-0.64).sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = FontFamily.Serif,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.width(6.dp))
                Box(
                    Modifier
                        .width(4.dp)
                        .height(34.dp)
                        .alpha(caretAlpha)
                        .background(Color(0xFF00FF08)),
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            "Good work starts here",
            color = t.textMuted,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            fontFamily = AlbertSans,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(20.dp))

        Column(Modifier.widthIn(max = 728.dp).fillMaxWidth()) {
            Box {
                OdComposer(
                    value = prompt,
                    onValueChange = { prompt = it },
                    onSend = { submit() },
                    placeholder = placeholder,
                    designSystemName = dsName,
                    onPickDesignSystem = { dsPickerOpen = true },
                    onClearDesignSystem = { dsId = null },
                    modelLabel = shortModelLabel(state.settings.model),
                    modelConnected = modelConnected,
                    onModelClick = { state.go(Destination.SETTINGS) },
                    homeTray = true,
                    typePill = pill,
                    typeGlyph = pill?.let { glyphForPill(it) },
                    onClearType = { pill = null },
                    onTypeMenu = { typeMenuOpen = true },
                    contextChip = skillName?.let { "Skill: $it" },
                    onClearContextChip = {
                        state.saveSettings(state.settings.copy(defaultSkillId = null))
                    },
                    plusMenu = listOf(
                        PlusMenuItem(OdGlyph.PALETTE, "Design system") { dsPickerOpen = true },
                        PlusMenuItem(OdGlyph.PUZZLE, "Skills") { state.go(Destination.PLUGINS) },
                        PlusMenuItem(OdGlyph.GLOBE, "Community templates") {
                            state.go(Destination.COMMUNITY)
                        },
                    ),
                    workingDirectoryLabel = "Working directory",
                    onWorkingDirectory = { workingDirOpen = true },
                )
                // Type-switch menu anchored to the composer (footer pill tap).
                DropdownMenu(expanded = typeMenuOpen, onDismissRequest = { typeMenuOpen = false }) {
                    COMPOSER_PILLS.forEach { p ->
                        DropdownMenuItem(
                            text = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(9.dp),
                                ) {
                                    OdIcon(
                                        glyphForPill(p),
                                        contentDescription = null,
                                        tint = if (p.id == pill?.id) t.brandInk else t.textMuted,
                                        size = 16.dp,
                                    )
                                    Text(
                                        p.label,
                                        fontFamily = AlbertSans,
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 13.sp,
                                        color = t.textStrong,
                                    )
                                    if (p.id == pill?.id) {
                                        OdIcon(OdGlyph.CHECK, contentDescription = null, tint = t.brandInk, size = 14.dp)
                                    }
                                }
                            },
                            onClick = {
                                typeMenuOpen = false
                                pickPill(p)
                            },
                        )
                    }
                }
                DropdownMenu(expanded = workingDirOpen, onDismissRequest = { workingDirOpen = false }) {
                    DropdownMenuItem(
                        text = {
                            Text(
                                "Projects are stored on this device",
                                fontFamily = AlbertSans,
                                fontSize = 13.sp,
                                color = t.textMuted,
                            )
                        },
                        onClick = { workingDirOpen = false },
                    )
                    DropdownMenuItem(
                        text = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(9.dp),
                            ) {
                                OdIcon(OdGlyph.FILE, contentDescription = null, tint = t.textMuted, size = 16.dp)
                                Text(
                                    "All projects",
                                    fontFamily = AlbertSans,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 13.sp,
                                    color = t.textStrong,
                                )
                            }
                        },
                        onClick = {
                            workingDirOpen = false
                            state.go(Destination.ALL_PROJECTS)
                        },
                    )
                }
            }

            if (error != null) {
                Spacer(Modifier.height(10.dp))
                Text(
                    error!!,
                    color = t.red,
                    fontSize = 13.sp,
                    fontFamily = AlbertSans,
                    fontWeight = FontWeight.Medium,
                )
            }

            Spacer(Modifier.height(18.dp))
            if (pill == null) {
                // Type pills below the composer only when nothing is picked.
                FlowRow(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    COMPOSER_PILLS_INLINE.forEach { p ->
                        OdTypePill(p.label, glyphForPill(p), onClick = { pickPill(p) })
                    }
                    Box {
                        OdTypePill("More", null, onClick = { moreOpen = true }, chevron = true)
                        DropdownMenu(expanded = moreOpen, onDismissRequest = { moreOpen = false }) {
                            COMPOSER_PILLS_MORE.forEach { p ->
                                DropdownMenuItem(
                                    text = {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(9.dp),
                                        ) {
                                            OdIcon(glyphForPill(p), contentDescription = null, tint = t.textMuted, size = 16.dp)
                                            Text(
                                                p.label,
                                                fontFamily = AlbertSans,
                                                fontWeight = FontWeight.Medium,
                                                fontSize = 13.sp,
                                                color = t.textStrong,
                                            )
                                        }
                                    },
                                    onClick = {
                                        moreOpen = false
                                        pickPill(p)
                                    },
                                )
                            }
                        }
                    }
                }
            } else {
                // Example rows replace the pill row once a type is picked.
                examplesFor(pill).forEach { example ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(OdRadius.xlarge))
                            .clickable { prompt = example.prompt }
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        AssetImage(
                            path = example.thumb,
                            contentDescription = null,
                            modifier = Modifier
                                .size(width = 100.dp, height = 56.dp)
                                .clip(RoundedCornerShape(OdRadius.large))
                                .background(t.bgSubtle),
                            contentScale = ContentScale.Crop,
                        )
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                OdIcon(
                                    OdGlyph.SPARKLING_FILL,
                                    contentDescription = null,
                                    tint = t.textMuted,
                                    size = 13.dp,
                                )
                                Text(
                                    example.title,
                                    color = t.text,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    fontFamily = AlbertSans,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Spacer(Modifier.height(3.dp))
                            Text(
                                example.prompt,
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
            Spacer(Modifier.height(48.dp))
        }
    }

    if (dsPickerOpen) {
        DesignSystemPickerDialog(
            state = state,
            selectedId = dsId,
            onPick = {
                dsId = it
                dsPickerOpen = false
            },
            onDismiss = { dsPickerOpen = false },
        )
    }
}
