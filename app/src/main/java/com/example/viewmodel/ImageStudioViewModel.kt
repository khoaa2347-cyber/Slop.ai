package com.example.viewmodel

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.remote.GeminiAiRepository
import com.example.data.remote.ImageAspectOption
import com.example.data.remote.ImageModelOption
import com.example.data.remote.ImageSizeOption
import com.google.firebase.ai.type.QuotaExceededException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

private const val TAG = "ImageStudioViewModel"

sealed interface ImageGenUiState {
    data object Idle : ImageGenUiState
    data object Loading : ImageGenUiState
    data class Success(val bitmap: Bitmap, val promptUsed: String) : ImageGenUiState
    data class Error(val message: String) : ImageGenUiState
}

class ImageStudioViewModel(
    private val appContext: Context,
    private val geminiRepo: GeminiAiRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow<ImageGenUiState>(ImageGenUiState.Idle)
    val uiState: StateFlow<ImageGenUiState> = _uiState.asStateFlow()

    private val _selectedModel = MutableStateFlow(ImageModelOption.FAST)
    val selectedModel: StateFlow<ImageModelOption> = _selectedModel.asStateFlow()

    private val _selectedAspect = MutableStateFlow(ImageAspectOption.SQUARE)
    val selectedAspect: StateFlow<ImageAspectOption> = _selectedAspect.asStateFlow()

    private val _selectedSize = MutableStateFlow(ImageSizeOption.SIZE_1K)
    val selectedSize: StateFlow<ImageSizeOption> = _selectedSize.asStateFlow()

    private val _referenceImageUri = MutableStateFlow<Uri?>(null)
    val referenceImageUri: StateFlow<Uri?> = _referenceImageUri.asStateFlow()

    fun setModel(option: ImageModelOption) { _selectedModel.value = option }
    fun setAspect(option: ImageAspectOption) { _selectedAspect.value = option }
    fun setSize(option: ImageSizeOption) { _selectedSize.value = option }
    fun setReferenceImage(uri: Uri?) { _referenceImageUri.value = uri }

    fun generate(rawPrompt: String) {
        val prompt = rawPrompt.trim()
        if (prompt.isBlank()) return
        if (!com.example.data.remote.isFirebaseConfigured(appContext)) {
            _uiState.value = ImageGenUiState.Error(
                "Bản APK này chưa có tệp google-services.json nên chưa thể tạo ảnh AI trực tuyến. Hãy xuất APK trực tiếp từ AI Studio hoặc thêm secret GOOGLE_SERVICES_JSON trên GitHub."
            )
            return
        }
        viewModelScope.launch {
            _uiState.value = ImageGenUiState.Loading
            try {
                val bitmap = geminiRepo.generateOrEditImage(
                    context = appContext,
                    prompt = prompt,
                    modelOption = _selectedModel.value,
                    aspectOption = _selectedAspect.value,
                    sizeOption = _selectedSize.value,
                    referenceImageUri = _referenceImageUri.value,
                )
                _uiState.value = ImageGenUiState.Success(bitmap, prompt)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Image generation timed out", e)
                _uiState.value = ImageGenUiState.Error(
                    "Quá thời gian tạo ảnh (60 giây). Hãy thử lại với mô tả ngắn gọn hơn hoặc độ phân giải 1K."
                )
            } catch (e: QuotaExceededException) {
                Log.e(TAG, "Quota exceeded for image generation", e)
                _uiState.value = ImageGenUiState.Error(
                    "Đã vượt hạn mức tạo ảnh (hoặc dự án Firebase cần bật gói Blaze để dùng mô hình tạo ảnh Gemini)."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Image generation failed", e)
                val friendlyError = when {
                    com.example.core.isAppCheckTokenError(e) ->
                        "Bản APK tự cài bị chặn xác thực App Check. Hãy mở Menu (☰) → Cài đặt → Mã App Check và dán mã FIREBASE_APPCHECK_DEBUG_TOKEN, rồi nhấn Lưu & khởi động lại."
                    com.example.core.isBillingOrFreeTierError(e) ->
                        "Dự án Firebase hiện không hỗ trợ gói miễn phí cho Gemini API. Để tạo ảnh AI, bạn cần bật thanh toán (Billing / Blaze) tại aistudio.google.com/billing."
                    else -> e.localizedMessage ?: "Tạo ảnh thất bại. Vui lòng thử lại."
                }
                _uiState.value = ImageGenUiState.Error(friendlyError)
            }
        }
    }

    companion object {
        fun provideFactory(context: Context): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                ImageStudioViewModel(context.applicationContext, GeminiAiRepository())
            }
        }
    }
}
