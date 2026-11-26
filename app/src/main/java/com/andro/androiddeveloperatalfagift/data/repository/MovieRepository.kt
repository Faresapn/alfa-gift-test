package com.andro.androiddeveloperatalfagift.data.repository

import androidx.paging.ExperimentalPagingApi
import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.paging.map
import com.andro.androiddeveloperatalfagift.core.common.DataResult
import com.andro.androiddeveloperatalfagift.core.common.safeCall
import com.andro.androiddeveloperatalfagift.data.local.MovieDatabase
import com.andro.androiddeveloperatalfagift.data.local.MovieDetailEntity
import com.andro.androiddeveloperatalfagift.data.local.MovieEntity
import com.andro.androiddeveloperatalfagift.data.mapper.toDomain
import com.andro.androiddeveloperatalfagift.data.mapper.toReviewPage
import com.andro.androiddeveloperatalfagift.data.paging.MovieRemoteMediator
import com.andro.androiddeveloperatalfagift.data.remote.TmdbApi
import com.andro.androiddeveloperatalfagift.di.IoDispatcher
import com.andro.androiddeveloperatalfagift.domain.model.Movie
import com.andro.androiddeveloperatalfagift.domain.model.MovieCategory
import com.andro.androiddeveloperatalfagift.domain.model.MovieDetail
import com.andro.androiddeveloperatalfagift.domain.model.ReviewPage
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import javax.inject.Inject

interface MovieRepository {
    /** Endless, offline-capable stream of a category, backed by Room. */
    fun moviesStream(category: MovieCategory): Flow<PagingData<Movie>>

    /**
     * Offline-first detail: emits the cached copy first (if any), then the network result.
     * When the network fails but a cached copy exists, that copy is re-emitted with a refreshError.
     */
    fun movieDetail(id: Long): Flow<DataResult<MovieDetail>>

    /** Further review pages are fetched on demand and are not cached. */
    suspend fun reviews(movieId: Long, page: Int): DataResult<ReviewPage>
}

class DefaultMovieRepository @Inject constructor(
    private val api: TmdbApi,
    private val db: MovieDatabase,
    private val json: Json,
    @IoDispatcher private val io: CoroutineDispatcher,
    private val now: () -> Long,
) : MovieRepository {

    @OptIn(ExperimentalPagingApi::class)
    override fun moviesStream(category: MovieCategory): Flow<PagingData<Movie>> = Pager(
        config = PagingConfig(
            pageSize = TmdbApi.PAGE_SIZE,
            prefetchDistance = TmdbApi.PAGE_SIZE / 2,
            enablePlaceholders = false,
        ),
        remoteMediator = MovieRemoteMediator(category, api, db, now),
        pagingSourceFactory = { db.movieDao().pagingSource(category.path) },
    ).flow.map { paging -> paging.map(MovieEntity::toDomain) }

    override fun movieDetail(id: Long): Flow<DataResult<MovieDetail>> = flow {
        val detailDao = db.movieDetailDao()
        val cached = detailDao.get(id)?.let { entity ->
            runCatching { json.decodeFromString<MovieDetail>(entity.payload) }.getOrNull()
        }
        if (cached != null) emit(DataResult.Success(cached, fromCache = true))

        when (val remote = safeCall { api.movieDetail(id).toDomain() }) {
            is DataResult.Success -> {
                detailDao.upsert(MovieDetailEntity(id, json.encodeToString(remote.data), now()))
                emit(DataResult.Success(remote.data))
            }
            is DataResult.Failure -> emit(
                if (cached != null) DataResult.Success(cached, fromCache = true, refreshError = remote.error)
                else remote,
            )
        }
    }.flowOn(io)

    override suspend fun reviews(movieId: Long, page: Int): DataResult<ReviewPage> = withContext(io) {
        safeCall { api.reviews(movieId, page).toReviewPage() }
    }
}
