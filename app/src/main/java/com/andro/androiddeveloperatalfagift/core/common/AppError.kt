package com.andro.androiddeveloperatalfagift.core.common

import kotlinx.serialization.SerializationException
import retrofit2.HttpException
import java.io.IOException
import java.io.InterruptedIOException
import java.net.ConnectException
import java.net.NoRouteToHostException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import kotlin.coroutines.cancellation.CancellationException

/** Every failure the UI knows how to explain. Raw exceptions never leave the data layer. */
sealed interface AppError {
    data object NoConnection : AppError
    data object Timeout : AppError
    data object Unauthorized : AppError
    data object NotFound : AppError
    data class Server(val code: Int) : AppError
    data class Unknown(val message: String?) : AppError
}

fun Throwable.toAppError(): AppError = when (this) {
    is SocketTimeoutException -> AppError.Timeout
    is UnknownHostException, is ConnectException, is NoRouteToHostException -> AppError.NoConnection
    is InterruptedIOException -> AppError.Timeout
    is HttpException -> when (code()) {
        401, 403 -> AppError.Unauthorized
        404 -> AppError.NotFound
        else -> AppError.Server(code())
    }
    is SerializationException -> AppError.Unknown(message)
    is IOException -> AppError.NoConnection
    else -> AppError.Unknown(message)
}

/** Runs [block], turning failures into [DataResult.Failure] while letting cancellation propagate. */
suspend fun <T> safeCall(block: suspend () -> T): DataResult<T> = try {
    DataResult.Success(block())
} catch (e: CancellationException) {
    throw e
} catch (e: Exception) {
    DataResult.Failure(e.toAppError())
}
