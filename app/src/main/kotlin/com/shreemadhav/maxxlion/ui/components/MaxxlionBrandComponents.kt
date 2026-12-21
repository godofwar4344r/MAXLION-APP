package com.shreemadhav.maxxlion.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shreemadhav.maxxlion.R
import com.shreemadhav.maxxlion.ui.theme.MaxxlionCurtainWhite
import com.shreemadhav.maxxlion.ui.theme.MaxxlionEmerald
import com.shreemadhav.maxxlion.ui.theme.MaxxlionEmeraldBg
import com.shreemadhav.maxxlion.ui.theme.MaxxlionEmeraldText
import com.shreemadhav.maxxlion.ui.theme.MaxxlionFlame
import com.shreemadhav.maxxlion.ui.theme.MaxxlionFlameDeep
import com.shreemadhav.maxxlion.ui.theme.MaxxlionFlameMid
import com.shreemadhav.maxxlion.ui.theme.MaxxlionFlameOrange
import com.shreemadhav.maxxlion.ui.theme.MaxxlionIcons
import com.shreemadhav.maxxlion.ui.theme.MaxxlionObsidianCard
import com.shreemadhav.maxxlion.ui.theme.MaxxlionObsidianRule
import com.shreemadhav.maxxlion.ui.theme.PlusJakartaSansFontFamily
import com.shreemadhav.maxxlion.ui.theme.SpaceGroteskFontFamily
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Official MAXXLION brand lockup: exact black faceted lion inside a crisp white squircle badge
 * beside the official MA (white) XX (red-orange) LION (white) wordmark.
 */
@Composable
fun MaxxlionBrandLockup(
    large: Boolean = false,
    modifier: Modifier = Modifier
) {
    val badgeSize = if (large) 68.dp else 34.dp
    val badgeRadius = if (large) 19.dp else 10.dp
    val badgePad = if (large) 7.dp else 4.dp
    val spacing = if (large) 14.dp else 9.dp

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(spacing),
        modifier = modifier
    ) {
        Surface(
            shape = RoundedCornerShape(badgeRadius),
            color = MaxxlionCurtainWhite,
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.85f)),
            shadowElevation = if (large) 10.dp else 4.dp,
            modifier = Modifier.size(badgeSize)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.padding(badgePad)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.maxxlion_lion),
                    contentDescription = "MAXXLION emblem",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        if (large) {
            Image(
                painter = painterResource(id = R.drawable.maxxlion_wordmark_full),
                contentDescription = "MAXXLION Maximum Force of Union",
                contentScale = ContentScale.Fit,
                modifier = Modifier.height(44.dp)
            )
        } else {
            Image(
                painter = painterResource(id = R.drawable.maxxlion_wordmark),
                contentDescription = "MAXXLION",
                contentScale = ContentScale.Fit,
                modifier = Modifier.height(16.dp)
            )
        }
    }
}

@Composable
fun MaxxlionCurtainSheet(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
        color = MaxxlionCurtainWhite,
        shadowElevation = 24.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            content = content
        )
    }
}

@Composable
fun MaxxlionStatusPill(
    label: String,
    dotColor: Color,
    borderColor: Color = dotColor.copy(alpha = 0.34f),
    bgColor: Color = MaxxlionEmeraldBg,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val content: @Composable () -> Unit = {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Text(
                text = label,
                fontFamily = PlusJakartaSansFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 10.5.sp,
                letterSpacing = 0.3.sp,
                color = Color(0xFFEAF7EE),
                maxLines = 1
            )
        }
    }

    if (onClick != null) {
        Surface(
            onClick = onClick,
            shape = CircleShape,
            color = bgColor,
            border = BorderStroke(1.dp, borderColor),
            modifier = modifier
        ) { content() }
    } else {
        Surface(
            shape = CircleShape,
            color = bgColor,
            border = BorderStroke(1.dp, borderColor),
            modifier = modifier
        ) { content() }
    }
}

/**
 * Flagship animated Liquid Plasma Glass Orb Battery Gauge inspired directly by the user's reference:
 * - Outer 270° precision radial tick scale (0, 20, 40, 60, 80, 100)
 * - Layered fiery obsidian-glass sphere with dual animated sine-wave plasma liquid fill
 * - Swirling plasma energy filaments, glowing sparkles & glass dome specular highlights
 * - Crisp Space Grotesk SOC readout with glowing orange bolt over '%' + charging indicator below
 */
@Composable
fun MaxxlionPrecisionBatteryGauge(
    socPercent: Double?,
    currentAmps: Double?,
    isConnected: Boolean,
    size: Dp = 278.dp,
    modifier: Modifier = Modifier
) {
    val targetFraction = ((socPercent ?: 0.0) / 100.0).coerceIn(0.0, 1.0).toFloat()
    val level by animateFloatAsState(
        targetValue = if (isConnected && socPercent != null) targetFraction else 0.10f,
        animationSpec = tween(durationMillis = 900, easing = FastOutSlowInEasing),
        label = "orb_level"
    )

    val infinite = rememberInfiniteTransition(label = "orb_plasma")
    val wavePhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wave_phase"
    )
    val pulse by infinite.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orb_pulse"
    )

    val displayPct = if (isConnected && socPercent != null) "${socPercent.toInt().coerceIn(0, 100)}" else "—"
    val isCharging = (currentAmps ?: 0.0) > 0.15
    val isDischarging = (currentAmps ?: 0.0) < -0.15
    val scale = (size / 278.dp).coerceIn(0.68f, 1.15f)

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(size)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = this.size.width / 2f
                val cy = this.size.height / 2f
                val orbR = this.size.minDimension * 0.345f
                val tickIn = orbR * 1.13f
                val tickOut = orbR * 1.24f
                val startDeg = 135f
                val sweepDeg = 270f

                // Outer ambient fiery aura
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFFFF451A).copy(alpha = if (isConnected) 0.28f * pulse else 0.08f),
                            Color(0xFFCC1800).copy(alpha = if (isConnected) 0.10f else 0.02f),
                            Color.Transparent
                        ),
                        center = Offset(cx, cy),
                        radius = this.size.minDimension * 0.50f
                    ),
                    radius = this.size.minDimension * 0.50f,
                    center = Offset(cx, cy)
                )

                // Outer 270° precision radial tick scale
                val totalTicks = 60
                for (i in 0..totalTicks) {
                    val frac = i.toFloat() / totalTicks
                    val deg = startDeg + frac * sweepDeg
                    val rad = Math.toRadians(deg.toDouble())
                    val isMajor = i % 12 == 0
                    val inner = if (isMajor) tickIn - 4f else tickIn
                    val outer = if (isMajor) tickOut + 4f else tickOut
                    val x0 = cx + inner * cos(rad).toFloat()
                    val y0 = cy + inner * sin(rad).toFloat()
                    val x1 = cx + outer * cos(rad).toFloat()
                    val y1 = cy + outer * sin(rad).toFloat()
                    val lit = isConnected && (frac <= level + 0.01f)
                    val tickColor = when {
                        lit && frac > 0.6f -> Color(0xFFFF8C52).copy(alpha = if (isMajor) 0.95f else 0.7f)
                        lit -> Color(0xFFFF4B1F).copy(alpha = if (isMajor) 0.95f else 0.65f)
                        else -> Color(0xFF4B5563).copy(alpha = if (isMajor) 0.7f else 0.4f)
                    }
                    drawLine(
                        color = tickColor,
                        start = Offset(x0, y0),
                        end = Offset(x1, y1),
                        strokeWidth = if (isMajor) 2.8f else 1.7f,
                        cap = StrokeCap.Round
                    )
                }

                // Glass Orb interior clip
                val orbPath = Path().apply {
                    addOval(
                        androidx.compose.ui.geometry.Rect(
                            cx - orbR, cy - orbR, cx + orbR, cy + orbR
                        )
                    )
                }

                // Dark fiery glass core backdrop
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFF3E1610),
                            Color(0xFF1F0A08),
                            Color(0xFF120605)
                        ),
                        center = Offset(cx, cy - orbR * 0.25f),
                        radius = orbR * 1.15f
                    ),
                    radius = orbR,
                    center = Offset(cx, cy)
                )

                clipPath(orbPath) {
                    val baseY = (cy + orbR) - (orbR * 2f * level.coerceIn(0.05f, 0.96f))

                    // Subtle plasma wisps in upper chamber
                    val wispPath = Path().apply {
                        val amp = orbR * 0.09f
                        moveTo(cx - orbR * 0.95f, cy - orbR * 0.1f + sin(wavePhase.toDouble()).toFloat() * amp)
                        cubicTo(
                            cx - orbR * 0.2f, cy - orbR * 0.75f,
                            cx + orbR * 0.3f, cy - orbR * 0.05f,
                            cx + orbR * 0.95f, cy - orbR * 0.45f + cos(wavePhase.toDouble()).toFloat() * amp
                        )
                    }
                    drawPath(
                        path = wispPath,
                        brush = Brush.horizontalGradient(
                            listOf(
                                Color.Transparent,
                                Color(0xFFFF7A3D).copy(alpha = 0.28f * pulse),
                                Color(0xFFFFC196).copy(alpha = 0.36f * pulse),
                                Color.Transparent
                            )
                        ),
                        style = Stroke(width = 5f, cap = StrokeCap.Round)
                    )

                    // Back liquid plasma wave
                    val backWave = Path().apply {
                        moveTo(cx - orbR - 4f, cy + orbR + 4f)
                        val steps = 42
                        for (s in 0..steps) {
                            val x = (cx - orbR - 4f) + ((orbR * 2f + 8f) * s / steps)
                            val ang = (s.toFloat() / steps) * 2.6f * PI.toFloat() + wavePhase * 1.0f
                            val y = baseY - orbR * 0.03f + sin(ang.toDouble()).toFloat() * (orbR * 0.055f)
                            lineTo(x, y)
                        }
                        lineTo(cx + orbR + 4f, cy + orbR + 4f)
                        close()
                    }
                    drawPath(
                        path = backWave,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color(0xFFFF884D).copy(alpha = 0.65f),
                                Color(0xFFD92600).copy(alpha = 0.85f),
                                Color(0xFF7A0C00).copy(alpha = 0.95f)
                            ),
                            startY = baseY - orbR * 0.1f,
                            endY = cy + orbR
                        )
                    )

                    // Front luminous liquid plasma wave
                    val frontWave = Path().apply {
                        moveTo(cx - orbR - 4f, cy + orbR + 4f)
                        val steps = 42
                        for (s in 0..steps) {
                            val x = (cx - orbR - 4f) + ((orbR * 2f + 8f) * s / steps)
                            val ang = (s.toFloat() / steps) * 2.1f * PI.toFloat() - wavePhase * 1.3f
                            val y = baseY + sin(ang.toDouble()).toFloat() * (orbR * 0.072f)
                            lineTo(x, y)
                        }
                        lineTo(cx + orbR + 4f, cy + orbR + 4f)
                        close()
                    }
                    drawPath(
                        path = frontWave,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color(0xFFFFB284).copy(alpha = 0.92f),
                                Color(0xFFFE4A14).copy(alpha = 0.94f),
                                Color(0xFF991200).copy(alpha = 0.98f)
                            ),
                            startY = baseY - orbR * 0.08f,
                            endY = cy + orbR
                        )
                    )

                    // Bright meniscus crest line across top of wave
                    val crestPath = Path().apply {
                        val steps = 42
                        for (s in 0..steps) {
                            val x = (cx - orbR) + ((orbR * 2f) * s / steps)
                            val ang = (s.toFloat() / steps) * 2.1f * PI.toFloat() - wavePhase * 1.3f
                            val y = baseY + sin(ang.toDouble()).toFloat() * (orbR * 0.072f)
                            if (s == 0) moveTo(x, y) else lineTo(x, y)
                        }
                    }
                    drawPath(
                        path = crestPath,
                        color = Color(0xFFFFE5CC).copy(alpha = 0.85f),
                        style = Stroke(width = 3.2f, cap = StrokeCap.Round)
                    )

                    // Subtle glowing floating plasma bubbles/sparks
                    val sparkOffsets = listOf(
                        Triple(0.28f, 0.35f, 3.2f),
                        Triple(0.72f, 0.58f, 2.5f),
                        Triple(0.55f, 0.25f, 2.0f),
                        Triple(0.18f, 0.70f, 2.2f),
                        Triple(0.84f, 0.32f, 2.8f)
                    )
                    sparkOffsets.forEachIndexed { idx, (fx, fy, rad) ->
                        val drift = sin((wavePhase + idx * 1.4f).toDouble()).toFloat() * orbR * 0.06f
                        val sx = cx - orbR * 0.75f + orbR * 1.5f * fx
                        val sy = cy - orbR * 0.55f + orbR * 1.25f * fy + drift
                        drawCircle(
                            color = Color(0xFFFFC9A8).copy(alpha = 0.55f * pulse),
                            radius = rad * scale,
                            center = Offset(sx, sy)
                        )
                    }

                    // Upper dome curved glass specular reflection
                    drawOval(
                        brush = Brush.verticalGradient(
                            listOf(
                                Color.White.copy(alpha = 0.42f),
                                Color.White.copy(alpha = 0.08f),
                                Color.Transparent
                            ),
                            startY = cy - orbR * 0.94f,
                            endY = cy - orbR * 0.34f
                        ),
                        topLeft = Offset(cx - orbR * 0.62f, cy - orbR * 0.90f),
                        size = Size(orbR * 1.24f, orbR * 0.56f)
                    )
                }

                // Glowing glass orb outer rim
                drawCircle(
                    brush = Brush.sweepGradient(
                        0.0f to Color(0xFFFF9A66).copy(alpha = 0.78f),
                        0.28f to Color(0xFFD92600).copy(alpha = 0.72f),
                        0.55f to Color(0xFFFFB88C).copy(alpha = 0.85f),
                        0.80f to Color(0xFFE62400).copy(alpha = 0.68f),
                        1.0f to Color(0xFFFF9A66).copy(alpha = 0.78f),
                        center = Offset(cx, cy)
                    ),
                    radius = orbR,
                    center = Offset(cx, cy),
                    style = Stroke(width = 3.2f * scale)
                )
                // Crisp inner glass edge highlight
                drawCircle(
                    color = Color.White.copy(alpha = 0.25f),
                    radius = orbR - 2.2f,
                    center = Offset(cx, cy),
                    style = Stroke(width = 1.1f)
                )
            }

            // Outer 0 / 20 / 40 / 60 / 80 / 100 numeric labels
            val labelPoints = listOf(
                135f to "0",
                189f to "20",
                243f to "40",
                297f to "60",
                351f to "80",
                405f to "100"
            )
            labelPoints.forEach { (deg, txt) ->
                val rad = Math.toRadians(deg.toDouble())
                val dist = size * 0.468f
                val dx = (dist * cos(rad).toFloat())
                val dy = (dist * sin(rad).toFloat())
                Box(
                    modifier = Modifier.padding(
                        start = if (dx > 0.dp) dx * 2 else 0.dp,
                        end = if (dx < 0.dp) (-dx) * 2 else 0.dp,
                        top = if (dy > 0.dp) dy * 2 else 0.dp,
                        bottom = if (dy < 0.dp) (-dy) * 2 else 0.dp
                    )
                ) {
                    Text(
                        text = txt,
                        fontFamily = PlusJakartaSansFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = (9.5f * scale).sp,
                        color = Color.White.copy(alpha = 0.56f)
                    )
                }
            }

            // Center Battery Readout inside the glowing glass orb
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "BATTERY CHARGE",
                    fontFamily = PlusJakartaSansFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = (9.5f * scale).sp,
                    letterSpacing = (1.3f * scale).sp,
                    color = Color.White.copy(alpha = 0.85f)
                )
                Spacer(Modifier.height(1.dp))
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = displayPct,
                        fontFamily = SpaceGroteskFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = (54f * scale).sp,
                        letterSpacing = (-2f * scale).sp,
                        lineHeight = (54f * scale).sp,
                        color = Color.White
                    )
                    if (isConnected && socPercent != null) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(bottom = (6f * scale).dp, start = 2.dp)
                        ) {
                            Icon(
                                imageVector = MaxxlionIcons.Bolt,
                                contentDescription = null,
                                tint = Color(0xFFFF8838),
                                modifier = Modifier.size((18f * scale).dp)
                            )
                            Text(
                                text = "%",
                                fontFamily = SpaceGroteskFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = (24f * scale).sp,
                                lineHeight = (24f * scale).sp,
                                color = Color.White.copy(alpha = 0.92f)
                            )
                        }
                    }
                }
            }
        }

        // Charging Status directly beneath the orb (matches user's reference!)
        if (size >= 220.dp) {
            Spacer(Modifier.height(2.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                when {
                    !isConnected -> Text(
                        text = "Tap gear to connect",
                        fontFamily = PlusJakartaSansFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 12.sp,
                        color = Color.White.copy(alpha = 0.55f)
                    )
                    isCharging -> {
                        Icon(
                            imageVector = MaxxlionIcons.Bolt,
                            contentDescription = null,
                            tint = MaxxlionEmerald,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "Charging · +%.1f A".format(currentAmps ?: 0.0),
                            fontFamily = PlusJakartaSansFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.5.sp,
                            color = MaxxlionEmeraldText
                        )
                    }
                    isDischarging -> {
                        Icon(
                            imageVector = MaxxlionIcons.Bolt,
                            contentDescription = null,
                            tint = MaxxlionFlameOrange,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "Backup · %.1f A".format(currentAmps ?: 0.0),
                            fontFamily = PlusJakartaSansFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.5.sp,
                            color = Color.White.copy(alpha = 0.80f)
                        )
                    }
                    else -> Text(
                        text = "Standby · Ready",
                        fontFamily = PlusJakartaSansFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 12.5.sp,
                        color = Color.White.copy(alpha = 0.70f)
                    )
                }
            }
        }
    }
}

@Composable
fun CornerTickDarkCard(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Box(modifier = modifier) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaxxlionObsidianCard,
            border = BorderStroke(1.dp, MaxxlionObsidianRule),
            modifier = Modifier.fillMaxWidth()
        ) {
            content()
        }
        Canvas(modifier = Modifier.matchParentSize()) {
            val pad = 10.dp.toPx()
            val len = 10.dp.toPx()
            val stroke = 1.6.dp.toPx()
            val c = Color.White.copy(alpha = 0.42f)
            drawLine(c, Offset(pad, 0f), Offset(pad + len, 0f), stroke)
            drawLine(c, Offset(0f, pad), Offset(0f, pad + len), stroke)
            drawLine(c, Offset(size.width - pad, 0f), Offset(size.width - pad - len, 0f), stroke)
            drawLine(c, Offset(size.width, pad), Offset(size.width, pad + len), stroke)
            drawLine(c, Offset(pad, size.height), Offset(pad + len, size.height), stroke)
            drawLine(c, Offset(0f, size.height - pad), Offset(0f, size.height - pad - len), stroke)
            drawLine(c, Offset(size.width - pad, size.height), Offset(size.width - pad - len, size.height), stroke)
            drawLine(c, Offset(size.width, size.height - pad), Offset(size.width, size.height - pad - len), stroke)
        }
    }
}
