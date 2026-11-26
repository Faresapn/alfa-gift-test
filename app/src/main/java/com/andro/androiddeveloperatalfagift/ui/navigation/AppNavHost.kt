package com.andro.androiddeveloperatalfagift.ui.navigation

import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.andro.androiddeveloperatalfagift.ui.components.LocalNavAnimatedScope
import com.andro.androiddeveloperatalfagift.ui.components.LocalSharedTransitionScope
import com.andro.androiddeveloperatalfagift.ui.detail.DetailRoute
import com.andro.androiddeveloperatalfagift.ui.home.HomeRoute
import com.andro.androiddeveloperatalfagift.ui.home.sharedPosterKey
import kotlinx.serialization.Serializable

@Serializable
data object HomeDestination

@Serializable
data class DetailDestination(
    val movieId: Long,
    val title: String,
    val posterPath: String? = null,
    val sharedKey: String,
) {
    companion object {
        /** Reads args by property name, which is how type-safe navigation stores them. */
        fun from(handle: SavedStateHandle) = DetailDestination(
            movieId = requireNotNull(handle.get<Long>("movieId")) { "movieId missing" },
            title = handle.get<String>("title").orEmpty(),
            posterPath = handle.get<String>("posterPath"),
            sharedKey = handle.get<String>("sharedKey").orEmpty(),
        )
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun AppNavHost() {
    val navController = rememberNavController()
    SharedTransitionLayout {
        CompositionLocalProvider(LocalSharedTransitionScope provides this) {
            NavHost(
                navController = navController,
                startDestination = HomeDestination,
                enterTransition = { fadeIn(tween(320)) },
                exitTransition = { fadeOut(tween(240)) },
                popEnterTransition = { fadeIn(tween(320)) },
                popExitTransition = { fadeOut(tween(240)) },
            ) {
                composable<HomeDestination> { entry ->
                    CompositionLocalProvider(LocalNavAnimatedScope provides this) {
                        HomeRoute(
                            viewModel = hiltViewModel(),
                            onMovieClick = { movie, category ->
                                // Ignore double taps while the transition is running.
                                if (entry.lifecycle.currentState == Lifecycle.State.RESUMED) {
                                    navController.navigate(
                                        DetailDestination(
                                            movieId = movie.id,
                                            title = movie.title,
                                            posterPath = movie.posterPath,
                                            sharedKey = sharedPosterKey(category, movie.id),
                                        ),
                                    )
                                }
                            },
                        )
                    }
                }
                composable<DetailDestination> {
                    CompositionLocalProvider(LocalNavAnimatedScope provides this) {
                        DetailRoute(
                            viewModel = hiltViewModel(),
                            onBack = dropUnlessResumed { navController.popBackStack() },
                        )
                    }
                }
            }
        }
    }
}
