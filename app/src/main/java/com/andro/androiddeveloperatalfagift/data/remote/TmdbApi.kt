package com.andro.androiddeveloperatalfagift.data.remote

import com.andro.androiddeveloperatalfagift.data.remote.dto.MovieDetailDto
import com.andro.androiddeveloperatalfagift.data.remote.dto.MovieDto
import com.andro.androiddeveloperatalfagift.data.remote.dto.PagedResponse
import com.andro.androiddeveloperatalfagift.data.remote.dto.ReviewDto
import okhttp3.Interceptor
import okhttp3.Response
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

interface TmdbApi {

    /** [category] is one of popular, now_playing, top_rated, upcoming. */
    @GET("movie/{category}")
    suspend fun movies(
        @Path("category") category: String,
        @Query("page") page: Int,
    ): PagedResponse<MovieDto>

    /** Detail, videos and first review page in a single round trip. */
    @GET("movie/{id}")
    suspend fun movieDetail(
        @Path("id") id: Long,
        @Query("append_to_response") append: String = "videos,reviews",
    ): MovieDetailDto

    @GET("movie/{id}/reviews")
    suspend fun reviews(
        @Path("id") id: Long,
        @Query("page") page: Int,
    ): PagedResponse<ReviewDto>

    companion object {
        /** TMDB refuses pages beyond 500 regardless of total_pages. */
        const val MAX_PAGE = 500
        const val PAGE_SIZE = 20
    }
}

class ApiKeyInterceptor(private val apiKey: String) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val url = request.url.newBuilder().addQueryParameter("api_key", apiKey).build()
        return chain.proceed(request.newBuilder().url(url).build())
    }
}
