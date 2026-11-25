package com.hybrid.internet.data.model.request

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class TrafficUsageRequest(
    @SerialName("plan_id") val planId: Int,
    val range: String = "7d",
    val detailed: Boolean = false
) {
    init {
        require(planId > 0)
        require(range in setOf("3h", "12h", "24h", "7d", "30d", "180d"))
    }
}

@Serializable
data class UptimeMonitorRequest(
    @SerialName("plan_id") val planId: Int,
    val hours: Int = 12
) {
    init {
        require(planId > 0)
        require(hours in setOf(12, 24, 168, 360, 720, 1440))
    }
}
