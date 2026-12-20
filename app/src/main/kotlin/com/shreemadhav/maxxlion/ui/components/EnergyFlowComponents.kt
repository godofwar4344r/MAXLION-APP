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
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shreemadhav.maxxlion.core.model.InverterTelemetry
import com.shreemadhav.maxxlion.ui.theme.MaxxlionAmber
import com.shreemadhav.maxxlion.ui.theme.MaxxlionCyan
import com.shreemadhav.maxxlion.ui.theme.MaxxlionEmerald
import com.shreemadhav.maxxlion.ui.theme.MaxxlionIcons
import com.shreemadhav.maxxlion.ui.theme.MaxxlionRed
import com.shreemadhav.maxxlion.ui.theme.MaxxlionSlate700
import com.shreemadhav.maxxlion.ui.theme.MaxxlionSlate800
import com.shreemadhav.maxxlion.ui.theme.MaxxlionSlate950
import kotlin.math.abs

@Composable
fun EnergyFlowCard(
    telemetry: InverterTelemetry,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "energyFlowTransition")
    val flowPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "flowPhase"
    )

    val solarActive = telemetry.ppvWatts > 5.0 || telemetry.dcState.isPvCharging
    val gridPresent = telemetry.gridVacVolts > 50.0
    val gridFlowing = gridPresent && (telemetry.dcState.isGridCharging || telemetry.dcState.isBypass)
    val batteryCharging = telemetry.iBatAmps > 0.1
    val batteryDischarging = telemetry.iBatAmps < -0.1
    val batteryActive = batteryCharging || batteryDischarging
    val loadActive = telemetry.powerWatts > 5.0 || telemetry.dcState.isInverter || telemetry.dcState.isBypass

    val hubModeLabel = telemetry.dcState.activeLabels
        .take(2)
        .joinToString(" · ")
        .ifEmpty { "Standby" }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Live Energy Flow",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "%.1f Hz · %.1f Vac".format(telemetry.fOutHz, telemetry.vAcVolts),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (telemetry.isSimulated) {
                        MaxxlionAmber.copy(alpha = 0.16f)
                    } else {
                        MaxxlionEmerald.copy(alpha = 0.16f)
                    }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(if (telemetry.isSimulated) MaxxlionAmber else MaxxlionEmerald)
                        )
                        Text(
                            text = if (telemetry.isSimulated) "DEMO" else "LIVE",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (telemetry.isSimulated) MaxxlionAmber else MaxxlionEmerald
                        )
                    }
                }
            }

            // Top row: Solar PV & Grid Input
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                FlowNodeTile(
                    label = "Solar PV",
                    primaryValue = "%.0f W".format(telemetry.ppvWatts),
                    secondaryValue = "%.1f Vdc".format(telemetry.vpvVolts),
                    icon = MaxxlionIcons.Solar,
                    accentColor = MaxxlionAmber,
                    isActive = solarActive,
                    modifier = Modifier.weight(1f)
                )
                FlowNodeTile(
                    label = "Grid",
                    primaryValue = "%.0f V".format(telemetry.gridVacVolts),
                    secondaryValue = when {
                        gridFlowing -> "Supplying"
                        gridPresent -> "Standby"
                        else -> "Off-Grid"
                    },
                    icon = MaxxlionIcons.Bolt,
                    accentColor = MaxxlionCyan,
                    isActive = gridPresent,
                    modifier = Modifier.weight(1f)
                )
            }

            // Animated Canvas paths + Center MAXXLION Hub
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(124.dp),
                contentAlignment = Alignment.Center
            ) {
                val trackColor = MaxxlionSlate700.copy(alpha = 0.45f)
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val gapPx = 16.dp.toPx()
                    val leftX = (size.width - gapPx) / 4f
                    val rightX = size.width - leftX
                    val topY = 0f
                    val bottomY = size.height
                    val center = Offset(size.width / 2f, size.height / 2f)

                    // Solar PV (top-left) -> Hub
                    drawPowerPath(
                        start = Offset(leftX, topY),
                        control = Offset(leftX, center.y * 0.85f),
                        end = center,
                        color = MaxxlionAmber,
                        isActive = solarActive,
                        isFlowing = solarActive,
                        phase = flowPhase,
                        inactiveColor = trackColor
                    )

                    // Grid (top-right) -> Hub
                    drawPowerPath(
                        start = Offset(rightX, topY),
                        control = Offset(rightX, center.y * 0.85f),
                        end = center,
                        color = MaxxlionCyan,
                        isActive = gridPresent,
                        isFlowing = gridFlowing,
                        phase = flowPhase,
                        inactiveColor = trackColor
                    )

                    // Hub <-> Battery Bank (bottom-left)
                    val batStart = if (batteryCharging) center else Offset(leftX, bottomY)
                    val batEnd = if (batteryCharging) Offset(leftX, bottomY) else center
                    val batControl = Offset(leftX, center.y + (bottomY - center.y) * 0.15f)
                    drawPowerPath(
                        start = batStart,
                        control = batControl,
                        end = batEnd,
                        color = MaxxlionEmerald,
                        isActive = batteryActive,
                        isFlowing = batteryActive,
                        phase = flowPhase,
                        inactiveColor = trackColor
                    )

                    // Hub -> Home AC Load (bottom-right)
                    drawPowerPath(
                        start = center,
                        control = Offset(rightX, center.y + (bottomY - center.y) * 0.15f),
                        end = Offset(rightX, bottomY),
                        color = MaxxlionCyan,
                        isActive = loadActive,
                        isFlowing = loadActive,
                        phase = flowPhase,
                        inactiveColor = trackColor
                    )
                }

                // Center MAXXLION Hub
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaxxlionSlate950,
                    border = BorderStroke(
                        width = 1.5.dp,
                        color = if (telemetry.hasFault) MaxxlionRed else MaxxlionEmerald.copy(alpha = 0.7f)
                    ),
                    shadowElevation = 6.dp,
                    modifier = Modifier.widthIn(min = 136.dp, max = 200.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "MAXXLION",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 1.2.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = hubModeLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Medium,
                            color = if (telemetry.hasFault) MaxxlionRed else MaxxlionEmerald,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Bottom row: Battery Bank & Home AC Load
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                FlowNodeTile(
                    label = "Battery Bank",
                    primaryValue = "%.0f%%".format(telemetry.socBatPercent),
                    secondaryValue = "%.2f V · %+.1f A".format(telemetry.vBatVolts, telemetry.iBatAmps),
                    icon = MaxxlionIcons.Battery,
                    accentColor = MaxxlionEmerald,
                    isActive = batteryActive || telemetry.socBatPercent > 0.0,
                    modifier = Modifier.weight(1f)
                )
                FlowNodeTile(
                    label = "Home AC Load",
                    primaryValue = "%.0f W".format(telemetry.powerWatts),
                    secondaryValue = "%.0f%% load".format(telemetry.loadPercent),
                    icon = MaxxlionIcons.Bolt,
                    accentColor = MaxxlionCyan,
                    isActive = loadActive,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun FlowNodeTile(
    label: String,
    primaryValue: String,
    secondaryValue: String,
    icon: ImageVector,
    accentColor: Color,
    isActive: Boolean,
    modifier: Modifier = Modifier
) {
    val borderColor = if (isActive) {
        accentColor.copy(alpha = 0.55f)
    } else {
        MaterialTheme.colorScheme.outline.copy(alpha = 0.28f)
    }
    val containerColor = MaxxlionSlate950.copy(alpha = 0.72f)

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(containerColor)
            .border(1.dp, borderColor, RoundedCornerShape(16.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .background(accentColor.copy(alpha = if (isActive) 0.18f else 0.08f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = if (isActive) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(14.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Text(
            text = primaryValue,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = secondaryValue,
            style = MaterialTheme.typography.bodySmall,
            color = if (isActive) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private fun DrawScope.drawPowerPath(
    start: Offset,
    control: Offset,
    end: Offset,
    color: Color,
    isActive: Boolean,
    isFlowing: Boolean,
    phase: Float,
    inactiveColor: Color
) {
    val path = Path().apply {
        moveTo(start.x, start.y)
        quadraticTo(control.x, control.y, end.x, end.y)
    }

    drawPath(
        path = path,
        color = if (isActive) color.copy(alpha = 0.35f) else inactiveColor,
        style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
    )

    if (isFlowing) {
        val dotCount = 3
        for (i in 0 until dotCount) {
            val t = (phase + i.toFloat() / dotCount) % 1f
            val pt = quadraticBezierPoint(start, control, end, t)
            drawCircle(
                color = color.copy(alpha = 0.25f),
                radius = 6.dp.toPx(),
                center = pt
            )
            drawCircle(
                color = color,
                radius = 3.2.dp.toPx(),
                center = pt
            )
        }
    }
}

private fun quadraticBezierPoint(
    p0: Offset,
    p1: Offset,
    p2: Offset,
    t: Float
): Offset {
    val inv = 1f - t
    val x = inv * inv * p0.x + 2f * inv * t * p1.x + t * t * p2.x
    val y = inv * inv * p0.y + 2f * inv * t * p1.y + t * t * p2.y
    return Offset(x, y)
}

@Composable
fun BatterySocRingGauge(
    socPercent: Double,
    voltageV: Double,
    currentA: Double,
    modifier: Modifier = Modifier
) {
    val clampedSoc = socPercent.coerceIn(0.0, 100.0).toFloat()
    val animatedSweep by animateFloatAsState(
        targetValue = (clampedSoc / 100f) * 270f,
        animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing),
        label = "batterySocSweep"
    )

    val isCharging = currentA > 0.1
    val isDischarging = currentA < -0.1
    val ringColor = when {
        clampedSoc < 20f -> MaxxlionRed
        clampedSoc < 45f -> MaxxlionAmber
        else -> MaxxlionEmerald
    }
    val statusLabel = when {
        isCharging -> "Charging"
        isDischarging -> "Discharging"
        else -> "Standby"
    }
    val statusColor = when {
        isCharging -> MaxxlionEmerald
        isDischarging -> MaxxlionAmber
        else -> MaxxlionCyan
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Battery State of Charge",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = statusColor.copy(alpha = 0.16f)
                ) {
                    Text(
                        text = "$statusLabel · %+.1f A".format(currentA),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = statusColor,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Box(
                modifier = Modifier.size(204.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokePx = 16.dp.toPx()
                    val inset = strokePx / 2f
                    val arcSize = Size(size.width - strokePx, size.height - strokePx)
                    val topLeft = Offset(inset, inset)

                    // 270-degree background track
                    drawArc(
                        color = MaxxlionSlate800,
                        startAngle = 135f,
                        sweepAngle = 270f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round)
                    )

                    if (animatedSweep > 0.5f) {
                        // Subtle outer glow
                        drawArc(
                            color = ringColor.copy(alpha = 0.2f),
                            startAngle = 135f,
                            sweepAngle = animatedSweep,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokePx + 6.dp.toPx(), cap = StrokeCap.Round)
                        )
                        // Active progress arc
                        drawArc(
                            color = ringColor,
                            startAngle = 135f,
                            sweepAngle = animatedSweep,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokePx, cap = StrokeCap.Round)
                        )
                    }
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "%.0f%%".format(clampedSoc),
                        fontSize = 42.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "%.2f V".format(voltageV),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(2.dp))
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = statusColor.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = statusLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = statusColor,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                Text(
                    text = "Pack Power: %.0f W".format(abs(voltageV * currentA)),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "Current: %+.2f A".format(currentA),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
fun BentoMetricCard(
    title: String,
    primaryValue: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(accentColor.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = accentColor,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = primaryValue,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
