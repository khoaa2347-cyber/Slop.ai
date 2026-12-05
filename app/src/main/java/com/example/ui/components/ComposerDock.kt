package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.outlined.AudioFile
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.VideoFile
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AiChatMode
import com.example.data.model.AttachmentKind
import com.example.data.model.PendingAttachment
import com.example.ui.theme.LocalStatusColors

@Composable
fun ComposerDock(
    inputText: String,
    onInputChange: (String) -> Unit,
    selectedMode: AiChatMode,
    isEffectiveOffline: Boolean,
    isGenerating: Boolean,
    isListeningVoice: Boolean,
    pendingAttachment: PendingAttachment?,
    onClearAttachment: () -> Unit,
    onOpenAttachMenu: () -> Unit,
    onSelectMode: (AiChatMode) -> Unit,
    onVoiceClick: () -> Unit,
    onSendClick: () -> Unit,
    onStopClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val canSend = inputText.isNotBlank() || pendingAttachment != null
    val statusColors = LocalStatusColors.current

    Column(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(
                width = 1.dp,
                color = if (isEffectiveOffline) statusColors.offlineText.copy(alpha = 0.45f)
                else MaterialTheme.colorScheme.outlineVariant,
            ),
            shadowElevation = 2.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
            ) {
                // Pending attachment pill
                AnimatedVisibility(visible = pendingAttachment != null) {
                    pendingAttachment?.let { att ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.padding(start = 4.dp, bottom = 6.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                            ) {
                                Icon(
                                    imageVector = when (att.kind) {
                                        AttachmentKind.IMAGE -> Icons.Outlined.Image
                                        AttachmentKind.VIDEO -> Icons.Outlined.VideoFile
                                        AttachmentKind.AUDIO -> Icons.Outlined.AudioFile
                                    },
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "${att.kind.label}: ${att.displayName}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false),
                                )
                                IconButton(
                                    onClick = onClearAttachment,
                                    modifier = Modifier.size(28.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Gỡ tệp đính kèm",
                                        modifier = Modifier.size(15.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                // Multi-line borderless text input
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 38.dp, max = 140.dp)
                        .padding(horizontal = 6.dp, vertical = 6.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (inputText.isEmpty()) {
                        Text(
                            text = if (isEffectiveOffline)
                                "Nhập phép toán, công thức hoặc gửi ảnh bài tập..."
                            else
                                "Hỏi bất kỳ điều gì hoặc tra cứu Google...",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    BasicTextField(
                        value = inputText,
                        onValueChange = onInputChange,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(
                            color = MaterialTheme.colorScheme.onSurface,
                        ),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        maxLines = 6,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("chat_input_field"),
                    )
                }

                // Bottom utility bar inside composer (Claude / ChatGPT style)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = onOpenAttachMenu,
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("attach_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Đính kèm ảnh, video hoặc âm thanh",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        ModeMiniPill(
                            label = "Search",
                            icon = Icons.Outlined.Language,
                            selected = !isEffectiveOffline && selectedMode == AiChatMode.SEARCH,
                            selectedBg = statusColors.onlineBg,
                            selectedFg = statusColors.onlineText,
                            onClick = { onSelectMode(AiChatMode.SEARCH) },
                        )
                        ModeMiniPill(
                            label = "Suy luận",
                            icon = Icons.Outlined.Psychology,
                            selected = !isEffectiveOffline && selectedMode == AiChatMode.THINKING,
                            selectedBg = statusColors.thinkingBg,
                            selectedFg = statusColors.thinkingText,
                            onClick = { onSelectMode(AiChatMode.THINKING) },
                        )
                        ModeMiniPill(
                            label = "Nhanh",
                            icon = Icons.Outlined.Bolt,
                            selected = !isEffectiveOffline && selectedMode == AiChatMode.FAST,
                            selectedBg = MaterialTheme.colorScheme.primaryContainer,
                            selectedFg = MaterialTheme.colorScheme.onPrimaryContainer,
                            onClick = { onSelectMode(AiChatMode.FAST) },
                        )
                        ModeMiniPill(
                            label = "Offline",
                            icon = Icons.Outlined.CloudOff,
                            selected = isEffectiveOffline,
                            selectedBg = statusColors.offlineBg,
                            selectedFg = statusColors.offlineText,
                            onClick = { onSelectMode(AiChatMode.OFFLINE) },
                        )
                    }

                    Spacer(modifier = Modifier.width(4.dp))

                    IconButton(
                        onClick = onVoiceClick,
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("voice_input_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Mic,
                            contentDescription = "Nhập bằng giọng nói",
                            tint = if (isListeningVoice) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    if (isGenerating) {
                        Surface(
                            onClick = onStopClick,
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier
                                .size(38.dp)
                                .testTag("stop_generation_button"),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Stop,
                                    contentDescription = "Dừng tạo phản hồi",
                                    tint = MaterialTheme.colorScheme.surface,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    } else {
                        Surface(
                            onClick = { if (canSend) onSendClick() },
                            enabled = canSend,
                            shape = CircleShape,
                            color = if (canSend) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier
                                .size(38.dp)
                                .testTag("send_message_button"),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.ArrowUpward,
                                    contentDescription = "Gửi tin nhắn",
                                    tint = if (canSend) MaterialTheme.colorScheme.onPrimary
                                    else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                    modifier = Modifier.size(19.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ModeMiniPill(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    selectedBg: androidx.compose.ui.graphics.Color,
    selectedFg: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(999.dp),
        color = if (selected) selectedBg else MaterialTheme.colorScheme.surfaceContainerLow,
        border = if (selected) BorderStroke(1.dp, selectedFg.copy(alpha = 0.35f)) else null,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) selectedFg else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(14.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (selected) selectedFg else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}
