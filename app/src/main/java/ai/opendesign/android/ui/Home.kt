package ai.opendesign.android.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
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
@OptIn(ExperimentalLayoutApi::class)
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
            .background(t.bg)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(72.dp))
        Text(
            "Let's create ${ROTATING_WORDS[wordIndex]}",
            color = Color.Black,
            fontSize = 32.sp,
            lineHeight = 40.sp,
            fontWeight = FontWeight.SemiBold,
            fontFamily = FontFamily.Serif, // Georgia upstream
        )
        Spacer(Modifier.height(8.dp))
        Text(
            "Good work starts here",
            color = t.textMuted,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            fontFamily = AlbertSans,
        )
        Spacer(Modifier.height(20.dp))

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

            Spacer(Modifier.height(16.dp))
            // Artifact-type pill row
            FlowRow {
                COMPOSER_PILLS_INLINE.forEach { p ->
                    OdPill(p.label, selected = pill?.id == p.id, onClick = {
                        pill = if (pill?.id == p.id) null else p
                        p.seedPrompt?.let { if (prompt.isBlank()) prompt = it }
                    })
                    Spacer(Modifier.width(8.dp))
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
                if (pill != null) {
                    Spacer(Modifier.width(8.dp))
                    Text(
                        pill!!.description,
                        color = t.textSoft,
                        fontSize = 12.sp,
                        fontFamily = AlbertSans,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(top = 9.dp),
                    )
                }
            }

            Spacer(Modifier.height(28.dp))
            Text(
                "Examples",
                color = t.textSoft,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                fontFamily = AlbertSans,
            )
            Spacer(Modifier.height(10.dp))
            EXAMPLE_PROMPTS.forEach { example ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(OdRadius.xlarge))
                        .border(1.dp, t.borderSoft, RoundedCornerShape(OdRadius.xlarge))
                        .clickable { prompt = example }
                        .padding(horizontal = 16.dp, vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        example,
                        color = t.text,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        fontFamily = AlbertSans,
                    )
                }
                Spacer(Modifier.height(8.dp))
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
