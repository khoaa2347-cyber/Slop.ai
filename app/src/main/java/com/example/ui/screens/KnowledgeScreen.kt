package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.KnowledgeEntity
import com.example.data.local.ParsedCustomData
import com.example.data.local.isUserCustom
import com.example.data.model.CustomAiProfile
import com.example.data.model.StudySubject
import com.example.ui.components.CustomDataCodeStudioSheet
import com.example.ui.components.MarkdownText
import com.example.ui.theme.FormulaMono
import com.example.ui.theme.LocalStatusColors

@Composable
fun KnowledgeScreen(
    entries: List<KnowledgeEntity>,
    userCustomEntries: List<KnowledgeEntity>,
    aiProfile: CustomAiProfile,
    query: String,
    selectedSubject: StudySubject?,
    onlyCustom: Boolean,
    quickMathInput: String,
    quickMathResult: String?,
    onQueryChange: (String) -> Unit,
    onSubjectChange: (StudySubject?) -> Unit,
    onOnlyCustomChange: (Boolean) -> Unit,
    onQuickMathInputChange: (String) -> Unit,
    onSolveQuickMath: () -> Unit,
    onImportCustomCode: (ParsedCustomData) -> Unit,
    onDeleteCustomEntry: (String) -> Unit,
    onClearAiProfile: () -> Unit,
    onClearAllCustomData: () -> Unit,
    onBuildExportJson: suspend () -> String,
    onSaveToNotes: (KnowledgeEntity) -> Unit,
    onAskInChat: (KnowledgeEntity) -> Unit,
    modifier: Modifier = Modifier,
) {
    val statusColors = LocalStatusColors.current
    var showCodeStudio by remember { mutableStateOf(false) }

    val subjects = remember {
        listOf(
            StudySubject.TOAN,
            StudySubject.VAN,
            StudySubject.LY,
            StudySubject.HOA,
            StudySubject.SINH,
            StudySubject.MEO_VAT,
            StudySubject.KHAC,
        )
    }

    if (showCodeStudio) {
        CustomDataCodeStudioSheet(
            userEntries = userCustomEntries,
            aiProfile = aiProfile,
            onImportParsed = onImportCustomCode,
            onDeleteEntry = onDeleteCustomEntry,
            onClearAiProfile = onClearAiProfile,
            onClearAllCustom = onClearAllCustomData,
            onBuildExportJson = onBuildExportJson,
            onDismiss = { showCodeStudio = false },
        )
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Offline badge header
        item {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = statusColors.offlineBg,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "✓ 100% không cần Internet · ${entries.size} chuyên đề Toán, Ngữ văn (THCS/THPT), Lý, Hóa, Sinh & Mẹo vặt",
                        style = MaterialTheme.typography.labelMedium,
                        color = statusColors.offlineText,
                    )
                }
            }
        }

        // Studio Nạp Code cho AI card
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Code,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Nạp dữ liệu bằng Code cho AI",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        val customSummary = buildString {
                            if (userCustomEntries.isEmpty() && aiProfile.isEmpty) {
                                append("Viết JSON / Markdown · Có hướng dẫn & mẫu 1 chạm")
                            } else {
                                append("Đã nạp ${userCustomEntries.size} mục")
                                if (aiProfile.ruleCount > 0) append(" · ${aiProfile.ruleCount} quy tắc @ai")
                            }
                        }
                        Text(
                            text = customSummary,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    FilledTonalButton(
                        onClick = { showCodeStudio = true },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .height(44.dp)
                            .testTag("open_code_studio_button"),
                    ) {
                        Text("Mở Studio")
                    }
                }
            }
        }

        // Embedded Quick Offline Math Solver
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.Calculate,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Giải toán nhanh trên máy",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedTextField(
                            value = quickMathInput,
                            onValueChange = onQuickMathInputChange,
                            placeholder = {
                                Text(
                                    "VD: x^2 - 5x + 6 = 0",
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("quick_math_input"),
                        )
                        Button(
                            onClick = onSolveQuickMath,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .height(54.dp)
                                .testTag("quick_math_solve_button"),
                        ) {
                            Text("Giải")
                        }
                    }

                    // Quick sample math chips
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        listOf(
                            "x^2 - 5x + 6 = 0",
                            "đạo hàm 3x^3 - 2x^2 + 5x",
                            "UCLN(36, 48)",
                            "C(10, 3)",
                            "(15+5)*4 - sqrt(81)",
                            "72 km/h",
                        ).forEach { sample ->
                            Surface(
                                onClick = {
                                    onQuickMathInputChange(sample)
                                    onSolveQuickMath()
                                },
                                shape = RoundedCornerShape(999.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                            ) {
                                Text(
                                    text = sample,
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = FormulaMono),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                )
                            }
                        }
                    }

                    AnimatedVisibility(visible = !quickMathResult.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            MarkdownText(
                                markdown = quickMathResult.orEmpty(),
                                modifier = Modifier.padding(12.dp),
                            )
                        }
                    }
                }
            }
        }

        // Search bar
        item {
            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                placeholder = { Text("Tìm tác phẩm Văn, công thức, tu từ (không dấu)...") },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("knowledge_search_input"),
            )
        }

        // Subject filter chips + "Tự thêm"
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(
                    selected = selectedSubject == null && !onlyCustom,
                    onClick = {
                        onOnlyCustomChange(false)
                        onSubjectChange(null)
                    },
                    label = { Text("Tất cả") },
                )
                FilterChip(
                    selected = onlyCustom,
                    onClick = { onOnlyCustomChange(!onlyCustom) },
                    label = {
                        Text(
                            if (userCustomEntries.isNotEmpty()) "Tự thêm (${userCustomEntries.size})"
                            else "Tự thêm"
                        )
                    },
                    modifier = Modifier.testTag("knowledge_chip_custom"),
                )
                subjects.forEach { subj ->
                    FilterChip(
                        selected = selectedSubject == subj,
                        onClick = { onSubjectChange(if (selectedSubject == subj) null else subj) },
                        label = { Text(subj.label) },
                        modifier = Modifier.testTag("knowledge_chip_${subj.name.lowercase()}"),
                    )
                }
            }
        }

        if (entries.isEmpty()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 24.dp, horizontal = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = if (onlyCustom && query.isBlank()) {
                            "Bạn chưa nạp mục kiến thức riêng nào. Bấm \"Mở Studio\" ở trên để tự viết JSON hoặc Markdown nhé!"
                        } else {
                            "Không tìm thấy mục nào khớp với \"$query\". Thử từ khóa như \"tay tien\", \"truyen kieu\", \"tu tu\", \"newton\", \"mol\", \"dao ham\"."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (onlyCustom) {
                        OutlinedButton(onClick = { showCodeStudio = true }) {
                            Text("Mở Studio Nạp Code")
                        }
                    }
                }
            }
        } else {
            items(entries, key = { it.id }) { entry ->
                KnowledgeCard(
                    entry = entry,
                    onSave = { onSaveToNotes(entry) },
                    onAsk = { onAskInChat(entry) },
                    onDeleteCustom = if (entry.isUserCustom) {
                        { onDeleteCustomEntry(entry.id) }
                    } else null,
                )
            }
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
    }
}

@Composable
private fun KnowledgeCard(
    entry: KnowledgeEntity,
    onSave: () -> Unit,
    onAsk: () -> Unit,
    onDeleteCustom: (() -> Unit)? = null,
) {
    var expanded by remember { mutableStateOf(false) }
    val subjectLabel = remember(entry.subject) { StudySubject.fromRaw(entry.subject).label }
    val isLiterature = entry.subject == StudySubject.VAN.name
    val isProseMiddle = isLiterature || entry.subject == StudySubject.MEO_VAT.name || entry.subject == StudySubject.KHAC.name

    Surface(
        onClick = { expanded = !expanded },
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (entry.isUserCustom) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
            else MaterialTheme.colorScheme.outlineVariant,
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                ) {
                    Text(
                        text = subjectLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                ) {
                    Text(
                        text = entry.level,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }
                if (entry.isUserCustom) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                    ) {
                        Text(
                            text = "Code của bạn",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        )
                    }
                }
                Spacer(modifier = Modifier.weight(1f))
                if (onDeleteCustom != null && expanded) {
                    IconButton(
                        onClick = onDeleteCustom,
                        modifier = Modifier.size(32.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = "Xóa mục tự thêm",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
                Icon(
                    imageVector = if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                    contentDescription = if (expanded) "Thu gọn" else "Mở rộng",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = entry.title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = entry.summary,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (entry.formula.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            if (isProseMiddle) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = if (isLiterature) "Dàn ý & luận điểm trọng tâm" else "Khung ghi nhớ",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = entry.formula,
                                        style = MaterialTheme.typography.bodySmall.copy(lineHeight = 20.sp),
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            } else {
                                Text(
                                    text = entry.formula,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontFamily = FormulaMono,
                                        lineHeight = 22.sp,
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier
                                        .horizontalScroll(rememberScrollState())
                                        .padding(12.dp),
                                )
                            }
                        }
                    }
                    Text(
                        text = entry.explanation,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    if (entry.example.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(
                                    text = if (isLiterature) "Dẫn chứng tiêu biểu" else "Ví dụ minh họa",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = entry.example,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        OutlinedButton(
                            onClick = onSave,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(
                                Icons.Outlined.BookmarkAdd,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Lưu ghi chú", maxLines = 1)
                        }
                        TextButton(
                            onClick = onAsk,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(
                                Icons.AutoMirrored.Outlined.Chat,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Hỏi thêm AI", maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}
