package com.genius.shot.domain.model

import androidx.compose.ui.graphics.Color

enum class FilterType {
    NONE, FOOD, BLACK_WHITE, SEPIA, MENU
}

data class CameraFilter(
    val type: FilterType,
    val name: String,
)

object FilterLists {
    val filters = listOf(
        CameraFilter(FilterType.NONE, "원본"),
        CameraFilter(FilterType.FOOD, "음식"),
        CameraFilter(FilterType.BLACK_WHITE, "흑백"),
        CameraFilter(FilterType.SEPIA, "세피아"),
        CameraFilter(FilterType.MENU, "메뉴")
    )
}