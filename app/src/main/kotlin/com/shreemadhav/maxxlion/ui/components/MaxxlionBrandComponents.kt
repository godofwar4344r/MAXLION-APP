package com.shreemadhav.maxxlion.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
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
import com.shreemadhav.maxxlion.ui.theme.MaxxlionObsidian
import com.shreemadhav.maxxlion.ui.theme.MaxxlionObsidianCard
import com.shreemadhav.maxxlion.ui.theme.MaxxlionObsidianRule
import com.shreemadhav.maxxlion.ui.theme.MaxxlionObsidianTrack
import com.shreemadhav.maxxlion.ui.theme.PlusJakartaSansFontFamily
import com.shreemadhav.maxxlion.ui.theme.SpaceGroteskFontFamily
import kotlin.math.cos
import kotlin.math.sin

/**
 * Official MAXXLION brand lockup solving black-lion-on-obsidian contrast:
 * renders the exact official lion PNG inside a crisp white rounded-square badge
 * paired beside the official transparent MAXXLION wordmark PNG.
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

/**
 * Rising pure-white Curtain Sheet matching maxxlion-waitlist.vercel.app's signature architecture.
 */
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

/**
 * Compact dark status pill (ONLINE · Wi-Fi / DEMO / QR VERIFIED / STANDBY).
 */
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
 * Precision 270-degree circular Battery Charge gauge for the V3 Home hero.
 */
@Composable
fun MaxxlionPrecisionBatteryGauge(
    socPercent: Double?,
    currentAmps: Double?,
    isConnected: Boolean,
    size: Dp = 246.dp,
    modifier: Modifier = Modifier
) {
    val clamped = ((socPercent ?: 0.0) / 100.0).coerceIn(0.0, 1.0).toFloat()
    val animatedProgress by animateFloatAsState(
        targetValue = if (isConnected && socPercent != null) clamped else 0f,
        animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing),
        label = "battery_soc_arc"
    )
    val displayPct = if (isConnected && socPercent != null) "${socPercent.toInt().coerceIn(0, 100)}" else "—"
    val isCharging = (currentAmps ?: 0.0) > 0.15
    val isDischarging = (currentAmps ?: 0.0) < -0.15

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.size(width = size, height = size * 0.88f)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height
            val cx = w / 2f
            val cy = h * 0.56f
            val minDim = minOf(w, h)
            val arcRadius = minDim * 0.40f
            val tickIn = minDim * 0.475f
            val tickOut = minDim * 0.505f
            val startDeg = 135f
            val sweepTotal = 270f
            val strokePx = minDim * 0.056f

            // Subtle radial flame glow behind center
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        MaxxlionFlame.copy(alpha = if (isConnected) 0.16f else 0.06f),
                        MaxxlionFlame.copy(alpha = 0.02f),
                        Color.Transparent
                    ),
                    center = Offset(cx, cy),
                    radius = minDim * 0.48f
                ),
                radius = minDim * 0.48f,
                center = Offset(cx, cy)
            )

            // 45 outer precision radial tick marks
            val numTicks = 45
            val fillPct = animatedProgress * 100f
            for (i in 0..numTicks) {
                val frac = i.toFloat() / numTicks
                val deg = startDeg + frac * sweepTotal
                val rad = Math.toRadians(deg.toDouble())
                val isMajor = i % 9 == 0
                val inner = if (isMajor) tickIn - (minDim * 0.012f) else tickIn
                val x0 = cx + inner * cos(rad).toFloat()
                val y0 = cy + inner * sin(rad).toFloat()
                val x1 = cx + tickOut * cos(rad).toFloat()
                val y1 = cy + tickOut * sin(rad).toFloat()
                val lit = isConnected && (frac * 100f <= fillPct + 0.5f)
                val color = when {
                    lit && frac > 0.55f -> MaxxlionFlameOrange.copy(alpha = if (isMajor) 0.95f else 0.6f)
                    lit -> MaxxlionFlame.copy(alpha = if (isMajor) 0.95f else 0.58f)
                    else -> Color(0xFF3A4652).copy(alpha = if (isMajor) 0.78f else 0.38f)
                }
                drawLine(
                    color = color,
                    start = Offset(x0, y0),
                    end = Offset(x1, y1),
                    strokeWidth = if (isMajor) 4.2f else 2.2f,
                    cap = StrokeCap.Round
                )
            }

            // Track arc
            val arcTopLeft = Offset(cx - arcRadius, cy - arcRadius)
            val arcSize = Size(arcRadius * 2f, arcRadius * 2f)
            drawArc(
                color = MaxxlionObsidianTrack,
                startAngle = startDeg,
                sweepAngle = sweepTotal,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )

            // Active gradient arc
            if (animatedProgress > 0.005f) {
                val activeSweep = sweepTotal * animatedProgress
                // Soft outer aura stroke
                drawArc(
                    color = MaxxlionFlame.copy(alpha = 0.28f),
                    startAngle = startDeg,
                    sweepAngle = activeSweep,
                    useCenter = false,
                    topLeft = arcTopLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx * 1.65f, cap = StrokeCap.Round)
                )
                drawArc(
                    brush = Brush.sweepGradient(
                        0.0f to MaxxlionFlameDeep,
                        0.45f to MaxxlionFlameMid,
                        0.85f to MaxxlionFlameOrange,
                        1.0f to MaxxlionFlameDeep,
                        center = Offset(cx, cy)
                    ),
                    startAngle = startDeg,
                    sweepAngle = activeSweep,
                    useCenter = false,
                    topLeft = arcTopLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )

                // Luminous indicator tip dot
                val tipRad = Math.toRadians((startDeg + activeSweep).toDouble())
                val tip = Offset(
                    cx + arcRadius * cos(tipRad).toFloat(),
                    cy + arcRadius * sin(tipRad).toFloat()
                )
                drawCircle(color = MaxxlionFlameOrange.copy(alpha = 0.5f), radius = strokePx * 0.9f, center = tip)
                drawCircle(color = Color.White, radius = strokePx * 0.42f, center = tip)
                drawCircle(color = MaxxlionFlameOrange, radius = strokePx * 0.22f, center = tip)
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(top = size * 0.14f)
        ) {
            Text(
                text = "BATTERY CHARGE",
                fontFamily = PlusJakartaSansFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 10.sp,
                letterSpacing = 1.9.sp,
                color = Color.White.copy(alpha = 0.52f)
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = buildAnnotatedString {
                    withStyle(
                        SpanStyle(
                            fontFamily = SpaceGroteskFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 62.sp,
                            letterSpacing = (-2.5).sp,
                            color = Color(0xFFFCFDFF)
                        )
                    ) { append(displayPct) }
                    if (isConnected && socPercent != null) {
                        withStyle(
                            SpanStyle(
                                fontFamily = SpaceGroteskFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 26.sp,
                                color = Color.White.copy(alpha = 0.68f)
                            )
                        ) { append("%") }
                    }
                }
            )
            Spacer(Modifier.height(2.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                when {
                    !isConnected -> {
                        Text(
                            text = "Tap gear to connect",
                            fontFamily = PlusJakartaSansFontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 11.5.sp,
                            color = Color.White.copy(alpha = 0.55f)
                        )
                    }
                    isCharging -> {
                        Icon(
                            imageVector = MaxxlionIcons.Bolt,
                            contentDescription = null,
                            tint = MaxxlionEmerald,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "Charging · +%.1f A".format(currentAmps ?: 0.0),
                            fontFamily = PlusJakartaSansFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 11.5.sp,
                            color = MaxxlionEmeraldText
                        )
                    }
                    isDischarging -> {
                        Icon(
                            imageVector = MaxxlionIcons.Bolt,
                            contentDescription = null,
                            tint = MaxxlionFlameOrange,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "Backup · %.1f A".format(currentAmps ?: 0.0),
                            fontFamily = PlusJakartaSansFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 11.5.sp,
                            color = Color.White.copy(alpha = 0.78f)
                        )
                    }
                    else -> {
                        Text(
                            text = "Standby · Ready",
                            fontFamily = PlusJakartaSansFontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 11.5.sp,
                            color = Color.White.copy(alpha = 0.68f)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Corner-tick framed obsidian card used on QR Verification & Scanner stages.
 */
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
            val len = 11.dp.toPx()
            val stroke = 1.6.dp.toPx()
            val c = Color.White.copy(alpha = 0.45f)
            // Top-left
            drawLine(c, Offset(0f, 0f), Offset(len, 0f), stroke)
            drawLine(c, Offset(0f, 0f), Offset(0f, len), stroke)
            // Top-right
            drawLine(c, Offset(size.width, 0f), Offset(size.width - len, 0f), stroke)
            drawLine(c, Offset(size.width, 0f), Offset(size.width, len), stroke)
            // Bottom-left
            drawLine(c, Offset(0f, size.height), Offset(len, size.height), stroke)
            drawLine(c, Offset(0f, size.height), Offset(0f, size.height - len), stroke)
            // Bottom-right
            drawLine(c, Offset(size.width, size.height), Offset(size.width - len, size.height), stroke)
            drawLine(c, Offset(size.width, size.height), Offset(size.width, size.height - len), stroke)
        }
    }
}
