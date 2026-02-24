package com.genius.shot.presentation.camera.util


import androidx.annotation.OptIn
import androidx.media3.common.Effect
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.*
import com.genius.shot.domain.model.FilterType

object FilterUtils {
    @OptIn(UnstableApi::class)
    fun getEffectsByType(type: FilterType): List<Effect> {
        return when (type) {
            FilterType.FOOD -> listOf(
                RgbAdjustment.Builder().setRedScale(1.1f).setGreenScale(1.05f).build(),
                Contrast(0.2f)
            )
            FilterType.BLACK_WHITE -> listOf(RgbFilter.createGrayscaleFilter())
            FilterType.SEPIA -> listOf(
                RgbMatrix { _, _ ->
                    floatArrayOf(
                        0.393f, 0.349f, 0.272f, 0f,
                        0.769f, 0.686f, 0.534f, 0f,
                        0.189f, 0.168f, 0.131f, 0f,
                        0f,     0f,     0f,     1f
                    )
                }
            )
            else -> emptyList()
        }
    }
}