package com.genius.shot.data.remote.model

data class PixabayResponse(
    val hits: List<PixabayHit>
)

data class PixabayHit(
    val webformatURL: String
)