package com.shreemadhav.maxxlion.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shreemadhav.maxxlion.ui.components.MaxxlionBrandLockup
import com.shreemadhav.maxxlion.ui.components.MaxxlionCurtainSheet
import com.shreemadhav.maxxlion.ui.components.MaxxlionStatusPill
import com.shreemadhav.maxxlion.ui.theme.MaxxlionFlame
import com.shreemadhav.maxxlion.ui.theme.MaxxlionFlameOrange
import com.shreemadhav.maxxlion.ui.theme.MaxxlionIcons
import com.shreemadhav.maxxlion.ui.theme.MaxxlionLightBorder
import com.shreemadhav.maxxlion.ui.theme.MaxxlionLightMuted
import com.shreemadhav.maxxlion.ui.theme.MaxxlionLightSub
import com.shreemadhav.maxxlion.ui.theme.MaxxlionObsidian
import com.shreemadhav.maxxlion.ui.theme.MaxxlionObsidianCard
import com.shreemadhav.maxxlion.ui.theme.MaxxlionObsidianRule
import com.shreemadhav.maxxlion.ui.theme.PlusJakartaSansFontFamily
import com.shreemadhav.maxxlion.ui.theme.SpaceGroteskFontFamily

@Composable
fun QrScanScreen(
    onQrVerified: (deviceId: String) -> Unit,
    onBack: () -> Unit
) {
    var manualUnitId by rememberSaveable { mutableStateOf("") }
    var inputError by rememberSaveable { mutableStateOf<String?>(null) }

    val transition = rememberInfiniteTransition(label = "qr_scan")
    val laserY by transition.animateFloat(
        initialValue = 0.14f,
        targetValue = 0.86f,
        animationSpec = infiniteRepeatable(
            animation = tween(1900, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "qr_laser"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaxxlionObsidian)
            .statusBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Header
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(onClick = onBack) {
                        Icon(
                            MaxxlionIcons.ArrowBack,
                            contentDescription = "Back",
                            tint = Color(0xFFFCFDFF)
                        )
                    }
                    MaxxlionBrandLockup(large = false)
                }
                MaxxlionStatusPill(
                    label = "SCAN QR",
                    dotColor = MaxxlionFlame,
                    bgColor = Color(0xFF1C1010)
                )
            }
            HorizontalDivider(color = MaxxlionObsidianRule)

            // Viewfinder Reticle Stage (ready for live CameraX/ML Kit hook in backend phase)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(216.dp)
                        .background(MaxxlionObsidianCard, RoundedCornerShape(24.dp))
                ) {
                    Icon(
                        imageVector = MaxxlionIcons.QrCode,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.16f),
                        modifier = Modifier.size(110.dp)
                    )
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val inset = 16.dp.toPx()
                        val corner = 26.dp.toPx()
                        val stroke = 3.dp.toPx()
                        val c = Color.White.copy(alpha = 0.9f)
                        val left = inset
                        val top = inset
                        val right = size.width - inset
                        val bottom = size.height - inset

                        // Four corner brackets
                        drawLine(c, Offset(left, top), Offset(left + corner, top), stroke)
                        drawLine(c, Offset(left, top), Offset(left, top + corner), stroke)
                        drawLine(c, Offset(right, top), Offset(right - corner, top), stroke)
                        drawLine(c, Offset(right, top), Offset(right, top + corner), stroke)
                        drawLine(c, Offset(left, bottom), Offset(left + corner, bottom), stroke)
                        drawLine(c, Offset(left, bottom), Offset(left, bottom - corner), stroke)
                        drawLine(c, Offset(right, bottom), Offset(right - corner, bottom), stroke)
                        drawLine(c, Offset(right, bottom), Offset(right, bottom - corner), stroke)

                        // Animated flame scan beam
                        val ly = top + (bottom - top) * laserY
                        drawLine(
                            brush = Brush.horizontalGradient(
                                listOf(Color.Transparent, MaxxlionFlame, MaxxlionFlameOrange, MaxxlionFlame, Color.Transparent)
                            ),
                            start = Offset(left + 6.dp.toPx(), ly),
                            end = Offset(right - 6.dp.toPx(), ly),
                            strokeWidth = 2.8.dp.toPx()
                        )
                    }
                }
                Text(
                    text = "Scan the QR code on your MAXXLION unit to pair and create your login.",
                    fontFamily = PlusJakartaSansFontFamily,
                    fontSize = 13.sp,
                    color = Color.White.copy(alpha = 0.66f),
                    textAlign = TextAlign.Center
                )
            }
        }

        // White Rising Curtain Sheet for Unit ID / Demo Scan
        MaxxlionCurtainSheet(modifier = Modifier.navigationBarsPadding()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .padding(top = 28.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(13.dp)
            ) {
                Column {
                    Text(
                        text = "Pair your unit",
                        fontFamily = SpaceGroteskFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 25.sp,
                        letterSpacing = (-0.6).sp,
                        color = MaxxlionObsidian
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Live camera QR scanner connects with backend setup. Enter unit ID or test with a simulated scan.",
                        fontFamily = PlusJakartaSansFontFamily,
                        fontSize = 13.sp,
                        color = MaxxlionLightMuted
                    )
                }

                OutlinedTextField(
                    value = manualUnitId,
                    onValueChange = {
                        manualUnitId = it.uppercase()
                        inputError = null
                    },
                    placeholder = {
                        Text(
                            "Device ID (e.g. ML-260519)",
                            fontFamily = PlusJakartaSansFontFamily,
                            fontSize = 13.5.sp,
                            color = MaxxlionLightSub
                        )
                    },
                    leadingIcon = {
                        Icon(
                            MaxxlionIcons.QrCode,
                            contentDescription = null,
                            tint = MaxxlionLightSub,
                            modifier = Modifier.size(19.dp)
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = lightFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )

                if (inputError != null) {
                    Text(
                        text = inputError!!,
                        fontFamily = PlusJakartaSansFontFamily,
                        fontSize = 12.sp,
                        color = MaxxlionFlame
                    )
                }

                Button(
                    onClick = {
                        val cleaned = manualUnitId.trim()
                        if (cleaned.length < 4) {
                            inputError = "Enter a valid unit ID (at least 4 characters)"
                        } else {
                            onQrVerified(cleaned)
                        }
                    },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaxxlionFlame,
                        contentColor = Color(0xFFFDFCFC)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                ) {
                    Text(
                        text = "Verify & Pair",
                        fontFamily = PlusJakartaSansFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp
                    )
                    Spacer(Modifier.width(8.dp))
                    Icon(MaxxlionIcons.ArrowRight, contentDescription = null, modifier = Modifier.size(18.dp))
                }

                OutlinedButton(
                    onClick = { onQrVerified("ML-260519") },
                    shape = CircleShape,
                    border = BorderStroke(1.25.dp, MaxxlionLightBorder),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = Color.White,
                        contentColor = MaxxlionObsidian
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                ) {
                    Icon(
                        MaxxlionIcons.CheckCircle,
                        contentDescription = null,
                        tint = MaxxlionObsidian,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Simulate QR Scan (ML-260519)",
                        fontFamily = PlusJakartaSansFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp
                    )
                }
            }
        }
    }
}
