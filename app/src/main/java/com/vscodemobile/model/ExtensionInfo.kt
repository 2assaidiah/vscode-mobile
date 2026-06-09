package com.vscodemobile.model

data class ExtensionInfo(
    val id: String,
    val name: String,
    val publisher: String,
    val version: String,
    val description: String,
    val path: String,
    val enabled: Boolean = true
)
