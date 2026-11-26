package com.andro.androiddeveloperatalfagift.di

import android.content.Context
import android.util.Log
import androidx.room.Room
import com.andro.androiddeveloperatalfagift.BuildConfig
import com.andro.androiddeveloperatalfagift.core.network.ConnectivityNetworkMonitor
import com.andro.androiddeveloperatalfagift.core.network.NetworkMonitor
import com.andro.androiddeveloperatalfagift.data.local.MovieDatabase
import com.andro.androiddeveloperatalfagift.data.remote.ApiKeyInterceptor
import com.andro.androiddeveloperatalfagift.data.remote.TmdbApi
import com.andro.androiddeveloperatalfagift.data.repository.DefaultMovieRepository
import com.andro.androiddeveloperatalfagift.data.repository.MovieRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import retrofit2.create
import java.util.concurrent.TimeUnit
import javax.inject.Qualifier
import javax.inject.Singleton

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class IoDispatcher

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    @Provides
    @Singleton
    fun provideJson(): Json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
        coerceInputValues = true
    }

    @Provides
    @Singleton
    fun provideOkHttp(): OkHttpClient = OkHttpClient.Builder()
        .addInterceptor(ApiKeyInterceptor(BuildConfig.TMDB_API_KEY))
        .apply {
            if (BuildConfig.DEBUG) {
                // Never let the key reach logcat.
                val logger = HttpLoggingInterceptor { message ->
                    Log.d("TMDB", message.replace(Regex("api_key=[^&\\s]+"), "api_key=***"))
                }
                addInterceptor(logger.apply { level = HttpLoggingInterceptor.Level.BASIC })
            }
        }
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    @Provides
    @Singleton
    fun provideTmdbApi(client: OkHttpClient, json: Json): TmdbApi = Retrofit.Builder()
        .baseUrl(BuildConfig.TMDB_BASE_URL)
        .client(client)
        .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
        .build()
        .create()
}

@Module
@InstallIn(SingletonComponent::class)
object DataModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): MovieDatabase =
        Room.databaseBuilder(context, MovieDatabase::class.java, "programme.db")
            .fallbackToDestructiveMigration(dropAllTables = true)
            .build()

    @Provides
    @IoDispatcher
    fun provideIoDispatcher(): CoroutineDispatcher = Dispatchers.IO

    @Provides
    fun provideClock(): () -> Long = System::currentTimeMillis
}

@Module
@InstallIn(SingletonComponent::class)
abstract class BindingsModule {

    @Binds
    @Singleton
    abstract fun bindRepository(impl: DefaultMovieRepository): MovieRepository

    @Binds
    abstract fun bindNetworkMonitor(impl: ConnectivityNetworkMonitor): NetworkMonitor
}
