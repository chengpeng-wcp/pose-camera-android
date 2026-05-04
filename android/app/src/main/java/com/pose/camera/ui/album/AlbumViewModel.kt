package com.pose.camera.ui.album

import androidx.lifecycle.ViewModel
import com.pose.camera.data.local.AppCaptureRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.io.File
import javax.inject.Inject

data class AlbumUiState(
    val items: List<File> = emptyList(),
    val selectionMode: Boolean = false,
    val selectedPaths: Set<String> = emptySet(),
    val viewerFile: File? = null,
)

@HiltViewModel
class AlbumViewModel @Inject constructor(
    private val appCaptureRepository: AppCaptureRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(AlbumUiState())
    val uiState: StateFlow<AlbumUiState> = _uiState.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        _uiState.update {
            it.copy(items = appCaptureRepository.listCapturesDescending())
        }
    }

    fun toggleSelectionMode() {
        _uiState.update { s ->
            if (s.selectionMode) {
                s.copy(selectionMode = false, selectedPaths = emptySet())
            } else {
                s.copy(selectionMode = true)
            }
        }
    }

    fun cancelSelectionMode() {
        _uiState.update { it.copy(selectionMode = false, selectedPaths = emptySet()) }
    }

    fun toggleSelectItem(file: File) {
        val path = file.absolutePath
        _uiState.update { s ->
            val next = s.selectedPaths.toMutableSet()
            if (path in next) next.remove(path) else next.add(path)
            s.copy(selectedPaths = next)
        }
    }

    fun openViewer(file: File) {
        _uiState.update { it.copy(viewerFile = file) }
    }

    fun closeViewer() {
        _uiState.update { it.copy(viewerFile = null) }
    }

    fun deleteFiles(files: Collection<File>) {
        val paths = files.map { it.absolutePath }.toSet()
        files.forEach { appCaptureRepository.delete(it) }
        _uiState.update { s ->
            val vf = s.viewerFile
            val closeViewer = vf != null && paths.contains(vf.absolutePath)
            s.copy(
                items = appCaptureRepository.listCapturesDescending(),
                selectedPaths = emptySet(),
                selectionMode = false,
                viewerFile = if (closeViewer) null else vf,
            )
        }
    }

    fun exportFiles(files: Collection<File>): Int {
        var ok = 0
        for (f in files) {
            if (appCaptureRepository.exportToPublicPictures(f)) ok++
            if (f.extension.equals("jpg", ignoreCase = true)) {
                val parent = f.parentFile ?: continue
                val live = File(parent, "${f.nameWithoutExtension}_live.mp4")
                if (live.exists() && appCaptureRepository.exportToPublicPictures(live)) ok++
            }
        }
        return ok
    }

    fun hasLivePhoto(jpg: File): Boolean = appCaptureRepository.liveVideoForPhoto(jpg) != null
}
