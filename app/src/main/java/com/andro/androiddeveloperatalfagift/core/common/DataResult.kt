package com.andro.androiddeveloperatalfagift.core.common

sealed interface DataResult<out T> {
    /**
     * @param fromCache true when [data] came from the local database.
     * @param refreshError set when cached data is shown because the network refresh failed.
     */
    data class Success<T>(
        val data: T,
        val fromCache: Boolean = false,
        val refreshError: AppError? = null,
    ) : DataResult<T>

    data class Failure(val error: AppError) : DataResult<Nothing>
}
