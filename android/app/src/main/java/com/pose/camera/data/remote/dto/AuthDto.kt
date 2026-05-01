package com.pose.camera.data.remote.dto

data class LoginRequest(val phone: String)
data class RegisterRequest(val phone: String)

data class AuthResponse(
    val token: String,
    val userId: String,
)

data class MembershipStatusDto(
    val isPremium: Boolean,
    val expiresAt: String?,
)
