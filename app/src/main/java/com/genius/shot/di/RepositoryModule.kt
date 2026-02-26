package com.genius.shot.di

import com.genius.shot.data.repository.GalleryRepository
import com.genius.shot.data.repository.GalleryRepositoryImpl
import com.genius.shot.data.repository.MenuRepository
import com.genius.shot.data.repository.MenuRepositoryImpl
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindGalleryRepository(
        galleryRepositoryImpl: GalleryRepositoryImpl
    ): GalleryRepository

    // ✨ 신규: MenuRepository 바인딩
    @Binds
    @Singleton
    abstract fun bindMenuRepository(
        menuRepositoryImpl: MenuRepositoryImpl
    ): MenuRepository

}