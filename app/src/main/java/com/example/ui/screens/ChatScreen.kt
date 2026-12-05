package com.example.ui.screens

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.OpenableColumns
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.AudioFile
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.DocumentScanner
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.example.R
import com.example.data.model.AiChatMode
import com.example.data.model.AttachmentKind
import com.example.data.model.PendingAttachment
import com.example.data.model.StudySubject
import com.example.data.model.UiChatMessage
import com.example.ui.components.AssistantMessageBlock
import com.example.ui.components.ComposerDock
import com.example.ui.components.MessageRow
import com.example.ui.theme.LocalStatusColors
import com.example.viewmodel.StreamingState
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(
    messages: List<UiChatMessage>,
    streamingState: StreamingState,
    selectedMode: AiChatMode,
    isNetworkConnected: Boolean,
    isEffectiveOffline: Boolean,
    offlineBannerDismissed: Boolean,
    pendingAttachment: PendingAttachment?,
    speakingMessageId: String?,
    onSelectMode: (AiChatMode) -> Unit,
    onSetAttachment: (PendingAttachment?) -> Unit,
    onSendMessage: (String) -> Unit,
    onStopGeneration: () -> Unit,
    onToggleSpeak: (UiChatMessage) -> Unit,
    onSaveMessageToNote: (String, String, StudySubject) -> Unit,
    onDismissOfflineBanner: () -> Unit,
    onToggleManualOffline: () -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val statusColors = LocalStatusColors.current
    val listState = rememberLazyListState()

    var inputText by remember { mutableStateOf("") }
    var showAttachSheet by remember { mutableStateOf(false) }
    var cameraTempUri by remember { mutableStateOf<Uri?>(null) }

    val isGenerating = streamingState is StreamingState.Thinking || streamingState is StreamingState.Streaming

    // Auto-scroll to latest message or streaming chunk
    LaunchedEffect(messages.size, streamingState) {
        val total = messages.size + (if (streamingState !is StreamingState.Idle) 1 else 0)
        if (total > 0) {
            listState.animateScrollToItem(total - 1)
        }
    }

    // Photo Picker (zero storage permissions!)
    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onSetAttachment(
                PendingAttachment(
                    uri = uri,
                    kind = AttachmentKind.IMAGE,
                    displayName = resolveDisplayName(context, uri, "anh_bai_tap.jpg"),
                    mimeType = context.contentResolver.getType(uri) ?: "image/jpeg",
                )
            )
        }
    }

    val videoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onSetAttachment(
                PendingAttachment(
                    uri = uri,
                    kind = AttachmentKind.VIDEO,
                    displayName = resolveDisplayName(context, uri, "video.mp4"),
                    mimeType = context.contentResolver.getType(uri) ?: "video/mp4",
                )
            )
        }
    }

    val audioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            onSetAttachment(
                PendingAttachment(
                    uri = uri,
                    kind = AttachmentKind.AUDIO,
                    displayName = resolveDisplayName(context, uri, "ghi_am.mp3"),
                    mimeType = context.contentResolver.getType(uri) ?: "audio/mpeg",
                )
            )
        }
    }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val captured = cameraTempUri
        if (success && captured != null) {
            onSetAttachment(
                PendingAttachment(
                    uri = captured,
                    kind = AttachmentKind.IMAGE,
                    displayName = "chup_bai_tap.jpg",
                    mimeType = "image/jpeg",
                )
            )
        }
    }

    fun launchCameraCapture() {
        val dir = File(context.cacheDir, "captures").apply { mkdirs() }
        val file = File(dir, "capture_${System.currentTimeMillis()}.jpg")
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        cameraTempUri = uri
        takePictureLauncher.launch(uri)
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) launchCameraCapture()
        else onShowMessage("Cần cấp quyền Camera để chụp ảnh bài tập.")
    }

    val speechLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val matches = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            val spoken = matches?.firstOrNull().orEmpty()
            if (spoken.isNotBlank()) {
                inputText = if (inputText.isBlank()) spoken else "$inputText $spoken"
            }
        }
    }

    fun startVoiceInput() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "vi-VN")
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Nói câu hỏi của bạn...")
        }
        runCatching { speechLauncher.launch(intent) }
            .onFailure { onShowMessage("Thiết bị không hỗ trợ nhận diện giọng nói hệ thống.") }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) startVoiceInput()
        else onShowMessage("Cần cấp quyền Micro để nhập câu hỏi bằng giọng nói.")
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Contextual offline / no-internet status banner
        AnimatedVisibility(visible = isEffectiveOffline && !offlineBannerDismissed) {
            Surface(
                color = statusColors.offlineBg,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CloudOff,
                        contentDescription = null,
                        tint = statusColors.offlineText,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (!isNetworkConnected)
                            "Đang mất mạng · Dùng kho Toán–Lý–Hóa–Sinh & OCR cục bộ"
                        else
                            "Đang bật Ngoại tuyến · Tắt Google Search",
                        style = MaterialTheme.typography.labelMedium,
                        color = statusColors.offlineText,
                        modifier = Modifier.weight(1f),
                    )
                    if (isNetworkConnected) {
                        TextButton(onClick = onToggleManualOffline) {
                            Text("Bật mạng", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                    IconButton(onClick = onDismissOfflineBanner, modifier = Modifier.size(30.dp)) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Ẩn thông báo",
                            tint = statusColors.offlineText,
                            modifier = Modifier.size(15.dp),
                        )
                    }
                }
            }
        }

        // Main conversation area
        if (messages.isEmpty() && streamingState is StreamingState.Idle) {
            ChatEmptyState(
                isEffectiveOffline = isEffectiveOffline,
                onPickSuggestion = { prompt -> onSendMessage(prompt) },
                onPickImage = {
                    imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                modifier = Modifier.weight(1f),
            )
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(top = 8.dp, bottom = 16.dp),
            ) {
                items(messages, key = { it.id }) { msg ->
                    MessageRow(
                        message = msg,
                        isSpeaking = speakingMessageId == msg.id,
                        onCopy = { text ->
                            clipboard.setText(AnnotatedString(text))
                            onShowMessage("Đã sao chép vào bộ nhớ tạm.")
                        },
                        onToggleSpeak = onToggleSpeak,
                        onSaveNote = { target ->
                            val title = target.text.lines()
                                .firstOrNull { it.isNotBlank() }
                                ?.replace(Regex("[#*_`]"), "")
                                ?.trim()
                                ?.take(70)
                                ?: "Lời giải Gia Sư AI"
                            onSaveMessageToNote(title, target.text, StudySubject.KHAC)
                        },
                    )
                }

                when (val s = streamingState) {
                    is StreamingState.Thinking -> {
                        item(key = "thinking") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                Text(
                                    text = s.label,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                    is StreamingState.Streaming -> {
                        item(key = "streaming") {
                            AssistantMessageBlock(
                                text = s.partialText,
                                modeTag = s.modeTag,
                                isStreaming = true,
                            )
                        }
                    }
                    is StreamingState.Error -> {
                        item(key = "error") {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.errorContainer,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 8.dp),
                            ) {
                                Text(
                                    text = s.message,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.padding(14.dp),
                                )
                            }
                        }
                    }
                    is StreamingState.Idle -> Unit
                }
            }
        }

        // Bottom floating pill composer
        ComposerDock(
            inputText = inputText,
            onInputChange = { inputText = it },
            selectedMode = selectedMode,
            isEffectiveOffline = isEffectiveOffline,
            isGenerating = isGenerating,
            isListeningVoice = false,
            pendingAttachment = pendingAttachment,
            onClearAttachment = { onSetAttachment(null) },
            onOpenAttachMenu = { showAttachSheet = true },
            onSelectMode = onSelectMode,
            onVoiceClick = {
                val hasPerm = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.RECORD_AUDIO
                ) == PackageManager.PERMISSION_GRANTED
                if (hasPerm) startVoiceInput()
                else micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            },
            onSendClick = {
                val text = inputText
                inputText = ""
                onSendMessage(text)
            },
            onStopClick = onStopGeneration,
        )
    }

    if (showAttachSheet) {
        ModalBottomSheet(
            onDismissRequest = { showAttachSheet = false },
            containerColor = MaterialTheme.colorScheme.surface,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "Đính kèm để phân tích",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                AttachOptionRow(
                    icon = Icons.Outlined.PhotoLibrary,
                    title = "Chọn ảnh từ thư viện",
                    subtitle = if (isEffectiveOffline) "Quét chữ & giải toán ngoại tuyến (ML Kit OCR)" else "Phân tích hình ảnh bằng Gemini AI",
                    onClick = {
                        showAttachSheet = false
                        imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                )
                AttachOptionRow(
                    icon = Icons.Outlined.CameraAlt,
                    title = "Chụp ảnh bài tập",
                    subtitle = "Hoạt động cả khi có mạng và ngoại tuyến",
                    onClick = {
                        showAttachSheet = false
                        val hasCam = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.CAMERA
                        ) == PackageManager.PERMISSION_GRANTED
                        if (hasCam) launchCameraCapture()
                        else cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                    },
                )
                AttachOptionRow(
                    icon = Icons.Outlined.VideoLibrary,
                    title = "Chọn video ngắn (< 18MB)",
                    subtitle = "Cần kết nối mạng · Gemini tóm tắt & giải thích video",
                    enabled = !isEffectiveOffline,
                    onClick = {
                        showAttachSheet = false
                        videoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                    },
                )
                AttachOptionRow(
                    icon = Icons.Outlined.AudioFile,
                    title = "Chọn tệp âm thanh (< 18MB)",
                    subtitle = "Cần kết nối mạng · Chép lời (transcribe) & tóm tắt",
                    enabled = !isEffectiveOffline,
                    onClick = {
                        showAttachSheet = false
                        audioPicker.launch("audio/*")
                    },
                )
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun AttachOptionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (enabled) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                modifier = Modifier.size(24.dp),
            )
            Spacer(modifier = Modifier.width(14.dp))
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (enabled) MaterialTheme.colorScheme.onSurface
                    else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun ChatEmptyState(
    isEffectiveOffline: Boolean,
    onPickSuggestion: (String) -> Unit,
    onPickImage: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier.widthIn(max = 520.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_launcher_mark_1796466444167),
                contentDescription = "Biểu tượng Gia Sư AI",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(14.dp)),
            )
            Spacer(modifier = Modifier.height(18.dp))
            Text(
                text = "Hôm nay mình cùng học gì?",
                style = MaterialTheme.typography.displaySmall,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = if (isEffectiveOffline)
                    "Chế độ Ngoại tuyến đang bật · Giải toán, tra công thức & quét ảnh OCR không cần mạng"
                else
                    "Sẵn sàng tra cứu Google Search thời gian thực, giải bài tập & phân tích ảnh",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(26.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                SuggestionCard(
                    icon = if (isEffectiveOffline) Icons.Outlined.Calculate else Icons.Outlined.Language,
                    title = if (isEffectiveOffline) "Giải phương trình" else "Tra cứu mới nhất",
                    prompt = if (isEffectiveOffline) "x^2 - 5x + 6 = 0"
                    else "Tóm tắt các tin tức công nghệ & giáo dục nổi bật hôm nay",
                    onClick = {
                        onPickSuggestion(
                            if (isEffectiveOffline) "Giải phương trình x^2 - 5x + 6 = 0"
                            else "Tóm tắt các tin tức công nghệ và giáo dục nổi bật hôm nay"
                        )
                    },
                    modifier = Modifier.weight(1f),
                )
                SuggestionCard(
                    icon = Icons.Outlined.DocumentScanner,
                    title = "Quét ảnh bài tập",
                    prompt = if (isEffectiveOffline) "Đọc OCR ngoại tuyến" else "Gửi ảnh để AI giải",
                    onClick = onPickImage,
                    modifier = Modifier.weight(1f),
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                SuggestionCard(
                    icon = Icons.Outlined.Calculate,
                    title = "Đạo hàm & Vật lý",
                    prompt = "Đạo hàm 3x^3 - 2x^2 + 5x",
                    onClick = { onPickSuggestion("đạo hàm 3x^3 - 2x^2 + 5x") },
                    modifier = Modifier.weight(1f),
                )
                SuggestionCard(
                    icon = Icons.Outlined.Lightbulb,
                    title = "Mẹo vặt & Ôn thi",
                    prompt = "Kỹ thuật học Pomodoro",
                    onClick = { onPickSuggestion("Mẹo học tập Pomodoro và ghi nhớ lâu") },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun SuggestionCard(
    icon: ImageVector,
    title: String,
    prompt: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier,
    ) {
        Column(modifier = Modifier.padding(13.dp)) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(19.dp),
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = prompt,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
            )
        }
    }
}

private fun resolveDisplayName(context: android.content.Context, uri: Uri, fallback: String): String {
    return runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) c.getString(0) else null
        }
    }.getOrNull()?.takeIf { it.isNotBlank() } ?: fallback
}
