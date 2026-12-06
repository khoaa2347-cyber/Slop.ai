package com.example.ui.screens

import android.app.Activity
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.os.Process
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.UserPreferences
import com.example.core.clearUserAppCheckToken
import com.example.core.getActiveAppCheckModeLabel
import com.example.core.getSavedUserAppCheckToken
import com.example.core.hasConfiguredAppCheckDebugToken
import com.example.core.saveUserAppCheckToken
import com.example.data.model.AppThemeMode
import com.example.data.model.OfflineSwitchPolicy
import com.example.data.remote.isFirebaseConfigured
import com.example.ui.components.FirebaseSetupGuideSheet
import com.example.ui.theme.FormulaMono
import com.example.ui.theme.LocalStatusColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(
    prefs: UserPreferences,
    isNetworkConnected: Boolean,
    isEffectiveOffline: Boolean,
    onSelectTheme: (AppThemeMode) -> Unit,
    onSelectOfflinePolicy: (OfflineSwitchPolicy) -> Unit,
    onToggleManualOffline: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val statusColors = LocalStatusColors.current
    val firebaseReady = remember(context) { isFirebaseConfigured(context) }
    var showFirebaseGuide by remember { mutableStateOf(false) }

    var savedUserToken by remember(context) { mutableStateOf(getSavedUserAppCheckToken(context)) }
    var tokenInput by remember(context) { mutableStateOf(savedUserToken) }
    var hasDebugToken by remember(context) { mutableStateOf(hasConfiguredAppCheckDebugToken(context)) }
    var appCheckStatusLabel by remember(context) { mutableStateOf(getActiveAppCheckModeLabel(context)) }

    fun relaunchApp() {
        val launchIntent = context.packageManager.getLaunchIntentForPackage(context.packageName)
        if (launchIntent != null) {
            launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
            context.startActivity(launchIntent)
            (context as? Activity)?.finishAffinity()
            Handler(Looper.getMainLooper()).postDelayed({
                Process.killProcess(Process.myPid())
            }, 250L)
        }
    }

    if (showFirebaseGuide) {
        FirebaseSetupGuideSheet(
            isFirebaseReady = firebaseReady,
            onDismiss = { showFirebaseGuide = false },
        )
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
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = "Cài đặt & Chế độ mạng",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )

            // Theme selector
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Giao diện hiển thị",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    AppThemeMode.entries.forEach { mode ->
                        FilterChip(
                            selected = prefs.themeMode == mode,
                            onClick = { onSelectTheme(mode) },
                            label = { Text(mode.label) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            // Manual Offline toggle
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Ép dùng chế độ Ngoại tuyến",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = if (isNetworkConnected)
                                "Trạng thái mạng: Đang có internet"
                            else
                                "Trạng thái mạng: Không có kết nối",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Switch(
                        checked = isEffectiveOffline,
                        onCheckedChange = { onToggleManualOffline() },
                    )
                }
            }

            // Offline switching policy (combined 1 + 2 + 3)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Khi thiết bị mất kết nối mạng",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OfflineSwitchPolicy.entries.forEach { policy ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (prefs.offlinePolicy == policy)
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                        else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectOfflinePolicy(policy) },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(
                                selected = prefs.offlinePolicy == policy,
                                onClick = { onSelectOfflinePolicy(policy) },
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = policy.label,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = policy.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }

            // Firebase / Online AI configuration status & guide
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (firebaseReady) "Firebase: Đã cấu hình" else "Firebase: Chưa kèm google-services.json",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = if (firebaseReady)
                                "Sẵn sàng đăng nhập Google & Gemini Search trực tuyến."
                            else
                                "Đang dùng Wikipedia Wi-Fi & chế độ Ngoại tuyến.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    TextButton(
                        onClick = { showFirebaseGuide = true },
                        modifier = Modifier.testTag("settings_firebase_guide_button"),
                    ) {
                        Text("Hướng dẫn")
                    }
                }
            }

            // App Check Debug Token input for sideloaded debug APKs on real devices
            if (firebaseReady) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "Mã App Check (mở khoá Gemini trên APK)",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = appCheckStatusLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (hasDebugToken) statusColors.onlineText else statusColors.offlineText,
                        )
                        Text(
                            text = "Nếu gặp lỗi \"App Check token is invalid\", hãy dán mã FIREBASE_APPCHECK_DEBUG_TOKEN (copy từ AI Studio → Settings → Secrets) vào đây:",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        OutlinedTextField(
                            value = tokenInput,
                            onValueChange = { tokenInput = it },
                            placeholder = { Text("xxxxxxxx-xxxx-xxxx-xxxx-xxxxxxxxxxxx") },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FormulaMono),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_appcheck_token_input"),
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Button(
                                onClick = {
                                    if (saveUserAppCheckToken(context, tokenInput)) {
                                        savedUserToken = tokenInput.trim()
                                        hasDebugToken = true
                                        appCheckStatusLabel = getActiveAppCheckModeLabel(context)
                                        Toast.makeText(
                                            context,
                                            "Đã lưu mã App Check. Đang khởi động lại...",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                        relaunchApp()
                                    } else {
                                        Toast.makeText(
                                            context,
                                            "Mã token chưa hợp lệ (quá ngắn).",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                },
                                enabled = tokenInput.trim().length >= 16,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("settings_save_appcheck_button"),
                            ) {
                                Text("Lưu & khởi động lại")
                            }
                            if (savedUserToken.isNotEmpty()) {
                                TextButton(
                                    onClick = {
                                        clearUserAppCheckToken(context)
                                        savedUserToken = ""
                                        tokenInput = ""
                                        hasDebugToken = hasConfiguredAppCheckDebugToken(context)
                                        appCheckStatusLabel = getActiveAppCheckModeLabel(context)
                                        Toast.makeText(
                                            context,
                                            "Đã xoá mã App Check. Đang khởi động lại...",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                        relaunchApp()
                                    },
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("settings_clear_appcheck_button"),
                                ) {
                                    Text("Xoá")
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}
