package com.pouchly.app.core.util

sealed class AppError(override val message: String, val isAuthError: Boolean = false) :
    Exception(message) {
    class MissingApiKey(val provider: String) :
        AppError("Belum ada kunci API $provider. Tambahkan dulu di halaman Kunci API.", true)

    class Unauthorized(val provider: String, detail: String) :
        AppError("Akses ditolak oleh $provider: $detail", true)

    class Network(detail: String) :
        AppError(detail, false)

    class Validation(detail: String) :
        AppError(detail, false)

    class Unknown(detail: String) :
        AppError(detail, false)
}

sealed interface AppResult<out T> {
    data class Success<T>(val data: T) : AppResult<T>
    data class Failure(val error: Throwable) : AppResult<Nothing>
}
