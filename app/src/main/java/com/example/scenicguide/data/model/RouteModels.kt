package com.example.scenicguide.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * 字段按后端源码定死（backend/src/routes/guide.ts）：
 * `GET /api/v1/routes` → RouteSummary[]：{ id, name, theme, description, estimated_minutes, status, poi_count }
 * `GET /api/v1/routes/:id` → RouteDetail：RouteSummary + steps[]
 * steps[] 来自 route_poi JOIN poi：{ poi_id, seq, stay_minutes, name, category, description, location }
 */
@Serializable
data class RouteSummary(
    val id: Int = 0,
    val name: String = "",
    /** 主题 key：history / nature / family / food / general */
    val theme: String = "",
    val description: String? = null,
    @SerialName("estimated_minutes")
    val estimatedMinutes: Int = 0,
    val status: Int = 1,
    @SerialName("poi_count")
    val poiCount: Int = 0,
)

@Serializable
data class RouteStep(
    @SerialName("poi_id")
    val poiId: Int = 0,
    val seq: Int = 0,
    @SerialName("stay_minutes")
    val stayMinutes: Int = 0,
    val name: String = "",
    val category: String = "",
    val description: String? = null,
    val location: String? = null,
)

@Serializable
data class RouteDetail(
    val id: Int = 0,
    val name: String = "",
    val theme: String = "",
    val description: String? = null,
    @SerialName("estimated_minutes")
    val estimatedMinutes: Int = 0,
    val status: Int = 1,
    @SerialName("poi_count")
    val poiCount: Int = 0,
    val steps: List<RouteStep> = emptyList(),
)

/** 主题筛选项与中文名（与后端 VALID_THEMES 保持一致，参考 whoisthe4th GuideList 的 themeMap） */
enum class RouteTheme(val key: String, val displayName: String) {
    history("history", "历史文化"),
    nature("nature", "自然风光"),
    family("family", "亲子出游"),
    food("food", "美食寻味"),
    general("general", "通用"),
}

/** theme 字符串 → 友好显示名；未知值原样返回 */
fun String?.themeDisplayName(): String {
    if (isNullOrBlank()) return "通用"
    return RouteTheme.entries.firstOrNull { it.key == this }?.displayName ?: this
}
