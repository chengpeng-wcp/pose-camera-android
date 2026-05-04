package com.pose.camera.ui.pose_library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pose.camera.BuildConfig
import com.pose.camera.data.local.UserPreferences
import com.pose.camera.data.remote.dto.PoseLibraryFacetsResponse
import com.pose.camera.data.remote.dto.PoseLibraryTabDto
import com.pose.camera.data.remote.dto.toDomain
import com.pose.camera.data.repository.PoseRepository
import com.pose.camera.domain.model.Pose
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PoseLibraryUiState(
    val tabs: List<PoseLibraryTabDto> = emptyList(),
    val facetOptions: List<String> = emptyList(),
    val selectedTabId: String = "scene",
    val selectedFacet: String = "",
    val poses: List<Pose> = emptyList(),
    val isPremium: Boolean = false,
    val isLoadingFacets: Boolean = true,
    val isLoadingPoses: Boolean = false,
    val errorMessage: String? = null,
)

@HiltViewModel
class PoseLibraryViewModel @Inject constructor(
    private val poseRepository: PoseRepository,
    private val userPreferences: UserPreferences,
) : ViewModel() {

    private val _state = MutableStateFlow(PoseLibraryUiState())
    val state: StateFlow<PoseLibraryUiState> = _state.asStateFlow()

    private var cachedFacets: PoseLibraryFacetsResponse? = null
    private var posesJob: Job? = null

    init {
        viewModelScope.launch {
            userPreferences.isPremium.collect { premium ->
                _state.update { it.copy(isPremium = premium) }
            }
        }
        refreshFacets()
    }

    fun refreshFacets() {
        viewModelScope.launch {
            _state.update { it.copy(isLoadingFacets = true, errorMessage = null) }
            if (BuildConfig.USE_LOCAL_POSE_ASSETS) {
                cachedFacets = null
                _state.update {
                    it.copy(
                        isLoadingFacets = false,
                        errorMessage = "当前为本地 Pose 调试模式。请在 android/local.properties 设置 pose.debug.localPoses=false 并启动后端 API。",
                    )
                }
                return@launch
            }
            poseRepository.fetchPoseLibraryFacets()
                .onSuccess { res ->
                    cachedFacets = res
                    val tabId = res.tabs.firstOrNull()?.id ?: "scene"
                    val options = optionsForTabId(tabId)
                    val first = options.firstOrNull().orEmpty()
                    _state.update {
                        it.copy(
                            tabs = res.tabs,
                            selectedTabId = tabId,
                            facetOptions = options,
                            selectedFacet = first,
                            isLoadingFacets = false,
                        )
                    }
                    if (first.isNotEmpty()) loadPoses(tabId, first)
                    else {
                        _state.update { it.copy(poses = emptyList(), isLoadingPoses = false) }
                    }
                }
                .onFailure { e ->
                    cachedFacets = null
                    _state.update {
                        it.copy(
                            isLoadingFacets = false,
                            errorMessage = e.message ?: "网络错误",
                        )
                    }
                }
        }
    }

    fun onTabSelected(tabId: String) {
        val options = optionsForTabId(tabId)
        val first = options.firstOrNull().orEmpty()
        _state.update {
            it.copy(
                selectedTabId = tabId,
                facetOptions = options,
                selectedFacet = first,
                poses = emptyList(),
            )
        }
        if (first.isNotEmpty()) loadPoses(tabId, first)
        else _state.update { it.copy(poses = emptyList(), isLoadingPoses = false) }
    }

    fun onFacetSelected(value: String) {
        if (value == _state.value.selectedFacet && _state.value.poses.isNotEmpty()) return
        _state.update { it.copy(selectedFacet = value) }
        loadPoses(_state.value.selectedTabId, value)
    }

    private fun optionsForTabId(tabId: String): List<String> {
        val f = cachedFacets?.facetOptions ?: return emptyList()
        return when (tabId) {
            "scene" -> f.scene
            "style" -> f.style
            "shot" -> f.shot
            "people" -> f.people
            else -> f.scene
        }
    }

    private fun loadPoses(tab: String, value: String) {
        posesJob?.cancel()
        posesJob = viewModelScope.launch {
            _state.update { it.copy(isLoadingPoses = true, errorMessage = null) }
            poseRepository.fetchPoseLibraryPoses(tab, value)
                .onSuccess { dtos ->
                    _state.update {
                        it.copy(
                            isLoadingPoses = false,
                            poses = dtos.map { d -> d.toDomain() },
                        )
                    }
                }
                .onFailure { e ->
                    _state.update {
                        it.copy(
                            isLoadingPoses = false,
                            errorMessage = e.message ?: "加载模板失败",
                        )
                    }
                }
        }
    }
}
