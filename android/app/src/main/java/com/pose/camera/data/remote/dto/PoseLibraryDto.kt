package com.pose.camera.data.remote.dto

import com.google.gson.annotations.SerializedName

data class PoseLibraryTabDto(
    val id: String,
    val label: String,
)

data class PoseLibraryFacetOptions(
    val scene: List<String> = emptyList(),
    val style: List<String> = emptyList(),
    val shot: List<String> = emptyList(),
    val people: List<String> = emptyList(),
)

data class PoseLibraryFacetsResponse(
    val tabs: List<PoseLibraryTabDto>,
    @SerializedName("facetOptions") val facetOptions: PoseLibraryFacetOptions,
)

data class PoseLibraryPosesResponse(
    val data: List<PoseDto>,
)
