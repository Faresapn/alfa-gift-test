package com.andro.androiddeveloperatalfagift.data.paging

import android.content.Context
import androidx.paging.ExperimentalPagingApi
import androidx.paging.LoadType
import androidx.paging.PagingConfig
import androidx.paging.PagingState
import androidx.paging.RemoteMediator
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.andro.androiddeveloperatalfagift.data.local.MovieDatabase
import com.andro.androiddeveloperatalfagift.data.local.MovieEntity
import com.andro.androiddeveloperatalfagift.data.local.RemoteKeyEntity
import com.andro.androiddeveloperatalfagift.domain.model.MovieCategory
import com.andro.androiddeveloperatalfagift.testing.FakeTmdbApi
import com.andro.androiddeveloperatalfagift.testing.TestData
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.net.UnknownHostException

/** Integration test: real Room (in-memory) + mediator + scripted API. */
@OptIn(ExperimentalPagingApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = android.app.Application::class)
class MovieRemoteMediatorTest {

    private lateinit var db: MovieDatabase
    private val api = FakeTmdbApi()
    private var now = 1_000_000L
    private val emptyState = PagingState<Int, MovieEntity>(emptyList(), null, PagingConfig(20), 0)

    private fun mediator() = MovieRemoteMediator(MovieCategory.POPULAR, api, db) { now }

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext<Context>(), MovieDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() = db.close()

    @Test
    fun `refresh stores first page and next key`() = runTest {
        api.moviePages += TestData.page(page = 1, totalPages = 5, ids = 1L..20L)

        val result = mediator().load(LoadType.REFRESH, emptyState)

        assertTrue(result is RemoteMediator.MediatorResult.Success)
        assertFalse((result as RemoteMediator.MediatorResult.Success).endOfPaginationReached)
        assertEquals(2, db.remoteKeyDao().get("popular")?.nextPage)
        assertEquals(listOf("popular" to 1), api.requestedMoviePages)
    }

    @Test
    fun `append requests the stored next page and stops at the last one`() = runTest {
        db.remoteKeyDao().upsert(RemoteKeyEntity("popular", nextPage = 2, refreshedAt = now))
        api.moviePages += TestData.page(page = 2, totalPages = 2, ids = 21L..40L)

        val result = mediator().load(LoadType.APPEND, emptyState) as RemoteMediator.MediatorResult.Success

        assertEquals(listOf("popular" to 2), api.requestedMoviePages)
        assertTrue(result.endOfPaginationReached)
        assertNull(db.remoteKeyDao().get("popular")?.nextPage)
    }

    @Test
    fun `append after the end makes no request`() = runTest {
        db.remoteKeyDao().upsert(RemoteKeyEntity("popular", nextPage = null, refreshedAt = now))

        val result = mediator().load(LoadType.APPEND, emptyState) as RemoteMediator.MediatorResult.Success

        assertTrue(result.endOfPaginationReached)
        assertTrue(api.requestedMoviePages.isEmpty())
    }

    @Test
    fun `network failure returns Error and keeps cached rows`() = runTest {
        api.moviePages += TestData.page(page = 1, totalPages = 5, ids = 1L..20L)
        mediator().load(LoadType.REFRESH, emptyState)
        api.moviePages += UnknownHostException()

        val result = mediator().load(LoadType.REFRESH, emptyState)

        assertTrue(result is RemoteMediator.MediatorResult.Error)
        assertEquals(2, db.remoteKeyDao().get("popular")?.nextPage)
    }

    @Test
    fun `fresh cache skips the initial refresh, stale cache does not`() = runTest {
        db.remoteKeyDao().upsert(RemoteKeyEntity("popular", nextPage = 2, refreshedAt = now))
        assertEquals(RemoteMediator.InitializeAction.SKIP_INITIAL_REFRESH, mediator().initialize())

        now += MovieRemoteMediator.CACHE_TTL_MS + 1
        assertEquals(RemoteMediator.InitializeAction.LAUNCH_INITIAL_REFRESH, mediator().initialize())
    }

    @Test
    fun `TMDB 500 page cap ends pagination`() = runTest {
        db.remoteKeyDao().upsert(RemoteKeyEntity("popular", nextPage = 500, refreshedAt = now))
        api.moviePages += TestData.page(page = 500, totalPages = 9_000, ids = 1L..20L)

        val result = mediator().load(LoadType.APPEND, emptyState) as RemoteMediator.MediatorResult.Success

        assertTrue(result.endOfPaginationReached)
    }
}
