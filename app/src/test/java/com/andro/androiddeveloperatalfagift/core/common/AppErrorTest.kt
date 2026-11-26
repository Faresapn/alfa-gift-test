package com.andro.androiddeveloperatalfagift.core.common

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

class AppErrorTest {

    private fun http(code: Int) = HttpException(Response.error<Any>(code, "".toResponseBody()))

    @Test
    fun `network exceptions map to NoConnection`() {
        assertEquals(AppError.NoConnection, UnknownHostException().toAppError())
        assertEquals(AppError.NoConnection, ConnectException().toAppError())
        assertEquals(AppError.NoConnection, IOException("reset").toAppError())
    }

    @Test
    fun `socket timeout maps to Timeout`() {
        assertEquals(AppError.Timeout, SocketTimeoutException().toAppError())
    }

    @Test
    fun `http codes map to meaningful errors`() {
        assertEquals(AppError.Unauthorized, http(401).toAppError())
        assertEquals(AppError.NotFound, http(404).toAppError())
        assertEquals(AppError.Server(503), http(503).toAppError())
    }

    @Test
    fun `anything else is Unknown`() {
        assertTrue(IllegalStateException("boom").toAppError() is AppError.Unknown)
    }

    @Test
    fun `safeCall wraps success and failure`() = runTest {
        assertEquals(DataResult.Success(42), safeCall { 42 })
        assertEquals(DataResult.Failure(AppError.NoConnection), safeCall { throw UnknownHostException() })
    }

    @Test(expected = CancellationException::class)
    fun `safeCall never swallows cancellation`() = runTest {
        safeCall { throw CancellationException("cancelled") }
    }
}
