package com.example.scenicguide.data.repository

import com.example.scenicguide.core.network.ApiError
import com.example.scenicguide.core.network.ApiResult
import com.example.scenicguide.core.network.apiCall
import com.example.scenicguide.core.session.Session
import com.example.scenicguide.core.session.SessionManager
import com.example.scenicguide.core.session.SessionUser
import com.example.scenicguide.data.model.LoginRequest
import com.example.scenicguide.data.model.RegisterData
import com.example.scenicguide.data.model.RegisterRequest
import com.example.scenicguide.data.model.UpdateProfileRequest
import com.example.scenicguide.data.model.toSessionUser
import com.example.scenicguide.data.remote.AuthApi

class AuthRepository(
    private val api: AuthApi,
    private val sessionManager: SessionManager,
) {

    suspend fun login(username: String, password: String): ApiResult<Session> {
        val result = apiCall { api.login(LoginRequest(username.trim(), password)) }
        return when (result) {
            is ApiResult.Failure -> {
                if (result.error.unauthorized) sessionManager.onUnauthorized()
                result
            }

            is ApiResult.Success -> {
                val data = result.data
                if (data.token.isBlank()) {
                    return ApiResult.Failure(ApiError(-1, "登录返回缺少 token"))
                }
                val user: SessionUser = data.user?.toSessionUser(username.trim())
                    ?: SessionUser(id = "", username = username.trim(), nickname = null, role = null)
                val session = Session(token = data.token, user = user)
                sessionManager.save(session)
                ApiResult.Success(session)
            }
        }
    }

    /** 注册：后端不自动登录，返回新用户 id；成功后调用方应跳登录页 */
    suspend fun register(
        username: String,
        password: String,
        email: String? = null,
    ): ApiResult<RegisterData> {
        val result = apiCall {
            api.register(RegisterRequest(username.trim(), password, email?.trim()))
        }
        return when (result) {
            is ApiResult.Failure -> {
                // 409 用户名已存在：把后端 message 透传给 UI
                result
            }
            is ApiResult.Success -> result
        }
    }

    /** 冷启动自动登录时校验 token；401 会触发统一的登出广播 */
    suspend fun validateSession() {
        val result = apiCall { api.me() }
        if (result is ApiResult.Failure && result.error.unauthorized) {
            sessionManager.onUnauthorized()
        }
    }

    /** 个人中心编辑资料：更新昵称，成功后同步本地登录态。
     *  真实后端可能暂未实现 PUT /api/v1/auth/me（返回 404/405），
     *  这时降级为仅更新本地 Session，不报错，页面昵称即时刷新。 */
    suspend fun updateProfile(nickname: String): ApiResult<SessionUser> {
        val trimmed = nickname.trim()
        val current = sessionManager.session.value
            ?: return ApiResult.Failure(ApiError(-1, "登录状态已失效，请重新登录"))

        val result = apiCall { api.updateProfile(UpdateProfileRequest(trimmed)) }
        return when (result) {
            is ApiResult.Success -> {
                val user = result.data.toSessionUser(current.user.username)
                sessionManager.save(current.copy(user = user))
                ApiResult.Success(user)
            }

            is ApiResult.Failure -> {
                if (result.error.unauthorized) sessionManager.onUnauthorized()
                // 后端尚未实现该接口（或方法不允许）：降级为仅本地更新，不阻塞用户
                if (result.error.code in listOf(404, 405)) {
                    val degraded = current.user.copy(nickname = trimmed)
                    sessionManager.save(current.copy(user = degraded))
                    return ApiResult.Success(degraded)
                }
                result
            }
        }
    }

    suspend fun logout() = sessionManager.logout()

    /** 个人中心刷新资料：拉取 /auth/me 并同步本地登录态 */
    suspend fun refreshProfile(): ApiResult<SessionUser> {
        val result = apiCall { api.me() }
        return when (result) {
            is ApiResult.Failure -> {
                if (result.error.unauthorized) sessionManager.onUnauthorized()
                result
            }

            is ApiResult.Success -> {
                val current = sessionManager.session.value
                val user = result.data.toSessionUser(current?.user?.username.orEmpty())
                if (current != null) sessionManager.save(current.copy(user = user))
                ApiResult.Success(user)
            }
        }
    }
}
