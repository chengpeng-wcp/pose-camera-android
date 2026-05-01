package com.pose.camera.data.repository

import com.pose.camera.data.local.UserPreferences
import com.pose.camera.data.remote.ApiService
import com.pose.camera.data.remote.dto.LoginRequest
import com.pose.camera.data.remote.dto.RegisterRequest
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AuthRepository @Inject constructor(
    private val apiService: ApiService,
    private val userPreferences: UserPreferences,
) {
    val isLoggedIn: Flow<Boolean> = userPreferences.token.map { it != null }
    val isPremium: Flow<Boolean> = userPreferences.isPremium

    suspend fun login(phone: String): Result<Unit> = runCatching {
        val response = apiService.login(LoginRequest(phone))
        userPreferences.saveAuthToken(response.token, response.userId)
        refreshMembershipStatus()
    }

    suspend fun register(phone: String): Result<Unit> = runCatching {
        val response = apiService.register(RegisterRequest(phone))
        userPreferences.saveAuthToken(response.token, response.userId)
    }

    suspend fun refreshMembershipStatus() {
        val token = userPreferences.token.first() ?: return
        val status = apiService.getMembershipStatus("Bearer $token")
        userPreferences.savePremiumStatus(status.isPremium)
    }

    suspend fun logout() = userPreferences.clearAll()
}
