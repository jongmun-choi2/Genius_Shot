package com.genius.shot.data.remote

import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Query

// 1. 카카오 통신 인터페이스
interface KakaoApi {
    @GET("v2/search/image")
    suspend fun searchImages(
        @Header("Authorization") authHeader: String, // 카카오 인증 헤더 (KakaoAK {REST_API_KEY})
        @Query("query") query: String,               // 검색어
        @Query("size") size: Int = 1                 // 사진 1장만 가져오기
    ): KakaoImageResponse
}

// 2. 카카오 응답 데이터 그릇
data class KakaoImageResponse(
    val documents: List<KakaoImageDocument>
)

data class KakaoImageDocument(
    val image_url: String // 원본 이미지 URL
)