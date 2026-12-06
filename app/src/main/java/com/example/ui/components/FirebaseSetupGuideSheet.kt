package com.example.ui.components

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.ui.theme.FormulaMono
import com.example.ui.theme.LocalStatusColors

/**
 * Friendly in-app bottom sheet guiding users step-by-step on how to enable
 * Firebase (Google Sign-In + online Gemini Search) when installing an APK built on GitHub Actions.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FirebaseSetupGuideSheet(
    isFirebaseReady: Boolean,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val statusColors = LocalStatusColors.current

    fun copyText(label: String, value: String) {
        clipboard.setText(AnnotatedString(value))
        Toast.makeText(context, "Đã sao chép $label", Toast.LENGTH_SHORT).show()
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = "Hướng dẫn bật AI Trực tuyến & Đăng nhập Google",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )

            // Current status banner
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (isFirebaseReady) statusColors.onlineBg else statusColors.offlineBg,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = if (isFirebaseReady) Icons.Outlined.CheckCircle else Icons.Outlined.CloudOff,
                        contentDescription = null,
                        tint = if (isFirebaseReady) statusColors.onlineText else statusColors.offlineText,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = if (isFirebaseReady) {
                            "Bản APK này đã có sẵn google-services.json. Bạn có thể đăng nhập Google và dùng Gemini Search bình thường."
                        } else {
                            "Bản APK này chưa kèm tệp google-services.json (AI Studio tự ẩn tệp này khi đẩy lên GitHub để bảo mật). Chế độ Ngoại tuyến, giải toán Casio & OCR vẫn hoạt động bình thường."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isFirebaseReady) statusColors.onlineText else statusColors.offlineText,
                    )
                }
            }

            // Option 1: AI Studio direct APK
            GuideStepCard(
                badge = "Cách 1 · Nhanh nhất (Khuyên dùng)",
                title = "Xuất APK trực tiếp trong AI Studio",
                steps = listOf(
                    "Mở dự án Gia Sư AI trên Google AI Studio.",
                    "Nhấn vào biểu tượng Cài đặt (Settings) ở góc trên.",
                    "Chọn tạo/tải APK — bản này đã đính kèm sẵn google-services.json và đúng chữ ký SHA-1 để đăng nhập Google ngay.",
                ),
            )

            // Option 2: GitHub Actions Secret
            GuideStepCard(
                badge = "Cách 2 · Build tự động trên GitHub",
                title = "Thêm Secret vào GitHub Actions",
                steps = listOf(
                    "Trong trình xem file của AI Studio, mở app/google-services.json và sao chép toàn bộ nội dung.",
                    "Vào repo GitHub → Settings → Secrets and variables → Actions → New repository secret.",
                    "Tạo secret tên GOOGLE_SERVICES_JSON và dán nội dung vừa sao chép vào.",
                    "Để mở khoá Gemini & Tạo ảnh không bị lỗi App Check: sao chép FIREBASE_APPCHECK_DEBUG_TOKEN trong AI Studio → Settings → Secrets rồi tạo secret cùng tên trên GitHub (hoặc dán thẳng vào Cài đặt → Mã App Check ngay trong app).",
                    "(Tuỳ chọn cho Đăng nhập Google) Thêm secret DEBUG_KEYSTORE_BASE64 từ file debug.keystore.base64.",
                    "Chạy lại workflow Build Android APK rồi tải file GiaSuAI-debug.apk mới ở mục Releases.",
                ),
            )

            // Quick copy helpers
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Sao chép nhanh tên Secret & mã gói",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                CopyableValueRow(
                    label = "Secret Firebase",
                    value = "GOOGLE_SERVICES_JSON",
                    onCopy = { copyText("GOOGLE_SERVICES_JSON", "GOOGLE_SERVICES_JSON") },
                )
                CopyableValueRow(
                    label = "Secret App Check (Gemini AI)",
                    value = "FIREBASE_APPCHECK_DEBUG_TOKEN",
                    onCopy = { copyText("FIREBASE_APPCHECK_DEBUG_TOKEN", "FIREBASE_APPCHECK_DEBUG_TOKEN") },
                )
                CopyableValueRow(
                    label = "Secret Keystore",
                    value = "DEBUG_KEYSTORE_BASE64",
                    onCopy = { copyText("DEBUG_KEYSTORE_BASE64", "DEBUG_KEYSTORE_BASE64") },
                )
                CopyableValueRow(
                    label = "Package ID",
                    value = BuildConfig.APPLICATION_ID,
                    onCopy = { copyText("Package ID", BuildConfig.APPLICATION_ID) },
                )
            }

            Button(
                onClick = onDismiss,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("close_firebase_guide_button"),
            ) {
                Text("Đã hiểu")
            }

            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}

@Composable
private fun GuideStepCard(
    badge: String,
    title: String,
    steps: List<String>,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = badge,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(2.dp))
            steps.forEachIndexed { idx, step ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top,
                ) {
                    Text(
                        text = "${idx + 1}.",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.width(18.dp),
                    )
                    Text(
                        text = step,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun CopyableValueRow(
    label: String,
    value: String,
    onCopy: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = FormulaMono),
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            IconButton(
                onClick = onCopy,
                modifier = Modifier.size(40.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.ContentCopy,
                    contentDescription = "Sao chép $label",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}
