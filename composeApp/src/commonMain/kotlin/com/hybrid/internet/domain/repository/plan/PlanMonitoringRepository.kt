package com.hybrid.internet.domain.repository.plan

import com.hybrid.internet.core.network.*
import com.hybrid.internet.core.session.SessionManager
import com.hybrid.internet.data.model.request.*
import com.hybrid.internet.data.model.response.*
import com.hybrid.internet.data.remote.PlanApi
import io.ktor.client.statement.*
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.*

class PlanMonitoringRepository(private val api: PlanApi, private val session: SessionManager) {
    private val json = Json { ignoreUnknownKeys = true }
    suspend fun traffic(request: TrafficUsageRequest): NetworkResult<TrafficUsageResponse> =
        call { api.fetchTrafficUsage(request) }
    suspend fun uptime(request: UptimeMonitorRequest): NetworkResult<UptimeMonitorResponse> =
        call { api.fetchUptimeMonitor(request) }

    private suspend inline fun <reified T> call(block: () -> HttpResponse): NetworkResult<T> {
        return try {
            val response = block()
            if (response.status.value == 401) {
                session.handle(HttpError.Unauthorized)
                return NetworkResult.Failure(HttpError.Unauthorized)
            }
            val root = json.parseToJsonElement(response.bodyAsText()).jsonObject
            if (response.status.value in 200..299 && (root["success"] as? JsonPrimitive)?.booleanOrNull == true) {
                NetworkResult.Success(json.decodeFromJsonElement<T>(root.getValue("data")))
            } else {
                NetworkResult.Failure(HttpError.Unknown((root["message"] as? JsonPrimitive)?.contentOrNull ?: "Unable to load monitoring data."))
            }
        } catch (e: CancellationException) { throw e }
        catch (e: Exception) { NetworkResult.Failure(HttpError.Unknown("Unable to load monitoring data. Please try again.")) }
    }
}
