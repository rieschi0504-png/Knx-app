package de.sraufzug.knx.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

// ---------------------------------------------------------------- Flächen mit Tiefe

private val PanelTop = Color(0xFF18233C)
private val PanelBottom = Color(0xFF0B111F)
private val WarmTop = Color(0xFF2A1E0C)
private val WarmBottom = Color(0xFF120D07)

/**
 * 3D-Fläche: Lichtverlauf von oben links, Schlagschatten, helle Oberkante.
 * warm = Licht an (Bernstein), selected = ausgewählt (Cyan-Rand).
 */
fun Modifier.panel3d(shape: Shape, warm: Boolean = false, selected: Boolean = false): Modifier {
    val glowColor = when {
        selected -> Cyan
        warm -> Amber
        else -> Color.Black
    }
    val edge = when {
        selected -> Brush.verticalGradient(listOf(Cyan, Cyan.copy(alpha = 0.7f)))
        warm -> Brush.verticalGradient(listOf(Color(0x80FFDCA0), AmberBorder))
        else -> Brush.verticalGradient(listOf(Color(0x33FFFFFF), Color(0x1478C8FF)))
    }
    return this
        .shadow(if (warm || selected) 18.dp else 14.dp, shape, clip = false, ambientColor = glowColor, spotColor = glowColor)
        .clip(shape)
        .background(
            Brush.linearGradient(
                colors = if (warm) listOf(WarmTop, WarmBottom) else listOf(PanelTop, PanelBottom),
                start = Offset.Zero,
                end = Offset.Infinite,
            ),
        )
        .border(if (selected) 1.5.dp else 1.dp, edge, shape)
}

// ---------------------------------------------------------------- Leucht-Kugeln für Symbole

@Composable
fun Orb(warm: Boolean, size: Dp = 44.dp, content: @Composable BoxScope.() -> Unit) {
    Box(
        Modifier
            .size(size)
            .shadow(if (warm) 14.dp else 8.dp, CircleShape, ambientColor = if (warm) Amber else Color.Black, spotColor = if (warm) Amber else Color.Black)
            .clip(CircleShape)
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = if (warm) listOf(Color(0xFFFFE6B3), Amber, Color(0xFFA9620E))
                        else listOf(Color(0xFF34476F), Color(0xFF16203A), Color(0xFF0A0F1C)),
                        center = Offset(this.size.width * 0.34f, this.size.height * 0.28f),
                        radius = this.size.width * 0.85f,
                    ),
                )
            }
            .border(1.dp, Brush.verticalGradient(listOf(Color(0x55FFFFFF), Color.Transparent)), CircleShape),
        contentAlignment = Alignment.Center,
        content = content,
    )
}

/** Farbe für Symbole auf einer Kugel. */
fun orbIconColor(warm: Boolean): Color = if (warm) Color(0xFF3A2205) else Color(0xFF9FB3D6)

// ---------------------------------------------------------------- Tastenknopf

enum class KeyStyle(val top: Color, val bottom: Color, val edge: Color, val text: Color, val glow: Color) {
    AMBER(Color(0xFFFFCF80), Color(0xFFF59E1E), Color(0xFF9A5D08), Color(0xFF1A1004), Amber),
    CYAN(Color(0xFF8BEBFF), Color(0xFF1FB6E0), Color(0xFF0B6A86), Color(0xFF03141B), Cyan),
    DARK(Color(0xFF22304D), Color(0xFF131B2E), Color(0xFF060A13), Color(0xFFD6E2F5), Color.Black),
}

/** Taste mit Tiefe: drückt sich beim Antippen sichtbar nach unten. */
@Composable
fun Key3D(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: KeyStyle = KeyStyle.DARK,
    enabled: Boolean = true,
    height: Dp = 44.dp,
    corner: Dp = 14.dp,
    contentDescription: String? = null,
    content: @Composable RowScope.() -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val travel = 4.dp
    val down = if (pressed) 3.dp else 0.dp
    val shape = RoundedCornerShape(corner)
    Box(modifier.height(height + travel).alpha(if (enabled) 1f else 0.4f)) {
        // Unterkante (Tiefe)
        Box(
            Modifier
                .matchParentSize()
                .padding(top = travel)
                .clip(shape)
                .background(style.edge),
        )
        // Oberfläche
        Row(
            Modifier
                .fillMaxWidth()
                .height(height)
                .offset(y = down)
                .shadow(if (pressed) 2.dp else 8.dp, shape, clip = false, ambientColor = style.glow, spotColor = style.glow)
                .clip(shape)
                .background(Brush.verticalGradient(listOf(style.top, style.bottom)))
                .border(1.dp, Brush.verticalGradient(listOf(Color(0x80FFFFFF), Color.Transparent)), shape)
                .clickable(
                    interactionSource = interaction,
                    indication = null,
                    enabled = enabled,
                    role = Role.Button,
                    onClickLabel = contentDescription,
                    onClick = onClick,
                ),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
            content = content,
        )
    }
}

// ---------------------------------------------------------------- Kippschalter und Balken

@Composable
fun Toggle3D(on: Boolean) {
    val track = RoundedCornerShape(13.dp)
    Box(
        Modifier
            .size(width = 46.dp, height = 26.dp)
            .then(if (on) Modifier.shadow(10.dp, track, clip = false, ambientColor = Amber, spotColor = Amber) else Modifier)
            .clip(track)
            .background(
                if (on) Brush.verticalGradient(listOf(Color(0xFFB36C12), Amber))
                else Brush.verticalGradient(listOf(Color(0xFF05080F), Color(0xFF111827))),
            )
            .padding(3.dp),
        contentAlignment = if (on) Alignment.CenterEnd else Alignment.CenterStart,
    ) {
        Box(
            Modifier
                .size(20.dp)
                .shadow(3.dp, CircleShape)
                .clip(CircleShape)
                .drawBehind {
                    drawCircle(
                        Brush.radialGradient(
                            listOf(Color.White, Color(0xFFC9D3E6), Color(0xFF8A96AD)),
                            center = Offset(size.width * 0.35f, size.height * 0.3f),
                            radius = size.width * 0.8f,
                        ),
                    )
                },
        )
    }
}

@Composable
fun LevelBar3D(fraction: Float, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(4.dp)
    Box(
        modifier
            .fillMaxWidth()
            .height(8.dp)
            .clip(shape)
            .background(Brush.verticalGradient(listOf(Color(0xFF05080F), Color(0xFF111827)))),
    ) {
        Box(
            Modifier
                .fillMaxWidth(fraction.coerceIn(0f, 1f))
                .height(8.dp)
                .clip(shape)
                .background(Brush.horizontalGradient(listOf(Color(0xFFB36C12), Amber))),
        )
    }
}

// ---------------------------------------------------------------- Heizungsregler

/** Runder Regler: Ring zeigt den Sollwert zwischen 15 und 28 °C. */
@Composable
fun Dial3D(setpoint: Double?, modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    val fraction = setpoint?.let { ((it - 15.0) / 13.0).toFloat().coerceIn(0f, 1f) } ?: 0f
    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.matchParentSize()) {
            val stroke = size.minDimension * 0.08f
            val inset = stroke / 2 + 2f
            val arcSize = androidx.compose.ui.geometry.Size(size.width - 2 * inset, size.height - 2 * inset)
            val topLeft = Offset(inset, inset)
            drawArc(Color(0xFF05080F), 135f, 270f, false, topLeft, arcSize, style = Stroke(stroke, cap = StrokeCap.Round))
            if (fraction > 0f) {
                // Leuchten
                drawArc(Cyan.copy(alpha = 0.25f), 135f, 270f * fraction, false, topLeft, arcSize, style = Stroke(stroke * 2.2f, cap = StrokeCap.Round))
                drawArc(Cyan, 135f, 270f * fraction, false, topLeft, arcSize, style = Stroke(stroke, cap = StrokeCap.Round))
            }
            // Innere Scheibe mit Lichtverlauf
            val r = size.minDimension * 0.36f
            drawCircle(Color.Black.copy(alpha = 0.5f), r + 4f, center.copy(y = center.y + 6f))
            drawCircle(
                Brush.radialGradient(
                    listOf(Color(0xFF2A3A60), Color(0xFF16203A), Color(0xFF0E1527)),
                    center = Offset(center.x - r * 0.35f, center.y - r * 0.4f),
                    radius = r * 1.6f,
                ),
                r,
            )
            drawCircle(Color.White.copy(alpha = 0.08f), r, style = Stroke(1.5f))
        }
        content()
    }
}

// ---------------------------------------------------------------- 3D-Haus

/** Haus in Schrägansicht; die Fenster leuchten, wenn irgendwo Licht an ist. */
@Composable
fun IsoHouse(lit: Boolean, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val sx = size.width / 200f
        val sy = size.height / 160f
        fun p(vararg pts: Float): Path = Path().apply {
            moveTo(pts[0] * sx, pts[1] * sy)
            var i = 2
            while (i < pts.size) {
                lineTo(pts[i] * sx, pts[i + 1] * sy)
                i += 2
            }
            close()
        }
        val edge = Cyan.copy(alpha = 0.4f)
        fun DrawScope.face(path: Path, fill: Color) {
            drawPath(path, fill)
            drawPath(path, edge, style = Stroke(1.2f))
        }
        // Bodenschatten
        drawOval(Cyan.copy(alpha = 0.10f), Offset(16f * sx, 134f * sy), androidx.compose.ui.geometry.Size(168f * sx, 24f * sy))
        face(p(30f, 70f, 100f, 105f, 100f, 140f, 30f, 105f), Color(0xFF1B2742))
        face(p(100f, 105f, 170f, 70f, 170f, 105f, 100f, 140f), Color(0xFF111A2E))
        face(p(30f, 70f, 100f, 105f, 100f, 15f), Color(0xFF2C3D65))
        face(p(100f, 105f, 170f, 70f, 100f, 15f), Color(0xFF1F2C4C))
        val windows = listOf(
            p(44f, 88f, 62f, 97f, 62f, 112f, 44f, 103f),
            p(72f, 102f, 90f, 111f, 90f, 126f, 72f, 117f),
            p(138f, 92f, 158f, 82f, 158f, 97f, 138f, 107f),
        )
        windows.forEach { w ->
            if (lit) {
                drawPath(w, Amber.copy(alpha = 0.35f), style = Stroke(8f))
                drawPath(w, Amber)
            } else {
                drawPath(w, Color(0xFF22304D))
                drawPath(w, edge, style = Stroke(1f))
            }
        }
        face(p(112f, 107f, 126f, 100f, 126f, 127f, 112f, 134f), Color(0xFF0A0F1C))
    }
}
