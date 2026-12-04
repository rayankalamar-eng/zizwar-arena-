package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.NetworkCheck
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.Rarity
import com.example.ui.theme.*
import kotlin.math.min

val LocalOnlineSvgLookup = compositionLocalOf<(String) -> String?> { { null } }

private data class ParsedSvgVectors(
    val viewWidth: Float,
    val viewHeight: Float,
    val paths: List<Path>
)

private fun parseIconifySvg(svgXml: String): ParsedSvgVectors? = runCatching {
    var vw = 24f
    var vh = 24f
    Regex("""viewBox\s*=\s*"([^"]+)"""").find(svgXml)?.groupValues?.getOrNull(1)?.let { vb ->
        val nums = vb.trim().split(Regex("""[\s,]+""")).mapNotNull { it.toFloatOrNull() }
        if (nums.size == 4 && nums[2] > 0f && nums[3] > 0f) {
            vw = nums[2]
            vh = nums[3]
        }
    }

    val paths = mutableListOf<Path>()

    fun attr(tag: String, name: String): String? =
        Regex("""\b$name\s*=\s*"([^"]*)"""").find(tag)?.groupValues?.getOrNull(1)

    // <path d="..." />
    Regex("""<path\b[^>]*>""").findAll(svgXml).forEach { m ->
        val d = attr(m.value, "d")
        if (!d.isNullOrBlank()) {
            runCatching {
                paths.add(PathParser().parsePathString(d).toPath())
            }
        }
    }

    // <circle cx cy r />
    Regex("""<circle\b[^>]*>""").findAll(svgXml).forEach { m ->
        val cx = attr(m.value, "cx")?.toFloatOrNull() ?: 12f
        val cy = attr(m.value, "cy")?.toFloatOrNull() ?: 12f
        val r = attr(m.value, "r")?.toFloatOrNull() ?: 0f
        if (r > 0f) {
            paths.add(Path().apply {
                addOval(androidx.compose.ui.geometry.Rect(cx - r, cy - r, cx + r, cy + r))
            })
        }
    }

    // <rect x y width height rx />
    Regex("""<rect\b[^>]*>""").findAll(svgXml).forEach { m ->
        val x = attr(m.value, "x")?.toFloatOrNull() ?: 0f
        val y = attr(m.value, "y")?.toFloatOrNull() ?: 0f
        val w = attr(m.value, "width")?.toFloatOrNull() ?: 0f
        val h = attr(m.value, "height")?.toFloatOrNull() ?: 0f
        val rx = attr(m.value, "rx")?.toFloatOrNull() ?: 0f
        if (w > 0f && h > 0f) {
            paths.add(Path().apply {
                addRoundRect(
                    androidx.compose.ui.geometry.RoundRect(
                        left = x, top = y, right = x + w, bottom = y + h,
                        cornerRadius = CornerRadius(rx, rx)
                    )
                )
            })
        }
    }

    // <line x1 y1 x2 y2 />
    Regex("""<line\b[^>]*>""").findAll(svgXml).forEach { m ->
        val x1 = attr(m.value, "x1")?.toFloatOrNull() ?: return@forEach
        val y1 = attr(m.value, "y1")?.toFloatOrNull() ?: return@forEach
        val x2 = attr(m.value, "x2")?.toFloatOrNull() ?: return@forEach
        val y2 = attr(m.value, "y2")?.toFloatOrNull() ?: return@forEach
        paths.add(Path().apply {
            moveTo(x1, y1)
            lineTo(x2, y2)
        })
    }

    // <polyline points="..." /> / <polygon points="..." />
    Regex("""<(polyline|polygon)\b[^>]*>""").findAll(svgXml).forEach { m ->
        val pts = attr(m.value, "points") ?: return@forEach
        val nums = pts.trim().split(Regex("""[\s,]+""")).mapNotNull { it.toFloatOrNull() }
        if (nums.size >= 4) {
            val isPoly = m.groupValues[1] == "polygon"
            paths.add(Path().apply {
                moveTo(nums[0], nums[1])
                var idx = 2
                while (idx + 1 < nums.size) {
                    lineTo(nums[idx], nums[idx + 1])
                    idx += 2
                }
                if (isPoly) close()
            })
        }
    }

    if (paths.isEmpty()) null else ParsedSvgVectors(vw, vh, paths)
}.getOrNull()

@Composable
fun NeonOnlineIcon(
    svgId: String,
    fallbackIcon: ImageVector,
    contentDescription: String?,
    tint: Color,
    modifier: Modifier = Modifier.size(20.dp),
    glow: Boolean = true
) {
    val svgLookup = LocalOnlineSvgLookup.current
    val svgRaw = svgLookup(svgId)
    val parsed = remember(svgId, svgRaw) {
        svgRaw?.let { parseIconifySvg(it) }
    }

    if (parsed != null) {
        Canvas(
            modifier = modifier.then(
                if (contentDescription != null) {
                    Modifier.semantics {
                        this.contentDescription = contentDescription
                        this.role = Role.Image
                    }
                } else Modifier
            )
        ) {
            val s = min(size.width / parsed.viewWidth, size.height / parsed.viewHeight)
            val dx = (size.width - parsed.viewWidth * s) * 0.5f
            val dy = (size.height - parsed.viewHeight * s) * 0.5f
            translate(dx, dy) {
                scale(s, s, pivot = Offset.Zero) {
                    if (glow) {
                        val glowStroke = Stroke(width = 3.8f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                        for (p in parsed.paths) {
                            drawPath(p, color = tint.copy(alpha = 0.28f), style = glowStroke)
                        }
                    }
                    val mainStroke = Stroke(width = 2.15f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    for (p in parsed.paths) {
                        drawPath(p, color = tint, style = mainStroke)
                    }
                }
            }
        }
    } else {
        Icon(
            imageVector = fallbackIcon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = modifier
        )
    }
}

@Composable
fun LivePingBadge(pingMs: Int, modifier: Modifier = Modifier) {
    val (color, label) = when {
        pingMs >= 201 -> ArenaCrimson to "999+"
        pingMs >= 80 -> ArenaAmber to "${pingMs}ms"
        else -> ArenaWhite to "${pingMs}ms"
    }
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(ArenaObsidian.copy(alpha = 0.78f))
            .border(1.dp, color.copy(alpha = 0.65f), RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp)
            .testTag("live_ping_meter"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = Icons.Filled.NetworkCheck,
            contentDescription = "Ping",
            tint = color,
            modifier = Modifier.size(14.dp)
        )
        Text(
            text = label,
            color = color,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun CurrencyPill(
    label: String,
    amount: Int,
    accentColor: Color,
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(ArenaObsidian.copy(alpha = 0.80f))
            .border(1.dp, accentColor.copy(alpha = 0.65f), RoundedCornerShape(10.dp))
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(imageVector = icon, contentDescription = label, tint = accentColor, modifier = Modifier.size(16.dp))
        Text(
            text = amount.toString(),
            color = ArenaWhite,
            style = MaterialTheme.typography.labelLarge
        )
    }
}

@Composable
fun RarityBadge(rarity: Rarity, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(4.dp))
            .background(rarity.color.copy(alpha = 0.22f))
            .border(1.dp, rarity.color, RoundedCornerShape(4.dp))
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Text(
            text = rarity.label,
            color = rarity.color,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun GoldEsportsButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    svgId: String? = null,
    testTag: String = "gold_button"
) {
    val bgBrush = if (enabled) {
        Brush.horizontalGradient(listOf(ArenaGoldDim, ArenaGold, ArenaGoldBright))
    } else {
        Brush.horizontalGradient(listOf(Color(0xFF2B303C), Color(0xFF394050)))
    }
    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(bgBrush)
            .border(1.5.dp, if (enabled) ArenaGoldBright else ArenaCardBorder, RoundedCornerShape(10.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 10.dp)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (svgId != null && icon != null) {
                NeonOnlineIcon(
                    svgId = svgId,
                    fallbackIcon = icon,
                    contentDescription = text,
                    tint = if (enabled) ArenaObsidian else ArenaMuted,
                    modifier = Modifier.size(18.dp),
                    glow = false
                )
            } else if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = text,
                    tint = if (enabled) ArenaObsidian else ArenaMuted,
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = text,
                color = if (enabled) ArenaObsidian else ArenaMuted,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun StatBar(label: String, value: Int, color: Color, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(text = label, color = ArenaMuted, style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(36.dp))
        Box(
            modifier = Modifier
                .weight(1f)
                .height(7.dp)
                .clip(CircleShape)
                .background(ArenaObsidian)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth((value / 100f).coerceIn(0f, 1f))
                    .clip(CircleShape)
                    .background(color)
            )
        }
        Text(text = "$value", color = ArenaWhite, style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(26.dp))
    }
}
