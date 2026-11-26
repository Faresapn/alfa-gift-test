package com.andro.androiddeveloperatalfagift.data.repository

import android.content.Context
import androidx.paging.testing.asSnapshot
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import app.cash.turbine.test
import com.andro.androiddeveloperatalfagift.core.common.AppError
import com.andro.androiddeveloperatalfagift.core.common.DataResult
import com.andro.androiddeveloperatalfagift.data.local.MovieDatabase
import com.andro.androiddeveloperatalfagift.di.NetworkModule
import com.andro.androiddeveloperatalfagift.domain.model.MovieCategory
import com.andro.androiddeveloperatalfagift.testing.FakeTmdbApi
import com.andro.androiddeveloperatalfagift.testing.TestData
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.net.SocketTimeoutException
import java.net.UnknownHostException

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = android.app.Application::class)
class DefaultMovieRepositoryTest {

    private lateinit var db: MovieDatabase
    private val api = FakeTmdbApi()

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext<Context>(), MovieDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() = db.close()

    private fun kotlinx.coroutines.test.TestScope.repository() =
        DefaultMovieRepository(api, db, NetworkModule.provideJson(), StandardTestDispatcher(testScheduler)) { 0L }

    @Test
    fun `first visit online emits network detail and caches it`() = runTest {
        api.details += TestData.detailDto(title = "Online")

        repository().movieDetail(1).test {
            val result = awaitItem() as DataResult.Success
            assertEquals("Online", result.data.title)
            assertEquals(false, result.fromCache)
            awaitComplete()
        }
        assertEquals(true, db.movieDetailDao().get(1) != null)
    }

    @Test
    fun `first visit offline emits a failure`() = runTest {
        api.details += UnknownHostException()

        repository().movieDetail(1).test {
            assertEquals(DataResult.Failure(AppError.NoConnection), awaitItem())
            awaitComplete()
        }
    }

    @Test
    fun `repeat visit offline serves cache with the refresh error attached`() = runTest {
        val repo = repository()
        api.details += TestData.detailDto(title = "Cached")
        repo.movieDetail(1).test { awaitItem(); awaitComplete() }

        api.details += SocketTimeoutException()
        repo.movieDetail(1).test {
            val cached = awaitItem() as DataResult.Success
            assertEquals(true, cached.fromCache)
            assertEquals(null, cached.refreshError)

            val stale = awaitItem() as DataResult.Success
            assertEquals("Cached", stale.data.title)
            assertEquals(AppError.Timeout, stale.refreshError)
            awaitComplete()
        }
    }

    @Test
    fun `repeat visit online shows cache first then fresh data`() = runTest {
        val repo = repository()
        api.details += TestData.detailDto(title = "Old title")
        repo.movieDetail(1).test { awaitItem(); awaitComplete() }

        api.details += TestData.detailDto(title = "New title")
        repo.movieDetail(1).test {
            assertEquals("Old title", (awaitItem() as DataResult.Success).data.title)
            assertEquals("New title", (awaitItem() as DataResult.Success).data.title)
            awaitComplete()
        }
    }

    @Test
    fun `movie stream pages through network into Room`() = runTest {
        api.moviePages += TestData.page(page = 1, totalPages = 2, ids = 1L..20L)
        api.moviePages += TestData.page(page = 2, totalPages = 2, ids = 21L..40L)

        val snapshot = repository().moviesStream(MovieCategory.POPULAR).asSnapshot {
            scrollTo(index = 30)
        }

        assertEquals((1L..40L).toList(), snapshot.map { it.id })
        assertEquals(listOf("popular" to 1, "popular" to 2), api.requestedMoviePages)
    }

    @Test
    fun `duplicate titles across pages appear only once`() = runTest {
        api.moviePages += TestData.page(page = 1, totalPages = 2, ids = 1L..20L)
        api.moviePages += TestData.page(page = 2, totalPages = 2, ids = 15L..34L)

        val snapshot = repository().moviesStream(MovieCategory.POPULAR).asSnapshot { scrollTo(index = 25) }

        assertEquals(snapshot.size, snapshot.map { it.id }.toSet().size)
    }
}
