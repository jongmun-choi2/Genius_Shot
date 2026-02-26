package com.genius.shot.presentation.camera.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.bumptech.glide.integration.compose.ExperimentalGlideComposeApi
import com.bumptech.glide.integration.compose.GlideImage
import com.genius.shot.data.db.MenuCacheEntity

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MenuAnalysisSheet(
    isAnalyzing: Boolean,
    analyzedMenus: List<MenuCacheEntity>,
    onDismiss: () -> Unit,
    onMenuClick: (MenuCacheEntity) -> Unit // ✨ 1. 클릭 콜백 추가
) {
    val sheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true,
        confirmValueChange = { newState -> newState != SheetValue.Hidden }
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss, // 바깥 영역 터치나 뒤로 가기 버튼 시 닫힘
        sheetState = sheetState,
        dragHandle = null // ✨ 2. 상단 드래그 바(회색 선)를 없애서 슬라이드를 유도하지 않음
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 16.dp, start = 20.dp, end = 20.dp, bottom = 32.dp)
        ) {
            // ✨ 3. 타이틀과 명시적인 닫기 버튼을 가로로 배치
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "✨ 메뉴판 분석",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                IconButton(onClick = onDismiss) {
                    Icon(imageVector = Icons.Default.Close, contentDescription = "닫기")
                }
            }

            if (isAnalyzing) {
                Box(
                    modifier = Modifier.fillMaxWidth().height(200.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.height(16.dp))
                        Text("현지 메뉴판을 해석하고 사진을 찾는 중입니다...", color = Color.Gray)
                    }
                }
            } else if (analyzedMenus.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxWidth().height(150.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("메뉴를 인식하지 못했어요. 다시 찍어주세요!", color = Color.Gray)
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(analyzedMenus) { menu ->
                        MenuResultCard(
                            menu = menu,
                            onClick = { onMenuClick(menu) } // ✨ 2. 카드에 콜백 전달
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalGlideComposeApi::class)
@Composable
fun MenuResultCard(
    menu: MenuCacheEntity,
    onClick: () -> Unit // ✨ 3. 카드 클릭 매개변수 추가
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }, // ✨ 4. Card에 clickable 모디파이어 적용!
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // ✨ 1. 이미지 영역 (Glide)
            if (!menu.imageUrl.isNullOrEmpty()) {
                GlideImage(
                    model = menu.imageUrl,
                    contentDescription = menu.menuName,
                    modifier = Modifier
                        .size(80.dp)
                        .clip(RoundedCornerShape(8.dp)),
                    contentScale = ContentScale.Crop
                )
            } else {
                // 이미지를 찾지 못했을 때의 대체 UI
                Box(
                    modifier = Modifier
                        .size(80.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.LightGray),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(imageVector = Icons.Default.Restaurant, contentDescription = "No Image", tint = Color.Gray)
                }
            }

            Spacer(modifier = Modifier.width(16.dp))

            // ✨ 2. 텍스트 영역
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = menu.translatedName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = menu.menuName,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp, bottom = 4.dp)
                )
                Text(
                    text = menu.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}