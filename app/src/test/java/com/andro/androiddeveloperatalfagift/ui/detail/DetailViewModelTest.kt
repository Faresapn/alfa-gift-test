package com.andro.androiddeveloperatalfagift.ui.detail

import androidx.lifecycle.SavedStateHandle
import com.andro.androiddeveloperatalfagift.core.common.AppError
import com.andro.androiddeveloperatalfagift.core.common.DataResult
import com.andro.androiddeveloperatalfagift.domain.model.ReviewPage
import com.andro.androiddeveloperatalfagift.testing.FakeMovieRepository
import com.andro.androiddeveloperatalfagift.testing.FakeNetworkMonitor
import com.andro.androiddeveloperatalfagift.testing.MainDispatcherRule
import com.andro.androiddeveloperatalfagift.testing.TestData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class DetailViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakeMovieRepository()
    private val network = FakeNetworkMonitor()

    private fun viewModel() = DetailViewModel(
        SavedStateHandle(mapOf("movieId" to 1L, "title" to "From grid", "posterPath" to "/p.jpg", "sharedKey" to "k")),
        repository,
        network,
    )

    @Test
    fun `header is available immediately from navigation args`() {
        repository.detailEmissions = emptyList()
        val state = viewModel().uiState.value
        assertEquals("From grid", state.title)
        assertEquals("/p.jpg", state.posterPath)
        assertTrue(state.isLoading)
    }

    @Test
    fun `success fills detail and seeds first review page`() {
        repository.detailEmissions = listOf(DataResult.Success(TestData.detail()))

        val state = viewModel().uiState.value

        assertFalse(state.isLoading)
        assertEquals("Dune: Part Two", state.detail?.title)
        assertEquals(2, state.reviews.size)
        assertTrue(state.canLoadMoreReviews)
        assertEquals(2, state.remainingReviews)
    }

    @Test
    fun `failure without cache is a blocking error`() {
        repository.detailEmissions = listOf(DataResult.Failure(AppError.NoConnection))

        val state = viewModel().uiState.value

        assertEquals(AppError.NoConnection, state.error)
        assertNull(state.detail)
        assertFalse(state.isLoading)
    }

    @Test
    fun `cached copy with refresh error is shown with a non blocking notice`() {
        repository.detailEmissions = listOf(
            DataResult.Success(TestData.detail(), fromCache = true),
            DataResult.Success(TestData.detail(), fromCache = true, refreshError = AppError.Timeout),
        )

        val state = viewModel().uiState.value

        assertNull(state.error)
        assertEquals(AppError.Timeout, state.staleError)
        assertFalse(state.isLoading)
    }

    @Test
    fun `retry reloads after a failure`() {
        repository.detailEmissions = listOf(DataResult.Failure(AppError.Server(500)))
        val vm = viewModel()

        repository.detailEmissions = listOf(DataResult.Success(TestData.detail()))
        vm.retry()

        assertNull(vm.uiState.value.error)
        assertEquals(2, repository.detailCalls)
    }

    @Test
    fun `reconnecting retries automatically`() {
        network.state.value = false
        repository.detailEmissions = listOf(DataResult.Failure(AppError.NoConnection))
        val vm = viewModel()

        repository.detailEmissions = listOf(DataResult.Success(TestData.detail()))
        network.state.value = true

        assertEquals(2, repository.detailCalls)
        assertEquals("Dune: Part Two", vm.uiState.value.detail?.title)
    }

    @Test
    fun `load more appends the next review page without duplicates`() {
        repository.detailEmissions = listOf(DataResult.Success(TestData.detail()))
        repository.reviewResult = DataResult.Success(
            ReviewPage(listOf(TestData.review("r2"), TestData.review("r3"), TestData.review("r4")), page = 2, totalPages = 2, totalResults = 4),
        )
        val vm = viewModel()

        vm.loadMoreReviews()

        val state = vm.uiState.value
        assertEquals(listOf(2), repository.requestedReviewPages)
        assertEquals(listOf("r1", "r2", "r3", "r4"), state.reviews.map { it.id })
        assertFalse(state.canLoadMoreReviews)
    }

    @Test
    fun `load more failure keeps existing reviews and exposes the error`() {
        repository.detailEmissions = listOf(DataResult.Success(TestData.detail()))
        repository.reviewResult = DataResult.Failure(AppError.NoConnection)
        val vm = viewModel()

        vm.loadMoreReviews()

        val state = vm.uiState.value
        assertEquals(2, state.reviews.size)
        assertEquals(AppError.NoConnection, state.reviewsError)
        assertFalse(state.reviewsLoading)
        assertTrue(state.canLoadMoreReviews)
    }

    @Test
    fun `load more is ignored when everything is loaded`() {
        repository.detailEmissions = listOf(
            DataResult.Success(TestData.detail(reviews = ReviewPage(listOf(TestData.review("r1")), 1, 1, 1))),
        )
        val vm = viewModel()

        vm.loadMoreReviews()

        assertTrue(repository.requestedReviewPages.isEmpty())
    }
}
