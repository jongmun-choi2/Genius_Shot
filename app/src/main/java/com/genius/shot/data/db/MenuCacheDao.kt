package com.genius.shot.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface MenuCacheDao {

    // 1. 특정 메뉴 이름으로 저장된 데이터가 있는지 확인 (캐시 조회)
    @Query("SELECT * FROM menu_cache WHERE menuName = :name LIMIT 1")
    suspend fun getMenu(name: String): MenuCacheEntity?

    // 2. 분석된 메뉴 정보 저장 (이미 있으면 덮어쓰기)
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMenu(menu: MenuCacheEntity)

    // 3. (선택) 여러 개의 메뉴를 한꺼번에 저장할 때 사용 (성능 최적화)
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(menus: List<MenuCacheEntity>)

    // 4. (선택) 오래된 캐시 삭제 (저장 공간 관리용)
    @Query("DELETE FROM menu_cache WHERE createdAt < :timestamp")
    suspend fun deleteOldCache(timestamp: Long)
}