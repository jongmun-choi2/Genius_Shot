package com.genius.shot.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "menu_cache")
data class MenuCacheEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val menuName: String,
    val translatedName: String,
    val description: String,
    val searchKeyword: String,
    val createdAt: Long = System.currentTimeMillis(),
    val imageUrl: String? = null // ✨ 이 속성이 필수로 있어야 합니다!
)