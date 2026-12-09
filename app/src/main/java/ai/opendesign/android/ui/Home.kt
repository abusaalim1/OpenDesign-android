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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ai.opendesign.android.data.COMPOSER_PILLS_INLINE
import ai.opendesign.android.data.COMPOSER_PILLS_MORE
import ai.opendesign.android.data.Catalog
import ai.opendesign.android.data.ComposerPill
import ai.opendesign.android.ui.theme.AlbertSans
import ai.opendesign.android.ui.theme.LocalOdTokens
import ai.opendesign.android.ui.theme.OdRadius
import kotlinx.coroutines.delay

private val ROTATING_WORDS = listOf("prototypes", "slide decks", "documents")

private val EXAMPLE_PROMPTS = listOf(
    "Draft a one-page project brief",
    "Turn my notes into a presentation",
    "Mock up a signup flow",
    "Prototype a dashboard for tracking orders",
    "Make a pitch deck for a new product",
    "Design a landing page for a coffee subscription",
    "Create a mobile app onboarding flow",
    "Build a portfolio page for a photographer",
)

/**
 * Home (upstream HomeView/HomeHero): Georgia serif headline with rotating
 * word, "Good work starts here", composer card, artifact-type pills
 * (Prototype · Motion design · Slide deck · More), example prompt cards.
 * No stat cards, no recents grid (upstream product decision).
 */
@Composable
fun HomeScreen(state: AppState) {
    val t = LocalOdTokens.current
    val context = LocalContext.current
    var prompt by remember { mutableStateOf("") }
    var pill by remember { mutableStateOf<ComposerPill?>(null) }
    var moreOpen by remember { mutableStateOf(false) }
    var dsPickerOpen by remember { mutableStateOf(false) }
    var dsId by remember { mutableStateOf(state.settings.defaultDesignSystemId) }
    var error by remember { mutableStateOf<String?>(null) }
    var wordIndex by remember { mutableStateOf(0) }

    LaunchedEffect(Unit) {
        while (true) {
            delay(2600)
            wordIndex = (wordIndex + 1) % ROTATING_WORDS.size
        }
    }

    val dsName = remember(dsId) { Catalog.designSystem(context, dsId)?.name }
    val skillName = remember(state.settings.defaultSkillId) {
        Catalog.skill(context, state.settings.defaultSkillId)?.name
    }

    fun submit() {
        val text = prompt.trim()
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
                    ai.opendesign.android.data.ChatMessage(
                        id = java.util.UUID.randomUUID().toString(),
                        role = ai.opendesign.android.data.MessageRole.USER,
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
            .background(t.accentTint)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(54.dp))
        Text(
            "Let's create ${ROTATING_WORDS[wordIndex]}",
            color = t.textStrong,
            fontSize = 30.sp,
            lineHeight = 37.sp,
            letterSpacing = (-0.5).sp,
            fontWeight = FontWeight.SemiBold,
            fontFamily = FontFamily.Serif, // Georgia upstream
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(10.dp))
        Text(
            "Good work starts here",
            color = t.textMuted,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            fontFamily = AlbertSans,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(26.dp))

        Column(Modifier.widthIn(max = 728.dp).fillMaxWidth()) {
            OdComposer(
                value = prompt,
                onValueChange = { prompt = it },
                onSend = { submit() },
                sendEnabled = prompt.isNotBlank(),
                designSystemLabel = dsName ?: "Style · Auto",
                onPickDesignSystem = { dsPickerOpen = true },
                executionLabel = "BYOK · ${state.settings.model.ifBlank { "default" }}",
                onExecutionClick = { state.go(Destination.SETTINGS) },
                contextChip = skillName?.let { "Skill: $it" },
                onClearContextChip = {
                    state.saveSettings(state.settings.copy(defaultSkillId = null))
                },
            )

            if (error != null) {
                Spacer(Modifier.height(10.dp))
                Text(error!!, color = t.red, fontSize = 13.sp, fontFamily = AlbertSans, fontWeight = FontWeight.Medium)
            }

            Spacer(Modifier.height(18.dp))
            // Artifact-type pill row — single scrolling row on phone
            OdPillRow(horizontalPadding = 2.dp) {
                COMPOSER_PILLS_INLINE.forEach { p ->
                    OdPill(p.label, selected = pill?.id == p.id, onClick = {
                        pill = if (pill?.id == p.id) null else p
                        p.seedPrompt?.let { if (prompt.isBlank()) prompt = it }
                    })
                }
                Box {
                    OdPill("More ⌄", selected = pill != null && COMPOSER_PILLS_MORE.any { it.id == pill?.id }, onClick = { moreOpen = true })
                    DropdownMenu(expanded = moreOpen, onDismissRequest = { moreOpen = false }) {
                        COMPOSER_PILLS_MORE.forEach { p ->
                            DropdownMenuItem(
                                text = {
                                    Column {
                                        Text(p.label, fontFamily = AlbertSans, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = t.textStrong)
                                        Text(p.description, fontFamily = AlbertSans, fontSize = 12.sp, color = t.textMuted)
                                    }
                                },
                                onClick = {
                                    pill = p
                                    moreOpen = false
                                    p.seedPrompt?.let { if (prompt.isBlank()) prompt = it }
                                },
                            )
                        }
                    }
                }
            }
            if (pill != null) {
                Spacer(Modifier.height(10.dp))
                Text(
                    pill!!.description,
                    color = t.textSoft,
                    fontSize = 12.sp,
                    fontFamily = AlbertSans,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(start = 4.dp),
                )
            }

            Spacer(Modifier.height(32.dp))
            Text(
                "EXAMPLES",
                color = t.textSoft,
                fontSize = 11.sp,
                letterSpacing = 1.4.sp,
                fontWeight = FontWeight.SemiBold,
                fontFamily = AlbertSans,
                modifier = Modifier.padding(start = 4.dp),
            )
            Spacer(Modifier.height(12.dp))
            EXAMPLE_PROMPTS.forEach { example ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .shadow(1.dp, RoundedCornerShape(OdRadius.xxlarge))
                        .clip(RoundedCornerShape(OdRadius.xxlarge))
                        .background(t.bg)
                        .border(1.dp, t.borderSoft, RoundedCornerShape(OdRadius.xxlarge))
                        .clickable { prompt = example }
                        .padding(horizontal = 17.dp, vertical = 15.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        example,
                        color = t.text,
                        fontSize = 14.sp,
                        lineHeight = 19.sp,
                        fontWeight = FontWeight.Medium,
                        fontFamily = AlbertSans,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(10.dp))
                    Text("↗", color = t.textFaint, fontSize = 15.sp, fontFamily = AlbertSans)
                }
                Spacer(Modifier.height(10.dp))
            }
            Spacer(Modifier.height(40.dp))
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
