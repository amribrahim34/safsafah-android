package com.example.feature.routine.data

import com.example.core.Telemetry
import com.example.feature.routine.domain.RoutineDetail
import com.example.feature.routine.domain.RoutineSummary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.coroutines.cancellation.CancellationException

class RoutineRepository(private val api: RoutineApi) {

    /** Routines for [target] (null for both), best match first when types or concerns are given. */
    suspend fun list(
        target: String? = null,
        skinTypeIds: Set<Int> = emptySet(),
        skinConcernIds: Set<Int> = emptySet(),
        limit: Int? = null
    ): Result<List<RoutineSummary>> = runCatching {
        val dtos = api.getRoutines(
            target = target,
            skinTypeIds = skinTypeIds.toList().ifEmpty { null },
            skinConcernIds = skinConcernIds.toList().ifEmpty { null },
            limit = limit
        ).data
        withContext(Dispatchers.Default) {
            // A routine with no steps has nothing to show or buy.
            dtos.map { it.toSummary() }.filter { it.stepsCount > 0 }
        }
    }.onFailure { Telemetry.captureError(it, "api_routines") }.onFailure { if (it is CancellationException) throw it }

    suspend fun details(slug: String): Result<RoutineDetail> = runCatching {
        val dto = api.getRoutine(slug).data
        withContext(Dispatchers.Default) { dto.toDetail() }
    }.onFailure { Telemetry.captureError(it, "api_routine") }.onFailure { if (it is CancellationException) throw it }
}
