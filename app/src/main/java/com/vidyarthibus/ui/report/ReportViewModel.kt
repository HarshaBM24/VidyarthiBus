package com.vidyarthibus.ui.report

import android.location.Location
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vidyarthibus.data.model.CrowdReport
import com.vidyarthibus.data.model.CrowdStatus
import com.vidyarthibus.data.model.RouteStatus
import com.vidyarthibus.data.repository.BusRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.UUID

data class ReportUiState(
    val routeStatus: RouteStatus = RouteStatus(),
    val sharedAutos: List<String> = emptyList(),
    val isSubmitting: Boolean = false,
    val submitSuccess: Boolean = false,
    val error: String? = null,
    val locationError: Boolean = false
)

class ReportViewModel : ViewModel() {

    private val repository = BusRepository()

    private val _uiState = MutableStateFlow(ReportUiState())
    val uiState: StateFlow<ReportUiState> = _uiState.asStateFlow()

    private var currentRouteId: String = ""

    fun init(routeId: String) {
        currentRouteId = routeId
        observeStatus(routeId)
        loadSharedAutos(routeId)
        // Cleanup stale data for this route on open
        viewModelScope.launch { repository.cleanupStaleStatus(routeId) }
    }

    private fun observeStatus(routeId: String) {
        viewModelScope.launch {
            repository.observeRouteStatus(routeId)
                .catch { e -> _uiState.update { it.copy(error = e.message) } }
                .collect { status ->
                    _uiState.update { it.copy(routeStatus = status) }
                }
        }
    }

    private fun loadSharedAutos(routeId: String) {
        viewModelScope.launch {
            val autos = repository.getSharedAutos(routeId)
            _uiState.update { it.copy(sharedAutos = autos) }
        }
    }

    fun submitReport(status: CrowdStatus, location: Location?, stopName: String) {
        viewModelScope.launch {
            if (location == null) {
                _uiState.update { it.copy(locationError = true) }
                return@launch
            }

            _uiState.update { it.copy(isSubmitting = true, locationError = false) }

            val report = CrowdReport(
                routeId = currentRouteId,
                userId = UUID.randomUUID().toString(), // In production: use Firebase Auth UID
                status = status,
                timestamp = System.currentTimeMillis(),
                userLat = location.latitude,
                userLng = location.longitude,
                stopName = stopName
            )

            val result = repository.submitReport(report)
            _uiState.update {
                it.copy(
                    isSubmitting = false,
                    submitSuccess = result.isSuccess,
                    error = result.exceptionOrNull()?.message
                )
            }
        }
    }

    fun clearSubmitSuccess() {
        _uiState.update { it.copy(submitSuccess = false) }
    }

    fun clearError() {
        _uiState.update { it.copy(error = null, locationError = false) }
    }
}
