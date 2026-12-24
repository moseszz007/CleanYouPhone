package com.gathin.phonehome.data.model

import androidx.compose.runtime.Immutable

@Immutable
data class FolderData(
    val id: String,
    val name: String,
    val packages: List<String>,
    val large: Boolean = false
)
