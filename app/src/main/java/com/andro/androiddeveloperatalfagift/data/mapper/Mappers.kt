package com.andro.androiddeveloperatalfagift.data.mapper

import com.andro.androiddeveloperatalfagift.data.local.MovieEntity
import com.andro.androiddeveloperatalfagift.data.remote.dto.MovieDetailDto
import com.andro.androiddeveloperatalfagift.data.remote.dto.MovieDto
import com.andro.androiddeveloperatalfagift.data.remote.dto.PagedResponse
import com.andro.androiddeveloperatalfagift.data.remote.dto.ReviewDto
import com.andro.androiddeveloperatalfagift.data.remote.dto.VideoDto
import com.andro.androiddeveloperatalfagift.domain.model.Movie
import com.andro.androiddeveloperatalfagift.domain.model.MovieCategory
import com.andro.androiddeveloperatalfagift.domain.model.MovieDetail
import com.andro.androiddeveloperatalfagift.domain.model.Review
import com.andro.androiddeveloperatalfagift.domain.model.ReviewPage
import com.andro.androiddeveloperatalfagift.domain.model.Trailer

fun MovieDto.toEntity(category: MovieCategory, position: Int) = MovieEntity(
    id = id,
    category = category.path,
    position = position,
    title = title,
    posterPath = posterPath,
    releaseDate = releaseDate,
    voteAverage = voteAverage,
)

fun MovieEntity.toDomain() = Movie(
    id = id,
    title = title,
    posterPath = posterPath,
    releaseDate = releaseDate,
    voteAverage = voteAverage,
)

fun MovieDetailDto.toDomain() = MovieDetail(
    id = id,
    title = title,
    tagline = tagline?.takeIf { it.isNotBlank() },
    overview = overview?.takeIf { it.isNotBlank() },
    posterPath = posterPath,
    backdropPath = backdropPath,
    releaseDate = releaseDate?.takeIf { it.isNotBlank() },
    runtimeMinutes = runtime?.takeIf { it > 0 },
    voteAverage = voteAverage,
    voteCount = voteCount,
    genres = genres.map { it.name },
    status = status,
    originalLanguage = originalLanguage,
    trailer = videos?.results.orEmpty().pickTrailer(),
    reviews = reviews?.toReviewPage() ?: ReviewPage(emptyList(), page = 1, totalPages = 1, totalResults = 0),
)

fun PagedResponse<ReviewDto>.toReviewPage() = ReviewPage(
    reviews = results.map { it.toDomain() },
    page = page,
    totalPages = totalPages,
    totalResults = totalResults,
)

fun ReviewDto.toDomain() = Review(
    id = id,
    author = authorDetails?.name?.takeIf { it.isNotBlank() } ?: author.ifBlank { authorDetails?.username.orEmpty() },
    avatarPath = authorDetails?.avatarPath,
    rating = authorDetails?.rating,
    content = content.cleanReviewMarkup(),
    createdAt = createdAt,
)

/**
 * Best playable YouTube video: official trailers first, then any trailer, then teasers,
 * newest first inside each group.
 */
fun List<VideoDto>.pickTrailer(): Trailer? = asSequence()
    .filter { it.site.equals("YouTube", ignoreCase = true) && it.key.isNotBlank() }
    .sortedWith(
        compareBy<VideoDto> {
            when {
                it.type == "Trailer" && it.official -> 0
                it.type == "Trailer" -> 1
                it.type == "Teaser" -> 2
                else -> 3
            }
        }.thenByDescending { it.publishedAt.orEmpty() },
    )
    .firstOrNull()
    ?.let { Trailer(key = it.key, name = it.name) }

/** TMDB reviews are lightly marked-up user text; strip the noise we don't render. */
internal fun String.cleanReviewMarkup(): String = this
    .replace("\r\n", "\n")
    .replace(Regex("""\*\*(.+?)\*\*"""), "$1")
    .replace(Regex("""<[^>]+>"""), "")
    .replace(Regex("""\n{3,}"""), "\n\n")
    .trim()
