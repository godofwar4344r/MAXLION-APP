package com.shreemadhav.maxxlion.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shreemadhav.maxxlion.ui.components.CornerTickDarkCard
import com.shreemadhav.maxxlion.ui.components.MaxxlionBrandLockup
import com.shreemadhav.maxxlion.ui.components.MaxxlionCurtainSheet
import com.shreemadhav.maxxlion.ui.components.MaxxlionStatusPill
import com.shreemadhav.maxxlion.ui.theme.MaxxlionEmerald
import com.shreemadhav.maxxlion.ui.theme.MaxxlionEmeraldText
import com.shreemadhav.maxxlion.ui.theme.MaxxlionFlame
import com.shreemadhav.maxxlion.ui.theme.MaxxlionIcons
import com.shreemadhav.maxxlion.ui.theme.MaxxlionLightMuted
import com.shreemadhav.maxxlion.ui.theme.MaxxlionLightSub
import com.shreemadhav.maxxlion.ui.theme.MaxxlionObsidian
import com.shreemadhav.maxxlion.ui.theme.MaxxlionObsidianRule
import com.shreemadhav.maxxlion.ui.theme.PlusJakartaSansFontFamily
import com.shreemadhav.maxxlion.ui.theme.SpaceGroteskFontFamily

@Composable
fun QrAccountSetupScreen(
    deviceId: String,
    onSaveAndContinue: (mobile: String, email: String, password: String) -> Unit,
    onBack: () -> Unit
) {
    var mobile by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var confirmPassword by rememberSaveable { mutableStateOf("") }
    var showPassword by rememberSaveable { mutableStateOf(false) }
    var showConfirm by rememberSaveable { mutableStateOf(false) }
    var errorMsg by rememberSaveable { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaxxlionObsidian)
            .statusBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Header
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
                            imageVector = MaxxlionIcons.ArrowBack,
                            contentDescription = "Back",
                            tint = Color(0xFFFCFDFF)
                        )
                    }
                    MaxxlionBrandLockup(large = false)
                }
                MaxxlionStatusPill(
                    label = "QR VERIFIED",
                    dotColor = MaxxlionEmerald
                )
            }
            HorizontalDivider(color = MaxxlionObsidianRule)

            // Corner-tick Unit Paired Card
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 28.dp)
            ) {
                CornerTickDarkCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaxxlionEmerald.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, MaxxlionEmeraldText.copy(alpha = 0.4f)),
                            modifier = Modifier.size(44.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = MaxxlionIcons.Check,
                                    contentDescription = null,
                                    tint = MaxxlionEmeraldText,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                        Column {
                            Text(
                                text = "Unit Paired Successfully",
                                fontFamily = SpaceGroteskFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = Color(0xFFFCFDFF)
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "Device ID · $deviceId",
                                fontFamily = PlusJakartaSansFontFamily,
                                fontSize = 12.5.sp,
                                color = Color.White.copy(alpha = 0.58f)
                            )
                        }
                    }
                }
            }
        }

        // White Rising Curtain Sheet
        MaxxlionCurtainSheet(modifier = Modifier.navigationBarsPadding()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .padding(top = 28.dp, bottom = 22.dp),
                verticalArrangement = Arrangement.spacedBy(11.dp)
            ) {
                Column {
                    Text(
                        text = "Set up your account",
                        fontFamily = SpaceGroteskFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 25.sp,
                        letterSpacing = (-0.6).sp,
                        color = MaxxlionObsidian
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Add your number, email, and password to finish linking.",
                        fontFamily = PlusJakartaSansFontFamily,
                        fontSize = 13.sp,
                        color = MaxxlionLightMuted
                    )
                }

                Spacer(Modifier.height(2.dp))

                OutlinedTextField(
                    value = mobile,
                    onValueChange = {
                        mobile = it
                        errorMsg = null
                    },
                    label = { Text("Mobile number", fontSize = 12.sp) },
                    placeholder = { Text("+91 98765 43210", color = MaxxlionLightSub, fontSize = 13.5.sp) },
                    leadingIcon = {
                        Icon(MaxxlionIcons.Phone, contentDescription = null, tint = MaxxlionLightMuted, modifier = Modifier.size(18.dp))
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = lightFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = email,
                    onValueChange = {
                        email = it
                        errorMsg = null
                    },
                    label = { Text("Email address", fontSize = 12.sp) },
                    placeholder = { Text("name@example.com", color = MaxxlionLightSub, fontSize = 13.5.sp) },
                    leadingIcon = {
                        Icon(MaxxlionIcons.Mail, contentDescription = null, tint = MaxxlionLightMuted, modifier = Modifier.size(18.dp))
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = lightFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = password,
                    onValueChange = {
                        password = it
                        errorMsg = null
                    },
                    placeholder = { Text("Create password", color = MaxxlionLightSub, fontSize = 13.5.sp) },
                    leadingIcon = {
                        Icon(MaxxlionIcons.Lock, contentDescription = null, tint = MaxxlionLightSub, modifier = Modifier.size(18.dp))
                    },
                    trailingIcon = {
                        IconButton(onClick = { showPassword = !showPassword }) {
                            Icon(
                                MaxxlionIcons.Eye,
                                contentDescription = "Toggle password",
                                tint = if (showPassword) MaxxlionFlame else MaxxlionLightSub,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    },
                    visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = lightFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = confirmPassword,
                    onValueChange = {
                        confirmPassword = it
                        errorMsg = null
                    },
                    placeholder = { Text("Confirm password", color = MaxxlionLightSub, fontSize = 13.5.sp) },
                    leadingIcon = {
                        Icon(MaxxlionIcons.Lock, contentDescription = null, tint = MaxxlionLightSub, modifier = Modifier.size(18.dp))
                    },
                    trailingIcon = {
                        IconButton(onClick = { showConfirm = !showConfirm }) {
                            Icon(
                                MaxxlionIcons.Eye,
                                contentDescription = "Toggle confirm password",
                                tint = if (showConfirm) MaxxlionFlame else MaxxlionLightSub,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    },
                    visualTransformation = if (showConfirm) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = lightFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )

                if (errorMsg != null) {
                    Text(
                        text = errorMsg!!,
                        fontFamily = PlusJakartaSansFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 12.sp,
                        color = MaxxlionFlame,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                }

                Spacer(Modifier.height(4.dp))

                Button(
                    onClick = {
                        val cleanMobile = mobile.trim()
                        val cleanEmail = email.trim()
                        when {
                            cleanMobile.filter { it.isDigit() }.length < 10 ->
                                errorMsg = "Enter a valid 10-digit mobile number"
                            !cleanEmail.contains("@") || !cleanEmail.contains(".") ->
                                errorMsg = "Enter a valid email address"
                            password.length < 6 ->
                                errorMsg = "Password must be at least 6 characters"
                            password != confirmPassword ->
                                errorMsg = "Passwords do not match"
                            else -> onSaveAndContinue(cleanMobile, cleanEmail, password)
                        }
                    },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaxxlionFlame,
                        contentColor = Color(0xFFFDFCFC)
                    ),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                ) {
                    Text(
                        text = "Save & Continue",
                        fontFamily = PlusJakartaSansFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp
                    )
                    Spacer(Modifier.width(8.dp))
                    Icon(MaxxlionIcons.ArrowRight, contentDescription = null, modifier = Modifier.size(18.dp))
                }

                Text(
                    text = "Your credentials sync securely to this unit.",
                    fontFamily = PlusJakartaSansFontFamily,
                    fontSize = 11.8.sp,
                    color = MaxxlionLightSub,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp)
                )
            }
        }
    }
}
