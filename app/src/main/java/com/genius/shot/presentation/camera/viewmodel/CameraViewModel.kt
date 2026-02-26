package com.genius.shot.presentation.camera.viewmodel

import android.content.Context
import android.graphics.PointF
import android.net.Uri
import android.util.Log
import androidx.camera.core.CameraEffect
import androidx.camera.core.CameraSelector
import androidx.camera.core.FocusMeteringAction
import androidx.camera.media3.effect.Media3Effect
import androidx.camera.view.LifecycleCameraController
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.genius.shot.data.repository.CameraManager
import com.genius.shot.domain.analyze.ImageQualityAnalyzer
import com.genius.shot.domain.model.CameraFilter
import com.genius.shot.domain.model.FilterLists
import com.genius.shot.domain.model.FilterType
import com.genius.shot.domain.usecase.DeleteImageUseCase
import com.genius.shot.domain.usecase.NotifyDataChangeUseCase
import com.genius.shot.presentation.camera.util.FilterUtils
// ✨ 주입받을 매니저 및 레포지토리 (경로는 프로젝트에 맞게 확인해주세요)
import com.genius.shot.data.repository.TextRecognitionManager
import com.genius.shot.data.repository.MenuRepository
import com.genius.shot.presentation.camera.state.CameraUiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.concurrent.Executors
import javax.inject.Inject

@HiltViewModel
class CameraViewModel @Inject constructor(
    private val qualityAnalyzer: ImageQualityAnalyzer,
    private val deleteImageUseCase: DeleteImageUseCase,
    private val notifyDataChangeUseCase: NotifyDataChangeUseCase,
    private val cameraManager: CameraManager,
    private val textRecognitionManager: TextRecognitionManager, // ✨ 추가
    private val menuRepository: MenuRepository // ✨ 추가
) : ViewModel() {

    private val _uiState = MutableStateFlow(CameraUiState())
    val uiState = _uiState.asStateFlow()

    private val _showBlurWarning = MutableStateFlow<Uri?>(null)
    val showBlurWarning = _showBlurWarning.asStateFlow()

    private var tempPhotoUri: Uri? = null

    private var focusJob: Job? = null
    init {
        cameraManager.zoomRatio
            .onEach { zoom -> _uiState.update { it.copy(currentZoom = zoom) } }
            .launchIn(viewModelScope)
    }

    private val _selectedFilter = MutableStateFlow(FilterLists.filters[0])
    val selectedFilter = _selectedFilter.asStateFlow()

    private val executor = Executors.newSingleThreadExecutor()

    private val _rebindEvent = MutableSharedFlow<Unit>(replay = 0)
    val rebindEvent = _rebindEvent.asSharedFlow()

    fun toggleCamera() {
        val currentLens = _uiState.value.lensFacing
        val newLens = if (currentLens == CameraSelector.LENS_FACING_BACK) {
            CameraSelector.LENS_FACING_FRONT
        } else {
            CameraSelector.LENS_FACING_BACK
        }
        _uiState.update { it.copy(lensFacing = newLens) }
    }

    fun onZoom(scale: Float) {
        viewModelScope.launch {
            val newZoom = (uiState.value.currentZoom * scale).coerceIn(1f, 10f)
            cameraManager.setZoom(newZoom)
        }
    }

    fun onFocus(action: FocusMeteringAction, x: Float, y: Float) {
        focusJob?.cancel()
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    focusPoint = PointF(x, y),
                    isShowFocusRing = true
                )
            }
            try {
                cameraManager.startFocus(action)
            } catch (e: Exception) {
            }
        }
    }

    fun capturePhoto() {
        if (uiState.value.isCapturing) return

        viewModelScope.launch {
            _uiState.update { it.copy(isCapturing = true) }

            try {
                val uri = cameraManager.takePhoto()
                tempPhotoUri = uri

                if(qualityAnalyzer.isBlurry(uri)) {
                    _showBlurWarning.value = uri
                } else {
                    // ✨ 추가: 선택된 필터가 MENU일 때만 분석 진행
                    if (_selectedFilter.value.type == FilterType.MENU) {
                        executeMenuAnalysis(uri)
                    } else {
                        _uiState.update { it.copy(lastThumbnail = uri, isCapturing = false) }
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
                _uiState.update { it.copy(isCapturing = false) }
            }
        }
    }

    fun onRetake() {
        tempPhotoUri?.let { uri ->
            deleteImageUseCase.invoke(tempPhotoUri!!)
        }
        _showBlurWarning.value = null
        tempPhotoUri = null
        _uiState.update { it.copy(isCapturing = false) }
    }

    fun onKeepAnyway() {
        tempPhotoUri?.let { uri ->
            savePhotoToGallery(uri)

            // ✨ 추가: 흔들린 사진이어도 사용자가 '그래도 저장'을 눌렀고 메뉴 필터라면 분석 진행
            if (_selectedFilter.value.type == FilterType.MENU) {
                executeMenuAnalysis(uri)
            } else {
                _uiState.update { it.copy(lastThumbnail = uri, isCapturing = false) }
            }
        }
        _showBlurWarning.value = null
        tempPhotoUri = null
    }

    // ✨ 공통 분석 로직 함수화 내부 수정
    private fun executeMenuAnalysis(uri: Uri) {
        viewModelScope.launch {
            _uiState.update { it.copy(isMenuAnalyzing = true, showMenuSheet = true) }
            try {
                val textBlocks = textRecognitionManager.extractTextFromUri(uri)
                if (textBlocks.isNotEmpty()) {

                    // ✨ 수정됨: 분석 결과를 변수로 바로 받음
                    val results = menuRepository.processMenuAnalysis(textBlocks)

                    // 결과를 UI 상태에 바로 업데이트 (이제 16개가 쫙 뜹니다!)
                    _uiState.update { it.copy(analyzedMenus = results) }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                _uiState.update { it.copy(lastThumbnail = uri, isCapturing = false, isMenuAnalyzing = false) }
            }
        }
    }

    // ✨ 바텀시트 닫기 제어
    fun dismissMenuSheet() {
        _uiState.update { it.copy(showMenuSheet = false, analyzedMenus = emptyList()) }
    }

    private fun savePhotoToGallery(uri: Uri) {
        viewModelScope.launch {
            try {
                notifyDataChangeUseCase.invoke()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun getManager() = cameraManager

    fun applyFilter(context: Context, filter: CameraFilter) {
        viewModelScope.launch {
            _selectedFilter.value = filter

            // ✨ 추가: MENU 필터일 때는 시각적 효과(Effect)를 적용하지 않고 원본처럼 처리
            if (filter.type == FilterType.NONE || filter.type == FilterType.MENU) {
                cameraManager.clearEffects()
            } else {
                val effect = androidx.camera.media3.effect.Media3Effect(
                    context,
                    androidx.camera.core.CameraEffect.PREVIEW or
                            androidx.camera.core.CameraEffect.IMAGE_CAPTURE or
                            androidx.camera.core.CameraEffect.VIDEO_CAPTURE,
                    executor, {}
                )
                effect.setEffects(FilterUtils.getEffectsByType(filter.type))
                cameraManager.setEffects(setOf(effect))
            }
            _rebindEvent.emit(Unit)
        }
    }
}