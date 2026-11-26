package com.andro.androiddeveloperatalfagift.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.paging.LoadState
import androidx.paging.LoadStates
import androidx.paging.PagingData
import com.andro.androiddeveloperatalfagift.core.common.AppError
import com.andro.androiddeveloperatalfagift.domain.model.Movie
import com.andro.androiddeveloperatalfagift.domain.model.MovieCategory
import com.andro.androiddeveloperatalfagift.domain.model.ReviewPage
import com.andro.androiddeveloperatalfagift.testing.TestData
import com.andro.androiddeveloperatalfagift.ui.detail.DetailScreen
import com.andro.androiddeveloperatalfagift.ui.detail.DetailUiState
import com.andro.androiddeveloperatalfagift.ui.home.HomeScreen
import com.andro.androiddeveloperatalfagift.ui.theme.ProgrammeTheme
import kotlinx.coroutines.flow.flowOf
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.net.UnknownHostException

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = android.app.Application::class, qualifiers = "w411dp-h891dp-xxhdpi")
class ScreensUiTest {

    @get:Rule
    val compose = createComposeRule()

    private val movies = (1L..6L).map { Movie(it, "Film number $it", null, "2024-01-0$it", 7.0 + it / 10.0) }

    private fun home(data: PagingData<Movie>, isOnline: Boolean = true, onClick: (Movie, MovieCategory) -> Unit = { _, _ -> }) {
        compose.setContent {
            ProgrammeTheme {
                HomeScreen(
                    categories = MovieCategory.entries,
                    isOnline = isOnline,
                    moviesFor = { flowOf(data) },
                    onMovieClick = onClick,
                )
            }
        }
    }

    @Test
    fun home_shows_posters_and_opens_detail_on_tap() {
        var clicked: Pair<Movie, MovieCategory>? = null
        home(PagingData.from(movies)) { movie, category -> clicked = movie to category }

        compose.onNodeWithText("Film number 1").assertIsDisplayed()
        compose.onNodeWithTag("movie_1").performClick()

        assertEquals(1L, clicked?.first?.id)
        assertEquals(MovieCategory.POPULAR, clicked?.second)
    }

    @Test
    fun home_shows_full_error_when_nothing_is_cached() {
        val failed = LoadStates(
            refresh = LoadState.Error(UnknownHostException()),
            prepend = LoadState.NotLoading(false),
            append = LoadState.NotLoading(false),
        )
        home(PagingData.from(emptyList(), sourceLoadStates = failed))

        compose.onNodeWithTag("error_state").assertIsDisplayed()
        compose.onNodeWithText("No internet connection").assertIsDisplayed()
    }

    @Test
    fun home_shows_offline_line() {
        home(PagingData.from(movies), isOnline = false)
        compose.onNodeWithTag("offline_line").assertIsDisplayed()
    }

    @Test
    fun home_shows_skeleton_while_first_page_loads() {
        val loading = LoadStates(LoadState.Loading, LoadState.NotLoading(false), LoadState.NotLoading(false))
        home(PagingData.from(emptyList(), sourceLoadStates = loading))
        compose.onNodeWithTag("skeleton_grid").assertIsDisplayed()
    }

    private fun detail(state: DetailUiState, onRetry: () -> Unit = {}, onMore: () -> Unit = {}) {
        compose.setContent {
            ProgrammeTheme { DetailScreen(state, onBack = {}, onRetry = onRetry, onLoadMoreReviews = onMore) }
        }
    }

    private val baseState = DetailUiState(movieId = 1, title = "Dune: Part Two", posterPath = null, sharedKey = "k")

    @Test
    fun detail_renders_info_trailer_fallback_and_reviews() {
        val d = TestData.detail()
        var moreClicks = 0
        detail(
            baseState.copy(
                detail = d,
                isLoading = false,
                reviews = d.reviews.reviews,
                reviewPage = 1,
                reviewTotalPages = 2,
                reviewTotal = 4,
            ),
            onMore = { moreClicks++ },
        )

        compose.onNodeWithTag("detail_title").assertIsDisplayed()
        compose.onNodeWithTag("tagline").assertExists()
        compose.onNodeWithTag("no_trailer").performScrollTo().assertIsDisplayed()
        compose.onNodeWithTag("review_r1").performScrollTo().assertIsDisplayed()
        compose.onNodeWithTag("more_reviews").performScrollTo().performClick()
        assertEquals(1, moreClicks)
    }

    @Test
    fun detail_without_reviews_says_so() {
        val d = TestData.detail(reviews = ReviewPage(emptyList(), 1, 1, 0))
        detail(baseState.copy(detail = d, isLoading = false))
        compose.onNodeWithTag("no_reviews").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun detail_error_offers_retry() {
        var retries = 0
        detail(baseState.copy(isLoading = false, error = AppError.Server(502)), onRetry = { retries++ })

        compose.onNodeWithText("TMDB answered with error 502, so the problem is on their side. Try again in a few minutes.").assertIsDisplayed()
        compose.onNodeWithText("Try again").performClick()
        assertEquals(1, retries)
    }

    @Test
    fun detail_shows_skeleton_while_loading() {
        // The shimmer is an infinite animation; drive the clock manually so the test can settle.
        compose.mainClock.autoAdvance = false
        detail(baseState)
        compose.mainClock.advanceTimeBy(500)
        compose.onNodeWithTag("detail_skeleton").assertIsDisplayed()
        compose.onNodeWithTag("detail_title").assertIsDisplayed()
    }
}
