package com.example.scenicguide.ui.routes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.scenicguide.core.network.ApiResult
import com.example.scenicguide.data.model.RouteSummary
import com.example.scenicguide.data.repository.RouteRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class RoutesViewModel(
    private val routeRepository: RouteRepository,
) : ViewModel() {

    /** 主题筛选，null 表示「全部」 */
    private val _selectedTheme = MutableStateFlow<String?>(null)
    val selectedTheme = _selectedTheme.asStateFlow()

    sealed interface UiState {
        data object Loading : UiState
        data class Success(val routes: List<RouteSummary>) : UiState
        data class Error(val message: String) : UiState
    }

    private val _state = MutableStateFlow<UiState>(UiState.Loading)
    val state = _state.asStateFlow()

    init {
        refresh()
    }

    fun selectTheme(theme: String?) {
        if (_selectedTheme.value == theme) return
        _selectedTheme.value = theme
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _state.value = UiState.Loading
            _state.value = when (val result = routeRepository.listRoutes(theme = _selectedTheme.value)) {
                is ApiResult.Success -> UiState.Success(result.data)
                is ApiResult.Failure -> UiState.Error(result.error.message)
            }
        }
    }

    companion object {
        fun factory(routeRepository: RouteRepository) = viewModelFactory {
            initializer { RoutesViewModel(routeRepository) }
        }
    }
}
