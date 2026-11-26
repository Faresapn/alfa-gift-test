package com.andro.androiddeveloperatalfagift.ui.detail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.andro.androiddeveloperatalfagift.core.common.AppError
import com.andro.androiddeveloperatalfagift.core.common.DataResult
import com.andro.androiddeveloperatalfagift.core.network.NetworkMonitor
import com.andro.androiddeveloperatalfagift.data.repository.MovieRepository
import com.andro.androiddeveloperatalfagift.domain.model.MovieDetail
import com.andro.androiddeveloperatalfagift.domain.model.Review
import com.andro.androiddeveloperatalfagift.ui.navigation.DetailDestination
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class DetailUiState(
    val movieId: Long,
    /** Title and poster arrive with navigation so the header renders before the network does. */
    val title: String,
    val posterPath: String?,
    val sharedKey: String,
    val detail: MovieDetail? = null,
    val isLoading: Boolean = true,
    /** Blocking error: nothing cached to show. */
    val error: AppError? = null,
    /** Non-blocking: showing a cached copy because refresh failed. */
    val staleError: AppError? = null,
    val isOnline: Boolean = true,
    val reviews: List<Review> = emptyList(),
    val reviewPage: Int = 0,
    val reviewTotalPages: Int = 0,
    val reviewTotal: Int = 0,
    val reviewsLoading: Boolean = false,
    val reviewsError: AppError? = null,
) {
    val canLoadMoreReviews: Boolean get() = reviewPage in 1 until reviewTotalPages
    val remainingReviews: Int get() = (reviewTotal - reviews.size).coerceAtLeast(0)
}

@HiltViewModel
class DetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: MovieRepository,
    networkMonitor: NetworkMonitor,
) : ViewModel() {

    private val args = DetailDestination.from(savedStateHandle)

    private val _uiState = MutableStateFlow(
        DetailUiState(
            movieId = args.movieId,
            title = args.title,
            posterPath = args.posterPath,
            sharedKey = args.sharedKey,
        ),
    )
    val uiState: StateFlow<DetailUiState> = _uiState.asStateFlow()

    private var loadJob: Job? = null

    init {
        load()
        viewModelScope.launch {
            networkMonitor.isOnline.collect { online ->
                val wasOffline = !_uiState.value.isOnline
                _uiState.update { it.copy(isOnline = online) }
                val state = _uiState.value
                if (online && wasOffline && (state.error != null || state.staleError != null)) load()
            }
        }
    }

    fun retry() = load()

    private fun load() {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            repository.movieDetail(args.movieId).collect { result ->
                when (result) {
                    is DataResult.Success -> _uiState.update { state ->
                        val reviews = result.data.reviews
                        // Keep reviews the user already paged through; only seed from page 1.
                        val seedReviews = state.reviewPage <= 1
                        state.copy(
                            detail = result.data,
                            title = result.data.title,
                            isLoading = result.fromCache && result.refreshError == null,
                            error = null,
                            staleError = result.refreshError,
                            reviews = if (seedReviews) reviews.reviews else state.reviews,
                            reviewPage = if (seedReviews) reviews.page else state.reviewPage,
                            reviewTotalPages = reviews.totalPages,
                            reviewTotal = reviews.totalResults,
                        )
                    }
                    is DataResult.Failure -> _uiState.update {
                        it.copy(isLoading = false, error = result.error)
                    }
                }
            }
        }
    }

    fun loadMoreReviews() {
        val state = _uiState.value
        if (state.reviewsLoading || !state.canLoadMoreReviews) return
        viewModelScope.launch {
            _uiState.update { it.copy(reviewsLoading = true, reviewsError = null) }
            when (val result = repository.reviews(args.movieId, state.reviewPage + 1)) {
                is DataResult.Success -> _uiState.update {
                    it.copy(
                        reviews = (it.reviews + result.data.reviews).distinctBy(Review::id),
                        reviewPage = result.data.page,
                        reviewTotalPages = result.data.totalPages,
                        reviewTotal = result.data.totalResults,
                        reviewsLoading = false,
                    )
                }
                is DataResult.Failure -> _uiState.update {
                    it.copy(reviewsLoading = false, reviewsError = result.error)
                }
            }
        }
    }
}
