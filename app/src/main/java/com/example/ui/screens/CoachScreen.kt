package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.ChatRole
import com.example.data.local.CoachMessageEntity
import com.example.data.local.UserProfileEntity
import com.example.ui.components.FgCard
import com.example.ui.components.FgEyebrow
import com.example.ui.theme.FloorGainTokens
import com.example.ui.viewmodel.CoachUiState
import com.example.ui.viewmodel.DailyMacroSummary

private val QUICK_PROMPTS = listOf(
    "Analyze today's macros & micros",
    "How is my weight pace looking?",
    "Suggest a calorie-dense swap",
    "Give me form tips for Reverse Nordic",
    "Design a 20-min floor core finisher"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CoachScreen(
    profile: UserProfileEntity,
    todayMacros: DailyMacroSummary,
    messages: List<CoachMessageEntity>,
    coachState: CoachUiState,
    onSendMessage: (String) -> Unit,
    onClearChat: () -> Unit
) {
    val ext = FloorGainTokens.colors
    var draft by remember { mutableStateOf("") }
    val listState = rememberLazyListState()
    val isBusy = coachState is CoachUiState.Loading || coachState is CoachUiState.Streaming

    LaunchedEffect(messages.size, coachState) {
        val total = messages.size + (if (coachState !is CoachUiState.Idle) 1 else 0)
        if (total > 0) {
            listState.animateScrollToItem(total)
        }
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .padding(horizontal = 16.dp)
        ) {
            Spacer(Modifier.height(12.dp))
            // Live Context Strip
            FgCard(borderColor = ext.sky.copy(alpha = 0.35f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(ext.skySoft),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = ext.sky, modifier = Modifier.size(18.dp))
                        }
                        Column {
                            FgEyebrow("Live Telemetry Coach")
                            Text(
                                "${profile.goalMode.name} · ${todayMacros.calories.toInt()}/${profile.calorieTarget} kcal · ${todayMacros.proteinG.toInt()}g P",
                                style = MaterialTheme.typography.titleSmall
                            )
                        }
                    }
                    if (messages.isNotEmpty()) {
                        IconButton(onClick = onClearChat) {
                            Icon(Icons.Rounded.DeleteSweep, contentDescription = "Clear chat history", tint = ext.textMuted)
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // Messages list
            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (messages.isEmpty()) {
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                "Ask about your macros, micronutrient gaps, Bulk/Cut calorie adjustments, or floor workout form.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = ext.textMuted
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                QUICK_PROMPTS.forEach { prompt ->
                                    FilledTonalButton(
                                        onClick = { onSendMessage(prompt) },
                                        enabled = !isBusy
                                    ) {
                                        Text(prompt, style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                            }
                        }
                    }
                }

                items(messages, key = { it.id }) { msg ->
                    val isUser = msg.role == ChatRole.USER.name
                    ChatBubble(text = msg.text, isUser = isUser)
                }

                when (coachState) {
                    CoachUiState.Loading -> item(key = "loading") {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(vertical = 6.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = ext.sky)
                            Text("Analyzing your logs…", style = MaterialTheme.typography.bodySmall, color = ext.textMuted)
                        }
                    }
                    is CoachUiState.Streaming -> item(key = "streaming") {
                        ChatBubble(text = coachState.partialText, isUser = false)
                    }
                    is CoachUiState.Error -> item(key = "error") {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = ext.roseSoft,
                            border = BorderStroke(1.dp, ext.rose.copy(alpha = 0.5f))
                        ) {
                            Text(
                                text = coachState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = ext.rose,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                    CoachUiState.Idle -> Unit
                }
            }

            // Input bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    placeholder = { Text("Ask your fitness coach…") },
                    maxLines = 3,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("coach_input")
                )
                IconButton(
                    onClick = {
                        val toSend = draft
                        draft = ""
                        onSendMessage(toSend)
                    },
                    enabled = draft.isNotBlank() && !isBusy,
                    modifier = Modifier.testTag("coach_send_button")
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(if (draft.isNotBlank() && !isBusy) MaterialTheme.colorScheme.primary else ext.track),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.Send,
                            contentDescription = "Send message",
                            tint = if (draft.isNotBlank() && !isBusy) MaterialTheme.colorScheme.onPrimary else ext.textDim,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatBubble(text: String, isUser: Boolean) {
    val ext = FloorGainTokens.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        Surface(
            modifier = Modifier.widthIn(max = 520.dp),
            shape = RoundedCornerShape(
                topStart = 16.dp,
                topEnd = 16.dp,
                bottomStart = if (isUser) 16.dp else 4.dp,
                bottomEnd = if (isUser) 4.dp else 16.dp
            ),
            color = if (isUser) ext.emeraldSoft else ext.cardSubtle,
            border = BorderStroke(
                1.dp,
                if (isUser) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f) else ext.border
            )
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(12.dp)
            )
        }
    }
}
