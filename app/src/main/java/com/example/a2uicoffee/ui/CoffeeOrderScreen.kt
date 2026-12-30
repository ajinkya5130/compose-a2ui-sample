package com.example.a2uicoffee.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.a2ui.A2uiSurface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.a2uicoffee.agent.FakeAgentClient

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CoffeeOrderScreen(viewModel: CoffeeOrderViewModel) {
    val surfaces by viewModel.a2uiSurfaces.collectAsStateWithLifecycle()
    val displayMode by viewModel.displayMode.collectAsStateWithLifecycle()
    val activePrompt by viewModel.activePrompt.collectAsStateWithLifecycle()
    val plainTextReply by viewModel.plainTextReply.collectAsStateWithLifecycle()
    val protocolLogs by viewModel.protocolLogs.collectAsStateWithLifecycle()

    var promptInput by remember { mutableStateOf("") }
    var showLogs by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("A2UI Coffee Assistant") },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // 1. Before / After toggle for the video hook
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                DisplayMode.entries.forEachIndexed { index, mode ->
                    SegmentedButton(
                        selected = displayMode == mode,
                        onClick = { viewModel.setDisplayMode(mode) },
                        shape = SegmentedButtonDefaults.itemShape(
                            index = index,
                            count = DisplayMode.entries.size,
                        ),
                        label = {
                            Text(
                                text = when (mode) {
                                    DisplayMode.A2UI -> "A2UI (Native)"
                                    DisplayMode.PLAIN_TEXT -> "Plain Text (Before)"
                                },
                            )
                        },
                    )
                }
            }

            // 2. Quick prompt chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FakeAgentClient.QUICK_PROMPTS.forEach { drink ->
                    FilterChip(
                        selected = activePrompt.equals(drink, ignoreCase = true),
                        onClick = { viewModel.submitPrompt(drink) },
                        label = { Text(drink) },
                    )
                }
            }

            // 3. Free-text prompt input
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedTextField(
                    value = promptInput,
                    onValueChange = { promptInput = it },
                    placeholder = { Text("Ask for a drink…") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(
                        onSend = {
                            if (promptInput.isNotBlank()) {
                                viewModel.submitPrompt(promptInput)
                                promptInput = ""
                            }
                        },
                    ),
                    modifier = Modifier.weight(1f),
                )
                Button(
                    onClick = {
                        viewModel.submitPrompt(promptInput.ifBlank { activePrompt })
                        promptInput = ""
                    },
                ) {
                    Text("Ask")
                }
            }

            // 4. Main response area: either Plain Text or live A2UI Surface
            when (displayMode) {
                DisplayMode.PLAIN_TEXT -> {
                    PlainTextBubble(text = plainTextReply)
                }

                DisplayMode.A2UI -> {
                    surfaces.forEach { surface ->
                        key(surface.id) {
                            A2uiSurface(
                                surfaceModel = surface,
                                modifier = Modifier.fillMaxWidth(),
                                loadingContent = {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(32.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        CircularProgressIndicator()
                                    }
                                },
                                errorContent = { exception ->
                                    HallucinationFallbackCard(
                                        message = exception.message ?: "Unknown component",
                                        onRecover = { viewModel.submitPrompt(activePrompt) },
                                    )
                                },
                                transitionSpec = {
                                    (fadeIn(tween(250)) togetherWith fadeOut(tween(150)))
                                        .using(SizeTransform(clip = false))
                                },
                            )
                        }
                    }
                }
            }

            // 5. Demo controls for safety & learning
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedButton(onClick = { viewModel.triggerHallucinationDemo() }) {
                    Text("Simulate Hallucination")
                }
                TextButton(onClick = { showLogs = !showLogs }) {
                    Text(if (showLogs) "Hide Protocol Log" else "Protocol Log (${protocolLogs.size})")
                }
            }

            // 6. Collapsible live JSON / Event / Error Inspector
            AnimatedVisibility(visible = showLogs) {
                ProtocolInspectorCard(
                    logs = protocolLogs,
                    onClear = { viewModel.clearLogs() },
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun PlainTextBubble(text: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
        ),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Traditional Chatbot Response",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

@Composable
private fun HallucinationFallbackCard(
    message: String,
    onRecover: () -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.errorContainer,
        contentColor = MaterialTheme.colorScheme.onErrorContainer,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = "Blocked Unregistered Component",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = "A2UI stopped an unknown or invalid agent payload before it could crash your app: $message",
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                text = "An error message was sent back to the agent so it can self-correct. Open the Protocol Log to inspect it.",
                style = MaterialTheme.typography.bodySmall,
            )
            Button(onClick = onRecover) {
                Text("Recover Valid Card")
            }
        }
    }
}

@Composable
private fun ProtocolInspectorCard(
    logs: List<ProtocolLogEntry>,
    onClear: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
        ),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "A2UI Protocol Log (v0.9)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                TextButton(onClick = onClear) {
                    Text("Clear")
                }
            }

            if (logs.isEmpty()) {
                Text(
                    text = "No messages yet.",
                    style = MaterialTheme.typography.bodySmall,
                )
            } else {
                logs.forEach { entry ->
                    val prefix = when (entry.direction) {
                        LogDirection.INCOMING -> "← IN"
                        LogDirection.OUTGOING -> "→ OUT"
                        LogDirection.ERROR -> "⚠ ERR"
                    }
                    Surface(
                        color = if (entry.direction == LogDirection.ERROR) {
                            MaterialTheme.colorScheme.errorContainer
                        } else {
                            MaterialTheme.colorScheme.surface
                        },
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(8.dp)) {
                            Text(
                                text = "$prefix · ${entry.title}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = entry.payload.take(360) +
                                    if (entry.payload.length > 360) "\n…" else "",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = FontFamily.Monospace,
                                ),
                            )
                        }
                    }
                }
            }
        }
    }
}
