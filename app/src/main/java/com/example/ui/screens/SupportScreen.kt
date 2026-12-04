package com.example.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.remote.SupportChatItem
import com.example.ui.SupportChatState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SupportScreen(
    messages: List<SupportChatItem>,
    chatState: SupportChatState,
    e2eFingerprint: String,
    isOnline: Boolean,
    onSendMessage: (channel: String, message: String) -> Unit,
    onRecordScreenView: () -> Unit
) {
    LaunchedEffect(Unit) { onRecordScreenView() }

    var selectedChannel by remember { mutableStateOf("AI_CHATBOT") }
    var inputText by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    val channelMessages = remember(messages, selectedChannel) {
        messages.filter { it.channel == selectedChannel }
    }

    LaunchedEffect(channelMessages.size, chatState) {
        if (channelMessages.isNotEmpty()) {
            listState.animateScrollToItem(channelMessages.lastIndex)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Channel Switcher: Gemini AI Chatbot vs Live Chat
        SingleChoiceSegmentedButtonRow(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("support_channel_toggle")
        ) {
            SegmentedButton(
                selected = selectedChannel == "AI_CHATBOT",
                onClick = { selectedChannel = "AI_CHATBOT" },
                shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                icon = { Icon(Icons.Filled.SmartToy, contentDescription = null, modifier = Modifier.size(18.dp)) }
            ) {
                Text("Chatbot AI (Gemini)")
            }
            SegmentedButton(
                selected = selectedChannel == "LIVE_CHAT",
                onClick = { selectedChannel = "LIVE_CHAT" },
                shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                icon = { Icon(Icons.Filled.SupportAgent, contentDescription = null, modifier = Modifier.size(18.dp)) }
            ) {
                Text("Obrolan Langsung")
            }
        }

        // E2E Security Notice
        Surface(
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    Icons.Filled.Lock,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = if (selectedChannel == "AI_CHATBOT") {
                        "Chatbot AI 24/7 • Riwayat tersimpan terenkripsi E2E ($e2eFingerprint)"
                    } else {
                        "Obrolan Langsung Tim z-kas • Pesan dienkripsi AES-256-GCM ($e2eFingerprint)"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }

        // Quick Prompts
        if (selectedChannel == "AI_CHATBOT") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    "Hitung HPP es kopi susu untung 40%",
                    "Buatkan chat WA tagih kasbon sopan",
                    "Strategi capai untung 2 jt/bulan di z-kas"
                ).forEach { prompt ->
                    AssistChip(
                        onClick = { onSendMessage("AI_CHATBOT", prompt) },
                        label = { Text(prompt) }
                    )
                }
            }
        }

        // Messages Feed
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (channelMessages.isEmpty()) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text(
                            text = if (selectedChannel == "AI_CHATBOT") {
                                "Halo! Saya Asisten Bisnis & Dukungan AI z-kas. Tanyakan cara hitung HPP, kata-kata tagih kasbon, strategi tembus omzet Rp 2 jt/bulan, atau bantuan aplikasi."
                            } else {
                                "Selamat datang di Obrolan Langsung. Kirim pesan Anda ke tim dukungan z-kas—pesan dapat ditulis saat offline dan otomatis tersinkron ke server saat online."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                items(channelMessages, key = { it.id }) { msg ->
                    SupportBubble(msg)
                }
            }

            if (selectedChannel == "AI_CHATBOT") {
                when (chatState) {
                    is SupportChatState.Loading -> {
                        item {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(8.dp)
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                Text("Asisten AI sedang mengetik...", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                    is SupportChatState.Streaming -> {
                        item {
                            SupportBubble(
                                SupportChatItem(
                                    id = "streaming",
                                    sender = "AI_BOT",
                                    channel = "AI_CHATBOT",
                                    decryptedBody = chatState.partialReply,
                                    isE2eEncrypted = true,
                                    createdAtMs = System.currentTimeMillis(),
                                    synced = false
                                )
                            )
                        }
                    }
                    is SupportChatState.Error -> {
                        item {
                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.error.copy(alpha = 0.12f)
                                )
                            ) {
                                Text(
                                    text = chatState.message,
                                    color = MaterialTheme.colorScheme.error,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }
                    }
                    else -> Unit
                }
            }
        }

        // Composer Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = inputText,
                onValueChange = { inputText = it },
                placeholder = {
                    Text(
                        if (selectedChannel == "AI_CHATBOT") {
                            if (isOnline) "Tanya Chatbot AI..." else "Mode offline — pesan disimpan ke antrean"
                        } else {
                            "Tulis pesan obrolan langsung..."
                        }
                    )
                },
                maxLines = 3,
                modifier = Modifier
                    .weight(1f)
                    .testTag("support_message_input")
            )
            FilledIconButton(
                onClick = {
                    val toSend = inputText
                    inputText = ""
                    onSendMessage(selectedChannel, toSend)
                },
                enabled = inputText.isNotBlank() && chatState !is SupportChatState.Loading,
                modifier = Modifier
                    .size(52.dp)
                    .testTag("send_support_message_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Kirim pesan")
            }
        }
    }
}

@Composable
private fun SupportBubble(item: SupportChatItem) {
    val isUser = item.sender == "USER"
    val idLocale = Locale.Builder().setLanguage("id").setRegion("ID").build()
    val timeFormat = SimpleDateFormat("HH:mm", idLocale)

    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = if (isUser) Alignment.CenterEnd else Alignment.CenterStart
    ) {
        Surface(
            color = if (isUser) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.surface
            },
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
                bottomStart = if (isUser) 18.dp else 4.dp,
                bottomEnd = if (isUser) 4.dp else 18.dp
            ),
            tonalElevation = 2.dp,
            modifier = Modifier.widthIn(max = 320.dp)
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = item.decryptedBody,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (isUser) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = timeFormat.format(Date(item.createdAtMs)),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isUser) {
                            MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.75f)
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                    if (item.isE2eEncrypted) {
                        Icon(
                            imageVector = Icons.Filled.Lock,
                            contentDescription = "Terenkripsi E2E",
                            tint = if (isUser) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(11.dp)
                        )
                    }
                    if (!item.synced && item.id != "streaming") {
                        Spacer(Modifier.width(2.dp))
                        Text(
                            text = "Offline",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isUser) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.secondary
                        )
                    }
                }
            }
        }
    }
}
