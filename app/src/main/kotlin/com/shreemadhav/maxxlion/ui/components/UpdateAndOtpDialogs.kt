package com.shreemadhav.maxxlion.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.shreemadhav.maxxlion.core.sync.AppReleaseInfo
import com.shreemadhav.maxxlion.core.sync.InstalledAppVersion
import com.shreemadhav.maxxlion.ui.theme.MaxxlionCurtainWhite
import com.shreemadhav.maxxlion.ui.theme.MaxxlionFlame
import com.shreemadhav.maxxlion.ui.theme.MaxxlionIcons
import com.shreemadhav.maxxlion.ui.theme.MaxxlionLightBorder
import com.shreemadhav.maxxlion.ui.theme.MaxxlionLightCard
import com.shreemadhav.maxxlion.ui.theme.MaxxlionLightMuted
import com.shreemadhav.maxxlion.ui.theme.MaxxlionLightRule
import com.shreemadhav.maxxlion.ui.theme.MaxxlionObsidian
import com.shreemadhav.maxxlion.ui.theme.MaxxlionObsidianCard
import com.shreemadhav.maxxlion.ui.theme.MaxxlionRedSoft
import com.shreemadhav.maxxlion.ui.theme.PlusJakartaSansFontFamily
import com.shreemadhav.maxxlion.ui.theme.SpaceGroteskFontFamily

@Composable
fun InAppUpdateDialog(
    release: AppReleaseInfo,
    installed: InstalledAppVersion,
    isDownloading: Boolean,
    progress: Float,
    error: String?,
    onUpdateNow: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = { if (!isDownloading) onDismiss() },
        properties = DialogProperties(dismissOnBackPress = !isDownloading, dismissOnClickOutside = !isDownloading)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaxxlionCurtainWhite,
            shadowElevation = 16.dp,
            border = BorderStroke(1.dp, MaxxlionLightRule),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaxxlionFlame.copy(alpha = 0.12f),
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = MaxxlionIcons.Bolt,
                                contentDescription = null,
                                tint = MaxxlionFlame,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Update Available",
                            fontFamily = SpaceGroteskFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 19.sp,
                            color = MaxxlionObsidian
                        )
                        Text(
                            text = "New MAXXLION App release ready",
                            fontFamily = PlusJakartaSansFontFamily,
                            fontSize = 12.sp,
                            color = MaxxlionLightMuted
                        )
                    }
                }

                // Version transition pill
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaxxlionObsidian,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "v${installed.versionName} (build ${installed.versionCode})",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp,
                            color = Color.White.copy(alpha = 0.68f)
                        )
                        Text(
                            text = "→",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = MaxxlionFlame
                        )
                        Text(
                            text = "v${release.versionName} (build ${release.versionCode})",
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = Color.White
                        )
                    }
                }

                if (release.changelog.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaxxlionLightCard,
                        border = BorderStroke(1.dp, MaxxlionLightRule),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "What's new",
                                fontFamily = PlusJakartaSansFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 11.5.sp,
                                color = MaxxlionLightMuted
                            )
                            Text(
                                text = release.changelog,
                                fontFamily = PlusJakartaSansFontFamily,
                                fontSize = 13.sp,
                                lineHeight = 19.sp,
                                color = MaxxlionObsidian
                            )
                        }
                    }
                }

                if (isDownloading) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        LinearProgressIndicator(
                            progress = { progress.coerceIn(0f, 1f) },
                            color = MaxxlionFlame,
                            trackColor = MaxxlionLightCard,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(CircleShape)
                        )
                        val pct = (progress * 100f).toInt().coerceIn(0, 100)
                        Text(
                            text = if (pct > 0) "Downloading update… $pct%" else "Starting download…",
                            fontFamily = PlusJakartaSansFontFamily,
                            fontSize = 12.sp,
                            color = MaxxlionLightMuted
                        )
                    }
                }

                error?.takeIf { it.isNotBlank() }?.let { errText ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaxxlionRedSoft,
                        border = BorderStroke(1.dp, MaxxlionFlame.copy(alpha = 0.25f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = errText,
                            fontFamily = PlusJakartaSansFontFamily,
                            fontSize = 12.sp,
                            color = MaxxlionFlame,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        enabled = !isDownloading,
                        shape = CircleShape,
                        border = BorderStroke(1.dp, MaxxlionLightBorder),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaxxlionObsidian),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Text("Later", fontWeight = FontWeight.SemiBold)
                    }
                    Button(
                        onClick = onUpdateNow,
                        enabled = !isDownloading,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaxxlionFlame,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .weight(1.3f)
                            .heightIn(min = 48.dp)
                    ) {
                        if (isDownloading) {
                            CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Updating", fontWeight = FontWeight.SemiBold)
                        } else {
                            Text("Update Now", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun EmailOtpDialog(
    email: String,
    isBusy: Boolean,
    otpSent: Boolean,
    deliveryMode: String?,
    testOtp: String?,
    error: String?,
    onSendOtp: () -> Unit,
    onVerifyOtp: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var code by rememberSaveable { mutableStateOf("") }

    Dialog(
        onDismissRequest = { if (!isBusy) onDismiss() },
        properties = DialogProperties(dismissOnBackPress = !isBusy, dismissOnClickOutside = !isBusy)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaxxlionCurtainWhite,
            shadowElevation = 16.dp,
            border = BorderStroke(1.dp, MaxxlionLightRule),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaxxlionObsidian,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = MaxxlionIcons.Mail,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Verify Email",
                            fontFamily = SpaceGroteskFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 19.sp,
                            color = MaxxlionObsidian
                        )
                        Text(
                            text = email.ifBlank { "No email set" },
                            fontFamily = PlusJakartaSansFontFamily,
                            fontSize = 12.sp,
                            color = MaxxlionLightMuted
                        )
                    }
                }

                Text(
                    text = if (otpSent) {
                        if (deliveryMode == "brevo_email") {
                            "Enter the 6-digit verification code sent to your inbox."
                        } else {
                            "Enter the 6-digit verification code below to mark your email verified."
                        }
                    } else {
                        "We'll send a 6-digit one-time code to confirm this email belongs to you."
                    },
                    fontFamily = PlusJakartaSansFontFamily,
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                    color = MaxxlionLightMuted
                )

                // Helper banner shown ONLY when backend runs in test_mode (no BREVO_API_KEY configured yet)
                if (deliveryMode == "test_mode" && !testOtp.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaxxlionObsidianCard,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "TEST OTP MODE",
                                    fontFamily = PlusJakartaSansFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp,
                                    letterSpacing = 0.8.sp,
                                    color = Color(0xFFFBBF24)
                                )
                                Text(
                                    text = "Code: $testOtp",
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp,
                                    color = Color.White
                                )
                            }
                            TextButton(onClick = { code = testOtp }) {
                                Text(
                                    text = "Fill",
                                    color = Color(0xFFFBBF24),
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = code,
                    onValueChange = { input ->
                        code = input.filter { it.isDigit() }.take(6)
                    },
                    label = { Text("6-digit OTP code", fontSize = 12.sp) },
                    placeholder = { Text("000000", fontFamily = FontFamily.Monospace) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    textStyle = androidx.compose.ui.text.TextStyle(
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                        letterSpacing = 6.sp,
                        textAlign = TextAlign.Center,
                        color = MaxxlionObsidian
                    ),
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaxxlionFlame,
                        unfocusedBorderColor = MaxxlionLightBorder,
                        focusedContainerColor = Color.White,
                        unfocusedContainerColor = Color.White,
                        focusedTextColor = MaxxlionObsidian,
                        unfocusedTextColor = MaxxlionObsidian,
                        cursorColor = MaxxlionFlame
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                error?.takeIf { it.isNotBlank() }?.let { errText ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaxxlionRedSoft,
                        border = BorderStroke(1.dp, MaxxlionFlame.copy(alpha = 0.25f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = errText,
                            fontFamily = PlusJakartaSansFontFamily,
                            fontSize = 12.sp,
                            color = MaxxlionFlame,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onSendOtp,
                        enabled = !isBusy && email.isNotBlank(),
                        shape = CircleShape,
                        border = BorderStroke(1.dp, MaxxlionLightBorder),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaxxlionObsidian),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Text(if (otpSent) "Resend" else "Send OTP", fontWeight = FontWeight.SemiBold)
                    }
                    Button(
                        onClick = { onVerifyOtp(code) },
                        enabled = !isBusy && code.length == 6,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaxxlionFlame,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .weight(1.3f)
                            .heightIn(min = 48.dp)
                    ) {
                        if (isBusy) {
                            CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(16.dp)
                            )
                        } else {
                            Text("Verify Email", fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center
                ) {
                    TextButton(onClick = onDismiss, enabled = !isBusy) {
                        Text("Close", color = MaxxlionLightMuted, fontSize = 12.5.sp)
                    }
                }
            }
        }
    }
}
