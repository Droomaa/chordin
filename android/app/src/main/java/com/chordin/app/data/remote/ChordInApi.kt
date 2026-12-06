package com.chordin.app.data.remote

import com.chordin.app.data.remote.dto.AuthTokenDto
import com.chordin.app.data.remote.dto.ChordOverrideRequestDto
import com.chordin.app.data.remote.dto.ChordDto
import com.chordin.app.data.remote.dto.DataEnvelope
import com.chordin.app.data.remote.dto.LoginRequestDto
import com.chordin.app.data.remote.dto.PagedEnvelope
import com.chordin.app.data.remote.dto.RegisterRequestDto
import com.chordin.app.data.remote.dto.ResolvedChordDto
import com.chordin.app.data.remote.dto.SongDetailDto
import com.chordin.app.data.remote.dto.SongDto
import com.chordin.app.data.remote.dto.UserDto
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

/** Endpoint REST `/api/v1` (P0 dan ngulik P1). Base URL harus berakhiran `/api/v1/`. Panggil lewat [safeApiCall]. */
interface ChordInApi {

    @POST("auth/register")
    suspend fun register(@Body body: RegisterRequestDto): DataEnvelope<AuthTokenDto>

    @POST("auth/login")
    suspend fun login(@Body body: LoginRequestDto): DataEnvelope<AuthTokenDto>

    /** 204 tanpa body. */
    @POST("auth/logout")
    suspend fun logout()

    /** Mencabut token tertentu yang belum tersimpan di [com.chordin.app.data.local.TokenStore]. 204 tanpa body. */
    @POST("auth/logout")
    suspend fun revokeToken(@Header("Authorization") authorization: String)

    @GET("me")
    suspend fun me(): DataEnvelope<UserDto>

    @GET("songs")
    suspend fun songs(@Query("page") page: Int, @Query("per_page") perPage: Int): PagedEnvelope<SongDto>

    @GET("songs/{id}")
    suspend fun song(@Path("id") id: Long): DataEnvelope<SongDetailDto>

    /** Ngulik (Premium): `slug` selalu chord asli lagu. */
    @PUT("songs/{id}/chord-overrides/{slug}")
    suspend fun saveChordOverride(
        @Path("id") songId: Long,
        @Path("slug") originalSlug: String,
        @Body body: ChordOverrideRequestDto,
    ): DataEnvelope<ResolvedChordDto>

    /** 204 tanpa body; idempoten. */
    @DELETE("songs/{id}/chord-overrides/{slug}")
    suspend fun resetChordOverride(@Path("id") songId: Long, @Path("slug") originalSlug: String)

    /** 204 tanpa body; idempoten. */
    @DELETE("songs/{id}/chord-overrides")
    suspend fun resetChordOverrides(@Path("id") songId: Long)

    /** `difficulty` null berarti semua chord. */
    @GET("chords")
    suspend fun chords(@Query("difficulty") difficulty: String? = null): DataEnvelope<List<ChordDto>>

    @GET("chords/{slug}")
    suspend fun chord(@Path("slug") slug: String): DataEnvelope<ChordDto>

    @POST("subscription/mock-upgrade")
    suspend fun mockUpgrade(): DataEnvelope<UserDto>

    companion object {
        /** Kolom baru dari server diabaikan agar backend bisa menambah field tanpa memecah aplikasi lama. */
        val json: Json = Json {
            ignoreUnknownKeys = true
            explicitNulls = false
        }

        fun create(baseUrl: String, client: OkHttpClient, json: Json): ChordInApi =
            Retrofit.Builder()
                .baseUrl(baseUrl)
                .client(client)
                .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
                .build()
                .create(ChordInApi::class.java)
    }
}
