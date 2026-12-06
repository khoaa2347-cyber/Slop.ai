package com.example.viewmodel

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.core.NetworkMonitor
import com.example.core.PreferencesRepository
import com.example.core.TtsHelper
import com.example.core.UserPreferences
import com.example.data.local.AppDatabase
import com.example.data.local.KnowledgeEntity
import com.example.data.local.LocalChatEntity
import com.example.data.local.LocalMessageEntity
import com.example.data.local.LocalNoteEntity
import com.example.data.local.LocalWorkspaceDao
import com.example.data.model.AiChatMode
import com.example.data.model.AppDestination
import com.example.data.model.AppThemeMode
import com.example.data.model.MessageModeTag
import com.example.data.model.OfflineSwitchPolicy
import com.example.data.model.PendingAttachment
import com.example.data.model.StudySubject
import com.example.data.model.UiChatMessage
import com.example.data.model.UiChatSession
import com.example.data.model.UiStudyNote
import com.example.data.remote.FirestoreRepository
import com.example.data.remote.FreeWebSearchRepository
import com.example.data.remote.GeminiAiRepository
import com.example.data.remote.isFirebaseConfigured
import com.example.offline.MathSolverEngine
import com.example.offline.OfflineTutorEngine
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

private const val TAG = "MainViewModel"

sealed interface StreamingState {
    data object Idle : StreamingState
    data class Thinking(val label: String) : StreamingState
    data class Streaming(val partialText: String, val modeTag: MessageModeTag) : StreamingState
    data class Error(val message: String) : StreamingState
}

data class PendingOfflineSend(
    val prompt: String,
    val attachment: PendingAttachment?,
)

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(
    private val appContext: Context,
    val currentUserId: String?, // null = guest offline mode (ZERO Firestore reads/writes)
    private val firestoreRepo: FirestoreRepository?,
    private val localDao: LocalWorkspaceDao,
    private val geminiRepo: GeminiAiRepository,
    private val offlineTutor: OfflineTutorEngine,
    private val networkMonitor: NetworkMonitor,
    private val prefsRepo: PreferencesRepository,
    val ttsHelper: TtsHelper,
) : ViewModel() {

    private val freeWebSearch = FreeWebSearchRepository()

    val isFirebaseReady: Boolean = isFirebaseConfigured(appContext)
    val isSignedIn: Boolean = isFirebaseReady && !currentUserId.isNullOrBlank() && firestoreRepo != null

    private val _destination = MutableStateFlow(AppDestination.CHAT)
    val destination: StateFlow<AppDestination> = _destination.asStateFlow()

    private val _selectedChatId = MutableStateFlow<String?>(null)
    val selectedChatId: StateFlow<String?> = _selectedChatId.asStateFlow()

    // Zero-setup default: start directly in Online Search mode whenever Wi-Fi/internet is available
    private val _selectedAiMode = MutableStateFlow(
        if (networkMonitor.isCurrentlyConnected()) AiChatMode.SEARCH else AiChatMode.OFFLINE
    )
    val selectedAiMode: StateFlow<AiChatMode> = _selectedAiMode.asStateFlow()

    private val _pendingAttachment = MutableStateFlow<PendingAttachment?>(null)
    val pendingAttachment: StateFlow<PendingAttachment?> = _pendingAttachment.asStateFlow()

    private val _streamingState = MutableStateFlow<StreamingState>(StreamingState.Idle)
    val streamingState: StateFlow<StreamingState> = _streamingState.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private val _dataErrorMessage = MutableStateFlow<String?>(null)
    val dataErrorMessage: StateFlow<String?> = _dataErrorMessage.asStateFlow()

    private val _localCitations = MutableStateFlow<Map<String, List<com.example.data.model.Citation>>>(emptyMap())

    private val _showOfflineConfirmDialog = MutableStateFlow(false)
    val showOfflineConfirmDialog: StateFlow<Boolean> = _showOfflineConfirmDialog.asStateFlow()

    private val _pendingOfflineSend = MutableStateFlow<PendingOfflineSend?>(null)
    val pendingOfflineSend: StateFlow<PendingOfflineSend?> = _pendingOfflineSend.asStateFlow()

    private val _offlineBannerDismissed = MutableStateFlow(false)
    val offlineBannerDismissed: StateFlow<Boolean> = _offlineBannerDismissed.asStateFlow()

    private var activeGenerationJob: Job? = null
    private var previousConnected: Boolean? = null

    val isNetworkConnected: StateFlow<Boolean> = networkMonitor.isConnected
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = networkMonitor.isCurrentlyConnected(),
        )

    val userPreferences: StateFlow<UserPreferences> = prefsRepo.preferences
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UserPreferences(),
        )

    /**
     * Effective offline status combining:
     * 1. Manual toggle in top bar
     * 2. Auto switch on network drop (when policy == AUTO)
     * 3. Selected OFFLINE mode chip
     */
    val isEffectiveOffline: StateFlow<Boolean> = combine(
        isNetworkConnected,
        userPreferences,
        _selectedAiMode,
    ) { connected, prefs, mode ->
        when {
            prefs.manualOfflineEnabled -> true
            mode == AiChatMode.OFFLINE -> true
            !connected && prefs.offlinePolicy == OfflineSwitchPolicy.AUTO -> true
            else -> false
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = !networkMonitor.isCurrentlyConnected(),
    )

    // --- Chats Stream (Firestore when signed in, Room when guest/offline) ---
    val chatSessions: StateFlow<List<UiChatSession>> = if (isSignedIn && firestoreRepo != null && currentUserId != null) {
        firestoreRepo.observeChats(currentUserId)
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                _dataErrorMessage.value = (fsErr ?: error).localizedMessage ?: "Không thể đồng bộ lịch sử chat."
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
    } else {
        localDao.observeChats()
            .map { list ->
                list.map {
                    UiChatSession(
                        id = it.id,
                        title = it.title,
                        mode = AiChatMode.fromRaw(it.mode),
                        lastMessagePreview = it.lastMessagePreview,
                        updatedAtMillis = it.updatedAtMillis,
                        isLocalOnly = true,
                    )
                }
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
    }

    // --- Messages Stream for active chat ---
    val activeMessages: StateFlow<List<UiChatMessage>> = _selectedChatId
        .flatMapLatest { chatId ->
            if (chatId.isNullOrBlank()) {
                flowOf(emptyList())
            } else if (isSignedIn && firestoreRepo != null && currentUserId != null) {
                firestoreRepo.observeMessages(currentUserId, chatId)
                    .catch { error ->
                        val fsErr = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (fsErr == null && error is CancellationException) throw error
                        _dataErrorMessage.value = (fsErr ?: error).localizedMessage ?: "Không thể tải tin nhắn."
                        emit(emptyList())
                    }
            } else {
                combine(localDao.observeMessages(chatId), _localCitations) { list, citeMap ->
                    list.map {
                        UiChatMessage(
                            id = it.id,
                            role = it.role,
                            text = it.text,
                            modeTag = MessageModeTag.fromRaw(it.modeTag),
                            citations = citeMap[it.id].orEmpty(),
                            attachmentLabel = it.attachmentLabel,
                            createdAtMillis = it.createdAtMillis,
                        )
                    }
                }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    // --- Study Notes Stream ---
    val studyNotes: StateFlow<List<UiStudyNote>> = if (isSignedIn && firestoreRepo != null && currentUserId != null) {
        firestoreRepo.observeNotes(currentUserId)
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                _dataErrorMessage.value = (fsErr ?: error).localizedMessage ?: "Không thể tải ghi chú."
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
    } else {
        localDao.observeNotes().map { list ->
            list.map {
                UiStudyNote(
                    id = it.id,
                    title = it.title,
                    content = it.content,
                    subject = StudySubject.fromRaw(it.subject),
                    pinned = it.pinned,
                    updatedAtMillis = it.updatedAtMillis,
                    isLocalOnly = true,
                )
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
    }

    // --- Offline Knowledge Base ---
    private val _knowledgeQuery = MutableStateFlow("")
    val knowledgeQuery: StateFlow<String> = _knowledgeQuery.asStateFlow()

    private val _knowledgeSubject = MutableStateFlow<StudySubject?>(null)
    val knowledgeSubject: StateFlow<StudySubject?> = _knowledgeSubject.asStateFlow()

    private val _knowledgeOnlyCustom = MutableStateFlow(false)
    val knowledgeOnlyCustom: StateFlow<Boolean> = _knowledgeOnlyCustom.asStateFlow()

    private val _quickMathInput = MutableStateFlow("")
    val quickMathInput: StateFlow<String> = _quickMathInput.asStateFlow()

    private val _quickMathResult = MutableStateFlow<String?>(null)
    val quickMathResult: StateFlow<String?> = _quickMathResult.asStateFlow()

    val userCustomKnowledge: StateFlow<List<KnowledgeEntity>> = offlineTutor.userCustomEntries
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val filteredKnowledge: StateFlow<List<KnowledgeEntity>> = combine(
        offlineTutor.allEntries,
        _knowledgeQuery,
        _knowledgeSubject,
        _knowledgeOnlyCustom,
    ) { _, query, subject, onlyCustom ->
        offlineTutor.searchKnowledge(query, subject, onlyCustom)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    init {
        viewModelScope.launch {
            offlineTutor.ensureSeeded()
        }
        // Watch network drops for combined Auto + Ask-First + Banner UX
        viewModelScope.launch {
            isNetworkConnected.collect { connected ->
                val prev = previousConnected
                previousConnected = connected
                if (prev == true && !connected) {
                    _offlineBannerDismissed.value = false
                    val policy = userPreferences.value.offlinePolicy
                    when (policy) {
                        OfflineSwitchPolicy.AUTO -> {
                            _snackbarMessage.value = "Mất kết nối mạng — đã tự động chuyển sang chế độ Ngoại tuyến."
                        }
                        OfflineSwitchPolicy.ASK_FIRST -> {
                            if (!userPreferences.value.manualOfflineEnabled) {
                                _showOfflineConfirmDialog.value = true
                            }
                        }
                        OfflineSwitchPolicy.MANUAL -> {
                            _snackbarMessage.value = "Mất kết nối mạng. Bạn có thể bật công tắc Ngoại tuyến trên thanh đầu."
                        }
                    }
                } else if (prev == false && connected) {
                    _showOfflineConfirmDialog.value = false
                    if (!userPreferences.value.manualOfflineEnabled) {
                        _snackbarMessage.value = "Đã có mạng trở lại — sẵn sàng tra cứu Google Search."
                    }
                }
            }
        }
    }

    // ==================== NAVIGATION & PREFS ====================

    fun navigateTo(dest: AppDestination) {
        _destination.value = dest
    }

    fun startNewChat() {
        stopGeneration()
        _selectedChatId.value = null
        _pendingAttachment.value = null
        _streamingState.value = StreamingState.Idle
        _destination.value = AppDestination.CHAT
    }

    fun selectChat(session: UiChatSession) {
        stopGeneration()
        _selectedChatId.value = session.id
        if (session.mode != AiChatMode.OFFLINE || isEffectiveOffline.value) {
            _selectedAiMode.value = session.mode
        }
        _streamingState.value = StreamingState.Idle
        _destination.value = AppDestination.CHAT
    }

    fun deleteChat(chatId: String) {
        viewModelScope.launch {
            if (_selectedChatId.value == chatId) {
                _selectedChatId.value = null
            }
            if (isSignedIn && firestoreRepo != null) {
                firestoreRepo.deleteChat(chatId).onFailure {
                    _snackbarMessage.value = "Không thể xóa cuộc trò chuyện: ${it.localizedMessage}"
                }
            } else {
                localDao.deleteMessagesForChat(chatId)
                localDao.deleteChat(chatId)
            }
        }
    }

    fun setAiMode(mode: AiChatMode) {
        _selectedAiMode.value = mode
        viewModelScope.launch {
            if (mode == AiChatMode.OFFLINE) {
                prefsRepo.setManualOffline(true)
            } else {
                prefsRepo.setManualOffline(false)
            }
        }
    }

    fun toggleManualOffline() {
        viewModelScope.launch {
            val next = !isEffectiveOffline.value
            if (!next && !isNetworkConnected.value) {
                _snackbarMessage.value = "Thiết bị hiện không có internet."
                return@launch
            }
            prefsRepo.setManualOffline(next)
            if (next) {
                _selectedAiMode.value = AiChatMode.OFFLINE
            } else if (_selectedAiMode.value == AiChatMode.OFFLINE) {
                _selectedAiMode.value = AiChatMode.SEARCH
            }
        }
    }

    fun confirmSwitchToOffline() {
        _showOfflineConfirmDialog.value = false
        viewModelScope.launch {
            prefsRepo.setManualOffline(true)
            _selectedAiMode.value = AiChatMode.OFFLINE
            val pending = _pendingOfflineSend.value
            _pendingOfflineSend.value = null
            if (pending != null) {
                executeSend(pending.prompt, pending.attachment, forceOffline = true)
            }
        }
    }

    fun dismissOfflineConfirmDialog() {
        _showOfflineConfirmDialog.value = false
        _pendingOfflineSend.value = null
    }

    fun dismissOfflineBanner() {
        _offlineBannerDismissed.value = true
    }

    fun setThemeMode(mode: AppThemeMode) {
        viewModelScope.launch { prefsRepo.setThemeMode(mode) }
    }

    fun setOfflinePolicy(policy: OfflineSwitchPolicy) {
        viewModelScope.launch { prefsRepo.setOfflinePolicy(policy) }
    }

    fun setPendingAttachment(attachment: PendingAttachment?) {
        _pendingAttachment.value = attachment
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    fun clearDataError() {
        _dataErrorMessage.value = null
    }

    // ==================== CHAT SEND & STREAM ====================

    fun stopGeneration() {
        activeGenerationJob?.cancel()
        activeGenerationJob = null
        if (_streamingState.value is StreamingState.Thinking || _streamingState.value is StreamingState.Streaming) {
            _streamingState.value = StreamingState.Idle
        }
    }

    fun sendMessage(rawPrompt: String) {
        val prompt = rawPrompt.trim()
        val attachment = _pendingAttachment.value
        if (prompt.isBlank() && attachment == null) return

        val connected = isNetworkConnected.value
        val useOffline = isEffectiveOffline.value

        if (!useOffline && !connected) {
            val policy = userPreferences.value.offlinePolicy
            if (policy == OfflineSwitchPolicy.ASK_FIRST || policy == OfflineSwitchPolicy.MANUAL) {
                _pendingOfflineSend.value = PendingOfflineSend(prompt, attachment)
                _showOfflineConfirmDialog.value = true
                return
            }
        }

        _pendingAttachment.value = null
        executeSend(prompt, attachment, forceOffline = useOffline || !connected)
    }

    fun askFromKnowledge(entry: KnowledgeEntity) {
        startNewChat()
        val question = "Giải thích chi tiết và cho thêm 1 bài tập ví dụ về: ${entry.title}"
        sendMessage(question)
    }

    private fun executeSend(
        prompt: String,
        attachment: PendingAttachment?,
        forceOffline: Boolean,
    ) {
        activeGenerationJob?.cancel()
        activeGenerationJob = viewModelScope.launch {
            val displayUserText = prompt.ifBlank {
                "Gửi ${attachment?.kind?.label?.lowercase() ?: "tệp đính kèm"}"
            }
            val titleCandidate = displayUserText.replace("\n", " ").take(48)
            val effectiveMode = if (forceOffline) AiChatMode.OFFLINE else _selectedAiMode.value
            val attachmentLabel = attachment?.let { "${it.kind.label}: ${it.displayName}".take(160) }

            val existingHistory = activeMessages.value

            // Ensure chat session exists
            val chatId = _selectedChatId.value ?: createSession(
                title = titleCandidate,
                mode = effectiveMode,
                preview = displayUserText,
            ) ?: return@launch

            _selectedChatId.value = chatId

            // Save user message
            persistMessage(
                chatId = chatId,
                role = "user",
                text = displayUserText,
                modeTag = MessageModeTag.USER,
                attachmentLabel = attachmentLabel,
            )

            val currentProfile = prefsRepo.getCustomAiProfileSnapshot()

            try {
                if (forceOffline) {
                    _streamingState.value = StreamingState.Thinking(
                        if (attachment != null) "Đang quét ảnh OCR & xử lý cục bộ..." else "Đang xử lý dữ liệu ngoại tuyến..."
                    )
                    val localRes = offlineTutor.answerOfflineDetailed(
                        context = appContext,
                        userPrompt = prompt,
                        attachment = attachment,
                        history = existingHistory,
                        profile = currentProfile,
                    )
                    persistMessage(
                        chatId = chatId,
                        role = "model",
                        text = localRes.text,
                        modeTag = if (localRes.usedCustomData) MessageModeTag.CUSTOM_DATA else MessageModeTag.OFFLINE,
                    )
                    updateSessionPreview(chatId, titleCandidate, localRes.text.take(120), AiChatMode.OFFLINE)
                    _streamingState.value = StreamingState.Idle
                } else if (!isFirebaseReady) {
                    if (attachment != null) {
                        _streamingState.value = StreamingState.Thinking("Đang quét ảnh OCR & phân tích...")
                        val ocrRes = offlineTutor.answerOfflineDetailed(
                            context = appContext,
                            userPrompt = prompt,
                            attachment = attachment,
                            history = existingHistory,
                            profile = currentProfile,
                        )
                        persistMessage(
                            chatId = chatId,
                            role = "model",
                            text = ocrRes.text,
                            modeTag = if (ocrRes.usedCustomData) MessageModeTag.CUSTOM_DATA else MessageModeTag.OFFLINE,
                        )
                        updateSessionPreview(chatId, titleCandidate, ocrRes.text.take(120), AiChatMode.OFFLINE)
                        _streamingState.value = StreamingState.Idle
                    } else {
                        val strongLocal = offlineTutor.tryStrongLocalAnswerDetailed(prompt, existingHistory, currentProfile)
                        if (strongLocal != null) {
                            val showChromeChip = freeWebSearch.isConversationalOrCommand(prompt) && prompt.length > 5
                            persistMessage(
                                chatId = chatId,
                                role = "model",
                                text = strongLocal.text,
                                modeTag = if (strongLocal.usedCustomData) MessageModeTag.CUSTOM_DATA else MessageModeTag.OFFLINE,
                                citations = if (showChromeChip) listOf(freeWebSearch.buildGoogleSearchCitation(prompt)) else emptyList(),
                            )
                            updateSessionPreview(chatId, titleCandidate, strongLocal.text.take(120), AiChatMode.OFFLINE)
                            _streamingState.value = StreamingState.Idle
                        } else {
                            _streamingState.value = StreamingState.Thinking("Đang tra cứu trực tuyến qua Wi-Fi...")
                            val wikiResult = freeWebSearch.searchLive(prompt)
                            if (wikiResult != null) {
                                persistMessage(
                                    chatId = chatId,
                                    role = "model",
                                    text = wikiResult.markdown,
                                    modeTag = MessageModeTag.WIKI,
                                    citations = wikiResult.citations,
                                )
                                updateSessionPreview(chatId, titleCandidate, wikiResult.markdown.take(120), AiChatMode.SEARCH)
                            } else {
                                val fallback = offlineTutor.answerOfflineDetailed(
                                    context = appContext,
                                    userPrompt = prompt,
                                    attachment = null,
                                    history = existingHistory,
                                    profile = currentProfile,
                                )
                                persistMessage(
                                    chatId = chatId,
                                    role = "model",
                                    text = fallback.text,
                                    modeTag = if (fallback.usedCustomData) MessageModeTag.CUSTOM_DATA else MessageModeTag.OFFLINE,
                                    citations = listOf(freeWebSearch.buildGoogleSearchCitation(prompt)),
                                )
                                updateSessionPreview(chatId, titleCandidate, fallback.text.take(120), AiChatMode.OFFLINE)
                            }
                            _streamingState.value = StreamingState.Idle
                        }
                    }
                } else {
                    val modeTag = when {
                        attachment != null -> MessageModeTag.MULTIMODAL
                        effectiveMode == AiChatMode.SEARCH -> MessageModeTag.SEARCH
                        effectiveMode == AiChatMode.THINKING -> MessageModeTag.THINKING
                        else -> MessageModeTag.FAST
                    }
                    val thinkingLabel = when (modeTag) {
                        MessageModeTag.SEARCH -> "Đang tra cứu Google Search..."
                        MessageModeTag.THINKING -> "Đang suy luận sâu..."
                        MessageModeTag.MULTIMODAL -> "Đang phân tích ${attachment?.kind?.label?.lowercase() ?: "tệp"}..."
                        else -> "Đang trả lời..."
                    }
                    _streamingState.value = StreamingState.Thinking(thinkingLabel)

                    val customContext = offlineTutor.buildOnlineCustomContext(prompt, currentProfile)
                    val result = geminiRepo.streamChatReply(
                        context = appContext,
                        mode = effectiveMode,
                        historyMessages = existingHistory,
                        userPrompt = prompt,
                        attachment = attachment,
                        customContext = customContext,
                        onDeltaText = { accumulated ->
                            _streamingState.value = StreamingState.Streaming(accumulated, modeTag)
                        },
                    )

                    if (result.text.isBlank()) {
                        _streamingState.value = StreamingState.Error("Mô hình không trả về nội dung. Vui lòng thử lại.")
                        return@launch
                    }

                    val finalText = if (result.usedFallbackModel) {
                        "${result.text}\n\n_⚡ Đã tự động chuyển sang mô hình dự phòng nhanh (Flash-Lite) do độ trễ cao._"
                    } else result.text

                    persistMessage(
                        chatId = chatId,
                        role = "model",
                        text = finalText,
                        modeTag = modeTag,
                        citations = result.citations,
                    )
                    updateSessionPreview(chatId, titleCandidate, result.text.take(120), effectiveMode)
                    _streamingState.value = StreamingState.Idle
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI generation timed out", e)
                _streamingState.value = StreamingState.Error(
                    "Quá thời gian phản hồi. Hãy thử lại hoặc bật chế độ Ngoại tuyến để giải toán/tra công thức ngay."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI generation failed", e)
                val fallbackNote = when {
                    com.example.core.isAppCheckTokenError(e) ->
                        "\n\n---\n_🔐 Gemini AI tạm bị chặn do thiếu mã **App Check** trên bản APK tự cài. Mở **Menu (☰) → Cài đặt → Mã App Check** rồi dán `FIREBASE_APPCHECK_DEBUG_TOKEN` để bật Gemini + Tạo ảnh ngay._"
                    com.example.core.isBillingOrFreeTierError(e) ->
                        "\n\n---\n_💳 Dự án Firebase hiện **không khả dụng gói miễn phí Gemini API** (Google yêu cầu bật Billing tại `aistudio.google.com/billing`). App đã tự chuyển sang trả lời miễn phí bằng **Wikipedia Wi-Fi / Gia sư Offline**._"
                    else -> null
                }
                if (fallbackNote != null) {
                    val strongLocal = offlineTutor.tryStrongLocalAnswerDetailed(prompt, existingHistory, currentProfile)
                    if (strongLocal != null) {
                        val showChromeChip = freeWebSearch.isConversationalOrCommand(prompt) && prompt.length > 5
                        persistMessage(
                            chatId = chatId,
                            role = "model",
                            text = strongLocal.text + fallbackNote,
                            modeTag = if (strongLocal.usedCustomData) MessageModeTag.CUSTOM_DATA else MessageModeTag.OFFLINE,
                            citations = if (showChromeChip) listOf(freeWebSearch.buildGoogleSearchCitation(prompt)) else emptyList(),
                        )
                        updateSessionPreview(chatId, titleCandidate, strongLocal.text.take(120), AiChatMode.OFFLINE)
                    } else {
                        _streamingState.value = StreamingState.Thinking("Đang tra cứu miễn phí qua Wi-Fi...")
                        val wikiResult = runCatching { freeWebSearch.searchLive(prompt) }.getOrNull()
                        if (wikiResult != null) {
                            persistMessage(
                                chatId = chatId,
                                role = "model",
                                text = wikiResult.markdown + fallbackNote,
                                modeTag = MessageModeTag.WIKI,
                                citations = wikiResult.citations,
                            )
                            updateSessionPreview(chatId, titleCandidate, wikiResult.markdown.take(120), AiChatMode.SEARCH)
                        } else {
                            val fallback = offlineTutor.answerOfflineDetailed(
                                context = appContext,
                                userPrompt = prompt,
                                attachment = attachment,
                                history = existingHistory,
                                profile = currentProfile,
                            )
                            persistMessage(
                                chatId = chatId,
                                role = "model",
                                text = fallback.text + fallbackNote,
                                modeTag = if (fallback.usedCustomData) MessageModeTag.CUSTOM_DATA else MessageModeTag.OFFLINE,
                                citations = listOf(freeWebSearch.buildGoogleSearchCitation(prompt)),
                            )
                            updateSessionPreview(chatId, titleCandidate, fallback.text.take(120), AiChatMode.OFFLINE)
                        }
                    }
                    _streamingState.value = StreamingState.Idle
                } else {
                    _streamingState.value = StreamingState.Error(
                        e.localizedMessage ?: "Không thể kết nối Gemini AI. Kiểm tra mạng hoặc thử chế độ Ngoại tuyến."
                    )
                }
            }
        }
    }

    private suspend fun createSession(title: String, mode: AiChatMode, preview: String): String? {
        return if (isSignedIn && firestoreRepo != null) {
            val res = firestoreRepo.createChat(title, mode, preview)
            res.onFailure {
                _streamingState.value = StreamingState.Error(
                    "Lỗi lưu cuộc trò chuyện: ${it.localizedMessage}"
                )
            }.getOrNull()
        } else {
            val id = "local_${UUID.randomUUID().toString().replace("-", "").take(12)}"
            localDao.upsertChat(
                LocalChatEntity(
                    id = id,
                    title = title,
                    mode = mode.name,
                    lastMessagePreview = preview.take(200),
                    updatedAtMillis = System.currentTimeMillis(),
                )
            )
            id
        }
    }

    private suspend fun updateSessionPreview(chatId: String, fallbackTitle: String, preview: String, mode: AiChatMode) {
        val currentTitle = chatSessions.value.firstOrNull { it.id == chatId }?.title ?: fallbackTitle
        val cleanPreview = preview.replace(Regex("[#*_`\\n]"), " ").trim().take(200)
        if (isSignedIn && firestoreRepo != null) {
            firestoreRepo.updateChatPreview(chatId, currentTitle, cleanPreview, mode)
        } else {
            localDao.upsertChat(
                LocalChatEntity(
                    id = chatId,
                    title = currentTitle,
                    mode = mode.name,
                    lastMessagePreview = cleanPreview,
                    updatedAtMillis = System.currentTimeMillis(),
                )
            )
        }
    }

    private suspend fun persistMessage(
        chatId: String,
        role: String,
        text: String,
        modeTag: MessageModeTag,
        citations: List<com.example.data.model.Citation> = emptyList(),
        attachmentLabel: String? = null,
    ) {
        if (isSignedIn && firestoreRepo != null) {
            firestoreRepo.addMessage(chatId, role, text, modeTag, citations, attachmentLabel)
                .onFailure { Log.e(TAG, "Failed to save message to Firestore", it) }
        } else {
            val msgId = "msg_${UUID.randomUUID().toString().replace("-", "").take(12)}"
            if (citations.isNotEmpty()) {
                _localCitations.value = _localCitations.value + (msgId to citations)
            }
            localDao.insertMessage(
                LocalMessageEntity(
                    id = msgId,
                    chatId = chatId,
                    role = role,
                    text = text,
                    modeTag = modeTag.name,
                    attachmentLabel = attachmentLabel,
                    createdAtMillis = System.currentTimeMillis(),
                )
            )
        }
    }

    // ==================== KNOWLEDGE & QUICK MATH ====================

    fun setKnowledgeQuery(q: String) {
        _knowledgeQuery.value = q
    }

    fun setKnowledgeSubject(subject: StudySubject?) {
        _knowledgeSubject.value = subject
    }

    fun setKnowledgeOnlyCustom(onlyCustom: Boolean) {
        _knowledgeOnlyCustom.value = onlyCustom
    }

    fun importCustomDataCode(parsed: com.example.data.local.ParsedCustomData) {
        if (!parsed.isValid) return
        viewModelScope.launch {
            if (parsed.entries.isNotEmpty()) {
                offlineTutor.saveUserEntries(parsed.entries)
            }
            if (parsed.aiProfile != null && !parsed.aiProfile.isEmpty) {
                prefsRepo.mergeCustomAiProfile(parsed.aiProfile)
            }
            val parts = buildList {
                if (parsed.entries.isNotEmpty()) add("${parsed.entries.size} mục kiến thức")
                val ruleCount = parsed.aiProfile?.ruleCount ?: 0
                if (ruleCount > 0) add("$ruleCount thông tin/quy tắc AI")
            }
            _snackbarMessage.value = "✓ Đã nạp ${parts.joinToString(" + ")} vào AI!"
        }
    }

    fun deleteUserKnowledgeEntry(id: String) {
        viewModelScope.launch {
            offlineTutor.deleteUserEntry(id)
            _snackbarMessage.value = "Đã xóa mục kiến thức tự thêm."
        }
    }

    fun clearCustomAiProfile() {
        viewModelScope.launch {
            prefsRepo.clearCustomAiProfile()
            _snackbarMessage.value = "Đã xóa hồ sơ & quy tắc AI tự nạp."
        }
    }

    fun clearAllUserCustomData() {
        viewModelScope.launch {
            offlineTutor.deleteAllUserEntries()
            prefsRepo.clearCustomAiProfile()
            _knowledgeOnlyCustom.value = false
            _snackbarMessage.value = "Đã xóa toàn bộ dữ liệu tự nạp (giữ nguyên kho gốc)."
        }
    }

    suspend fun exportCustomDataJson(): String {
        val profile = prefsRepo.getCustomAiProfileSnapshot()
        val entries = offlineTutor.getUserEntriesSnapshot()
        return com.example.data.local.CustomDataCodeParser.exportToJson(profile, entries)
    }

    fun setQuickMathInput(input: String) {
        _quickMathInput.value = input
    }

    fun solveQuickMath() {
        val q = _quickMathInput.value.trim()
        if (q.isBlank()) {
            _quickMathResult.value = null
            return
        }
        _quickMathResult.value = MathSolverEngine.trySolve(q)
            ?: "Chưa nhận diện được biểu thức/phương trình. Thử ví dụ: `x^2 - 5x + 6 = 0`, `(18 + 6) * 2 - sqrt(25)`, `đạo hàm 3x^3 - 2x`, `UCLN(24, 36)`, `C(6, 2)`."
    }

    // ==================== STUDY NOTES ====================

    fun saveNote(
        title: String,
        content: String,
        subject: StudySubject,
        existingNoteId: String? = null,
    ) {
        viewModelScope.launch {
            val cleanTitle = title.trim().ifBlank { "Ghi chú học tập" }.take(160)
            val cleanContent = content.trim().take(20000)
            if (cleanContent.isBlank()) return@launch

            if (isSignedIn && firestoreRepo != null) {
                val res = if (existingNoteId == null) {
                    firestoreRepo.createNote(cleanTitle, cleanContent, subject).map { }
                } else {
                    firestoreRepo.updateNote(existingNoteId, cleanTitle, cleanContent, subject)
                }
                res.onSuccess {
                    _snackbarMessage.value = "Đã lưu vào Sổ tay ghi chú."
                }.onFailure {
                    _snackbarMessage.value = "Không thể lưu ghi chú: ${it.localizedMessage}"
                }
            } else {
                val id = existingNoteId ?: "note_${UUID.randomUUID().toString().replace("-", "").take(12)}"
                val existingPin = studyNotes.value.firstOrNull { it.id == id }?.pinned ?: false
                localDao.upsertNote(
                    LocalNoteEntity(
                        id = id,
                        title = cleanTitle,
                        content = cleanContent,
                        subject = subject.name,
                        pinned = existingPin,
                        updatedAtMillis = System.currentTimeMillis(),
                    )
                )
                _snackbarMessage.value = "Đã lưu ghi chú cục bộ trên máy."
            }
        }
    }

    fun toggleNotePin(note: UiStudyNote) {
        viewModelScope.launch {
            if (isSignedIn && firestoreRepo != null) {
                firestoreRepo.toggleNotePin(note.id, !note.pinned)
            } else {
                localDao.upsertNote(
                    LocalNoteEntity(
                        id = note.id,
                        title = note.title,
                        content = note.content,
                        subject = note.subject.name,
                        pinned = !note.pinned,
                        updatedAtMillis = System.currentTimeMillis(),
                    )
                )
            }
        }
    }

    fun deleteNote(noteId: String) {
        viewModelScope.launch {
            if (isSignedIn && firestoreRepo != null) {
                firestoreRepo.deleteNote(noteId)
            } else {
                localDao.deleteNote(noteId)
            }
            _snackbarMessage.value = "Đã xóa ghi chú."
        }
    }

    override fun onCleared() {
        super.onCleared()
        activeGenerationJob?.cancel()
        ttsHelper.shutdown()
    }

    companion object {
        fun provideFactory(
            context: Context,
            userId: String?,
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val appCtx = context.applicationContext
                val db = AppDatabase.getInstance(appCtx)
                val fsRepo = if (!userId.isNullOrBlank()) FirestoreRepository(appCtx) else null
                MainViewModel(
                    appContext = appCtx,
                    currentUserId = userId,
                    firestoreRepo = fsRepo,
                    localDao = db.localWorkspaceDao(),
                    geminiRepo = GeminiAiRepository(),
                    offlineTutor = OfflineTutorEngine(db.knowledgeDao()),
                    networkMonitor = NetworkMonitor(appCtx),
                    prefsRepo = PreferencesRepository(appCtx),
                    ttsHelper = TtsHelper(appCtx),
                )
            }
        }
    }
}
