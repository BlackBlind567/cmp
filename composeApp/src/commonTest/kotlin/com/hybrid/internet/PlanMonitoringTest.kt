package com.hybrid.internet

import com.hybrid.internet.data.model.request.*
import com.hybrid.internet.data.model.response.*
import kotlinx.serialization.json.Json
import kotlin.test.*

class PlanMonitoringTest {
    private val json = Json { ignoreUnknownKeys = true }
    @Test fun parsesVerifiedTrafficResponse() {
        val result = json.decodeFromString<TrafficUsageResponse>(
            """{"plan_id":1472,"circuit_id":"123","range":"7d","detailed":true,"content_type":"image/png","graph":"data:image/png;base64,AQID"}""")
        assertEquals(1472, result.planId)
        assertTrue(result.detailed)
        assertTrue(result.graph.startsWith("data:image/png;base64,"))
    }
    @Test fun parsesMonitorWithNullablePingAndEmptyChecks() {
        val result = json.decodeFromString<UptimeMonitorResponse>(
            """{"plan_id":1472,"hours":12,"monitor":{"active":true,"total_beats":720,"uptime_24h":99.93,"uptime_30d":99.84,"beats":[{"id":79163966,"status":0,"ping":null,"time":"2026-11-25 18:01:49"}]}}""")
        assertEquals(99.93, result.monitor.uptime24h)
        assertNull(result.monitor.beats.single().ping)
        assertTrue(json.decodeFromString<UptimeMonitorResponse>(
            """{"plan_id":1472,"monitor":{}}""").monitor.beats.isEmpty())
    }
    @Test fun validatesSupportedFilters() {
        assertEquals(12, UptimeMonitorRequest(1472).hours)
        assertEquals("7d", TrafficUsageRequest(1472).range)
        assertEquals(360, UptimeMonitorRequest(1472, 360).hours)
        assertFailsWith<IllegalArgumentException> { TrafficUsageRequest(1472, "15d") }
    }
}
