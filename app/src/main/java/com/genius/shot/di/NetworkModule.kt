package com.genius.shot.di

import com.genius.shot.data.remote.KakaoApi // ✨ 변경
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    @Provides
    @Singleton
    fun provideKakaoApi(): KakaoApi {
        return Retrofit.Builder()
            .baseUrl("https://dapi.kakao.com/") // ✨ 카카오 API 기본 주소
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(KakaoApi::class.java)
    }
}