package com.andro.androiddeveloperatalfagift.data.local

import androidx.paging.PagingSource
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.Upsert

/**
 * One row per (category, movie). The composite key also de-duplicates titles that TMDB
 * returns on more than one page, which would otherwise crash a keyed lazy grid.
 */
@Entity(
    tableName = "movies",
    primaryKeys = ["category", "id"],
    indices = [Index(value = ["category", "position"])],
)
data class MovieEntity(
    val id: Long,
    val category: String,
    val position: Int,
    val title: String,
    val posterPath: String?,
    val releaseDate: String?,
    val voteAverage: Double,
)

/** Paging bookkeeping per category: the next page to request and when page 1 was fetched. */
@Entity(tableName = "remote_keys")
data class RemoteKeyEntity(
    @PrimaryKey val category: String,
    val nextPage: Int?,
    val refreshedAt: Long,
)

/** Full movie detail stored as a JSON document; read as a whole, never queried by field. */
@Entity(tableName = "movie_details")
data class MovieDetailEntity(
    @PrimaryKey val id: Long,
    val payload: String,
    val updatedAt: Long,
)

@Dao
interface MovieDao {
    @Query("SELECT * FROM movies WHERE category = :category ORDER BY position ASC")
    fun pagingSource(category: String): PagingSource<Int, MovieEntity>

    @Upsert
    suspend fun upsertAll(movies: List<MovieEntity>)

    @Query("DELETE FROM movies WHERE category = :category")
    suspend fun clear(category: String)
}

@Dao
interface RemoteKeyDao {
    @Query("SELECT * FROM remote_keys WHERE category = :category")
    suspend fun get(category: String): RemoteKeyEntity?

    @Upsert
    suspend fun upsert(key: RemoteKeyEntity)
}

@Dao
interface MovieDetailDao {
    @Query("SELECT * FROM movie_details WHERE id = :id")
    suspend fun get(id: Long): MovieDetailEntity?

    @Upsert
    suspend fun upsert(detail: MovieDetailEntity)
}

@Database(
    entities = [MovieEntity::class, RemoteKeyEntity::class, MovieDetailEntity::class],
    version = 1,
    exportSchema = true,
)
abstract class MovieDatabase : RoomDatabase() {
    abstract fun movieDao(): MovieDao
    abstract fun remoteKeyDao(): RemoteKeyDao
    abstract fun movieDetailDao(): MovieDetailDao
}
