package com.chordin.app.data.remote

import com.chordin.app.data.SessionManager
import com.chordin.app.data.remote.dto.ErrorBodyDto
import java.io.IOException
import kotlinx.coroutines.CancellationException
import retrofit2.HttpException

/**
 * Menjalankan panggilan API dan memetakan kegagalan ke [AppError].
 *
 * - HTTP error: `code` di body menentukan; bila body tidak terbaca, status HTTP yang menentukan.
 * - `UNAUTHENTICATED` (atau 401 tanpa kode lain) memanggil [SessionManager.onUnauthenticated].
 *   `INVALID_CREDENTIALS` juga 401 tetapi tidak menghapus token.
 * - [IOException] → [AppError.Network]; body sukses yang tidak cocok skema → [AppError.Server].
 * - [CancellationException] selalu diteruskan.
 */
suspend fun <T> safeApiCall(sessionManager: SessionManager, block: suspend () -> T): ApiResult<T> {
    val error = try {
        return ApiResult.Success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: HttpException) {
        mapHttpError(e)
    } catch (e: IOException) {
        AppError.Network
    } catch (e: IllegalArgumentException) {
        // SerializationException turunan IllegalArgumentException: body sukses tidak cocok skema.
        AppError.Server
    }
    if (error == AppError.Unauthenticated) sessionManager.onUnauthenticated()
    return ApiResult.Failure(error)
}

private fun mapHttpError(e: HttpException): AppError {
    val body = parseErrorBody(e)
    return when (body?.code) {
        "UNAUTHENTICATED" -> AppError.Unauthenticated
        "INVALID_CREDENTIALS" -> AppError.InvalidCredentials
        "PREMIUM_REQUIRED" -> AppError.PremiumRequired
        "NOT_FOUND" -> AppError.NotFound
        "TOO_MANY_REQUESTS" -> AppError.TooManyRequests
        "VALIDATION_ERROR" -> AppError.Validation(body.errors)
        else -> when (e.code()) {
            401 -> AppError.Unauthenticated
            404 -> AppError.NotFound
            422 -> AppError.Validation(body?.errors.orEmpty())
            429 -> AppError.TooManyRequests
            else -> AppError.Server
        }
    }
}

private fun parseErrorBody(e: HttpException): ErrorBodyDto? = try {
    e.response()?.errorBody()?.string()
        ?.takeIf { it.isNotBlank() }
        ?.let { ChordInApi.json.decodeFromString(ErrorBodyDto.serializer(), it) }
} catch (_: IllegalArgumentException) {
    null
} catch (_: IOException) {
    null
}
