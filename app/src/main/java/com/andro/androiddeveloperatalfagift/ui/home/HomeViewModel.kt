package com.andro.androiddeveloperatalfagift.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import com.andro.androiddeveloperatalfagift.core.network.NetworkMonitor
import com.andro.androiddeveloperatalfagift.data.repository.MovieRepository
import com.andro.androiddeveloperatalfagift.domain.model.Movie
import com.andro.androiddeveloperatalfagift.domain.model.MovieCategory
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val repository: MovieRepository,
    networkMonitor: NetworkMonitor,
) : ViewModel() {

    val categories: List<MovieCategory> = MovieCategory.entries

    /** One cached paging stream per tab, so swiping between tabs never refetches. */
    private val streams = mutableMapOf<MovieCategory, Flow<PagingData<Movie>>>()

    fun movies(category: MovieCategory): Flow<PagingData<Movie>> =
        streams.getOrPut(category) { repository.moviesStream(category).cachedIn(viewModelScope) }

    val isOnline: StateFlow<Boolean> = networkMonitor.isOnline
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), initialValue = true)
}
