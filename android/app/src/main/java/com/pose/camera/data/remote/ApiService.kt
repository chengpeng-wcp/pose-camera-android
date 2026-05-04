package com.pose.camera.data.remote

import com.pose.camera.data.remote.dto.*
import retrofit2.http.*

interface ApiService {

    @GET("api/v1/poses")
    suspend fun getPoses(
        @Query("category") category: String? = null,
        @Query("level") level: String? = null,
        @Query("page") page: Int = 1,
        @Query("pageSize") pageSize: Int = 50,
    ): PoseListResponse

    @GET("api/v1/poses/updates")
    suspend fun getPoseUpdates(
        @Query("since") since: String? = null,
    ): PoseUpdatesResponse

    @GET("api/v1/categories")
    suspend fun getCategories(): List<CategoryDto>

    @GET("api/v1/pose-library/facets")
    suspend fun getPoseLibraryFacets(): PoseLibraryFacetsResponse

    @GET("api/v1/pose-library/poses")
    suspend fun getPoseLibraryPoses(
        @Query("tab") tab: String,
        @Query("value") value: String,
    ): PoseLibraryPosesResponse

    @POST("api/v1/auth/register")
    suspend fun register(@Body body: RegisterRequest): AuthResponse

    @POST("api/v1/auth/login")
    suspend fun login(@Body body: LoginRequest): AuthResponse

    @GET("api/v1/membership/status")
    suspend fun getMembershipStatus(
        @Header("Authorization") token: String,
    ): MembershipStatusDto
}
