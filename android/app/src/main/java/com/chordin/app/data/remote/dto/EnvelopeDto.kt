package com.chordin.app.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Amplop sukses `{"data": ...}`. */
@Serializable
data class DataEnvelope<T>(@SerialName("data") val data: T)

/** Amplop daftar berpaginasi `{"data": [...], "meta": {...}}`. */
@Serializable
data class PagedEnvelope<T>(
    @SerialName("data") val data: List<T>,
    @SerialName("meta") val meta: PageMetaDto,
)

@Serializable
data class PageMetaDto(
    @SerialName("current_page") val currentPage: Int,
    @SerialName("last_page") val lastPage: Int,
    @SerialName("per_page") val perPage: Int,
    @SerialName("total") val total: Int,
)

/** Amplop gagal `{"message", "code", "errors"}`; semua kolom opsional agar body tak lengkap tetap terbaca. */
@Serializable
data class ErrorBodyDto(
    @SerialName("message") val message: String? = null,
    @SerialName("code") val code: String? = null,
    @SerialName("errors") val errors: Map<String, List<String>> = emptyMap(),
)
