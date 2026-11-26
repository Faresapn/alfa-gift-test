package com.andro.androiddeveloperatalfagift.domain.model

import kotlinx.serialization.Serializable

enum class MovieCategory(val path: String) {
    POPULAR("popular"),
    NOW_PLAYING("now_playing"),
    TOP_RATED("top_rated"),
    UPCOMING("upcoming"),
}

data class Movie(
    val id: Long,
    val title: String,
    val posterPath: String?,
    val releaseDate: String?,
    val voteAverage: Double,
) {
    val year: String? get() = releaseDate.year()
}

/** Cached as JSON in Room, hence @Serializable. */
@Serializable
data class MovieDetail(
    val id: Long,
    val title: String,
    val tagline: String?,
    val overview: String?,
    val posterPath: String?,
    val backdropPath: String?,
    val releaseDate: String?,
    val runtimeMinutes: Int?,
    val voteAverage: Double,
    val voteCount: Int,
    val genres: List<String>,
    val status: String?,
    val originalLanguage: String?,
    val trailer: Trailer?,
    val reviews: ReviewPage,
) {
    val year: String? get() = releaseDate.year()
}

@Serializable
data class Trailer(val key: String, val name: String)

@Serializable
data class Review(
    val id: String,
    val author: String,
    val avatarPath: String?,
    val rating: Double?,
    val content: String,
    val createdAt: String?,
)

@Serializable
data class ReviewPage(
    val reviews: List<Review>,
    val page: Int,
    val totalPages: Int,
    val totalResults: Int,
) {
    val hasMore: Boolean get() = page < totalPages
}

private fun String?.year(): String? = this?.take(4)?.takeIf { it.length == 4 && it.all(Char::isDigit) }
