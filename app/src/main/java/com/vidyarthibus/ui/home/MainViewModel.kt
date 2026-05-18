package com.vidyarthibus.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vidyarthibus.data.model.BusRoute
import com.vidyarthibus.data.model.RouteStatus
import com.vidyarthibus.data.repository.BusRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class HomeUiState(
    val routes: List<BusRoute> = emptyList(),
    val statuses: Map<String, RouteStatus> = emptyMap(),
    val isLoading: Boolean = true,
    val error: String? = null
)

class MainViewModel : ViewModel() {

    private val repository = BusRepository()

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    init {
        loadRoutes()
        observeAllStatuses()
    }

    private fun loadRoutes() {
        viewModelScope.launch {
            try {
                val routes = repository.getRoutes()
                _uiState.update { it.copy(routes = routes, isLoading = false) }
            } catch (e: Exception) {
                _uiState.update { it.copy(error = e.message, isLoading = false) }
            }
        }
    }

    private fun observeAllStatuses() {
        viewModelScope.launch {
            repository.observeAllStatuses()
                .catch { e -> _uiState.update { it.copy(error = e.message) } }
                .collect { statusMap ->
                    _uiState.update { it.copy(statuses = statusMap) }
                }
        }
    }

    fun refreshRoutes() {
        _uiState.update { it.copy(isLoading = true) }
        loadRoutes()
    }
}
