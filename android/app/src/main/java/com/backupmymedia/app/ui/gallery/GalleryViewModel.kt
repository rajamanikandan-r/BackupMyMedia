package com.backupmymedia.app.ui.gallery

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.backupmymedia.app.data.model.Photo
import com.backupmymedia.app.data.model.TagGroups
import com.backupmymedia.app.data.repository.PhotoRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class GalleryUiState(
    val photos: List<Photo> = emptyList(),
    val tagGroups: TagGroups = TagGroups(),
    val activeTags: Set<String> = emptySet(),
    val currentPage: Int = 1,
    val totalPages: Int = 1,
    val isLoadingPhotos: Boolean = false,
    val isLoadingTags: Boolean = false,
    val errorMessage: String? = null,
    val selectedPhoto: Photo? = null,
)

@HiltViewModel
class GalleryViewModel @Inject constructor(
    private val repository: PhotoRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(GalleryUiState())
    val uiState: StateFlow<GalleryUiState> = _uiState

    init {
        loadTags()
        loadPhotos(page = 1)
    }

    fun loadTags() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingTags = true) }
            try {
                val tagGroups = repository.getTags()
                _uiState.update { it.copy(tagGroups = tagGroups, isLoadingTags = false) }
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoadingTags = false) }
            }
        }
    }

    fun loadPhotos(page: Int = _uiState.value.currentPage) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingPhotos = true, errorMessage = null) }
            try {
                val tags = _uiState.value.activeTags.toList()
                val (photos, totalPages) = repository.getPhotos(
                    tags = tags,
                    page = page,
                )
                _uiState.update { state ->
                    state.copy(
                        photos = photos,
                        currentPage = page,
                        totalPages = totalPages,
                        isLoadingPhotos = false,
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoadingPhotos = false,
                        errorMessage = e.message ?: "Failed to load photos",
                    )
                }
            }
        }
    }

    fun toggleTag(tag: String) {
        _uiState.update { state ->
            val newTags = if (tag in state.activeTags) {
                state.activeTags - tag
            } else {
                // Location, year, camera tags are mutually exclusive within their group
                val (locations, years, cameras) = Triple(
                    state.tagGroups.locations.toSet(),
                    state.tagGroups.years.toSet(),
                    state.tagGroups.cameras.toSet(),
                )
                val exclusiveGroups = listOf(locations, years, cameras)
                val newActive = state.activeTags.toMutableSet()
                for (group in exclusiveGroups) {
                    if (tag in group) {
                        newActive.removeAll(group)
                        break
                    }
                }
                newActive + tag
            }
            state.copy(activeTags = newTags, currentPage = 1)
        }
        loadPhotos(page = 1)
    }

    fun clearTags() {
        _uiState.update { it.copy(activeTags = emptySet(), currentPage = 1) }
        loadPhotos(page = 1)
    }

    fun nextPage() {
        val state = _uiState.value
        if (state.currentPage < state.totalPages) {
            loadPhotos(page = state.currentPage + 1)
        }
    }

    fun prevPage() {
        val state = _uiState.value
        if (state.currentPage > 1) {
            loadPhotos(page = state.currentPage - 1)
        }
    }

    fun selectPhoto(photo: Photo?) {
        _uiState.update { it.copy(selectedPhoto = photo) }
    }

    fun refresh() {
        loadTags()
        loadPhotos(page = 1)
    }
}
