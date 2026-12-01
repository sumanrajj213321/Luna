package com.example.ui.screens

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.credentials.CredentialManager
import kotlinx.coroutines.delay
import com.example.data.firebase.AuthHelper

private val RoyalBg = Color(0xFF0B0518)
private val RoyalPurple = Color(0xFF7C3AED)
private val RoyalPink = Color(0xFFD946EF)
private val RoyalRose = Color(0xFFF472B6)
private val RoyalGold = Color(0xFFFBBF24)

@Composable
fun AuthScreen(onAuthSuccess: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    var isLoading by remember { mutableStateOf(false) }
    var loadingProvider by remember { mutableStateOf<String?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var showProvidersDialog by remember { mutableStateOf(false) }
    var showEmailAuthDialog by remember { mutableStateOf(false) }
    var isEmailSignUp by remember { mutableStateOf(false) }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var confirmPasswordVisible by remember { mutableStateOf(false) }
    var emailAuthMessage by remember { mutableStateOf<String?>(null) }
    var signupOtpSent by remember { mutableStateOf(false) }
    var resendCountdown by remember { mutableIntStateOf(0) }
    var signupOtp by remember { mutableStateOf("") }

    LaunchedEffect(resendCountdown) {
        if (resendCountdown > 0) {
            delay(1_000)
            resendCountdown -= 1
        }
    }
    var emailAuthLoading by remember { mutableStateOf(false) }

    // Do not silently auto-select a previously authorized Google account.
    // Let the user explicitly choose the old Google account from the sign-in button.

    val transition = rememberInfiniteTransition(label = "yuna_auth_motion")
    val orbitRotation by transition.animateFloat(0f, 360f,
        animationSpec = infiniteRepeatable(tween(38000), RepeatMode.Restart), label = "orbit_rotation")
    val emblemFloat by transition.animateFloat(0f, 8f,
        animationSpec = infiniteRepeatable(tween(2200), RepeatMode.Reverse), label = "emblem_float")
    val glowAlpha by transition.animateFloat(.35f, .75f,
        animationSpec = infiniteRepeatable(tween(2600), RepeatMode.Reverse), label = "glow_alpha")

    BoxWithConstraints(
        modifier = Modifier.fillMaxSize().background(
            Brush.verticalGradient(listOf(Color(0xFF201039), RoyalBg, Color(0xFF05020C)))
        ).safeDrawingPadding()
    ) {
        val compact = maxHeight < 720.dp
        Column(Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier.fillMaxWidth().height(if (compact) 390.dp else 430.dp)
                    .background(Brush.radialGradient(listOf(Color(0xFF54216F), Color(0xFF210B3C), RoyalBg), radius = 850f)),
                contentAlignment = Alignment.Center
            ) {
                Box(Modifier.align(Alignment.TopStart).offset(x = (-70).dp, y = 30.dp).size(230.dp)
                    .background(RoyalPink.copy(alpha = .13f), CircleShape).blur(65.dp))
                Box(Modifier.align(Alignment.TopEnd).offset(x = 80.dp, y = 90.dp).size(220.dp)
                    .background(Color(0xFF22D3EE).copy(alpha = .12f), CircleShape).blur(70.dp))
                Column(Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.SpaceBetween) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically) {
                        Surface(color = Color.White.copy(alpha = .08f), shape = CircleShape,
                            border = BorderStroke(1.dp, Color.White.copy(alpha = .12f))) {
                            Row(Modifier.padding(horizontal = 14.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Box(Modifier.size(8.dp).background(Color(0xFF34D399), CircleShape))
                                Text("Live Voice Party", color = Color(0xFFF3E8FF), style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold)
                            }
                        }
                        Text("YUNA", color = RoyalGold, style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                    }
                    Spacer(Modifier.height(12.dp))
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        androidx.compose.foundation.Canvas(Modifier.size(310.dp)) {
                            drawCircle(RoyalPink.copy(alpha = .24f), radius = size.minDimension * .48f,
                                style = Stroke(width = 1.dp.toPx(), pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(5f, 7f))))
                            drawCircle(RoyalGold.copy(alpha = .30f), radius = size.minDimension * .30f, style = Stroke(width = 1.2.dp.toPx()))
                            drawCircle(RoyalRose.copy(alpha = glowAlpha), radius = size.minDimension * .39f, style = Stroke(width = 1.dp.toPx()))
                        }
                        Box(Modifier.size(310.dp).graphicsLayer { rotationZ = orbitRotation }) {
                            val seats = listOf("🎙", "🎸", "🦋", "🎤", "🎧", "👑", "🎶", "＋")
                            seats.forEachIndexed { index, seatIcon ->
                                val angle = Math.toRadians(index * 45.0 - 90.0)
                                val radius = 137
                                val x = (kotlin.math.cos(angle) * radius).dp
                                val y = (kotlin.math.sin(angle) * radius).dp
                                Box(Modifier.offset(x = x, y = y).size(40.dp).align(Alignment.Center).clip(CircleShape)
                                    .background(Color(0xFF1C0B38))
                                    .border(1.dp, if (index % 2 == 0) RoyalRose.copy(alpha = .8f) else RoyalGold.copy(alpha = .55f), CircleShape),
                                    contentAlignment = Alignment.Center) {
                                    Text(seatIcon, color = RoyalGold, style = MaterialTheme.typography.titleMedium)
                                }
                            }
                        }
                        Column(Modifier.offset(y = (-emblemFloat).dp).size(190.dp).clip(CircleShape)
                            .background(Brush.radialGradient(listOf(Color(0xFF702A91), Color(0xFF260B43), Color(0xFF170625))))
                            .border(1.5.dp, RoyalPink.copy(alpha = .65f), CircleShape),
                            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                            Text("♛", color = RoyalGold, style = MaterialTheme.typography.displayMedium)
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                                Icon(Icons.Filled.GraphicEq, null, tint = RoyalRose, modifier = Modifier.size(24.dp))
                                Text("Yuna", color = Color(0xFFFFE7F4), style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Light)
                                Icon(Icons.Filled.GraphicEq, null, tint = RoyalRose, modifier = Modifier.size(24.dp))
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                                repeat(5) { i -> Box(Modifier.width(3.dp).height((8 + (i % 3) * 5).dp)
                                    .background(if (i % 2 == 0) RoyalGold else RoyalPink, CircleShape)) }
                                Icon(Icons.Filled.Mic, null, tint = Color(0xFFF5D0FE), modifier = Modifier.size(23.dp))
                                repeat(5) { i -> Box(Modifier.width(3.dp).height((8 + ((4-i) % 3) * 5).dp)
                                    .background(if (i % 2 == 0) RoyalPink else RoyalGold, CircleShape)) }
                            }
                        }
                    }
                    Text("9 SEATS • ONE ROYAL STAGE", color = Color(0xFFFDE68A), style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold, letterSpacing = 1.4.sp,
                        modifier = Modifier.offset(y = 12.dp))
                }
            }

            Column(Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(topStart = 34.dp, topEnd = 34.dp))
                .background(Brush.verticalGradient(listOf(Color(0xF21C0C38), Color(0xF70D051D))))
                .border(BorderStroke(1.dp, RoyalGold.copy(alpha = .32f)), RoundedCornerShape(topStart = 34.dp, topEnd = 34.dp))
                .padding(start = 24.dp, end = 24.dp, top = 10.dp, bottom = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(Modifier.width(40.dp).height(4.dp).clip(CircleShape).background(Color.White.copy(alpha = .22f)))
                Text("Welcome to Yuna", color = Color.White, style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center)
                Text("LIVE VOICE ROOMS • REAL CONNECTIONS", color = RoyalGold, style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center, letterSpacing = 1.sp)
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    val featureCards = listOf(
                        Triple(Icons.Filled.Mic, "Explore", "Voice Rooms"),
                        Triple(Icons.Filled.CardGiftcard, "Send Royal", "Gifts"),
                        Triple(Icons.Filled.WorkspacePremium, "Earn VIP", "Status")
                    )
                    featureCards.forEachIndexed { index, (symbol, title, subtitle) ->
                        Surface(
                            modifier = Modifier.weight(1f).height(104.dp),
                            shape = RoundedCornerShape(18.dp),
                            color = Color(0xFFB78BE8).copy(alpha = .13f),
                            border = BorderStroke(1.dp, RoyalRose.copy(alpha = .48f)),
                            shadowElevation = 10.dp
                        ) {
                            Column(
                                modifier = Modifier.fillMaxSize().padding(horizontal = 4.dp, vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = symbol,
                                    contentDescription = title,
                                    tint = if (index == 1) RoyalGold else RoyalRose,
                                    modifier = Modifier.size(34.dp).shadow(8.dp, CircleShape)
                                )
                                Spacer(Modifier.height(7.dp))
                                Text(title, color = Color(0xFFFDE68A), fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center, maxLines = 1)
                                Text(subtitle, color = Color.White, fontSize = 12.sp,
                                    textAlign = TextAlign.Center, maxLines = 1)
                            }
                        }
                    }
                }
                errorMessage?.let { msg ->
                    Surface(shape = RoundedCornerShape(14.dp), color = Color(0xFF881337).copy(alpha = .42f),
                        border = BorderStroke(1.dp, Color(0xFFFDA4AF).copy(alpha = .55f)), modifier = Modifier.fillMaxWidth()) {
                        Text(msg, color = Color(0xFFFFD1DC), style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(12.dp), textAlign = TextAlign.Center)
                    }
                }
                Button(onClick = {
                    errorMessage = null
                    isLoading = true
                    loadingProvider = "facebook"
                    val activity = context as? androidx.activity.ComponentActivity
                    if (activity == null) {
                        isLoading = false
                        loadingProvider = null
                        errorMessage = "Facebook sign-in requires an active screen."
                    } else {
                        com.example.data.firebase.FacebookAuthHelper.signIn(
                            activity = activity,
                            onSuccess = { isLoading = false; loadingProvider = null; onAuthSuccess() },
                            onError = { message -> isLoading = false; loadingProvider = null; errorMessage = message }
                        )
                    }
                }, enabled = !isLoading, shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1877F2), contentColor = Color.White),
                    modifier = Modifier.fillMaxWidth().height(54.dp).testTag("facebook_sign_in_button")) {
                    if (isLoading && loadingProvider == "facebook") CircularProgressIndicator(Modifier.size(22.dp), color = Color.White, strokeWidth = 2.dp)
                    else {
                        Text("f", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 25.sp)
                        Spacer(Modifier.width(12.dp))
                        Text("Continue with Facebook", fontWeight = FontWeight.Bold)
                    }
                }
                Button(onClick = {
                    errorMessage = null
                    isLoading = true
                    loadingProvider = "google"
                    AuthHelper.onGoogleSignInClicked(context = context, credentialManager = credentialManager, scope = scope,
                        onAuthSuccess = { isLoading = false; loadingProvider = null; onAuthSuccess() },
                        onAuthError = { msg -> isLoading = false; loadingProvider = null; errorMessage = msg },
                        onAuthCancelled = { details -> isLoading = false; loadingProvider = null; errorMessage = "Google sign-in cancelled: $details" })
                }, enabled = !isLoading, shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFF8FC), contentColor = Color(0xFF16072B)),
                    border = BorderStroke(1.5.dp, RoyalGold),
                    modifier = Modifier.fillMaxWidth().height(58.dp).shadow(16.dp, CircleShape, ambientColor = RoyalPink.copy(alpha = .55f))
                        .testTag("google_sign_in_button")) {
                    if (isLoading && loadingProvider == "google") CircularProgressIndicator(Modifier.size(22.dp), color = RoyalPurple, strokeWidth = 2.dp)
                    else {
                        Text("G", color = Color(0xFF4285F4), fontWeight = FontWeight.ExtraBold, style = MaterialTheme.typography.headlineSmall)
                        Spacer(Modifier.width(12.dp))
                        Text("Continue with Google", fontWeight = FontWeight.ExtraBold, style = MaterialTheme.typography.titleLarge)
                    }
                }
                OutlinedButton(onClick = { showEmailAuthDialog = true }, shape = CircleShape,
                    border = BorderStroke(1.dp, RoyalRose.copy(alpha = .42f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                    modifier = Modifier.fillMaxWidth().height(54.dp).testTag("other_auth_info_button")) {
                    Icon(Icons.Filled.Email, null, tint = RoyalGold)
                    Spacer(Modifier.width(10.dp))
                    Text("Continue with Email", fontWeight = FontWeight.SemiBold)
                }
                Spacer(Modifier.weight(1f))
                Text("18+ COMMUNITY • SAFE & VERIFIED", color = Color(0xFFB9A3CC),
                    style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center)
            }
        }
    }


    if (showEmailAuthDialog) {
        Dialog(
            onDismissRequest = { if (!emailAuthLoading) showEmailAuthDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth(.92f),
                shape = RoundedCornerShape(34.dp),
                color = Color(0xFF10071F),
                border = BorderStroke(1.5.dp, Brush.linearGradient(listOf(RoyalPink, Color(0xFF4B236E), RoyalGold))),
                shadowElevation = 24.dp
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(13.dp)
                ) {
                    Box(Modifier.fillMaxWidth()) {
                        Text(
                            if (isEmailSignUp) "Create Account" else "Welcome to Yuna",
                            color = Color.White, style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp)
                        )
                        Text("×", color = RoyalRose, fontSize = 30.sp,
                            modifier = Modifier.align(Alignment.CenterEnd).clickable(enabled = !emailAuthLoading) {
                                showEmailAuthDialog = false
                            })
                    }
                    Text(
                        if (isEmailSignUp) "Sign up with your email and verify using a 6-digit code." else "Sign in to continue to Yuna.",
                        color = Color(0xFFBFB1CF), textAlign = TextAlign.Center
                    )

                    @Composable
                    fun authField(
                        value: String, onValue: (String) -> Unit, label: String,
                        passwordField: Boolean = false, visible: Boolean = false, onToggle: () -> Unit = {}
                    ) {
                        OutlinedTextField(
                            value = value, onValueChange = onValue, modifier = Modifier.fillMaxWidth(),
                            enabled = !emailAuthLoading, singleLine = true,
                            label = { Text(label) },
                            visualTransformation = if (passwordField && !visible) PasswordVisualTransformation() else VisualTransformation.None,
                            trailingIcon = if (passwordField) ({
                                Text(if (visible) "Hide" else "Show", color = RoyalRose,
                                    modifier = Modifier.clickable { onToggle() }.padding(8.dp))
                            }) else null,
                            shape = CircleShape,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color.White, unfocusedTextColor = Color.White,
                                focusedBorderColor = RoyalRose, unfocusedBorderColor = Color(0xFF40314F),
                                focusedLabelColor = RoyalRose, unfocusedLabelColor = Color(0xFFB8A8C8),
                                cursorColor = RoyalPink
                            )
                        )
                    }

                    authField(email, { email = it.trim() }, "Email address")
                    authField(password, { password = it }, "Password", true, passwordVisible) {
                        passwordVisible = !passwordVisible
                    }
                    if (isEmailSignUp) {
                        authField(confirmPassword, { confirmPassword = it }, "Confirm Password", true, confirmPasswordVisible) {
                            confirmPasswordVisible = !confirmPasswordVisible
                        }
                    } else {
                        Text(
                            "Forgot Password?",
                            color = RoyalRose, textAlign = TextAlign.End,
                            modifier = Modifier.fillMaxWidth().clickable(enabled = !emailAuthLoading && email.contains("@")) {
                                emailAuthLoading = true
                                AuthHelper.sendPasswordResetEmail(email, scope,
                                    onSuccess = { emailAuthLoading = false; emailAuthMessage = "Password reset link sent to your email." },
                                    onError = { msg -> emailAuthLoading = false; emailAuthMessage = msg })
                            }.padding(end = 8.dp)
                        )
                    }

                    emailAuthMessage?.let {
                        Text(it, color = Color(0xFFFDE68A), textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.bodySmall)
                    }
                    if (isEmailSignUp && signupOtpSent) {
                        authField(signupOtp, { signupOtp = it.filter(Char::isDigit).take(6) }, "6-digit email code")
                        Text("The code expires in 10 minutes. You can request another code after 60 seconds.",
                            color = Color(0xFFBFB1CF), style = MaterialTheme.typography.bodySmall,
                            textAlign = TextAlign.Center)
                        TextButton(
                            enabled = !emailAuthLoading && resendCountdown == 0,
                            onClick = {
                                emailAuthLoading = true
                                AuthHelper.sendSignupOtp(email, scope,
                                    onSuccess = { msg -> emailAuthLoading = false; emailAuthMessage = msg; resendCountdown = 60 },
                                    onError = { msg -> emailAuthLoading = false; errorMessage = msg })
                            }
                        ) { Text(if (resendCountdown > 0) "Resend code in ${resendCountdown}s" else "Resend code", color = if (resendCountdown > 0) Color(0xFFBFB1CF) else RoyalRose) }
                    }
                    errorMessage?.let {
                        Text(it, color = Color(0xFFFFA8B5), textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.bodySmall)
                    }
                    Button(
                        onClick = {
                            errorMessage = null
                            emailAuthMessage = null
                            emailAuthLoading = true
                            if (isEmailSignUp && !signupOtpSent) {
                                if (password.length < 8) {
                                    emailAuthLoading = false
                                    errorMessage = "Password must be at least 8 characters."
                                } else {
                                    AuthHelper.sendSignupOtp(email, scope,
                                        onSuccess = { message ->
                                            emailAuthLoading = false
                                            emailAuthMessage = message
                                            signupOtpSent = true
                                            resendCountdown = 60
                                        },
                                        onError = { msg -> emailAuthLoading = false; errorMessage = msg })
                                }
                            } else if (isEmailSignUp) {
                                if (signupOtp.length != 6) {
                                    emailAuthLoading = false
                                    errorMessage = "Enter the 6-digit code sent to your email."
                                } else {
                                    AuthHelper.verifyOtpAndCreateAccount(email, password, signupOtp, scope,
                                        onSuccess = {
                                            emailAuthLoading = false
                                            showEmailAuthDialog = false
                                            password = ""
                                            signupOtp = ""
                                            signupOtpSent = false
                                            onAuthSuccess()
                                        },
                                        onError = { msg -> emailAuthLoading = false; errorMessage = msg })
                                }
                            } else {
                                AuthHelper.signInWithEmail(email, password, scope,
                                    onSuccess = {
                                        emailAuthLoading = false
                                        showEmailAuthDialog = false
                                        password = ""
                                        onAuthSuccess()
                                    },
                                    onError = { msg -> emailAuthLoading = false; errorMessage = msg })
                            }
                        },
                        enabled = !emailAuthLoading && email.contains("@") && password.length >= (if (isEmailSignUp) 8 else 6) &&
                            (!isEmailSignUp || (confirmPassword == password && (!signupOtpSent || signupOtp.length == 6))),
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalPurple),
                        modifier = Modifier.fillMaxWidth().height(56.dp)
                            .background(Brush.horizontalGradient(listOf(RoyalPurple, Color(0xFFB21C83))), CircleShape)
                    ) {
                        if (emailAuthLoading) CircularProgressIndicator(Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                        else Text(if (!isEmailSignUp) "SIGN IN" else if (signupOtpSent) "VERIFY CODE" else "SEND OTP", color = Color.White,
                            fontWeight = FontWeight.Bold, letterSpacing = .5.sp)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(if (isEmailSignUp) "Already have an account? " else "New to Yuna? ",
                            color = Color(0xFFBFB1CF))
                        Text(if (isEmailSignUp) "Sign in" else "Create account",
                            color = RoyalRose, fontWeight = FontWeight.Bold,
                            modifier = Modifier.clickable(enabled = !emailAuthLoading) {
                                isEmailSignUp = !isEmailSignUp
                                signupOtpSent = false
                                resendCountdown = 0
                                signupOtp = ""
                                emailAuthMessage = null
                                errorMessage = null
                            })
                    }
                }
            }
        }
    }
}
