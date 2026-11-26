package com.andro.androiddeveloperatalfagift.data.mapper

import com.andro.androiddeveloperatalfagift.data.remote.dto.AuthorDetailsDto
import com.andro.androiddeveloperatalfagift.data.remote.dto.MovieDetailDto
import com.andro.androiddeveloperatalfagift.data.remote.dto.ReviewDto
import com.andro.androiddeveloperatalfagift.data.remote.dto.VideoDto
import com.andro.androiddeveloperatalfagift.data.remote.dto.VideoListDto
import com.andro.androiddeveloperatalfagift.domain.model.Movie
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MappersTest {

    @Test
    fun `official YouTube trailer wins over teasers and other sites`() {
        val videos = listOf(
            VideoDto(key = "vimeo", site = "Vimeo", type = "Trailer", official = true),
            VideoDto(key = "teaser", site = "YouTube", type = "Teaser", official = true),
            VideoDto(key = "fan", site = "YouTube", type = "Trailer", official = false),
            VideoDto(key = "old", site = "YouTube", type = "Trailer", official = true, publishedAt = "2020-01-01"),
            VideoDto(key = "new", site = "YouTube", type = "Trailer", official = true, publishedAt = "2023-01-01"),
        )
        assertEquals("new", videos.pickTrailer()?.key)
    }

    @Test
    fun `teaser is used when no trailer exists`() {
        val videos = listOf(
            VideoDto(key = "clip", site = "YouTube", type = "Clip"),
            VideoDto(key = "teaser", site = "YouTube", type = "Teaser"),
        )
        assertEquals("teaser", videos.pickTrailer()?.key)
    }

    @Test
    fun `no YouTube video means no trailer`() {
        assertNull(listOf(VideoDto(key = "x", site = "Vimeo", type = "Trailer")).pickTrailer())
        assertNull(emptyList<VideoDto>().pickTrailer())
    }

    @Test
    fun `detail mapping normalises blanks and missing sections`() {
        val detail = MovieDetailDto(
            id = 7,
            title = "Blank",
            tagline = "  ",
            overview = "",
            releaseDate = "",
            runtime = 0,
            videos = VideoListDto(emptyList()),
            reviews = null,
        ).toDomain()

        assertNull(detail.tagline)
        assertNull(detail.overview)
        assertNull(detail.releaseDate)
        assertNull(detail.runtimeMinutes)
        assertNull(detail.trailer)
        assertEquals(0, detail.reviews.totalResults)
        assertEquals(false, detail.reviews.hasMore)
    }

    @Test
    fun `review author prefers display name then author then username`() {
        val named = ReviewDto(id = "1", author = "handle", authorDetails = AuthorDetailsDto(name = "Real Name"))
        val plain = ReviewDto(id = "2", author = "handle", authorDetails = AuthorDetailsDto(name = ""))
        val onlyUser = ReviewDto(id = "3", author = "", authorDetails = AuthorDetailsDto(username = "user3"))
        assertEquals("Real Name", named.toDomain().author)
        assertEquals("handle", plain.toDomain().author)
        assertEquals("user3", onlyUser.toDomain().author)
    }

    @Test
    fun `review markup is cleaned`() {
        val raw = "**Bold** start\r\n\r\n\r\n\r\n<em>tagged</em> end  "
        assertEquals("Bold start\n\ntagged end", raw.cleanReviewMarkup())
    }

    @Test
    fun `year is only derived from a valid date`() {
        assertEquals("2024", Movie(1, "a", null, "2024-05-01", 0.0).year)
        assertNull(Movie(1, "a", null, "", 0.0).year)
        assertNull(Movie(1, "a", null, null, 0.0).year)
    }
}
