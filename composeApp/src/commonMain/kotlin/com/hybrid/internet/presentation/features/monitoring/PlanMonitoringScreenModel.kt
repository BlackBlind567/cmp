package com.hybrid.internet.presentation.features.monitoring

import androidx.compose.runtime.*
import com.hybrid.internet.core.base.BaseScreenModel
import com.hybrid.internet.core.network.NetworkResult
import com.hybrid.internet.data.model.request.*
import com.hybrid.internet.data.model.response.*
import com.hybrid.internet.domain.repository.plan.PlanMonitoringRepository
import kotlinx.coroutines.launch

class PlanMonitoringScreenModel(private val repo: PlanMonitoringRepository) : BaseScreenModel() {
    var traffic by mutableStateOf<TrafficUsageResponse?>(null)
        private set
    var uptime by mutableStateOf<UptimeMonitorResponse?>(null)
        private set
    var loading by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set

    fun loadTraffic(id: Int, range: String, detailed: Boolean) {
        if (loading) return
        loading = true
        error = null
        screenModelScope.launch {
            try {
                when (val result = repo.traffic(TrafficUsageRequest(id, range, detailed))) {
                    is NetworkResult.Success -> traffic = result.data
                    is NetworkResult.Failure -> error = result.error.message
                }
            } finally { loading = false }
        }
    }
    fun loadUptime(id: Int, hours: Int) {
        if (loading) return
        loading = true
        error = null
        screenModelScope.launch {
            try {
                when (val result = repo.uptime(UptimeMonitorRequest(id, hours))) {
                    is NetworkResult.Success -> uptime = result.data
                    is NetworkResult.Failure -> error = result.error.message
                }
            } finally { loading = false }
        }
    }
}
