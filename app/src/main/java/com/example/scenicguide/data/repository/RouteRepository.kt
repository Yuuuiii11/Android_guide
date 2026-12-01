package com.example.scenicguide.data.repository

import com.example.scenicguide.core.network.ApiResult
import com.example.scenicguide.core.network.apiCall
import com.example.scenicguide.data.model.RouteDetail
import com.example.scenicguide.data.model.RouteSummary
import com.example.scenicguide.data.remote.RouteApi

class RouteRepository(private val api: RouteApi) {

    suspend fun listRoutes(theme: String? = null): ApiResult<List<RouteSummary>> =
        apiCall { api.listRoutes(theme = theme) }

    suspend fun getRouteDetail(id: Int): ApiResult<RouteDetail> =
        apiCall { api.getRouteDetail(id) }
}
