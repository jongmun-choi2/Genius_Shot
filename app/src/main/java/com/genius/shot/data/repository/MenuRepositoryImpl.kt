package com.genius.shot.data.repository

import com.genius.shot.BuildConfig
import com.genius.shot.data.db.MenuCacheDao
import com.genius.shot.data.db.MenuCacheEntity
import com.genius.shot.data.remote.KakaoApi // ✨ 변경
import com.genius.shot.data.remote.model.MenuResponse
import kotlinx.coroutines.delay
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class MenuRepositoryImpl @Inject constructor(
    private val menuCacheDao: MenuCacheDao,
    private val menuAnalysisManager: MenuAnalysisManager,
    private val kakaoApi: KakaoApi // ✨ Hilt로 주입받음
) : MenuRepository {

    private val jsonParser = Json { ignoreUnknownKeys = true }

    // ✨ 발급받으신 REST API 키를 여기에 넣습니다.
    private val KAKAO_REST_API_KEY = BuildConfig.KAKAOAPI_KEY

    override suspend fun processMenuAnalysis(textBlocks: List<String>): List<MenuCacheEntity> {
        val jsonString = menuAnalysisManager.analyzeMenuBlocks(textBlocks) ?: return emptyList()

        return try {
            val cleanJson = jsonString.removePrefix("```json").removePrefix("```").removeSuffix("```").trim()
            val analyzedMenus = jsonParser.decodeFromString<List<MenuResponse>>(cleanJson)

            val entitiesWithImages = mutableListOf<MenuCacheEntity>()

            // 카카오 헤더 포맷 맞추기 ("KakaoAK " 뒤에 띄어쓰기 필수!)
            val authHeader = "KakaoAK $KAKAO_REST_API_KEY"

            for (response in analyzedMenus) {
                var imageUrl: String? = null
                try {
                    // ✨ 핵심: 영어가 아닌 '한국어 번역 메뉴명'으로 검색하여 실제 한국인 블로그 요리 사진을 타겟팅
                    val optimizedQuery = response.translatedName

                    val kakaoRes = kakaoApi.searchImages(
                        authHeader = authHeader,
                        query = optimizedQuery
                    )
                    imageUrl = kakaoRes.documents.firstOrNull()?.image_url
                } catch (e: Exception) {
                    e.printStackTrace()
                }

                entitiesWithImages.add(
                    MenuCacheEntity(
                        menuName = response.menuName,
                        translatedName = response.translatedName,
                        description = response.description,
                        searchKeyword = response.searchKeyword,
                        imageUrl = imageUrl
                    )
                )

                // 카카오도 짧은 텀을 두어 안전하게 호출
                delay(150)
            }

            menuCacheDao.insertAll(entitiesWithImages)
            entitiesWithImages

        } catch (e: Exception) {
            e.printStackTrace()
            emptyList()
        }
    }

    override suspend fun getCachedMenus(textBlocks: List<String>): List<MenuCacheEntity> {
        val results = mutableListOf<MenuCacheEntity>()
        for (block in textBlocks) {
            menuCacheDao.getMenu(block)?.let { cachedMenu ->
                results.add(cachedMenu)
            }
        }
        return results.distinctBy { it.menuName }
    }
}