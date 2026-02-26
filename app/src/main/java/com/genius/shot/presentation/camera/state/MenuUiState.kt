package com.genius.shot.presentation.camera.state

import com.genius.shot.data.db.MenuCacheEntity

// presentation/camera/state/MenuUIState.kt
data class MenuAnalysisUIState(
    val isAnalyzing: Boolean = false,
    val analyzedMenus: List<MenuCacheEntity> = emptyList(),
    val errorMessage: String? = null
)