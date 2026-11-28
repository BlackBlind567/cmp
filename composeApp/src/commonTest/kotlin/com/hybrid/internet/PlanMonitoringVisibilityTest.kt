package com.hybrid.internet

import com.hybrid.internet.data.model.response.PlanResponse
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PlanMonitoringVisibilityTest {
    @Test fun nullOrMissingFieldsHideBothButtons() {
        for (payload in listOf("{}", """{"uptime_tag":null,"grafana_id":null}""")) {
            val plan = Json.decodeFromString<PlanResponse>(payload)
            assertFalse(plan.hasUptimeMonitor)
            assertFalse(plan.hasTrafficGraph)
        }
    }

    @Test fun buttonsFollowTheirOwnField() {
        val uptime = Json.decodeFromString<PlanResponse>("""{"uptime_tag":"monitor-145","grafana_id":null}""")
        assertTrue(uptime.hasUptimeMonitor)
        assertFalse(uptime.hasTrafficGraph)
        val traffic = Json.decodeFromString<PlanResponse>("""{"uptime_tag":null,"grafana_id":123}""")
        assertFalse(traffic.hasUptimeMonitor)
        assertTrue(traffic.hasTrafficGraph)
        val both = Json.decodeFromString<PlanResponse>("""{"uptime_tag":145,"grafana_id":"graph-id"}""")
        assertTrue(both.hasUptimeMonitor)
        assertTrue(both.hasTrafficGraph)
    }
}
