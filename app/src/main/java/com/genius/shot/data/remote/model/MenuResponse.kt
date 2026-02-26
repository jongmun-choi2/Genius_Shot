package com.genius.shot.data.remote.model

// data/remote/model/MenuResponse.kt
import kotlinx.serialization.Serializable

@Serializable
data class MenuResponse(
    val menuName: String,
    val translatedName: String,
    val description: String,
    val searchKeyword: String
)