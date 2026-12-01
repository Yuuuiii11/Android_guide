package com.example.scenicguide.ui.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.scenicguide.core.network.ApiResult
import com.example.scenicguide.ui.components.GuideCard
import com.example.scenicguide.ui.components.GuideTopBar
import com.example.scenicguide.ui.rememberAppContainer
import kotlinx.coroutines.launch

@Composable
fun ProfileScreen(
    onBack: () -> Unit,
    onLoggedOut: () -> Unit,
) {
    val container = rememberAppContainer()
    val session by container.sessionManager.session.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()

    var refreshing by remember { mutableStateOf(true) }
    var profileError by remember { mutableStateOf<String?>(null) }
    var showLogoutDialog by remember { mutableStateOf(false) }
    var loggingOut by remember { mutableStateOf(false) }

    // 编辑资料弹窗状态
    var showEditDialog by remember { mutableStateOf(false) }
    var editingNickname by remember { mutableStateOf("") }
    var savingProfile by remember { mutableStateOf(false) }
    var editError by remember { mutableStateOf<String?>(null) }

    fun refreshProfile() {
        scope.launch {
            refreshing = true
            val result = container.authRepository.refreshProfile()
            refreshing = false
            profileError = (result as? ApiResult.Failure)?.error?.message
        }
    }

    // 进入页面时用 /auth/me 刷新资料；401 由全局拦截器统一回登录页
    LaunchedEffect(Unit) { refreshProfile() }

    val user = session?.user
    val displayName = user?.nickname?.takeIf { it.isNotBlank() } ?: user?.username.orEmpty()

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            GuideTopBar(
                title = "个人中心",
                subtitle = "收藏湖山记忆，继续你的西湖之旅",
                onBack = onBack,
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            GuideCard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = displayName.take(1).ifBlank { "游" },
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    Column(modifier = Modifier.padding(start = 16.dp)) {
                        Text(
                            text = displayName.ifBlank { "未登录" },
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = roleLabel(user?.role),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                }
            }

            GuideCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "账号资料",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(
                        onClick = {
                            editingNickname = user?.nickname.orEmpty()
                            editError = null
                            showEditDialog = true
                        },
                        enabled = user != null,
                        modifier = Modifier.height(48.dp),
                    ) {
                        Text("编辑资料")
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
                InfoRow(label = "用户名", value = user?.username.orEmpty().ifBlank { "-" })
                ProfileDivider()
                InfoRow(label = "昵称", value = user?.nickname.orEmpty().ifBlank { "-" })
                ProfileDivider()
                InfoRow(label = "用户 ID", value = user?.id.orEmpty().ifBlank { "-" })
                ProfileDivider()
                InfoRow(label = "角色", value = roleLabel(user?.role))
            }

            when {
                refreshing -> Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    shape = MaterialTheme.shapes.small,
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                        )
                        Text(
                            text = "正在刷新资料…",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(start = 12.dp),
                        )
                    }
                }

                profileError != null -> Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.onErrorContainer,
                    shape = MaterialTheme.shapes.small,
                ) {
                    Row(
                        modifier = Modifier.padding(start = 16.dp, end = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "刷新失败，请重试",
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(
                            onClick = { refreshProfile() },
                            modifier = Modifier.height(48.dp),
                        ) {
                            Text("重试")
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "账号安全",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(bottom = 4.dp),
                )
                OutlinedButton(
                    onClick = { showLogoutDialog = true },
                    enabled = !loggingOut,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                ) {
                    if (loggingOut) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                        )
                    } else {
                        Text(
                            text = "退出登录",
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }

            Text(
                text = "景区 AI 导览 v1.0",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp, bottom = 8.dp),
            )
        }
    }

    if (showEditDialog) {
        AlertDialog(
            onDismissRequest = { if (!savingProfile) showEditDialog = false },
            title = { Text("编辑资料") },
            text = {
                Column {
                    OutlinedTextField(
                        value = editingNickname,
                        onValueChange = {
                            if (it.length <= 20) {
                                editingNickname = it
                                editError = null
                            }
                        },
                        label = { Text("昵称") },
                        singleLine = true,
                        enabled = !savingProfile,
                        isError = editError != null,
                        supportingText = {
                            Text(editError ?: "最多 20 个字符，留空时显示用户名")
                        },
                    )
                    Text(
                        text = "用户名、用户 ID、角色不可修改",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 12.dp),
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !savingProfile,
                    onClick = {
                        val nickname = editingNickname.trim()
                        if (nickname.isBlank()) {
                            editError = "昵称不能为空"
                        } else {
                            savingProfile = true
                            editError = null
                            scope.launch {
                                val result = container.authRepository.updateProfile(nickname)
                                savingProfile = false
                                when (result) {
                                    is ApiResult.Success -> showEditDialog = false
                                    is ApiResult.Failure -> editError = result.error.message
                                }
                            }
                        }
                    },
                    modifier = Modifier.height(48.dp),
                ) {
                    if (savingProfile) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                        )
                    } else {
                        Text("保存")
                    }
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !savingProfile,
                    onClick = { showEditDialog = false },
                    modifier = Modifier.height(48.dp),
                ) {
                    Text("取消")
                }
            },
        )
    }

    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            title = { Text("退出登录") },
            text = { Text("退出后将返回登录页，本地保存的登录信息会被清除") },
            confirmButton = {
                TextButton(
                    enabled = !loggingOut,
                    onClick = {
                        showLogoutDialog = false
                        loggingOut = true
                        scope.launch {
                            container.authRepository.logout()
                            loggingOut = false
                            onLoggedOut()
                        }
                    },
                    modifier = Modifier.height(48.dp),
                ) {
                    Text("退出", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showLogoutDialog = false },
                    modifier = Modifier.height(48.dp),
                ) {
                    Text("取消")
                }
            },
        )
    }
}

@Composable
private fun ProfileDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(vertical = 12.dp),
        color = MaterialTheme.colorScheme.outlineVariant,
    )
}

@Composable
private fun InfoRow(label: String, value: String) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(top = 4.dp),
        )
    }
}

private fun roleLabel(role: String?): String = when (role?.lowercase()) {
    null, "" -> "游客"
    "user" -> "普通用户"
    "admin" -> "管理员"
    else -> role.orEmpty()
}
