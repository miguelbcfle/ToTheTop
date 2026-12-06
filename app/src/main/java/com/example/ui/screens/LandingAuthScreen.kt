package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.audio.AudioPlaybackState
import com.example.auth.GoogleAuthHelper
import com.example.domain.AudioSlotCatalog
import com.example.ui.components.AntiqueBrassButton
import com.example.ui.components.EngravedBrassTitle
import com.example.ui.components.HelterSkelterSlideHeroPoster
import com.example.ui.components.VintageAudioStatusBar
import com.example.ui.theme.AntiqueBrassDeep
import com.example.ui.theme.AntiqueBrassLight
import com.example.ui.theme.AntiqueBrassMid
import com.example.ui.theme.AntiqueParchment
import com.example.ui.theme.AntiqueSmokedPlate
import com.example.ui.theme.PlusJakartaSansFont

@Composable
fun LandingAuthScreen(
    isSignedIn: Boolean,
    audioState: AudioPlaybackState,
    onPlayStartIntro: (onFinished: () -> Unit) -> Unit,
    onStopAudio: () -> Unit,
    onProceedSignedIn: () -> Unit,
    onAuthSuccess: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var showAuthCard by remember { mutableStateOf(false) }
    var isSigningIn by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }

    val latestIsSignedIn by rememberUpdatedState(isSignedIn)
    val latestOnProceedSignedIn by rememberUpdatedState(onProceedSignedIn)
    val latestOnPlayStartIntro by rememberUpdatedState(onPlayStartIntro)
    val latestOnStopAudio by rememberUpdatedState(onStopAudio)

    // Attempt silent Google auto sign-in AND automatically play the 10-second Helter Skelter intro on the cover page!
    LaunchedEffect(Unit) {
        GoogleAuthHelper.attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = onAuthSuccess,
            onUnauthenticated = {},
            scope = scope
        )
        latestOnPlayStartIntro {}
    }

    // Ensure cover audio stops cleanly if user navigates away
    DisposableEffect(Unit) {
        onDispose {
            latestOnStopAudio()
        }
    }

    // If silent sign-in completes after user already tapped Ready to Play / Skip
    LaunchedEffect(isSignedIn, showAuthCard) {
        if (isSignedIn && showAuthCard) {
            onStopAudio()
            onProceedSignedIn()
        }
    }

    fun proceedFromCover() {
        onStopAudio()
        if (latestIsSignedIn) {
            latestOnProceedSignedIn()
        } else {
            showAuthCard = true
        }
    }

    val isPlayingIntro = audioState.activeSlotKey == AudioSlotCatalog.LANDING_INTRO_KEY &&
        (audioState.isPlaying || audioState.isLoading)

    Box(modifier = Modifier.fillMaxSize()) {
        // Animated nocturnal fairground Helter Skelter slide painting
        HelterSkelterSlideHeroPoster(
            isIntroPlaying = isPlayingIntro,
            modifier = Modifier.fillMaxSize()
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .widthIn(max = 560.dp)
                .align(Alignment.Center)
                .padding(horizontal = 22.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Clean Engraved antique brass title against the moving night sky
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp)
            ) {
                EngravedBrassTitle(
                    text = "THE TOP OF THE\nSLIDE",
                    fontSize = 36.sp,
                    lineHeight = 40.sp,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "Rank the entire Beatles catalog across five iconic eras",
                    fontFamily = PlusJakartaSansFont,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp,
                    lineHeight = 20.sp,
                    color = AntiqueParchment.copy(alpha = 0.94f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 8.dp)
                )
            }

            // Open showcase window for the animated painted Helter Skelter tower
            Spacer(modifier = Modifier.weight(1f))

            // Bottom Action Stack: Live 10s Audio Bar with Skip + Riveted Brass Ready to Play / Sign-In
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (authError != null) {
                    Surface(
                        color = Color(0xD82A1014),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, Color(0xFFE57373)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = authError!!,
                            color = Color(0xFFFFD0D0),
                            fontSize = 12.sp,
                            fontFamily = PlusJakartaSansFont,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }

                // Synchronized Cover Audio Bar: auto-plays 10s Helter Skelter with Skip option
                if (!showAuthCard) {
                    VintageAudioStatusBar(
                        label = if (isPlayingIntro) "Opening Track · 10s" else "Cover Theme Ready",
                        isPlaying = audioState.activeSlotKey == AudioSlotCatalog.LANDING_INTRO_KEY && audioState.isPlaying,
                        isLoading = audioState.activeSlotKey == AudioSlotCatalog.LANDING_INTRO_KEY && audioState.isLoading,
                        progress = audioState.progress,
                        onSkip = { proceedFromCover() },
                        skipText = "Skip",
                        onReplay = { onPlayStartIntro {} },
                        modifier = Modifier.testTag("landing_skip_button")
                    )

                    AntiqueBrassButton(
                        text = "Ready to Play",
                        icon = Icons.Default.PlayArrow,
                        onClick = { proceedFromCover() },
                        height = 60.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("landing_start_button")
                    )
                }

                AnimatedVisibility(
                    visible = showAuthCard && !isSignedIn,
                    enter = fadeIn() + slideInVertically { it / 2 }
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = AntiqueSmokedPlate,
                        border = BorderStroke(
                            1.8.dp,
                            Brush.linearGradient(listOf(AntiqueBrassLight, AntiqueBrassDeep, AntiqueBrassMid))
                        ),
                        shadowElevation = 8.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp)
                        ) {
                            Text(
                                text = "Sign in with Google to save your Beatles rankings, 22 brass badges & Nowhere Land Vault",
                                fontFamily = PlusJakartaSansFont,
                                fontSize = 13.sp,
                                color = AntiqueParchment,
                                textAlign = TextAlign.Center
                            )
                            if (isSigningIn) {
                                CircularProgressIndicator(
                                    modifier = Modifier
                                        .padding(vertical = 12.dp)
                                        .size(28.dp),
                                    color = AntiqueBrassLight,
                                    strokeWidth = 3.dp
                                )
                            } else {
                                AntiqueBrassButton(
                                    text = "Sign in with Google",
                                    icon = Icons.Default.AccountCircle,
                                    onClick = {
                                        isSigningIn = true
                                        authError = null
                                        GoogleAuthHelper.onGoogleSignInClicked(
                                            context = context,
                                            credentialManager = credentialManager,
                                            onAuthSuccess = {
                                                isSigningIn = false
                                                onAuthSuccess()
                                                onProceedSignedIn()
                                            },
                                            onAuthError = { msg ->
                                                isSigningIn = false
                                                authError = msg
                                            },
                                            scope = scope,
                                            onAuthCancelled = {
                                                isSigningIn = false
                                            }
                                        )
                                    },
                                    height = 56.dp,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("google_sign_in_button")
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
