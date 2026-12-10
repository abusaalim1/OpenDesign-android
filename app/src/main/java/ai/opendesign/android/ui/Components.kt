package ai.opendesign.android.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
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
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ai.opendesign.android.data.ComposerPill
import ai.opendesign.android.ui.theme.AlbertSans
import ai.opendesign.android.ui.theme.LocalOdTokens
import ai.opendesign.android.ui.theme.OdRadius
import ai.opendesign.android.ui.theme.OdTokens

/**
 * Shared building blocks, measured from the desktop components
 * (apps/web/src). No Material look: every control is custom-drawn to the
 * upstream metrics in ~/workspace/opendesign-android/desktop-spec/.
 */

// ---------------------------------------------------------------------------
// Search field (catalog screens): white, 1px #dbdbdb, radius 10
// ---------------------------------------------------------------------------

@Composable
fun OdSearchField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
) {
    val t = LocalOdTokens.current
    Row(
        modifier = modifier
            .height(36.dp)
            .clip(RoundedCornerShape(OdRadius.large))
            .background(t.bg)
            .border(1.dp, t.border, RoundedCornerShape(OdRadius.large))
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        OdIcon(OdGlyph.SEARCH, contentDescription = null, tint = t.textSoft, size = 16.dp)
        Spacer(Modifier.width(8.dp))
        Box(Modifier.weight(1f)) {
            if (value.isEmpty()) {
                Text(
                    placeholder,
                    color = t.textSoft,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    fontFamily = AlbertSans,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = TextStyle(
                    color = t.textStrong,
                    fontSize = 13.sp,
                    fontFamily = AlbertSans,
                    fontWeight = FontWeight.Medium,
                ),
                cursorBrush = SolidColor(t.accent),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (value.isNotEmpty()) {
            OdIcon(
                OdGlyph.CLOSE,
                contentDescription = "Clear",
                tint = t.textSoft,
                size = 14.dp,
                modifier = Modifier.clickable { onValueChange("") }.padding(4.dp),
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Pills
// ---------------------------------------------------------------------------

/**
 * Home artifact-type pill: 38px, padding 4×12, radius pill, 1px #dbdbdb,
 * bg #fafafa, ink #202020 13/500, icon 18 muted. No selected state in the
 * row — picking a type moves it into the composer footer.
 */
@Composable
fun OdTypePill(
    label: String,
    glyph: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    chevron: Boolean = false,
) {
    val t = LocalOdTokens.current
    Row(
        modifier = modifier
            .height(38.dp)
            .clip(RoundedCornerShape(OdRadius.pill))
            .background(t.bgPanel)
            .border(1.dp, t.border, RoundedCornerShape(OdRadius.pill))
            .clickable { onClick() }
            .padding(horizontal = if (chevron) 15.dp else 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (chevron) 10.dp else 8.dp),
    ) {
        if (glyph != null) {
            OdIcon(glyph, contentDescription = null, tint = t.textMuted, size = 18.dp)
        }
        Text(
            label,
            color = t.textStrong,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            fontFamily = AlbertSans,
            maxLines = 1,
            softWrap = false,
        )
        if (chevron) {
            OdIcon(OdGlyph.CHEVRON_DOWN, contentDescription = null, tint = t.textMuted, size = 14.dp)
        }
    }
}

/** Filter pill (catalog categories): selected = white on the tinted ground. */
@Composable
fun OdPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val t = LocalOdTokens.current
    Box(
        modifier = modifier
            .height(36.dp)
            .clip(RoundedCornerShape(OdRadius.pill))
            .background(if (selected) t.bg else t.bg.copy(alpha = 0f))
            .then(
                if (selected) {
                    Modifier.border(1.dp, t.borderSoft, RoundedCornerShape(OdRadius.pill))
                } else {
                    Modifier
                },
            )
            .clickable { onClick() }
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            color = if (selected) t.textStrong else t.textMuted,
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            fontFamily = AlbertSans,
            maxLines = 1,
            softWrap = false,
        )
    }
}

/** Single horizontally-scrolling pill row. */
@Composable
fun OdPillRow(
    modifier: Modifier = Modifier,
    horizontalPadding: Dp = 20.dp,
    content: @Composable RowScope.() -> Unit,
) {
    Row(
        modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = horizontalPadding, vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

// ---------------------------------------------------------------------------
// Segmented control (Preview/Code, Expert suites/Skills, Chat/Preview):
// #ededed track, padding 2, pill; segment 32px; active #fafafa + 1px #dbdbdb,
// 600 #202020; inactive 12px #848484. No shadow.
// ---------------------------------------------------------------------------

@Composable
fun OdSegmented(
    options: List<Pair<String, String?>>, // label to glyph
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val t = LocalOdTokens.current
    Row(
        modifier
            .clip(RoundedCornerShape(OdRadius.pill))
            .background(t.bgSubtle)
            .padding(2.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        options.forEachIndexed { index, (label, glyph) ->
            val selected = index == selectedIndex
            Row(
                Modifier
                    .height(32.dp)
                    .clip(RoundedCornerShape(OdRadius.pill))
                    .background(if (selected) t.bgPanel else t.bgSubtle)
                    .then(
                        if (selected) {
                            Modifier.border(1.dp, t.border, RoundedCornerShape(OdRadius.pill))
                        } else {
                            Modifier
                        },
                    )
                    .clickable { onSelect(index) }
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (glyph != null) {
                    OdIcon(
                        glyph,
                        contentDescription = null,
                        tint = if (selected) t.textStrong else t.textSoft,
                        size = 14.dp,
                    )
                }
                Text(
                    label,
                    color = if (selected) t.textStrong else t.textSoft,
                    fontSize = 12.sp,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    fontFamily = AlbertSans,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Buttons
// ---------------------------------------------------------------------------

/** Primitive .primary: bg #202020, pill radius, white 13/600, height 36. */
@Composable
fun OdPrimaryButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    glyph: String? = null,
) {
    val t = LocalOdTokens.current
    Row(
        modifier = modifier
            .height(36.dp)
            .clip(RoundedCornerShape(OdRadius.pill))
            .background(if (enabled) t.textStrong else t.bgSubtle)
            .clickable(enabled = enabled) { onClick() }
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (glyph != null) {
            OdIcon(
                glyph,
                contentDescription = null,
                tint = if (enabled) t.bg else t.textFaint,
                size = 14.dp,
            )
        }
        Text(
            label,
            color = if (enabled) t.bg else t.textFaint,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            fontFamily = AlbertSans,
            maxLines = 1,
            softWrap = false,
        )
    }
}

/** Header black action (+ Add / + Create): radius 10, height 40. */
@Composable
fun OdAddButton(label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val t = LocalOdTokens.current
    Row(
        modifier = modifier
            .height(34.dp)
            .clip(RoundedCornerShape(OdRadius.large))
            .background(t.accent)
            .border(1.dp, Color(0xFFADADAD), RoundedCornerShape(OdRadius.large))
            .clickable { onClick() }
            .padding(horizontal = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        OdIcon(OdGlyph.PLUS, contentDescription = null, tint = t.accentContrast, size = 15.dp)
        Text(
            label,
            color = t.accentContrast,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            fontFamily = AlbertSans,
        )
    }
}

/** Quiet bordered button: 1px #dbdbdb, radius 8, 13/600. */
@Composable
fun OdGhostButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    glyph: String? = null,
) {
    val t = LocalOdTokens.current
    Row(
        modifier = modifier
            .height(36.dp)
            .clip(RoundedCornerShape(OdRadius.medium))
            .background(Color.Transparent)
            .border(1.dp, t.border, RoundedCornerShape(OdRadius.medium))
            .clickable { onClick() }
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (glyph != null) {
            OdIcon(glyph, contentDescription = null, tint = t.textMuted, size = 14.dp)
        }
        Text(
            label,
            color = t.text,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            fontFamily = AlbertSans,
            maxLines = 1,
            softWrap = false,
        )
    }
}

/** "Try it" pill on skill cards: #ededed fill, 13/500, height 36. */
@Composable
fun OdTryButton(label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val t = LocalOdTokens.current
    Box(
        modifier = modifier
            .widthIn(min = 80.dp)
            .height(28.dp)
            .clip(RoundedCornerShape(OdRadius.pill))
            .background(Color(0xFFEFEFEF))
            .border(1.dp, Color(0xFFBABABA), RoundedCornerShape(OdRadius.pill))
            .clickable { onClick() }
            .padding(horizontal = 11.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            color = t.accent,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            fontFamily = AlbertSans,
            maxLines = 1,
            softWrap = false,
        )
    }
}

// ---------------------------------------------------------------------------
// Composer
// ---------------------------------------------------------------------------

/** 36px #fafafa disc (plus / design-system picker), glyph 16 #5c5c5c. */
@Composable
fun ComposerDisc(
    glyph: String,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val t = LocalOdTokens.current
    Box(
        modifier = modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(t.bgPanel)
            .clickable { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        OdIcon(glyph, contentDescription = contentDescription, tint = t.textMuted, size = 16.dp)
    }
}

/**
 * Send mark: squircle (radius = size × 14/32), bg #202020, full-bleed
 * #00ff08 arrow-up-fill glyph. Disabled keeps identical colours — desktop
 * never greys it. Stop variant swaps in the green stop square.
 */
@Composable
fun SendButton(
    size: Dp,
    sending: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val t = LocalOdTokens.current
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(size * 14f / 32f))
            .background(t.sendInk)
            .clickable { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        OdIcon(
            if (sending) OdGlyph.STOP else OdGlyph.ARROW_UP_FILL,
            contentDescription = if (sending) "Stop" else "Run",
            tint = t.sendGround,
            size = if (sending) size * 0.55f else size,
        )
    }
}

/** Focus border beam: green→cyan blob orbiting the card perimeter (8s). */
@Composable
private fun Modifier.focusBeam(active: Boolean, radius: Dp): Modifier {
    if (!active) return this
    val transition = rememberInfiniteTransition(label = "beam")
    val angle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(8000, easing = LinearEasing)),
        label = "beamAngle",
    )
    return this.drawWithContent {
        drawContent()
        rotate(angle) {
            drawRoundRect(
                brush = Brush.sweepGradient(
                    0f to Color.Transparent,
                    0.08f to Color(0xFF00FBFF),
                    0.14f to Color(0xFF00FF08),
                    0.22f to Color.Transparent,
                    1f to Color.Transparent,
                    center = center,
                ),
                cornerRadius = CornerRadius(radius.toPx(), radius.toPx()),
                style = Stroke(width = 1.5.dp.toPx()),
            )
        }
    }
}

data class PlusMenuItem(val glyph: String, val label: String, val action: () -> Unit)

/**
 * The desktop composer. Home variant: grey tray (#ededed, radius 20,
 * padding 4/4/8) wrapping the white input card (radius 16, padding 15)
 * plus the working-directory row on the tray. Chat variant: single white
 * card (radius 16, padding 5, border #ededed, no shadow).
 *
 * Footer (36px controls, gap 6): + disc · design-system disc/pill ·
 * selected-type green pill (home) · spacer · model chip · send squircle.
 */
@Composable
fun OdComposer(
    value: String,
    onValueChange: (String) -> Unit,
    onSend: () -> Unit,
    placeholder: String,
    designSystemName: String?,
    onPickDesignSystem: () -> Unit,
    onClearDesignSystem: () -> Unit,
    modelLabel: String,
    modelConnected: Boolean,
    onModelClick: () -> Unit,
    modifier: Modifier = Modifier,
    homeTray: Boolean = false,
    typePill: ComposerPill? = null,
    typeGlyph: String? = null,
    onClearType: () -> Unit = {},
    onTypeMenu: () -> Unit = {},
    contextChip: String? = null,
    onClearContextChip: (() -> Unit)? = null,
    sending: Boolean = false,
    onStop: (() -> Unit)? = null,
    plusMenu: List<PlusMenuItem> = emptyList(),
    workingDirectoryLabel: String? = null,
    onWorkingDirectory: () -> Unit = {},
) {
    val t = LocalOdTokens.current
    var focused by remember { mutableStateOf(false) }
    var plusOpen by remember { mutableStateOf(false) }

    val inputCard: @Composable () -> Unit = {
        Column(
            Modifier
                .fillMaxWidth()
                .focusBeam(focused, OdRadius.xxlarge)
                .clip(RoundedCornerShape(OdRadius.xxlarge))
                .background(t.bg)
                .border(
                    1.dp,
                    if (homeTray) {
                        if (focused) t.borderSoft else Color.Transparent
                    } else {
                        t.borderSoft
                    },
                    RoundedCornerShape(OdRadius.xxlarge),
                )
                .padding(if (homeTray) 15.dp else 5.dp),
        ) {
            if (contextChip != null) {
                Row(
                    Modifier
                        .clip(RoundedCornerShape(OdRadius.large))
                        .background(t.brandSurface)
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    OdIcon(OdGlyph.SPARKLING_FILL, contentDescription = null, tint = t.brandInk, size = 12.dp)
                    Text(
                        contextChip,
                        color = t.brandInk,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = AlbertSans,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.widthIn(max = 200.dp),
                    )
                    if (onClearContextChip != null) {
                        OdIcon(
                            OdGlyph.CLOSE,
                            contentDescription = "Clear",
                            tint = t.brandInk,
                            size = 12.dp,
                            modifier = Modifier.clickable { onClearContextChip() }.padding(2.dp),
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
            }

            Box(
                Modifier
                    .fillMaxWidth()
                    .padding(if (homeTray) 0.dp else 4.dp),
            ) {
                if (value.isEmpty()) {
                    Text(
                        placeholder,
                        color = t.textSoft,
                        fontSize = if (homeTray) 13.sp else 13.sp,
                        lineHeight = 21.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = AlbertSans,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    textStyle = TextStyle(
                        color = Color(0xFF353535),
                        fontSize = if (homeTray) 14.sp else 13.sp,
                        lineHeight = if (homeTray) 22.sp else 22.sp,
                        fontFamily = AlbertSans,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    cursorBrush = SolidColor(t.accent),
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { focused = it.isFocused },
                    minLines = if (homeTray) 2 else 3,
                    maxLines = 8,
                )
            }

            Spacer(Modifier.height(8.dp))

            Row(
                Modifier.fillMaxWidth().padding(horizontal = if (homeTray) 0.dp else 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box {
                    ComposerDisc(OdGlyph.PLUS, "Add context", onClick = {
                        if (plusMenu.isEmpty()) onPickDesignSystem() else plusOpen = true
                    })
                    DropdownMenu(expanded = plusOpen, onDismissRequest = { plusOpen = false }) {
                        plusMenu.forEach { item ->
                            DropdownMenuItem(
                                text = {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(9.dp),
                                    ) {
                                        OdIcon(item.glyph, contentDescription = null, tint = t.textMuted, size = 16.dp)
                                        Text(
                                            item.label,
                                            fontFamily = AlbertSans,
                                            fontWeight = FontWeight.Medium,
                                            fontSize = 13.sp,
                                            color = t.textStrong,
                                        )
                                    }
                                },
                                onClick = {
                                    plusOpen = false
                                    item.action()
                                },
                            )
                        }
                    }
                }

                // Design-system picker: disc when unselected, pill when selected.
                if (designSystemName == null) {
                    ComposerDisc(OdGlyph.PALETTE, "Design system", onClick = onPickDesignSystem)
                } else {
                    Row(
                        Modifier
                            .height(36.dp)
                            .widthIn(max = 180.dp)
                            .clip(RoundedCornerShape(OdRadius.pill))
                            .background(t.bgPanel)
                            .clickable { onPickDesignSystem() }
                            .padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        OdIcon(OdGlyph.PALETTE, contentDescription = null, tint = t.textMuted, size = 16.dp)
                        Text(
                            designSystemName,
                            color = t.textMuted,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = AlbertSans,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        OdIcon(
                            OdGlyph.CLOSE,
                            contentDescription = "Clear design system",
                            tint = t.textSoft,
                            size = 13.dp,
                            modifier = Modifier.clickable { onClearDesignSystem() }.padding(2.dp),
                        )
                    }
                }

                // Selected-type green pill (home only).
                if (typePill != null) {
                    Row(
                        Modifier
                            .height(36.dp)
                            .widthIn(max = 200.dp)
                            .clip(RoundedCornerShape(OdRadius.pill))
                            .background(t.brandSurface)
                            .clickable { onTypeMenu() }
                            .padding(start = 10.dp, end = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        if (typeGlyph != null) {
                            OdIcon(
                                typeGlyph,
                                contentDescription = "Clear type",
                                tint = t.brandInk,
                                size = 18.dp,
                                modifier = Modifier.clickable { onClearType() }.padding(2.dp),
                            )
                        }
                        Text(
                            typePill.label,
                            color = t.brandInk,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = AlbertSans,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        OdIcon(OdGlyph.CHEVRON_DOWN, contentDescription = null, tint = t.brandInk, size = 12.dp)
                    }
                }

                Spacer(Modifier.weight(1f))

                // Model chip: connection dot + short label (desktop collapses
                // the label until hover; phone has no hover, so it shows).
                Row(
                    Modifier
                        .height(36.dp)
                        .widthIn(max = 168.dp)
                        .clip(RoundedCornerShape(OdRadius.pill))
                        .background(t.bgPanel)
                        .clickable { onModelClick() }
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    Box(
                        Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(if (modelConnected) t.green else t.textSoft),
                    )
                    Text(
                        modelLabel,
                        color = t.text,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = AlbertSans,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                SendButton(
                    size = if (homeTray) 36.dp else 32.dp,
                    sending = sending,
                    onClick = { if (sending) onStop?.invoke() else onSend() },
                )
            }
        }
    }

    if (homeTray) {
        Column(
            modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(t.bgSubtle)
                .padding(start = 4.dp, end = 4.dp, top = 4.dp, bottom = 8.dp),
        ) {
            inputCard()
            if (workingDirectoryLabel != null) {
                Spacer(Modifier.height(4.dp))
                Row(
                    Modifier
                        .clip(RoundedCornerShape(OdRadius.pill))
                        .clickable { onWorkingDirectory() }
                        .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(9.dp),
                ) {
                    OdIcon(
                        OdGlyph.FOLDER_2,
                        contentDescription = null,
                        tint = t.textMuted.copy(alpha = 0.75f),
                        size = 16.dp,
                    )
                    Text(
                        workingDirectoryLabel,
                        color = t.textMuted,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = AlbertSans,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    OdIcon(
                        OdGlyph.CHEVRON_DOWN,
                        contentDescription = null,
                        tint = t.textMuted.copy(alpha = 0.55f),
                        size = 16.dp,
                    )
                }
            }
        }
    } else {
        Box(modifier.fillMaxWidth()) { inputCard() }
    }
}

// ---------------------------------------------------------------------------
// Titles, empty states, swatches, monograms
// ---------------------------------------------------------------------------

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    val t = LocalOdTokens.current
    Text(
        text,
        color = t.textStrong,
        fontSize = 20.sp,
        lineHeight = 25.sp,
        letterSpacing = (-0.2).sp,
        fontWeight = FontWeight.SemiBold,
        fontFamily = AlbertSans,
        modifier = modifier,
    )
}

@Composable
fun EmptyState(text: String, modifier: Modifier = Modifier) {
    val t = LocalOdTokens.current
    Box(
        modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 44.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text,
            color = t.textMuted,
            fontSize = 13.sp,
            lineHeight = 19.sp,
            fontFamily = AlbertSans,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center,
        )
    }
}

fun parseHexColor(hex: String): Color? {
    val h = hex.trim().removePrefix("#")
    return runCatching {
        when (h.length) {
            3 -> Color(
                android.graphics.Color.rgb(
                    h[0].digitToInt(16) * 17,
                    h[1].digitToInt(16) * 17,
                    h[2].digitToInt(16) * 17,
                ),
            )
            6 -> Color(android.graphics.Color.parseColor("#$h"))
            8 -> Color(android.graphics.Color.parseColor("#$h"))
            else -> null
        }
    }.getOrNull()
}

@Composable
fun ColorSwatches(colors: List<String>, modifier: Modifier = Modifier, size: Dp = 20.dp) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        colors.take(6).forEach { hex ->
            val c = parseHexColor(hex)
            if (c != null) {
                Box(
                    Modifier
                        .size(size)
                        .clip(RoundedCornerShape(6.dp))
                        .background(c)
                        .border(1.dp, LocalOdTokens.current.borderSoft, RoundedCornerShape(6.dp)),
                )
            }
        }
    }
}

/**
 * Skill monogram tile: pastel rounded square with two-letter initials,
 * hue derived deterministically from the name (desktop catalog look).
 */
@Composable
fun MonogramTile(name: String, size: Dp = 36.dp) {
    val letters = remember(name) {
        val parts = name.split(Regex("[^A-Za-z0-9]+")).filter { it.isNotBlank() }
        when {
            parts.size >= 2 -> (parts[0].take(1) + parts[1].take(1)).uppercase()
            parts.size == 1 -> parts[0].take(2).uppercase()
            else -> "OD"
        }
    }
    val (bg, ink) = remember(name) { monogramColors(name) }
    Box(
        Modifier
            .size(size)
            .clip(RoundedCornerShape(OdRadius.large))
            .background(bg)
            .border(1.dp, LocalOdTokens.current.border, RoundedCornerShape(OdRadius.large)),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            letters,
            color = ink,
            fontSize = if (size >= 60.dp) 18.sp else 12.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = AlbertSans,
        )
    }
}

private fun monogramColors(name: String): Pair<Color, Color> {
    // Pastel pairs sampled from the desktop plugins screenshot.
    val pairs = listOf(
        Color(0xFFFFF1D6) to Color(0xFFB15E00),
        Color(0xFFE9E4FF) to Color(0xFF4B2FBF),
        Color(0xFFDFF3F7) to Color(0xFF0A7EA4),
        Color(0xFFFFE0EC) to Color(0xFFC2185B),
        Color(0xFFE2F5E4) to Color(0xFF1E7B34),
        Color(0xFFE3ECFF) to Color(0xFF2348B8),
        Color(0xFFFFE8D9) to Color(0xFFB34A00),
        Color(0xFFF3E8FF) to Color(0xFF6D4FF5),
    )
    var hash = 0
    for (c in name) hash = (hash * 31 + c.code) and 0x7fffffff
    return pairs[hash % pairs.size]
}

/**
 * Compact model label: "claude-sonnet-4-5" reads as "Sonnet 4.5" on a
 * phone. Full model id stays in Settings.
 */
fun shortModelLabel(model: String): String {
    var m = model.trim()
    if (m.isBlank()) return "BYOK"
    m = m.removePrefix("claude-").removePrefix("anthropic/")
    val words = m.split("-").filter { it.isNotBlank() }
    val pretty = buildString {
        words.forEachIndexed { i, w ->
            when {
                w.all { it.isDigit() } && i > 0 && words[i - 1].all { it.isDigit() } ->
                    append(".").append(w)
                w.all { it.isDigit() } -> {
                    if (isNotEmpty()) append(" ")
                    append(w)
                }
                else -> {
                    if (isNotEmpty()) append(" ")
                    append(w.replaceFirstChar { it.uppercase() })
                }
            }
        }
    }
    return pretty.ifBlank { model }
}

/** Card shadow matching --shadow-xs/sm without Material elevation tint. */
fun Modifier.odCardShadow(radius: Dp = OdRadius.xxlarge): Modifier =
    this.shadow(1.dp, RoundedCornerShape(radius), clip = false)

val OdTokens.cardBorder: Color get() = borderSoft
