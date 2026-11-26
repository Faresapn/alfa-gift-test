package com.andro.androiddeveloperatalfagift.data.paging

import androidx.paging.ExperimentalPagingApi
import androidx.paging.LoadType
import androidx.paging.PagingState
import androidx.paging.RemoteMediator
import androidx.room.withTransaction
import com.andro.androiddeveloperatalfagift.data.local.MovieDatabase
import com.andro.androiddeveloperatalfagift.data.local.MovieEntity
import com.andro.androiddeveloperatalfagift.data.local.RemoteKeyEntity
import com.andro.androiddeveloperatalfagift.data.mapper.toEntity
import com.andro.androiddeveloperatalfagift.data.remote.TmdbApi
import com.andro.androiddeveloperatalfagift.domain.model.MovieCategory
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Duration.Companion.hours

/**
 * Network → Room → UI. The grid only ever reads from Room, so whatever was fetched last
 * stays browsable offline; this mediator just tops the table up page by page.
 */
@OptIn(ExperimentalPagingApi::class)
class MovieRemoteMediator(
    private val category: MovieCategory,
    private val api: TmdbApi,
    private val db: MovieDatabase,
    private val now: () -> Long = System::currentTimeMillis,
) : RemoteMediator<Int, MovieEntity>() {

    private val movieDao = db.movieDao()
    private val keyDao = db.remoteKeyDao()

    override suspend fun initialize(): InitializeAction {
        val key = keyDao.get(category.path)
        val isFresh = key != null && now() - key.refreshedAt < CACHE_TTL_MS
        return if (isFresh) InitializeAction.SKIP_INITIAL_REFRESH else InitializeAction.LAUNCH_INITIAL_REFRESH
    }

    override suspend fun load(loadType: LoadType, state: PagingState<Int, MovieEntity>): MediatorResult {
        val existingKey = keyDao.get(category.path)
        val page = when (loadType) {
            LoadType.REFRESH -> 1
            LoadType.PREPEND -> return MediatorResult.Success(endOfPaginationReached = true)
            LoadType.APPEND -> existingKey?.nextPage
                ?: return MediatorResult.Success(endOfPaginationReached = existingKey != null)
        }

        return try {
            val response = api.movies(category.path, page)
            val lastPage = minOf(response.totalPages, TmdbApi.MAX_PAGE)
            val endReached = response.results.isEmpty() || page >= lastPage

            db.withTransaction {
                if (loadType == LoadType.REFRESH) movieDao.clear(category.path)
                keyDao.upsert(
                    RemoteKeyEntity(
                        category = category.path,
                        nextPage = if (endReached) null else page + 1,
                        refreshedAt = if (loadType == LoadType.REFRESH) now() else existingKey?.refreshedAt ?: now(),
                    ),
                )
                movieDao.upsertAll(
                    response.results.mapIndexed { index, dto ->
                        dto.toEntity(category, position = (page - 1) * TmdbApi.PAGE_SIZE + index)
                    },
                )
            }
            MediatorResult.Success(endOfPaginationReached = endReached)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            MediatorResult.Error(e)
        }
    }

    companion object {
        val CACHE_TTL_MS = 1.hours.inWholeMilliseconds
    }
}
