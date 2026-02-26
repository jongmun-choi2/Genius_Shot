package com.genius.shot.presentation.camera.state

import android.graphics.PointF
import android.net.Uri
import androidx.camera.core.CameraSelector
import com.genius.shot.data.db.MenuCacheEntity

data class CameraUiState(
    val lastThumbnail: Uri? = null,
    val isCapturing: Boolean = false,
    val currentZoom: Float = 1f,
    // 포커스 UI 관련 상태 추가
    val focusPoint: PointF? = null, // 화면상 터치 좌표 (x, y)
    val isShowFocusRing: Boolean = false, // 링을 보여줄지 여부
    val lensFacing: Int = CameraSelector.LENS_FACING_BACK,

    // ✨ [신규] 메뉴 분석 관련 상태
    val isMenuAnalyzing: Boolean = false, // 분석 로딩 상태
    val analyzedMenus: List<MenuCacheEntity> = emptyList(), // 분석된 결과 리스트
    val showMenuSheet: Boolean = false // 결과 바텀시트 노출 여부
)