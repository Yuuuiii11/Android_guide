package com.example.scenicguide.data.remote

import com.example.scenicguide.core.network.ApiEnvelope
import com.example.scenicguide.data.model.LoginData
import com.example.scenicguide.data.model.LoginRequest
import com.example.scenicguide.data.model.RegisterData
import com.example.scenicguide.data.model.RegisterRequest
import com.example.scenicguide.data.model.UpdateProfileRequest
import kotlinx.serialization.json.JsonObject
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT

interface AuthApi {

    @POST("api/v1/auth/login")
    suspend fun login(@Body body: LoginRequest): ApiEnvelope<LoginData>

    @POST("api/v1/auth/register")
    suspend fun register(@Body body: RegisterRequest): ApiEnvelope<RegisterData>

    /** 需要 token，用来在冷启动时校验本地登录态是否还有效 */
    @GET("api/v1/auth/me")
    suspend fun me(): ApiEnvelope<JsonObject>

    /** 个人中心编辑资料：更新昵称，返回更新后的用户对象 */
    @PUT("api/v1/auth/me")
    suspend fun updateProfile(@Body body: UpdateProfileRequest): ApiEnvelope<JsonObject>
}
