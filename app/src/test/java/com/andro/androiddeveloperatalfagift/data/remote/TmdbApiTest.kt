package com.andro.androiddeveloperatalfagift.data.remote

import com.andro.androiddeveloperatalfagift.core.common.AppError
import com.andro.androiddeveloperatalfagift.core.common.DataResult
import com.andro.androiddeveloperatalfagift.core.common.safeCall
import com.andro.androiddeveloperatalfagift.data.mapper.toDomain
import com.andro.androiddeveloperatalfagift.di.NetworkModule
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import retrofit2.create

/** Retrofit + serialization + interceptor wired the same way as production, against a local server. */
class TmdbApiTest {

    private val server = MockWebServer()
    private lateinit var api: TmdbApi

    @Before
    fun setUp() {
        server.start()
        val client = OkHttpClient.Builder().addInterceptor(ApiKeyInterceptor("test-key")).build()
        api = Retrofit.Builder()
            .baseUrl(server.url("/3/"))
            .client(client)
            .addConverterFactory(NetworkModule.provideJson().asConverterFactory("application/json".toMediaType()))
            .build()
            .create()
    }

    @After
    fun tearDown() = server.shutdown()

    @Test
    fun `movie list request carries api key and parses unknown fields`() = runTest {
        server.enqueue(
            MockResponse().setBody(
                """{"page":1,"total_pages":3,"total_results":60,"results":[
                  {"id":11,"title":"Arrival","poster_path":"/a.jpg","release_date":"2016-11-10","vote_average":7.6,"popularity":12.3,"adult":false}
                ]}""",
            ),
        )

        val response = api.movies("popular", page = 2)

        val request = server.takeRequest()
        assertEquals("/3/movie/popular", request.requestUrl?.encodedPath)
        assertEquals("2", request.requestUrl?.queryParameter("page"))
        assertEquals("test-key", request.requestUrl?.queryParameter("api_key"))
        assertEquals(3, response.totalPages)
        assertEquals("Arrival", response.results.single().title)
    }

    @Test
    fun `detail appends videos and reviews and tolerates nulls`() = runTest {
        server.enqueue(
            MockResponse().setBody(
                """{"id":1,"title":"X","tagline":null,"runtime":null,"genres":[{"id":1,"name":"Drama"}],
                   "videos":{"results":[{"key":"abc","site":"YouTube","type":"Trailer","official":true,"name":"Official Trailer"}]},
                   "reviews":{"page":1,"total_pages":1,"total_results":1,"results":[
                     {"id":"r1","author":"amy","author_details":{"name":"","username":"amy","avatar_path":null,"rating":null},"content":"Great","created_at":"2024-01-01T00:00:00.000Z"}
                   ]}}""",
            ),
        )

        val detail = api.movieDetail(1).toDomain()

        assertEquals("videos,reviews", server.takeRequest().requestUrl?.queryParameter("append_to_response"))
        assertEquals("abc", detail.trailer?.key)
        assertEquals(listOf("Drama"), detail.genres)
        assertEquals("amy", detail.reviews.reviews.single().author)
        assertNull(detail.reviews.reviews.single().rating)
    }

    @Test
    fun `401 surfaces as Unauthorized`() = runTest {
        server.enqueue(MockResponse().setResponseCode(401).setBody("""{"status_code":7}"""))
        assertEquals(DataResult.Failure(AppError.Unauthorized), safeCall { api.movies("popular", 1) })
    }

    @Test
    fun `5xx surfaces as Server error`() = runTest {
        server.enqueue(MockResponse().setResponseCode(503))
        assertEquals(DataResult.Failure(AppError.Server(503)), safeCall { api.movieDetail(1) })
    }

    @Test
    fun `malformed json surfaces as Unknown, not a crash`() = runTest {
        server.enqueue(MockResponse().setBody("{not json"))
        val result = safeCall { api.movies("popular", 1) }
        assertEquals(true, (result as DataResult.Failure).error is AppError.Unknown)
    }
}
