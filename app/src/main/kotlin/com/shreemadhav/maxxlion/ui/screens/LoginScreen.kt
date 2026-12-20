package com.shreemadhav.maxxlion.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import com.shreemadhav.maxxlion.ui.components.MaxxlionBrandLockup
import com.shreemadhav.maxxlion.ui.components.MaxxlionCurtainSheet
import com.shreemadhav.maxxlion.ui.theme.MaxxlionFlame
import com.shreemadhav.maxxlion.ui.theme.MaxxlionIcons
import com.shreemadhav.maxxlion.ui.theme.MaxxlionLightBorder
import com.shreemadhav.maxxlion.ui.theme.MaxxlionLightCard
import com.shreemadhav.maxxlion.ui.theme.MaxxlionLightMuted
import com.shreemadhav.maxxlion.ui.theme.MaxxlionLightSub
import com.shreemadhav.maxxlion.ui.theme.MaxxlionObsidian
import com.shreemadhav.maxxlion.ui.theme.MaxxlionObsidianCard
import com.shreemadhav.maxxlion.ui.theme.MaxxlionObsidianRule
import com.shreemadhav.maxxlion.ui.theme.PlusJakartaSansFontFamily
import com.shreemadhav.maxxlion.ui.theme.SpaceGroteskFontFamily

@Composable
fun LoginScreen(
    errorMessage: String?,
    onSignIn: (identifier: String, password: String) -> Unit,
    onScanAndConnect: () -> Unit,
    onClearError: () -> Unit
) {
    var identifier by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var passwordVisible by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaxxlionObsidian)
            .statusBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Dark Obsidian Welcome Hero (NO product image, exact official logo inside white squircle)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(top = 20.dp, bottom = 32.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaxxlionObsidianCard,
                    border = BorderStroke(1.dp, MaxxlionObsidianRule),
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = MaxxlionIcons.Solar,
                            contentDescription = "MAXXLION Smart Power",
                            tint = Color(0xFFD7DDE4),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(26.dp))

            MaxxlionBrandLockup(large = true)

            Spacer(Modifier.height(34.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                Box(
                    modifier = Modifier
                        .width(20.dp)
                        .height(2.dp)
                        .background(MaxxlionFlame)
                )
                Text(
                    text = "SMART POWER APP",
                    fontFamily = PlusJakartaSansFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.5.sp,
                    letterSpacing = 1.8.sp,
                    color = Color.White.copy(alpha = 0.58f)
                )
            }

            Spacer(Modifier.height(12.dp))

            Text(
                text = "Welcome to\nMAXXLION",
                fontFamily = SpaceGroteskFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 34.sp,
                lineHeight = 37.sp,
                letterSpacing = (-1.0).sp,
                color = Color(0xFFFCFDFF)
            )

            Spacer(Modifier.height(10.dp))

            Text(
                text = "Smart Power · Shree Madhav Power Solution",
                fontFamily = PlusJakartaSansFontFamily,
                fontWeight = FontWeight.Normal,
                fontSize = 13.5.sp,
                color = Color.White.copy(alpha = 0.62f)
            )
        }

        // Rising Pure White Curtain Sheet
        MaxxlionCurtainSheet(modifier = Modifier.navigationBarsPadding()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .padding(top = 30.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(13.dp)
            ) {
                Column {
                    Text(
                        text = "Sign in",
                        fontFamily = SpaceGroteskFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 25.sp,
                        letterSpacing = (-0.6).sp,
                        color = MaxxlionObsidian
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Use your account credentials to continue.",
                        fontFamily = PlusJakartaSansFontFamily,
                        fontSize = 13.sp,
                        color = MaxxlionLightMuted
                    )
                }

                Spacer(Modifier.height(2.dp))

                OutlinedTextField(
                    value = identifier,
                    onValueChange = {
                        identifier = it
                        onClearError()
                    },
                    placeholder = {
                        Text(
                            "Phone number or email",
                            fontFamily = PlusJakartaSansFontFamily,
                            fontSize = 13.5.sp,
                            color = MaxxlionLightSub
                        )
                    },
                    leadingIcon = {
                        Icon(
                            MaxxlionIcons.Person,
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

                OutlinedTextField(
                    value = password,
                    onValueChange = {
                        password = it
                        onClearError()
                    },
                    placeholder = {
                        Text(
                            "Password",
                            fontFamily = PlusJakartaSansFontFamily,
                            fontSize = 13.5.sp,
                            color = MaxxlionLightSub
                        )
                    },
                    leadingIcon = {
                        Icon(
                            MaxxlionIcons.Lock,
                            contentDescription = null,
                            tint = MaxxlionLightSub,
                            modifier = Modifier.size(19.dp)
                        )
                    },
                    trailingIcon = {
                        IconButton(onClick = { passwordVisible = !passwordVisible }) {
                            Icon(
                                MaxxlionIcons.Eye,
                                contentDescription = if (passwordVisible) "Hide password" else "Show password",
                                tint = if (passwordVisible) MaxxlionFlame else MaxxlionLightSub,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    },
                    visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = lightFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )

                if (errorMessage != null) {
                    Text(
                        text = errorMessage,
                        fontFamily = PlusJakartaSansFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 12.sp,
                        color = MaxxlionFlame,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                }

                Spacer(Modifier.height(2.dp))

                Button(
                    onClick = { onSignIn(identifier, password) },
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
                        text = "Sign In",
                        fontFamily = PlusJakartaSansFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp
                    )
                    Spacer(Modifier.width(8.dp))
                    Icon(
                        imageVector = MaxxlionIcons.ArrowRight,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    HorizontalDivider(modifier = Modifier.weight(1f), color = Color(0x17080D10))
                    Text(
                        text = "or",
                        fontFamily = PlusJakartaSansFontFamily,
                        fontSize = 12.sp,
                        color = Color(0xFF8A939E)
                    )
                    HorizontalDivider(modifier = Modifier.weight(1f), color = Color(0x17080D10))
                }

                OutlinedButton(
                    onClick = onScanAndConnect,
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
                        imageVector = MaxxlionIcons.QrCode,
                        contentDescription = null,
                        tint = MaxxlionObsidian,
                        modifier = Modifier.size(19.dp)
                    )
                    Spacer(Modifier.width(9.dp))
                    Text(
                        text = "Scan & Connect",
                        fontFamily = PlusJakartaSansFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.5.sp
                    )
                }

                Text(
                    text = "New unit? Scan QR to set up your account.",
                    fontFamily = PlusJakartaSansFontFamily,
                    fontSize = 12.sp,
                    color = MaxxlionLightSub,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp)
                        .clickable { onScanAndConnect() }
                )
            }
        }
    }
}

@Composable
fun lightFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = MaxxlionLightCard,
    unfocusedContainerColor = MaxxlionLightCard,
    focusedBorderColor = MaxxlionFlame,
    unfocusedBorderColor = Color(0x17080D10),
    focusedTextColor = MaxxlionObsidian,
    unfocusedTextColor = MaxxlionObsidian,
    cursorColor = MaxxlionFlame
)
