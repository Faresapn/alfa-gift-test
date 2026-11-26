package com.andro.androiddeveloperatalfagift.testing

import androidx.paging.PagingData
import com.andro.androiddeveloperatalfagift.core.common.DataResult
import com.andro.androiddeveloperatalfagift.core.network.NetworkMonitor
import com.andro.androiddeveloperatalfagift.data.remote.TmdbApi
import com.andro.androiddeveloperatalfagift.data.remote.dto.MovieDetailDto
import com.andro.androiddeveloperatalfagift.data.remote.dto.MovieDto
import com.andro.androiddeveloperatalfagift.data.remote.dto.PagedResponse
import com.andro.androiddeveloperatalfagift.data.remote.dto.ReviewDto
import com.andro.androiddeveloperatalfagift.data.repository.MovieRepository
import com.andro.androiddeveloperatalfagift.domain.model.Movie
import com.andro.androiddeveloperatalfagift.domain.model.MovieCategory
import com.andro.androiddeveloperatalfagift.domain.model.MovieDetail
import com.andro.androiddeveloperatalfagift.domain.model.Review
import com.andro.androiddeveloperatalfagift.domain.model.ReviewPage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.rules.TestWatcher
import org.junit.runner.Description
import java.net.UnknownHostException

@OptIn(ExperimentalCoroutinesApi::class)
class MainDispatcherRule(val dispatcher: TestDispatcher = UnconfinedTestDispatcher()) : TestWatcher() {
    override fun starting(description: Description) = Dispatchers.setMain(dispatcher)
    override fun finished(description: Description) = Dispatchers.resetMain()
}

class FakeNetworkMonitor(online: Boolean = true) : NetworkMonitor {
    val state = MutableStateFlow(online)
    override val isOnline: Flow<Boolean> = state
}

/** Scriptable API: each call pops a queued response, or throws if the queued item is a Throwable. */
class FakeTmdbApi : TmdbApi {
    val moviePages = ArrayDeque<Any>()
    val details = ArrayDeque<Any>()
    val reviewPages = ArrayDeque<Any>()
    val requestedMoviePages = mutableListOf<Pair<String, Int>>()

    override suspend fun movies(category: String, page: Int): PagedResponse<MovieDto> {
        requestedMoviePages += category to page
        return next(moviePages)
    }

    override suspend fun movieDetail(id: Long, append: String): MovieDetailDto = next(details)

    override suspend fun reviews(id: Long, page: Int): PagedResponse<ReviewDto> = next(reviewPages)

    @Suppress("UNCHECKED_CAST")
    private fun <T> next(queue: ArrayDeque<Any>): T {
        val item = queue.removeFirstOrNull() ?: throw UnknownHostException("no scripted response")
        if (item is Throwable) throw item
        return item as T
    }
}

class FakeMovieRepository : MovieRepository {
    var detailEmissions: List<DataResult<MovieDetail>> = emptyList()
    var reviewResult: DataResult<ReviewPage> = DataResult.Success(ReviewPage(emptyList(), 2, 2, 0))
    var detailCalls = 0
    val requestedReviewPages = mutableListOf<Int>()

    override fun moviesStream(category: MovieCategory): Flow<PagingData<Movie>> = emptyFlow()

    override fun movieDetail(id: Long): Flow<DataResult<MovieDetail>> = flow {
        detailCalls++
        detailEmissions.forEach { emit(it) }
    }

    override suspend fun reviews(movieId: Long, page: Int): DataResult<ReviewPage> {
        requestedReviewPages += page
        return reviewResult
    }
}

object TestData {
    fun movieDto(id: Long, title: String = "Movie $id") =
        MovieDto(id = id, title = title, posterPath = "/p$id.jpg", releaseDate = "2024-05-01", voteAverage = 7.5)

    fun page(page: Int, totalPages: Int, ids: LongRange) =
        PagedResponse(page = page, results = ids.map { movieDto(it) }, totalPages = totalPages, totalResults = totalPages * 20)

    fun review(id: String, author: String = "Reviewer $id") =
        Review(id = id, author = author, avatarPath = null, rating = 8.0, content = "Review $id content", createdAt = "2024-03-01T10:00:00.000Z")

    fun detail(
        id: Long = 1,
        title: String = "Dune: Part Two",
        reviews: ReviewPage = ReviewPage(listOf(review("r1"), review("r2")), page = 1, totalPages = 2, totalResults = 4),
    ) = MovieDetail(
        id = id,
        title = title,
        tagline = "Long live the fighters.",
        overview = "Paul Atreides unites with the Fremen.",
        posterPath = "/poster.jpg",
        backdropPath = "/backdrop.jpg",
        releaseDate = "2024-02-27",
        runtimeMinutes = 167,
        voteAverage = 8.2,
        voteCount = 6123,
        genres = listOf("Science Fiction", "Adventure"),
        status = "Released",
        originalLanguage = "en",
        trailer = null,
        reviews = reviews,
    )

    fun detailDto(id: Long = 1, title: String = "Dune: Part Two") = MovieDetailDto(id = id, title = title, voteAverage = 8.2)
}
