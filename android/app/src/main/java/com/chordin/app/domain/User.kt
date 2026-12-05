package com.chordin.app.domain

data class User(
    val id: Long,
    val name: String,
    val email: String,
    val isPremium: Boolean,
)
