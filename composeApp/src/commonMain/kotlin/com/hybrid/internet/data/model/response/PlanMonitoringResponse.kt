package com.hybrid.internet.data.model.response

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class TrafficUsageResponse(
    @SerialName("plan_id") val planId: Int,
    @SerialName("circuit_id") val circuitId: String? = null,
    val range: String = "7d",
    val detailed: Boolean = false,
    val graph: String
)

@Serializable
data class UptimeMonitorResponse(
    @SerialName("plan_id") val planId: Int,
    @SerialName("circuit_id") val circuitId: String? = null,
    val hours: Int = 12,
    val monitor: UptimeMonitor
)

@Serializable
data class UptimeMonitor(
    val active: Boolean = false,
    val name: String? = null,
    val hostname: String? = null,
    @SerialName("total_beats") val totalBeats: Int = 0,
    @SerialName("uptime_24h") val uptime24h: Double? = null,
    @SerialName("uptime_30d") val uptime30d: Double? = null,
    val beats: List<UptimeBeat> = emptyList()
)

@Serializable
data class UptimeBeat(
    val id: Long? = null,
    val status: Int? = null,
    val ping: Double? = null,
    val time: String? = null,
    val msg: String? = null
)
