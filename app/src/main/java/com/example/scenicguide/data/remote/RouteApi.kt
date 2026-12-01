package com.example.scenicguide.data.remote

import com.example.scenicguide.core.network.ApiEnvelope
import com.example.scenicguide.data.model.RouteDetail
import com.example.scenicguide.data.model.RouteSummary
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

interface RouteApi {

    /**
     * 游玩攻略路线列表
     * @param theme 可选主题筛选：history / nature / family / food / general
     */
    @GET("api/v1/routes")
    suspend fun listRoutes(@Query("theme") theme: String? = null): ApiEnvelope<List<RouteSummary>>

    /** 路线详情（含途经 POI 步骤链） */
    @GET("api/v1/routes/{id}")
    suspend fun getRouteDetail(@Path("id") id: Int): ApiEnvelope<RouteDetail>
}
