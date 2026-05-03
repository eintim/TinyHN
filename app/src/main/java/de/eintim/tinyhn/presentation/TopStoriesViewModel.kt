package de.eintim.tinyhn.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import de.eintim.tinyhn.data.HnRepository
import de.eintim.tinyhn.data.HnStory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed class TopStoriesUiState {
    data object Loading : TopStoriesUiState()
    data class Success(
        val stories: List<HnStory>,
        val isLoadingMore: Boolean = false,
        val hasMore: Boolean = true,
    ) : TopStoriesUiState()
    data class Error(val message: String) : TopStoriesUiState()
}

class TopStoriesViewModel(
    private val repository: HnRepository = HnRepository(),
) : ViewModel() {

    private val _uiState = MutableStateFlow<TopStoriesUiState>(TopStoriesUiState.Loading)
    val uiState: StateFlow<TopStoriesUiState> = _uiState.asStateFlow()

    init {
        loadStories()
    }

    fun loadStories() {
        viewModelScope.launch {
            _uiState.value = TopStoriesUiState.Loading
            repository.loadInitial()
                .onSuccess { stories ->
                    _uiState.value = TopStoriesUiState.Success(
                        stories = stories,
                        hasMore = repository.hasMore
                    )
                }
                .onFailure { error ->
                    _uiState.value = TopStoriesUiState.Error(
                        message = error.message ?: "Failed to load stories"
                    )
                }
        }
    }

    fun loadMore() {
        val currentState = _uiState.value
        if ((currentState !is TopStoriesUiState.Success) || currentState.isLoadingMore) return

        viewModelScope.launch {
            _uiState.value = currentState.copy(isLoadingMore = true)
            repository.loadMore()
                .onSuccess { stories ->
                    _uiState.value = TopStoriesUiState.Success(
                        stories = stories,
                        isLoadingMore = false,
                        hasMore = repository.hasMore
                    )
                }
                .onFailure {
                    _uiState.value = currentState.copy(isLoadingMore = false)
                }
        }
    }
}
