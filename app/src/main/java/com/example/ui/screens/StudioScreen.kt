package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.components.AiVideoWebViewerCard
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.CyberBlue
import com.example.ui.theme.MidnightSurface
import com.example.ui.theme.NexaBrandGradient
import com.example.ui.theme.NexaPurple
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SurfaceElevated
import kotlinx.coroutines.launch

@Composable
fun StudioScreen(
    promptText: String,
    activeWebPrompt: String,
    isWebViewerOpen: Boolean,
    isWaitingLabelVisible: Boolean,
    launchRequestId: Int,
    onPromptChange: (String) -> Unit,
    onVideoBanaoClick: () -> Unit,
    onWebLoaded: () -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val mobileScrollState = rememberScrollState()

    val handleVideoBanao: () -> Unit = {
        onVideoBanaoClick()
        scope.launch {
            mobileScrollState.animateScrollTo(mobileScrollState.maxValue)
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianVoid)
            .navigationBarsPadding()
    ) {
        val isWideLayout = maxWidth >= 840.dp

        if (isWideLayout) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Column(
                    modifier = Modifier
                        .weight(0.4f)
                        .verticalScroll(rememberScrollState())
                ) {
                    PromptCard(
                        promptText = promptText,
                        isWebViewerOpen = isWebViewerOpen,
                        isWaitingLabelVisible = isWaitingLabelVisible,
                        onPromptChange = onPromptChange,
                        onVideoBanaoClick = handleVideoBanao
                    )
                }
                Column(
                    modifier = Modifier
                        .weight(0.6f)
                        .verticalScroll(rememberScrollState())
                ) {
                    AiVideoWebViewerCard(
                        activePrompt = activeWebPrompt.ifBlank { promptText },
                        isWebViewerOpen = isWebViewerOpen,
                        isWaitingLabelVisible = isWaitingLabelVisible,
                        launchRequestId = launchRequestId,
                        onWebLoaded = onWebLoaded,
                        onNotify = onNotify
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(mobileScrollState)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                PromptCard(
                    promptText = promptText,
                    isWebViewerOpen = isWebViewerOpen,
                    isWaitingLabelVisible = isWaitingLabelVisible,
                    onPromptChange = onPromptChange,
                    onVideoBanaoClick = handleVideoBanao
                )

                AiVideoWebViewerCard(
                    activePrompt = activeWebPrompt.ifBlank { promptText },
                    isWebViewerOpen = isWebViewerOpen,
                    isWaitingLabelVisible = isWaitingLabelVisible,
                    launchRequestId = launchRequestId,
                    onWebLoaded = onWebLoaded,
                    onNotify = onNotify
                )
            }
        }
    }
}

@Composable
private fun PromptCard(
    promptText: String,
    isWebViewerOpen: Boolean,
    isWaitingLabelVisible: Boolean,
    onPromptChange: (String) -> Unit,
    onVideoBanaoClick: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MidnightSurface),
        border = BorderStroke(1.dp, BorderSubtle)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            OutlinedTextField(
                value = promptText,
                onValueChange = onPromptChange,
                label = { Text("Enter Video Prompt") },
                placeholder = { Text("Girl dancing TikTok style") },
                minLines = 3,
                maxLines = 5,
                trailingIcon = {
                    if (promptText.isNotEmpty()) {
                        IconButton(onClick = { onPromptChange("") }) {
                            Icon(Icons.Default.Clear, contentDescription = "Clear prompt")
                        }
                    }
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = NexaPurple,
                    unfocusedBorderColor = BorderSubtle,
                    focusedContainerColor = SurfaceElevated,
                    unfocusedContainerColor = SurfaceElevated
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("prompt_input")
            )

            Button(
                onClick = onVideoBanaoClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("video_banao_button"),
                shape = RoundedCornerShape(16.dp),
                contentPadding = PaddingValues(0.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(NexaBrandGradient, RoundedCornerShape(16.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = Color.White)
                        Text(
                            text = "Video Banao",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                    }
                }
            }

            if (isWebViewerOpen || isWaitingLabelVisible) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = NexaPurple.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, NexaPurple.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_wait_status_label")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (isWaitingLabelVisible) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                color = CyberBlue,
                                strokeWidth = 2.dp
                            )
                        }
                        Text(
                            text = "Video ban rahi hai, please wait...",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = Color.White
                        )
                    }
                }
            }
        }
    }
}
