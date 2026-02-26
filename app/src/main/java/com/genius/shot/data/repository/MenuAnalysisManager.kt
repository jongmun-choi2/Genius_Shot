package com.genius.shot.data.repository

import com.genius.shot.BuildConfig
import com.google.ai.client.generativeai.GenerativeModel
import com.google.ai.client.generativeai.type.generationConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

// data/repository/MenuAnalysisManager.kt
@Singleton
class MenuAnalysisManager @Inject constructor() {

    private val generativeModel = GenerativeModel(
        modelName = "gemini-2.5-flash",
        apiKey = BuildConfig.GEMINI_API_KEY,
        generationConfig = generationConfig {
            responseMimeType = "application/json"
        }
    )

    // ✨ 다시 List<String>으로 변경하여 정밀도 향상
    suspend fun analyzeMenuBlocks(textBlocks: List<String>): String? = withContext(Dispatchers.IO) {
        val formattedBlocks = textBlocks.joinToString("\n- ")

        val prompt = """
            당신은 해외 식당의 메뉴판 분석 전문가입니다. 
            다음은 OCR로 추출된 메뉴판의 텍스트 블록들입니다:
            - $formattedBlocks
            
            이 블록들을 분석하여 메뉴 정보를 추출하고, 반드시 아래 구조의 JSON 리스트로 응답하세요:
            [
              {
                "menuName": "원문 메뉴 이름",
                "translatedName": "한국어 번역명",
                "description": "식재료와 조리법 위주의 2줄 설명",
                "searchKeyword": "음식 사진 검색용 영어 키워드"
              }
            ]
            인식된 텍스트가 메뉴가 아니라고 판단되면 리스트에서 제외하세요.
        """.trimIndent()

        try {
            val response = generativeModel.generateContent(prompt)
            return@withContext response.text
        } catch (e: Exception) {
            null
        }
    }
}