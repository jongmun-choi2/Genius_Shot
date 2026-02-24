package com.genius.shot.presentation.camera.component

import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import com.bumptech.glide.integration.compose.ExperimentalGlideComposeApi
import com.bumptech.glide.integration.compose.GlideImage
import com.genius.shot.domain.model.CameraFilter
import com.genius.shot.domain.model.FilterLists
import java.util.Locale

@Composable
fun CameraControls(
    lastThumbnail: Uri?,
    isCapturing: Boolean,
    onCaptureClick: () -> Unit,
    onGalleryClick: () -> Unit,
    currentZoomRatio: Float,
    selectedFilter: CameraFilter,
    onFilterSelected: (CameraFilter) -> Unit
) {
    var showFilterList by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(bottom = 48.dp)
    ) {
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // 1. [기존 유지] 줌 배율 표시
            ZoomIndicator(
                zoomRatio = currentZoomRatio,
                modifier = Modifier.padding(bottom = 16.dp)
            )

            // 2. ✨ [신규] 필터 선택 리스트 (애니메이션 적용)
            AnimatedVisibility(
                visible = showFilterList,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(horizontal = 24.dp)
                ) {
                    items(FilterLists.filters) { filter ->
                        FilterChip(
                            name = filter.name,
                            isSelected = filter.type == selectedFilter.type,
                            onClick = { onFilterSelected(filter) }
                        )
                    }
                }
            }

            // 하단 버튼 영역
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(100.dp),
                contentAlignment = Alignment.Center
            ) {
                // 3. ✨ [신규] 필터 버튼 (셔터 버튼 왼쪽)
                IconButton(
                    onClick = { showFilterList = !showFilterList },
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(start = 24.dp)
                        .size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = "Filters",
                        tint = if (showFilterList) Color.Yellow else Color.White,
                        modifier = Modifier.size(32.dp)
                    )
                }

                // 4. [기존 유지] 촬영 버튼
                CaptureButton(
                    onClick = onCaptureClick,
                    isEnabled = !isCapturing
                )

                // 5. [기존 유지] 갤러리 진입 버튼
                GalleryThumbnailButton(
                    lastThumbnail = lastThumbnail,
                    onClick = onGalleryClick,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 24.dp)
                )
            }
        }
    }
}

// ✨ 필터 항목 UI (추가)
@Composable
fun FilterChip(
    name: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (isSelected) Color.Yellow else Color.Black.copy(alpha = 0.5f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.3f))
    ) {
        Text(
            text = name,
            color = if (isSelected) Color.Black else Color.White,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            style = MaterialTheme.typography.labelMedium
        )
    }
}
// 줌 상태 표시용 작은 배지
@Composable
fun ZoomIndicator(
    zoomRatio: Float,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .background(Color.Black.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Text(
            text = String.format(locale = Locale.getDefault(), "%.1fx", zoomRatio),
            color = Color.White,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

// 갤러리 썸네일 버튼 (Glide 사용)
@OptIn(ExperimentalGlideComposeApi::class)
@Composable
fun GalleryThumbnailButton(
    lastThumbnail: Uri?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(60.dp)
            .clip(CircleShape)
            .background(Color.DarkGray)
            .border(2.dp, Color.White, CircleShape)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        if (lastThumbnail != null && lastThumbnail != Uri.EMPTY) {
            GlideImage(
                model = lastThumbnail,
                contentDescription = "Gallery",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            // 썸네일 없을 때 기본 아이콘
            Icon(
                imageVector = Icons.Default.PhotoLibrary,
                contentDescription = "Gallery",
                tint = Color.White
            )
        }
    }
}