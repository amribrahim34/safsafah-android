package com.example.feature.routine.data

import com.example.core.network.DataEnvelope
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

/** Public routine endpoints under `/api/app`. */
interface RoutineApi {

    @GET("routines")
    suspend fun getRoutines(
        @Query("target") target: String? = null,
        @Query("skinTypeIds[]") skinTypeIds: List<Int>? = null,
        @Query("skinConcernIds[]") skinConcernIds: List<Int>? = null,
        @Query("limit") limit: Int? = null
    ): DataEnvelope<List<RoutineDto>>

    @GET("routines/{slug}")
    suspend fun getRoutine(@Path("slug") slug: String): DataEnvelope<RoutineDto>
}
