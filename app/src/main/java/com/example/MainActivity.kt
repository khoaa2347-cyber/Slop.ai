package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.core.PreferencesRepository
import com.example.core.UserPreferences
import com.example.core.configureAppCheck
import com.example.data.model.AiChatMode
import com.example.data.model.AppDestination
import com.example.data.model.StudySubject
import com.example.data.remote.attemptAutoSignIn
import com.example.data.remote.isFirebaseConfigured
import com.example.data.remote.signOutGoogle
import com.example.ui.components.NavigationDrawerContent
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.ImageStudioScreen
import com.example.ui.screens.KnowledgeScreen
import com.example.ui.screens.NotesScreen
import com.example.ui.screens.SettingsSheet
import com.example.ui.theme.GiaSuAiTheme
import com.example.ui.theme.LocalStatusColors
import com.example.viewmodel.ImageStudioViewModel
import com.example.viewmodel.MainViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1 (MANDATORY): Configure Firebase App Check with launch intent before any UI or Firebase call
        configureAppCheck(this, intent)

        enableEdgeToEdge()

        setContent {
            val context = LocalContext.current
            val prefsRepo = remember(context) { PreferencesRepository(context) }
            val prefs by prefsRepo.preferences.collectAsStateWithLifecycle(initialValue = UserPreferences())

            GiaSuAiTheme(themeMode = prefs.themeMode) {
                Surface(
                    color = MaterialTheme.colorScheme.background,
                    modifier = Modifier.fillMaxSize(),
                ) {
                    AppRoot()
                }
            }
        }
    }
}

@Composable
private fun AppRoot() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val firebaseReady = remember(context) { isFirebaseConfigured(context) }
    var currentUser by remember {
        mutableStateOf(if (firebaseReady) Firebase.auth.currentUser else null)
    }
    // Zero-setup launch: open Chat workspace immediately without blocking on login screen.
    // Google Sign-In remains optional from the navigation drawer for Firestore cloud sync.
    var showAuthScreen by remember { mutableStateOf(false) }

    DisposableEffect(firebaseReady) {
        if (!firebaseReady) {
            return@DisposableEffect onDispose {}
        }
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
            if (auth.currentUser != null) {
                showAuthScreen = false
            }
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    // Attempt silent auto sign-in once on startup (single GetGoogleIdOption per request)
    LaunchedEffect(firebaseReady) {
        if (firebaseReady && Firebase.auth.currentUser == null) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = { currentUser = Firebase.auth.currentUser },
                onUnauthenticated = { /* Stay smoothly in instant workspace */ },
                scope = scope,
            )
        }
    }

    val signedInUser = currentUser
    when {
        signedInUser != null -> {
            val uid = signedInUser.uid
            key(uid) {
                val mainVm: MainViewModel = viewModel(
                    key = uid,
                    factory = MainViewModel.provideFactory(context, uid),
                )
                val imageVm: ImageStudioViewModel = viewModel(
                    key = "img_$uid",
                    factory = ImageStudioViewModel.provideFactory(context),
                )
                MainWorkspaceShell(
                    mainVm = mainVm,
                    imageVm = imageVm,
                    userDisplayName = signedInUser.displayName,
                    userEmail = signedInUser.email,
                    onAuthAction = {
                        signOutGoogle(
                            credentialManager = credentialManager,
                            scope = scope,
                            onSignOutComplete = {
                                showAuthScreen = false
                                currentUser = null
                            },
                        )
                    },
                )
            }
        }
        showAuthScreen -> {
            BackHandler { showAuthScreen = false }
            AuthScreen(
                onAuthSuccess = {
                    currentUser = if (firebaseReady) Firebase.auth.currentUser else null
                    showAuthScreen = false
                },
                onContinueOffline = { showAuthScreen = false },
            )
        }
        else -> {
            key("instant_local_workspace") {
                val mainVm: MainViewModel = viewModel(
                    key = "instant_local_workspace",
                    factory = MainViewModel.provideFactory(context, userId = null),
                )
                val imageVm: ImageStudioViewModel = viewModel(
                    key = "img_instant",
                    factory = ImageStudioViewModel.provideFactory(context),
                )
                MainWorkspaceShell(
                    mainVm = mainVm,
                    imageVm = imageVm,
                    userDisplayName = null,
                    userEmail = null,
                    onAuthAction = { showAuthScreen = true },
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MainWorkspaceShell(
    mainVm: MainViewModel,
    imageVm: ImageStudioViewModel,
    userDisplayName: String?,
    userEmail: String?,
    onAuthAction: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val snackbarHostState = remember { SnackbarHostState() }
    val statusColors = LocalStatusColors.current

    val destination by mainVm.destination.collectAsStateWithLifecycle()
    val sessions by mainVm.chatSessions.collectAsStateWithLifecycle()
    val selectedChatId by mainVm.selectedChatId.collectAsStateWithLifecycle()
    val messages by mainVm.activeMessages.collectAsStateWithLifecycle()
    val streamingState by mainVm.streamingState.collectAsStateWithLifecycle()
    val selectedMode by mainVm.selectedAiMode.collectAsStateWithLifecycle()
    val pendingAttachment by mainVm.pendingAttachment.collectAsStateWithLifecycle()
    val isConnected by mainVm.isNetworkConnected.collectAsStateWithLifecycle()
    val isEffectiveOffline by mainVm.isEffectiveOffline.collectAsStateWithLifecycle()
    val prefs by mainVm.userPreferences.collectAsStateWithLifecycle()
    val offlineBannerDismissed by mainVm.offlineBannerDismissed.collectAsStateWithLifecycle()
    val showOfflineDialog by mainVm.showOfflineConfirmDialog.collectAsStateWithLifecycle()
    val snackbarMsg by mainVm.snackbarMessage.collectAsStateWithLifecycle()
    val dataError by mainVm.dataErrorMessage.collectAsStateWithLifecycle()
    val speakingId by mainVm.ttsHelper.speakingMessageId.collectAsStateWithLifecycle()

    val knowledgeEntries by mainVm.filteredKnowledge.collectAsStateWithLifecycle()
    val userCustomKnowledge by mainVm.userCustomKnowledge.collectAsStateWithLifecycle()
    val knowledgeQuery by mainVm.knowledgeQuery.collectAsStateWithLifecycle()
    val knowledgeSubject by mainVm.knowledgeSubject.collectAsStateWithLifecycle()
    val knowledgeOnlyCustom by mainVm.knowledgeOnlyCustom.collectAsStateWithLifecycle()
    val quickMathInput by mainVm.quickMathInput.collectAsStateWithLifecycle()
    val quickMathResult by mainVm.quickMathResult.collectAsStateWithLifecycle()
    val studyNotes by mainVm.studyNotes.collectAsStateWithLifecycle()

    var showSettingsSheet by remember { mutableStateOf(false) }
    var showModeDropdown by remember { mutableStateOf(false) }

    LaunchedEffect(snackbarMsg) {
        val msg = snackbarMsg
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            mainVm.clearSnackbar()
        }
    }

    LaunchedEffect(dataError) {
        val err = dataError
        if (!err.isNullOrBlank()) {
            snackbarHostState.showSnackbar(err)
            mainVm.clearDataError()
        }
    }

    // Handle system Back cleanly for drawer and secondary screens
    BackHandler(enabled = drawerState.isOpen) {
        scope.launch { drawerState.close() }
    }
    BackHandler(enabled = !drawerState.isOpen && destination != AppDestination.CHAT) {
        mainVm.navigateTo(AppDestination.CHAT)
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            NavigationDrawerContent(
                currentDestination = destination,
                sessions = sessions,
                selectedChatId = selectedChatId,
                userDisplayName = userDisplayName,
                userEmail = userEmail,
                isSignedIn = mainVm.isSignedIn,
                onNewChat = {
                    mainVm.startNewChat()
                    scope.launch { drawerState.close() }
                },
                onNavigate = { dest ->
                    mainVm.navigateTo(dest)
                    scope.launch { drawerState.close() }
                },
                onSelectChat = { session ->
                    mainVm.selectChat(session)
                    scope.launch { drawerState.close() }
                },
                onDeleteChat = mainVm::deleteChat,
                onOpenSettings = {
                    scope.launch { drawerState.close() }
                    showSettingsSheet = true
                },
                onAuthAction = {
                    scope.launch { drawerState.close() }
                    onAuthAction()
                },
            )
        },
    ) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                CenterAlignedTopAppBar(
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                    ),
                    navigationIcon = {
                        IconButton(
                            onClick = { scope.launch { drawerState.open() } },
                            modifier = Modifier.testTag("open_drawer_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Menu,
                                contentDescription = "Mở thanh điều hướng",
                            )
                        }
                    },
                    title = {
                        if (destination == AppDestination.CHAT) {
                            Box {
                                Surface(
                                    onClick = { showModeDropdown = true },
                                    shape = RoundedCornerShape(999.dp),
                                    color = MaterialTheme.colorScheme.background,
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = if (isEffectiveOffline) "Gia Sư · Offline"
                                            else "Gia Sư · ${selectedMode.shortLabel}",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onBackground,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Icon(
                                            imageVector = Icons.Default.KeyboardArrowDown,
                                            contentDescription = "Chọn chế độ AI",
                                            modifier = Modifier.size(18.dp),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                                DropdownMenu(
                                    expanded = showModeDropdown,
                                    onDismissRequest = { showModeDropdown = false },
                                ) {
                                    AiChatMode.entries.forEach { mode ->
                                        DropdownMenuItem(
                                            text = {
                                                Column {
                                                    Text(mode.label, style = MaterialTheme.typography.titleSmall)
                                                    Text(
                                                        mode.description,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    )
                                                }
                                            },
                                            onClick = {
                                                showModeDropdown = false
                                                mainVm.setAiMode(mode)
                                            },
                                        )
                                    }
                                }
                            }
                        } else {
                            Text(
                                text = destination.label,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    },
                    actions = {
                        // Live Online / Offline quick toggle pill
                        Surface(
                            onClick = { mainVm.toggleManualOffline() },
                            shape = RoundedCornerShape(999.dp),
                            color = if (isEffectiveOffline) statusColors.offlineBg else statusColors.onlineBg,
                            border = BorderStroke(
                                1.dp,
                                (if (isEffectiveOffline) statusColors.offlineText else statusColors.onlineText)
                                    .copy(alpha = 0.25f)
                            ),
                            modifier = Modifier
                                .padding(end = if (destination == AppDestination.CHAT) 2.dp else 10.dp)
                                .testTag("offline_toggle_pill"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (isEffectiveOffline) statusColors.offlineText
                                            else statusColors.onlineText
                                        )
                                )
                                Text(
                                    text = if (isEffectiveOffline) "Offline" else "Online",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isEffectiveOffline) statusColors.offlineText
                                    else statusColors.onlineText,
                                )
                            }
                        }

                        if (destination == AppDestination.CHAT) {
                            IconButton(
                                onClick = { mainVm.startNewChat() },
                                modifier = Modifier.testTag("top_new_chat_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.EditNote,
                                    contentDescription = "Cuộc trò chuyện mới",
                                )
                            }
                        }
                    },
                )
            },
        ) { innerPadding ->
            val contentModifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)

            when (destination) {
                AppDestination.CHAT -> ChatScreen(
                    messages = messages,
                    streamingState = streamingState,
                    selectedMode = selectedMode,
                    isNetworkConnected = isConnected,
                    isEffectiveOffline = isEffectiveOffline,
                    offlineBannerDismissed = offlineBannerDismissed,
                    pendingAttachment = pendingAttachment,
                    speakingMessageId = speakingId,
                    onSelectMode = mainVm::setAiMode,
                    onSetAttachment = mainVm::setPendingAttachment,
                    onSendMessage = mainVm::sendMessage,
                    onStopGeneration = mainVm::stopGeneration,
                    onToggleSpeak = { msg -> mainVm.ttsHelper.toggleSpeak(msg.id, msg.text) },
                    onSaveMessageToNote = { title, body, subj ->
                        mainVm.saveNote(title, body, subj, existingNoteId = null)
                    },
                    onDismissOfflineBanner = mainVm::dismissOfflineBanner,
                    onToggleManualOffline = mainVm::toggleManualOffline,
                    onShowMessage = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } },
                    modifier = contentModifier,
                )
                AppDestination.KNOWLEDGE -> KnowledgeScreen(
                    entries = knowledgeEntries,
                    userCustomEntries = userCustomKnowledge,
                    aiProfile = prefs.customAiProfile,
                    query = knowledgeQuery,
                    selectedSubject = knowledgeSubject,
                    onlyCustom = knowledgeOnlyCustom,
                    quickMathInput = quickMathInput,
                    quickMathResult = quickMathResult,
                    onQueryChange = mainVm::setKnowledgeQuery,
                    onSubjectChange = mainVm::setKnowledgeSubject,
                    onOnlyCustomChange = mainVm::setKnowledgeOnlyCustom,
                    onQuickMathInputChange = mainVm::setQuickMathInput,
                    onSolveQuickMath = mainVm::solveQuickMath,
                    onImportCustomCode = mainVm::importCustomDataCode,
                    onDeleteCustomEntry = mainVm::deleteUserKnowledgeEntry,
                    onClearAiProfile = mainVm::clearCustomAiProfile,
                    onClearAllCustomData = mainVm::clearAllUserCustomData,
                    onBuildExportJson = mainVm::exportCustomDataJson,
                    onSaveToNotes = { entry ->
                        val body = buildString {
                            appendLine(entry.summary)
                            if (entry.formula.isNotBlank()) {
                                appendLine("```")
                                appendLine(entry.formula)
                                appendLine("```")
                            }
                            appendLine(entry.explanation)
                            if (entry.example.isNotBlank()) {
                                appendLine("**Ví dụ:** ${entry.example}")
                            }
                        }
                        mainVm.saveNote(
                            title = entry.title,
                            content = body.trim(),
                            subject = StudySubject.fromRaw(entry.subject),
                        )
                    },
                    onAskInChat = mainVm::askFromKnowledge,
                    modifier = contentModifier,
                )
                AppDestination.IMAGE_STUDIO -> ImageStudioScreen(
                    viewModel = imageVm,
                    isEffectiveOffline = isEffectiveOffline,
                    modifier = contentModifier,
                )
                AppDestination.NOTES -> NotesScreen(
                    notes = studyNotes,
                    isSignedIn = mainVm.isSignedIn,
                    onSaveNote = mainVm::saveNote,
                    onTogglePin = mainVm::toggleNotePin,
                    onDeleteNote = mainVm::deleteNote,
                    modifier = contentModifier,
                )
            }
        }
    }

    if (showSettingsSheet) {
        SettingsSheet(
            prefs = prefs,
            isNetworkConnected = isConnected,
            isEffectiveOffline = isEffectiveOffline,
            onSelectTheme = mainVm::setThemeMode,
            onSelectOfflinePolicy = mainVm::setOfflinePolicy,
            onToggleManualOffline = mainVm::toggleManualOffline,
            onDismiss = { showSettingsSheet = false },
        )
    }

    if (showOfflineDialog) {
        AlertDialog(
            onDismissRequest = mainVm::dismissOfflineConfirmDialog,
            title = { Text("Mất kết nối internet") },
            text = {
                Text(
                    "Thiết bị hiện không có mạng nên không thể tra cứu Google Search. " +
                        "Bạn có muốn chuyển sang chế độ Ngoại tuyến để dùng kho kiến thức Toán–Lý–Hóa–Sinh, giải toán từng bước và quét ảnh OCR cục bộ không?"
                )
            },
            confirmButton = {
                Button(onClick = mainVm::confirmSwitchToOffline) {
                    Text("Dùng dữ liệu cục bộ")
                }
            },
            dismissButton = {
                TextButton(onClick = mainVm::dismissOfflineConfirmDialog) {
                    Text("Để sau")
                }
            },
        )
    }
}
