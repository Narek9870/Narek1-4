package com.example.narek

import kotlinx.serialization.Serializable
import kotlinx.serialization.SerialName

// Аннотация @Serializable
@Serializable
data class Repo(
    val id: Int,
    @SerialName("full_name") // Указание точного имени свойства из JSON
    val fullName: String,
    val description: String,
    @SerialName("stargazers_count")
    val stargazersCount: Int,
    val language: String? = null // Может быть null, если язык не указан
)