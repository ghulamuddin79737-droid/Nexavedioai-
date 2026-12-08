package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.example.ui.components.NexaBrandHeader
import com.example.ui.components.SplashScreenOverlay
import com.example.ui.screens.StudioScreen
import com.example.ui.theme.NexaVideoTheme
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SurfaceElevated
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            NexaVideoTheme {
                AppContent()
            }
        }
    }
}

@Composable
fun AppContent() {
    var showSplash by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        delay(850L)
        showSplash = false
    }

    Crossfade(
        targetState = showSplash,
        animationSpec = tween(durationMillis = 320),
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid),
        label = "startupCrossfade"
    ) { isSplashVisible ->
        if (isSplashVisible) {
            SplashScreenOverlay()
        } else {
            NexaVedioAiHome()
        }
    }
}

@Composable
private fun NexaVedioAiHome() {
    var promptText by remember { mutableStateOf("") }
    var activeWebPrompt by remember { mutableStateOf("") }
    var isWebViewerOpen by remember { mutableStateOf(false) }
    var isWaitingLabelVisible by remember { mutableStateOf(false) }
    var launchRequestId by remember { mutableIntStateOf(0) }
    var snackbarMessage by remember { mutableStateOf<String?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(snackbarMessage) {
        val msg = snackbarMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            snackbarMessage = null
        }
    }

    Scaffold(
        containerColor = ObsidianVoid,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = SurfaceElevated,
                    contentColor = Color.White
                )
            }
        },
        topBar = {
            NexaBrandHeader()
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(ObsidianVoid)
        ) {
            StudioScreen(
                promptText = promptText,
                activeWebPrompt = activeWebPrompt,
                isWebViewerOpen = isWebViewerOpen,
                isWaitingLabelVisible = isWaitingLabelVisible,
                launchRequestId = launchRequestId,
                onPromptChange = { promptText = it.take(2400) },
                onVideoBanaoClick = {
                    val effective = promptText.trim().ifBlank { "Girl dancing TikTok style" }
                    promptText = effective
                    activeWebPrompt = effective
                    isWebViewerOpen = true
                    isWaitingLabelVisible = true
                    launchRequestId++
                },
                onWebLoaded = {
                    isWaitingLabelVisible = false
                },
                onNotify = { msg ->
                    snackbarMessage = msg
                }
            )
        }
    }
}
