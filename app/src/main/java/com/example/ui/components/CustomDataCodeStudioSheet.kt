package com.example.ui.components

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.FileOpen
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.CodeFormatMode
import com.example.data.local.CustomDataCodeParser
import com.example.data.local.KnowledgeEntity
import com.example.data.local.ParsedCustomData
import com.example.data.model.CustomAiProfile
import com.example.data.model.StudySubject
import com.example.ui.theme.FormulaMono
import com.example.ui.theme.LocalStatusColors
import kotlinx.coroutines.launch

/**
 * Interactive 3-tab Studio enabling users to write/paste/import JSON or simple Markdown code
 * to add custom knowledge entries and teach personal rules/facts to the AI (used for both Offline & Online).
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CustomDataCodeStudioSheet(
    userEntries: List<KnowledgeEntity>,
    aiProfile: CustomAiProfile,
    onImportParsed: (ParsedCustomData) -> Unit,
    onDeleteEntry: (String) -> Unit,
    onClearAiProfile: () -> Unit,
    onClearAllCustom: () -> Unit,
    onBuildExportJson: suspend () -> String,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val statusColors = LocalStatusColors.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var selectedTab by remember { mutableIntStateOf(0) }
    var formatMode by remember { mutableStateOf(CodeFormatMode.AUTO) }
    var codeText by remember { mutableStateOf("") }
    var showConfirmClearAll by remember { mutableStateOf(false) }

    val parsed = remember(codeText, formatMode) {
        if (codeText.isBlank()) null else CustomDataCodeParser.parse(codeText, formatMode)
    }

    // Zero-permission SAF file picker for importing .json / .md / .txt
    val openFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        runCatching {
            context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
        }.onSuccess { content ->
            if (!content.isNullOrBlank()) {
                codeText = content
                selectedTab = 0
                Toast.makeText(context, "Đã đọc tệp vào khung soạn code.", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(context, "Tệp trống hoặc không đọc được chữ.", Toast.LENGTH_SHORT).show()
            }
        }.onFailure { err ->
            Toast.makeText(context, "Không mở được tệp: ${err.localizedMessage}", Toast.LENGTH_SHORT).show()
        }
    }

    // Zero-permission SAF file creator for exporting .json backup
    val exportFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            runCatching {
                val json = onBuildExportJson()
                context.contentResolver.openOutputStream(uri)?.bufferedWriter(Charsets.UTF_8)?.use {
                    it.write(json)
                }
            }.onSuccess {
                Toast.makeText(context, "Đã xuất tệp sao lưu JSON thành công!", Toast.LENGTH_SHORT).show()
            }.onFailure { err ->
                Toast.makeText(context, "Xuất tệp thất bại: ${err.localizedMessage}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun copyWithToast(label: String, value: String) {
        clipboard.setText(AnnotatedString(value))
        Toast.makeText(context, "Đã sao chép $label", Toast.LENGTH_SHORT).show()
    }

    fun insertTemplate(template: String, targetMode: CodeFormatMode) {
        formatMode = targetMode
        codeText = template
        selectedTab = 0
        Toast.makeText(context, "Đã chèn mẫu — bạn có thể sửa rồi bấm Lưu vào AI.", Toast.LENGTH_SHORT).show()
    }

    if (showConfirmClearAll) {
        AlertDialog(
            onDismissRequest = { showConfirmClearAll = false },
            title = { Text("Xóa toàn bộ dữ liệu tự nạp?") },
            text = { Text("Thao tác này chỉ xóa ${userEntries.size} mục bạn tự thêm và hồ sơ @ai. Toàn bộ 88 chuyên đề gốc của ứng dụng vẫn được giữ nguyên.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showConfirmClearAll = false
                        onClearAllCustom()
                    }
                ) {
                    Text("Xóa hết", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmClearAll = false }) {
                    Text("Hủy")
                }
            },
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 16.dp),
        ) {
            // Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Code,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Studio Nạp Code cho AI",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "Tự viết JSON / Markdown để dạy kiến thức & thông tin riêng (dùng cho cả Offline & Online)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // 3 Tabs
            val totalSavedBadge = userEntries.size + (if (aiProfile.isEmpty) 0 else 1)
            PrimaryTabRow(
                selectedTabIndex = selectedTab,
                containerColor = MaterialTheme.colorScheme.surface,
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("Soạn & Nạp", maxLines = 1) },
                    modifier = Modifier.testTag("code_studio_tab_editor"),
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("Hướng dẫn", maxLines = 1) },
                    modifier = Modifier.testTag("code_studio_tab_guide"),
                )
                Tab(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    text = {
                        Text(
                            if (totalSavedBadge > 0) "Đã nạp ($totalSavedBadge)" else "Đã nạp",
                            maxLines = 1,
                        )
                    },
                    modifier = Modifier.testTag("code_studio_tab_saved"),
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 560.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                when (selectedTab) {
                    // ==================== TAB 1: EDITOR & LIVE VALIDATOR ====================
                    0 -> {
                        // Format selector
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            CodeFormatMode.entries.forEach { mode ->
                                FilterChip(
                                    selected = formatMode == mode,
                                    onClick = { formatMode = mode },
                                    label = { Text(mode.label) },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }

                        // Quick actions toolbar
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                        ) {
                            OutlinedButton(
                                onClick = {
                                    val clip = clipboard.getText()?.text.orEmpty()
                                    if (clip.isNotBlank()) {
                                        codeText = clip
                                    } else {
                                        Toast.makeText(context, "Bộ nhớ tạm đang trống.", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .height(40.dp)
                                    .testTag("code_studio_paste_btn"),
                            ) {
                                Icon(Icons.Outlined.ContentPaste, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(5.dp))
                                Text("Dán", style = MaterialTheme.typography.labelMedium)
                            }
                            OutlinedButton(
                                onClick = {
                                    openFileLauncher.launch(arrayOf("application/json", "text/plain", "text/markdown", "*/*"))
                                },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .height(40.dp)
                                    .testTag("code_studio_open_file_btn"),
                            ) {
                                Icon(Icons.Outlined.FileOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(5.dp))
                                Text("Chọn tệp", style = MaterialTheme.typography.labelMedium)
                            }
                            OutlinedButton(
                                onClick = {
                                    val sample = if (formatMode == CodeFormatMode.JSON) {
                                        CustomDataCodeParser.SAMPLE_JSON
                                    } else {
                                        CustomDataCodeParser.SAMPLE_MARKDOWN
                                    }
                                    codeText = sample
                                },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .height(40.dp)
                                    .testTag("code_studio_sample_btn"),
                            ) {
                                Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(5.dp))
                                Text("Chèn mẫu", style = MaterialTheme.typography.labelMedium)
                            }
                            if (codeText.isNotBlank()) {
                                TextButton(
                                    onClick = { codeText = "" },
                                    modifier = Modifier.height(40.dp),
                                ) {
                                    Text("Xóa trắng")
                                }
                            }
                        }

                        // Monospace Code Editor
                        OutlinedTextField(
                            value = codeText,
                            onValueChange = { codeText = it },
                            placeholder = {
                                Text(
                                    text = "Dán JSON { \"entries\": [...] } hoặc gõ Markdown:\n\ntitle: Tên bài học\nsubject: VAN\nsummary: Ý chính ngắn gọn\ncontent: Nội dung phân tích...",
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = FormulaMono),
                                )
                            },
                            textStyle = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = FormulaMono,
                                lineHeight = 19.sp,
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 190.dp, max = 280.dp)
                                .testTag("code_studio_editor_input"),
                        )

                        // Live Validation Result
                        if (parsed != null) {
                            if (parsed.isValid) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = statusColors.onlineBg,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Outlined.CheckCircle,
                                                contentDescription = null,
                                                tint = statusColors.onlineText,
                                                modifier = Modifier.size(18.dp),
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            val parts = buildList {
                                                if (parsed.entries.isNotEmpty()) add("${parsed.entries.size} mục kiến thức")
                                                val rc = parsed.aiProfile?.ruleCount ?: 0
                                                if (rc > 0) add("$rc quy tắc @ai")
                                            }
                                            Text(
                                                text = "Hợp lệ (${parsed.detectedFormat.label}) · Sẽ nạp ${parts.joinToString(" + ")}",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = statusColors.onlineText,
                                            )
                                        }
                                        if (parsed.entries.isNotEmpty()) {
                                            FlowRow(
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                            ) {
                                                parsed.entries.take(6).forEach { e ->
                                                    Surface(
                                                        shape = RoundedCornerShape(999.dp),
                                                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                                                    ) {
                                                        Text(
                                                            text = "${StudySubject.fromRaw(e.subject).label}: ${e.title}",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis,
                                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                                        )
                                                    }
                                                }
                                                if (parsed.entries.size > 6) {
                                                    Text(
                                                        text = "+${parsed.entries.size - 6} mục khác",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = statusColors.onlineText,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            } else {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.errorContainer,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Outlined.ErrorOutline,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onErrorContainer,
                                                modifier = Modifier.size(18.dp),
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = "Chưa hợp lệ (${parsed.detectedFormat.label})",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = MaterialTheme.colorScheme.onErrorContainer,
                                            )
                                        }
                                        parsed.errors.take(4).forEach { err ->
                                            Text(
                                                text = "• $err",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onErrorContainer,
                                            )
                                        }
                                    }
                                }
                            }

                            if (parsed.warnings.isNotEmpty()) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = statusColors.offlineBg,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        verticalAlignment = Alignment.Top,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.WarningAmber,
                                            contentDescription = null,
                                            tint = statusColors.offlineText,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = parsed.warnings.take(3).joinToString("\n"),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = statusColors.offlineText,
                                        )
                                    }
                                }
                            }
                        } else {
                            Text(
                                text = "Chưa biết viết sao? Mở tab **Hướng dẫn** để xem cú pháp siêu ngắn và chèn mẫu 1 chạm.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }

                        // Save CTA
                        Button(
                            onClick = {
                                if (parsed != null && parsed.isValid) {
                                    onImportParsed(parsed)
                                    codeText = ""
                                    selectedTab = 2
                                }
                            },
                            enabled = parsed?.isValid == true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("code_studio_save_btn"),
                        ) {
                            Text("Lưu vào kho & dạy cho AI")
                        }
                    }

                    // ==================== TAB 2: INTERACTIVE GUIDE ====================
                    1 -> {
                        GuideBox(
                            title = "1. Hai định dạng được hỗ trợ",
                            body = "• Markdown đơn giản (khuyên dùng khi gõ trên điện thoại): mỗi mục cách nhau bằng dòng `---`, không lo thiếu dấu phẩy hay ngoặc kép.\n• JSON chuẩn: phù hợp để sao lưu tệp `.json` hoặc nhờ AI khác tạo hàng loạt rồi dán vào.\n• Hỗ trợ cả tên trường tiếng Anh lẫn tiếng Việt (vd: `title` = `tieu_de`, `subject` = `mon`, `outline` = `dan_y`, `content` = `noi_dung`, `example` = `dan_chung`).",
                        )

                        GuideBox(
                            title = "2. Mã môn học (subject) hợp lệ",
                            body = "TOAN (Toán) · VAN (Ngữ văn) · LY (Vật lý) · HOA (Hóa học) · SINH (Sinh học) · MEO_VAT (Mẹo vặt) · KHAC (Khác / Cá nhân).\nBạn cũng có thể gõ có dấu như `Văn`, `Toán` — app sẽ tự nhận diện.",
                        )

                        GuideBox(
                            title = "3. Các trường dữ liệu",
                            body = "• Bắt buộc: `title:` (hoặc `# Tiêu đề`) và ít nhất 1 trong 3 trường `summary:`, `content:`, `outline:`/`formula:`.\n• Tùy chọn: `id:`, `subject:`, `level:` (THCS/THPT/Cá nhân), `keywords:` (cách nhau bằng dấu phẩy để AI tìm cực chuẩn), `example:` (ví dụ hoặc câu thơ dẫn chứng).\n• Dạy thông tin riêng cho AI: bắt đầu khối bằng `@ai` (Markdown) hoặc `\"ai_profile\"` (JSON) với `ten`, `phong_cach`, `ghi_nho`.",
                        )

                        // One-tap template buttons
                        Text(
                            text = "Chèn mẫu 1 chạm vào khung soạn",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        TemplatePreviewCard(
                            label = "Mẫu Markdown đơn giản (dễ gõ nhất)",
                            code = CustomDataCodeParser.SAMPLE_MARKDOWN,
                            onInsert = { insertTemplate(CustomDataCodeParser.SAMPLE_MARKDOWN, CodeFormatMode.MARKDOWN) },
                            onCopy = { copyWithToast("mẫu Markdown", CustomDataCodeParser.SAMPLE_MARKDOWN) },
                        )
                        TemplatePreviewCard(
                            label = "Mẫu JSON chuẩn (gói đầy đủ)",
                            code = CustomDataCodeParser.SAMPLE_JSON,
                            onInsert = { insertTemplate(CustomDataCodeParser.SAMPLE_JSON, CodeFormatMode.JSON) },
                            onCopy = { copyWithToast("mẫu JSON", CustomDataCodeParser.SAMPLE_JSON) },
                        )
                        TemplatePreviewCard(
                            label = "Mẫu dạy thông tin riêng cho AI (@ai)",
                            code = CustomDataCodeParser.SAMPLE_AI_ONLY,
                            onInsert = { insertTemplate(CustomDataCodeParser.SAMPLE_AI_ONLY, CodeFormatMode.MARKDOWN) },
                            onCopy = { copyWithToast("mẫu @ai", CustomDataCodeParser.SAMPLE_AI_ONLY) },
                        )

                        // Prompt helper to ask another AI
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = "Mẹo: Nhờ AI khác viết hộ cả bộ đề cương!",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = "Sao chép câu lệnh mẫu bên dưới, gửi cho ChatGPT/Gemini kèm đề cương ôn tập của bạn, rồi dán kết quả JSON ngược lại tab \"Soạn & Nạp\".",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                OutlinedButton(
                                    onClick = { copyWithToast("lệnh mẫu tạo JSON", CustomDataCodeParser.AI_HELPER_PROMPT) },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(44.dp),
                                ) {
                                    Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Sao chép câu lệnh nhờ AI viết hộ")
                                }
                            }
                        }
                    }

                    // ==================== TAB 3: SAVED CUSTOM DATA ====================
                    2 -> {
                        // Export / Clear All bar
                        if (userEntries.isNotEmpty() || !aiProfile.isEmpty) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                OutlinedButton(
                                    onClick = { exportFileLauncher.launch("giasuai-custom-data.json") },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(44.dp)
                                        .testTag("code_studio_export_btn"),
                                ) {
                                    Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Xuất .json")
                                }
                                TextButton(
                                    onClick = { showConfirmClearAll = true },
                                    modifier = Modifier.height(44.dp),
                                ) {
                                    Text("Xóa hết", color = MaterialTheme.colorScheme.error)
                                }
                            }
                        }

                        // Active @ai profile card
                        if (!aiProfile.isEmpty) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Text(
                                            text = "Hồ sơ & quy tắc AI (@ai)",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        )
                                        IconButton(
                                            onClick = onClearAiProfile,
                                            modifier = Modifier.size(36.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.DeleteOutline,
                                                contentDescription = "Xóa hồ sơ AI",
                                                tint = MaterialTheme.colorScheme.error,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                    }
                                    if (aiProfile.name.isNotBlank()) {
                                        Text("Tên AI: ${aiProfile.name}", style = MaterialTheme.typography.bodySmall)
                                    }
                                    if (aiProfile.style.isNotBlank()) {
                                        Text("Phong cách: ${aiProfile.style}", style = MaterialTheme.typography.bodySmall)
                                    }
                                    aiProfile.facts.forEach { fact ->
                                        Text("• $fact", style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                        }

                        if (userEntries.isEmpty() && aiProfile.isEmpty) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    modifier = Modifier.padding(18.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text(
                                        text = "Bạn chưa nạp dữ liệu code nào",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = "Chạm nút bên dưới để chèn thử một mẫu Văn học & hồ sơ AI ngay.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Button(
                                        onClick = { insertTemplate(CustomDataCodeParser.SAMPLE_MARKDOWN, CodeFormatMode.MARKDOWN) },
                                        shape = RoundedCornerShape(12.dp),
                                    ) {
                                        Text("Thử chèn mẫu Markdown")
                                    }
                                }
                            }
                        } else {
                            userEntries.forEach { entry ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "${StudySubject.fromRaw(entry.subject).label} · ${entry.level}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary,
                                            )
                                            Text(
                                                text = entry.title,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Text(
                                                text = entry.summary,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                        IconButton(
                                            onClick = {
                                                codeText = CustomDataCodeParser.exportToJson(CustomAiProfile(), listOf(entry))
                                                formatMode = CodeFormatMode.JSON
                                                selectedTab = 0
                                            },
                                            modifier = Modifier.size(40.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Edit,
                                                contentDescription = "Sửa mục ${entry.title}",
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                        IconButton(
                                            onClick = { onDeleteEntry(entry.id) },
                                            modifier = Modifier.size(40.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.DeleteOutline,
                                                contentDescription = "Xóa mục ${entry.title}",
                                                tint = MaterialTheme.colorScheme.error,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GuideBox(title: String, body: String) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = body,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
private fun TemplatePreviewCard(
    label: String,
    code: String,
    onInsert: () -> Unit,
    onCopy: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = code.lines().take(9).joinToString("\n") +
                        if (code.lines().size > 9) "\n..." else "",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = FormulaMono,
                        lineHeight = 16.sp,
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .horizontalScroll(rememberScrollState())
                        .padding(10.dp),
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onInsert,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp),
                ) {
                    Text("Chèn mẫu này", style = MaterialTheme.typography.labelMedium)
                }
                OutlinedButton(
                    onClick = onCopy,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.height(40.dp),
                ) {
                    Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Copy", style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}
