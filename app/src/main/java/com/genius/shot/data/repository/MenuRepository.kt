// app/src/main/java/com/genius/shot/data/repository/MenuRepository.kt
package com.genius.shot.data.repository

import com.genius.shot.data.db.MenuCacheEntity


interface MenuRepository {
    // ✨ 반환 타입을 List<MenuCacheEntity>로 변경
    suspend fun processMenuAnalysis(textBlocks: List<String>): List<MenuCacheEntity>

    suspend fun getCachedMenus(textBlocks: List<String>): List<MenuCacheEntity>
}