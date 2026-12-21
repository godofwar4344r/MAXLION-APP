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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.draw.clip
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
import com.shreemadhav.maxxlion.ui.theme.MaxxlionLightCard
import com.shreemadhav.maxxlion.ui.theme.MaxxlionLightMuted
import com.shreemadhav.maxxlion.ui.theme.MaxxlionLightSub
import com.shreemadhav.maxxlion.ui.theme.MaxxlionObsidian
import com.shreemadhav.maxxlion.ui.theme.PlusJakartaSansFontFamily
import com.shreemadhav.maxxlion.ui.theme.SpaceGroteskFontFamily

/**
 * Page 1 — Unified Login & Sign Up (OTP deferred as requested).
 * Connects directly to the live Cloudflare Worker + D1 backend.
 */
@Composable
fun LoginScreen(
    isBusy: Boolean,
    errorMessage: String?,
    onSignIn: (identifier: String, password: String) -> Unit,
    onSignUp: (phone: String, email: String, password: String) -> Unit,
    onClearError: () -> Unit
) {
    var isSignUpMode by rememberSaveable { mutableStateOf(false) }

    // Login state
    var loginId by rememberSaveable { mutableStateOf("") }
    var loginPassword by rememberSaveable { mutableStateOf("") }
    var loginPassVisible by rememberSaveable { mutableStateOf(false) }

    // Sign Up state
    var phone by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var signUpPassword by rememberSaveable { mutableStateOf("") }
    var confirmPassword by rememberSaveable { mutableStateOf("") }
    var signUpPassVisible by rememberSaveable { mutableStateOf(false) }
    var localError by rememberSaveable { mutableStateOf<String?>(null) }

    val activeError = localError ?: errorMessage

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaxxlionObsidian)
            .statusBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Dark Obsidian Welcome Hero (exact official lion badge + wordmark)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(top = 34.dp, bottom = 28.dp)
        ) {
            MaxxlionBrandLockup(large = true)

            Spacer(Modifier.height(30.dp))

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
                    text = "MAXXLION APP",
                    fontFamily = PlusJakartaSansFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.5.sp,
                    letterSpacing = 1.8.sp,
                    color = Color.White.copy(alpha = 0.58f)
                )
            }

            Spacer(Modifier.height(10.dp))

            Text(
                text = "Welcome to\nMAXXLION",
                fontFamily = SpaceGroteskFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 34.sp,
                lineHeight = 37.sp,
                letterSpacing = (-1.0).sp,
                color = Color(0xFFFCFDFF)
            )

            Spacer(Modifier.height(8.dp))

            Text(
                text = "Shree Madhav Power Solution Pvt. Ltd.",
                fontFamily = PlusJakartaSansFontFamily,
                fontWeight = FontWeight.Normal,
                fontSize = 13.5.sp,
                color = Color.White.copy(alpha = 0.62f)
            )
        }

        // Rising Pure White Curtain Sheet with Sign In / Sign Up switch
        MaxxlionCurtainSheet(modifier = Modifier.navigationBarsPadding()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .padding(top = 26.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Segmented Sign In / Sign Up Pill
                Surface(
                    shape = CircleShape,
                    color = MaxxlionLightCard,
                    border = BorderStroke(1.dp, Color(0x14080D10)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(modifier = Modifier.padding(4.dp)) {
                        listOf(false to "Sign In", true to "Sign Up").forEach { (tabIsSignUp, label) ->
                            val selected = isSignUpMode == tabIsSignUp
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(42.dp)
                                    .clip(CircleShape)
                                    .background(if (selected) MaxxlionObsidian else Color.Transparent)
                                    .clickable(enabled = !isBusy) {
                                        isSignUpMode = tabIsSignUp
                                        localError = null
                                        onClearError()
                                    }
                            ) {
                                Text(
                                    text = label,
                                    fontFamily = PlusJakartaSansFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.5.sp,
                                    color = if (selected) Color.White else MaxxlionLightMuted
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(2.dp))

                if (!isSignUpMode) {
                    Column {
                        Text(
                            text = "Sign in",
                            fontFamily = SpaceGroteskFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 24.sp,
                            letterSpacing = (-0.5).sp,
                            color = MaxxlionObsidian
                        )
                        Text(
                            text = "Use your mobile number or email and password.",
                            fontFamily = PlusJakartaSansFontFamily,
                            fontSize = 12.8.sp,
                            color = MaxxlionLightMuted
                        )
                    }

                    OutlinedTextField(
                        value = loginId,
                        onValueChange = {
                            loginId = it
                            localError = null
                            onClearError()
                        },
                        placeholder = { Text("Phone number or email", color = MaxxlionLightSub, fontSize = 13.5.sp) },
                        leadingIcon = { Icon(MaxxlionIcons.Person, null, tint = MaxxlionLightSub, modifier = Modifier.size(18.dp)) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = lightFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = loginPassword,
                        onValueChange = {
                            loginPassword = it
                            localError = null
                            onClearError()
                        },
                        placeholder = { Text("Password", color = MaxxlionLightSub, fontSize = 13.5.sp) },
                        leadingIcon = { Icon(MaxxlionIcons.Lock, null, tint = MaxxlionLightSub, modifier = Modifier.size(18.dp)) },
                        trailingIcon = {
                            IconButton(onClick = { loginPassVisible = !loginPassVisible }) {
                                Icon(
                                    MaxxlionIcons.Eye,
                                    contentDescription = "Toggle password",
                                    tint = if (loginPassVisible) MaxxlionFlame else MaxxlionLightSub,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        },
                        visualTransformation = if (loginPassVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = lightFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (activeError != null) {
                        Text(activeError, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = MaxxlionFlame)
                    }

                    Button(
                        onClick = {
                            if (loginId.isBlank() || loginPassword.isEmpty()) {
                                localError = "Enter your phone/email and password."
                            } else {
                                onSignIn(loginId.trim(), loginPassword)
                            }
                        },
                        enabled = !isBusy,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = MaxxlionFlame, contentColor = Color(0xFFFDFCFC)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                    ) {
                        if (isBusy) {
                            CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                        } else {
                            Text("Sign In", fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                            Spacer(Modifier.width(8.dp))
                            Icon(MaxxlionIcons.ArrowRight, null, modifier = Modifier.size(18.dp))
                        }
                    }

                    Text(
                        text = "New to MAXXLION? Switch to Sign Up above.",
                        fontSize = 12.sp,
                        color = MaxxlionLightSub,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp)
                            .clickable {
                                isSignUpMode = true
                                localError = null
                                onClearError()
                            }
                    )
                } else {
                    Column {
                        Text(
                            text = "Create account",
                            fontFamily = SpaceGroteskFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 24.sp,
                            letterSpacing = (-0.5).sp,
                            color = MaxxlionObsidian
                        )
                        Text(
                            text = "Saved directly to MAXXLION Cloud. Connect your unit next.",
                            fontFamily = PlusJakartaSansFontFamily,
                            fontSize = 12.8.sp,
                            color = MaxxlionLightMuted
                        )
                    }

                    OutlinedTextField(
                        value = phone,
                        onValueChange = {
                            phone = it
                            localError = null
                            onClearError()
                        },
                        placeholder = { Text("Mobile number (+91)", color = MaxxlionLightSub, fontSize = 13.5.sp) },
                        leadingIcon = { Icon(MaxxlionIcons.Phone, null, tint = MaxxlionLightSub, modifier = Modifier.size(18.dp)) },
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
                            localError = null
                            onClearError()
                        },
                        placeholder = { Text("Email address", color = MaxxlionLightSub, fontSize = 13.5.sp) },
                        leadingIcon = { Icon(MaxxlionIcons.Mail, null, tint = MaxxlionLightSub, modifier = Modifier.size(18.dp)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = lightFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = signUpPassword,
                        onValueChange = {
                            signUpPassword = it
                            localError = null
                            onClearError()
                        },
                        placeholder = { Text("Create password (6+ chars)", color = MaxxlionLightSub, fontSize = 13.5.sp) },
                        leadingIcon = { Icon(MaxxlionIcons.Lock, null, tint = MaxxlionLightSub, modifier = Modifier.size(18.dp)) },
                        trailingIcon = {
                            IconButton(onClick = { signUpPassVisible = !signUpPassVisible }) {
                                Icon(
                                    MaxxlionIcons.Eye,
                                    contentDescription = "Toggle password",
                                    tint = if (signUpPassVisible) MaxxlionFlame else MaxxlionLightSub,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        },
                        visualTransformation = if (signUpPassVisible) VisualTransformation.None else PasswordVisualTransformation(),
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
                            localError = null
                            onClearError()
                        },
                        placeholder = { Text("Confirm password", color = MaxxlionLightSub, fontSize = 13.5.sp) },
                        leadingIcon = { Icon(MaxxlionIcons.Lock, null, tint = MaxxlionLightSub, modifier = Modifier.size(18.dp)) },
                        visualTransformation = if (signUpPassVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = lightFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (activeError != null) {
                        Text(activeError, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = MaxxlionFlame)
                    }

                    Button(
                        onClick = {
                            val cleanPhone = phone.trim()
                            val cleanEmail = email.trim()
                            when {
                                cleanPhone.filter { it.isDigit() }.length < 10 ->
                                    localError = "Enter a valid 10-digit mobile number."
                                !cleanEmail.contains("@") || !cleanEmail.contains(".") ->
                                    localError = "Enter a valid email address."
                                signUpPassword.length < 6 ->
                                    localError = "Password must be at least 6 characters."
                                signUpPassword != confirmPassword ->
                                    localError = "Passwords do not match."
                                else -> onSignUp(cleanPhone, cleanEmail, signUpPassword)
                            }
                        },
                        enabled = !isBusy,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = MaxxlionFlame, contentColor = Color(0xFFFDFCFC)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                    ) {
                        if (isBusy) {
                            CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                        } else {
                            Text("Create Account", fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                            Spacer(Modifier.width(8.dp))
                            Icon(MaxxlionIcons.ArrowRight, null, modifier = Modifier.size(18.dp))
                        }
                    }
                }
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
