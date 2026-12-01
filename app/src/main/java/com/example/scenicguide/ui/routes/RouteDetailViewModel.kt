package com.example.scenicguide.ui.routes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.scenicguide.core.network.ApiResult
import com.example.scenicguide.data.model.RouteDetail
import com.example.scenicguide.data.repository.RouteRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class RouteDetailViewModel(
    private val routeRepository: RouteRepository,
    private val routeId: Int,
) : ViewModel() {

    sealed interface UiState {
        data object Loading : UiState
        data class Success(val detail: RouteDetail) : UiState
        data class Error(val message: String) : UiState
    }

    private val _state = MutableStateFlow<UiState>(UiState.Loading)
    val state = _state.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _state.value = UiState.Loading
            _state.value = when (val result = routeRepository.getRouteDetail(routeId)) {
                is ApiResult.Success -> UiState.Success(result.data)
                is ApiResult.Failure -> UiState.Error(result.error.message)
            }
        }
    }

    companion object {
        fun factory(routeRepository: RouteRepository, routeId: Int) = viewModelFactory {
            initializer { RouteDetailViewModel(routeRepository, routeId) }
        }
    }
}
