package ai.opendesign.android.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ai.opendesign.android.ui.theme.AlbertSans
import ai.opendesign.android.ui.theme.LocalOdTokens
import ai.opendesign.android.ui.theme.OdRadius

/** Shared building blocks mirroring upstream home/workspace chrome. */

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
            .height(46.dp)
            .shadow(1.dp, RoundedCornerShape(14.dp))
            .clip(RoundedCornerShape(14.dp))
            .background(t.bg)
            .border(1.dp, t.borderSoft, RoundedCornerShape(14.dp))
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Filled.Search, contentDescription = null, tint = t.textSoft, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Box(Modifier.weight(1f)) {
            if (value.isEmpty()) {
                Text(placeholder, color = t.textSoft, fontSize = 13.sp, fontFamily = AlbertSans)
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = TextStyle(
                    color = t.textStrong, fontSize = 13.sp, fontFamily = AlbertSans,
                    fontWeight = FontWeight.Medium,
                ),
                cursorBrush = SolidColor(t.accent),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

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
            .shadow(if (selected) 0.dp else 1.dp, RoundedCornerShape(OdRadius.pill))
            .clip(RoundedCornerShape(OdRadius.pill))
            .background(if (selected) t.brandSurface else t.bg)
            .border(
                1.dp,
                if (selected) t.brandInk.copy(alpha = 0.35f) else t.border,
                RoundedCornerShape(OdRadius.pill),
            )
            .clickable { onClick() }
            .padding(horizontal = 15.dp, vertical = 9.dp),
    ) {
        Text(
            label,
            color = if (selected) t.brandInk else t.text,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            fontFamily = AlbertSans,
            maxLines = 1,
            softWrap = false,
        )
    }
}

/** Single horizontally-scrolling pill row — categories never eat the screen. */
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
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

@Composable
fun OdPrimaryButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val t = LocalOdTokens.current
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(OdRadius.xlarge))
            .background(if (enabled) t.accent else t.bgMuted)
            .clickable(enabled = enabled) { onClick() }
            .padding(horizontal = 18.dp, vertical = 11.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            color = if (enabled) t.accentContrast else t.textSoft,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            fontFamily = AlbertSans,
        )
    }
}

@Composable
fun OdGhostButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val t = LocalOdTokens.current
    Box(
        modifier = modifier
            .shadow(1.dp, RoundedCornerShape(OdRadius.xlarge))
            .clip(RoundedCornerShape(OdRadius.xlarge))
            .background(t.bg)
            .border(1.dp, t.borderSoft, RoundedCornerShape(OdRadius.xlarge))
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = t.text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, fontFamily = AlbertSans)
    }
}

/** 36px composer disc (Add context / design-system picker / send). */
@Composable
fun ComposerDisc(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    ground: Color,
    ink: Color,
    enabled: Boolean = true,
) {
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(if (enabled) ground else ground.copy(alpha = 0.35f))
            .clickable(enabled = enabled) { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = contentDescription, tint = ink, modifier = Modifier.size(18.dp))
    }
}

/**
 * The upstream composer card: outer tray --bg-subtle radius 20, inner white
 * card radius 16, placeholder "Describe what you want to generate…",
 * footer: ＋ Add-context disc, design-system picker disc, execution chip,
 * send disc (green-on-black mark).
 */
@Composable
fun OdComposer(
    value: String,
    onValueChange: (String) -> Unit,
    onSend: () -> Unit,
    sendEnabled: Boolean,
    designSystemLabel: String,
    onPickDesignSystem: () -> Unit,
    executionLabel: String,
    onExecutionClick: () -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "Describe what you want to generate…",
    sending: Boolean = false,
    onStop: (() -> Unit)? = null,
    contextChip: String? = null,
    onClearContextChip: (() -> Unit)? = null,
) {
    val t = LocalOdTokens.current
    Box(
        modifier = modifier
            .shadow(6.dp, RoundedCornerShape(24.dp))
            .clip(RoundedCornerShape(24.dp))
            .background(t.bg)
            .border(1.dp, t.borderSoft, RoundedCornerShape(24.dp))
            .padding(6.dp),
    ) {
        Box(
            Modifier
                .clip(RoundedCornerShape(18.dp))
                .background(t.bgPanel)
                .padding(start = 14.dp, end = 14.dp, top = 16.dp, bottom = 12.dp),
        ) {
            androidx.compose.foundation.layout.Column {
                if (contextChip != null) {
                    Row(
                        Modifier
                            .clip(RoundedCornerShape(OdRadius.pill))
                            .background(t.accentSoft)
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(contextChip, color = t.text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, fontFamily = AlbertSans)
                        if (onClearContextChip != null) {
                            Spacer(Modifier.width(6.dp))
                            Text(
                                "×",
                                color = t.textMuted,
                                fontSize = 14.sp,
                                modifier = Modifier.clickable { onClearContextChip() },
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                }
                Box(Modifier.fillMaxWidth()) {
                    if (value.isEmpty()) {
                        Text(
                            placeholder,
                            color = t.textSoft,
                            fontSize = 15.sp,
                            fontFamily = AlbertSans,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                    BasicTextField(
                        value = value,
                        onValueChange = onValueChange,
                        textStyle = TextStyle(
                            color = t.textStrong, fontSize = 15.sp, lineHeight = 21.sp,
                            fontFamily = AlbertSans, fontWeight = FontWeight.Medium,
                        ),
                        cursorBrush = SolidColor(t.accent),
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2,
                        maxLines = 8,
                    )
                }
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ComposerDisc(
                        icon = Icons.Filled.Add,
                        contentDescription = "Add context",
                        onClick = onPickDesignSystem,
                        ground = t.bg,
                        ink = t.text,
                    )
                    Spacer(Modifier.width(6.dp))
                    ComposerDisc(
                        icon = Icons.Filled.Palette,
                        contentDescription = "Choose design system",
                        onClick = onPickDesignSystem,
                        ground = t.bg,
                        ink = t.text,
                    )
                    Spacer(Modifier.width(8.dp))
                    // Style label keeps its natural width — never squeezed.
                    Text(
                        designSystemLabel,
                        color = t.textMuted,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = AlbertSans,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .widthIn(max = 104.dp)
                            .clickable { onPickDesignSystem() }
                            .padding(vertical = 8.dp),
                    )
                    Spacer(Modifier.weight(1f))
                    Spacer(Modifier.width(6.dp))
                    Box(
                        Modifier
                            .widthIn(max = 148.dp)
                            .clip(RoundedCornerShape(OdRadius.pill))
                            .background(t.bg)
                            .border(1.dp, t.borderSoft, RoundedCornerShape(OdRadius.pill))
                            .clickable { onExecutionClick() }
                            .padding(horizontal = 11.dp, vertical = 8.dp),
                    ) {
                        Text(
                            shortExecutionLabel(executionLabel),
                            color = t.text,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = AlbertSans,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                    if (sending && onStop != null) {
                        Box(
                            Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(t.accent)
                                .clickable { onStop() },
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(Modifier.size(12.dp).background(t.accentContrast, RoundedCornerShape(2.dp)))
                        }
                    } else {
                        ComposerDisc(
                            icon = Icons.Filled.ArrowUpward,
                            contentDescription = "Run",
                            onClick = onSend,
                            ground = t.sendInk,
                            ink = t.sendGround,
                            enabled = sendEnabled,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    val t = LocalOdTokens.current
    Text(
        text,
        color = t.textStrong,
        fontSize = 26.sp,
        lineHeight = 31.sp,
        letterSpacing = (-0.4).sp,
        fontWeight = FontWeight.SemiBold,
        fontFamily = AlbertSans,
        modifier = modifier,
    )
}

@Composable
fun EmptyState(text: String, modifier: Modifier = Modifier) {
    val t = LocalOdTokens.current
    Box(modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 44.dp), contentAlignment = Alignment.Center) {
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
fun ColorSwatches(colors: List<String>, modifier: Modifier = Modifier) {
    Row(modifier) {
        colors.take(6).forEach { hex ->
            val c = parseHexColor(hex)
            if (c != null) {
                Box(
                    Modifier
                        .size(20.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(c)
                        .border(1.dp, LocalOdTokens.current.borderSoft, RoundedCornerShape(6.dp)),
                )
                Spacer(Modifier.width(4.dp))
            }
        }
    }
}

/**
 * Compact composer execution label: "BYOK · claude-sonnet-4-5" reads as
 * "BYOK · Sonnet 4.5" on a phone. Full model id stays in Settings.
 */
fun shortExecutionLabel(label: String): String {
    val parts = label.split(" · ", limit = 2)
    if (parts.size < 2) return label
    var model = parts[1].trim()
    model = model.removePrefix("claude-").removePrefix("anthropic/")
    val words = model.split("-").filter { it.isNotBlank() }
    val pretty = buildString {
        words.forEachIndexed { i, w ->
            when {
                w.all { it.isDigit() } && i > 0 && words[i - 1].all { it.isDigit() } -> append(".").append(w)
                w.all { it.isDigit() } -> { if (isNotEmpty()) append(" "); append(w) }
                else -> { if (isNotEmpty()) append(" "); append(w.replaceFirstChar { it.uppercase() }) }
            }
        }
    }
    return parts[0] + " · " + pretty.ifBlank { parts[1] }
}
