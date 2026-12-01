package com.example.scenicguide.ui.routes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.scenicguide.data.model.RouteSummary
import com.example.scenicguide.data.model.RouteTheme
import com.example.scenicguide.data.model.themeDisplayName
import com.example.scenicguide.ui.components.EmptyView
import com.example.scenicguide.ui.components.ErrorView
import com.example.scenicguide.ui.components.GuideCard
import com.example.scenicguide.ui.components.GuideTopBar
import com.example.scenicguide.ui.components.LoadingView
import com.example.scenicguide.ui.rememberAppContainer

private const val ALL_THEME_LABEL = "全部"

@Composable
fun RoutesScreen(
    onBack: () -> Unit,
    onOpenDetail: (routeId: Int) -> Unit,
) {
    val container = rememberAppContainer()
    val viewModel: RoutesViewModel = viewModel(
        factory = RoutesViewModel.factory(container.routeRepository),
    )
    val state by viewModel.state.collectAsStateWithLifecycle()
    val selectedTheme by viewModel.selectedTheme.collectAsStateWithLifecycle()

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            GuideTopBar(
                title = "游玩攻略",
                subtitle = "推荐路线，边走边看",
                onBack = onBack,
            )
        },
    ) { padding ->
        when (val current = state) {
            is RoutesViewModel.UiState.Loading -> LoadingView(
                text = "正在加载攻略…",
                modifier = Modifier.padding(padding),
            )

            is RoutesViewModel.UiState.Error -> ErrorView(
                message = current.message,
                onRetry = viewModel::refresh,
                modifier = Modifier.padding(padding),
            )

            is RoutesViewModel.UiState.Success -> RoutesContent(
                routes = current.routes,
                selectedTheme = selectedTheme,
                onSelectTheme = viewModel::selectTheme,
                onOpenDetail = onOpenDetail,
                modifier = Modifier.padding(padding),
            )
        }
    }
}

@Composable
private fun RoutesContent(
    routes: List<RouteSummary>,
    selectedTheme: String?,
    onSelectTheme: (String?) -> Unit,
    onOpenDetail: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize()) {
        ThemeFilterRow(
            selectedTheme = selectedTheme,
            onSelect = onSelectTheme,
        )

        if (routes.isEmpty()) {
            EmptyView(
                message = "这个主题下暂无路线\n换个筛选条件试试吧",
                modifier = Modifier.weight(1f),
            )
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                items(routes, key = { it.id }) { route ->
                    RouteCard(
                        route = route,
                        onClick = { onOpenDetail(route.id) },
                    )
                }
            }
        }
    }
}

@Composable
private fun ThemeFilterRow(
    selectedTheme: String?,
    onSelect: (String?) -> Unit,
) {
    val filters: List<Pair<String?, String>> = buildList {
        add(null to ALL_THEME_LABEL)
        RouteTheme.entries.forEach { add(it.key to it.displayName) }
    }

    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(filters) { (key, label) ->
            val selected = selectedTheme == key
            FilterChip(
                selected = selected,
                onClick = { onSelect(key) },
                label = { Text(label) },
                shape = MaterialTheme.shapes.medium,
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                ),
            )
        }
    }
}

@Composable
private fun RouteCard(
    route: RouteSummary,
    onClick: () -> Unit,
) {
    GuideCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick,
    ) {
        Row {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = route.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = route.theme.themeDisplayName(),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = 4.dp),
                )

                route.description?.takeIf { it.isNotBlank() }?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }

                val meta = buildList {
                    if (route.estimatedMinutes > 0) add("约 ${route.estimatedMinutes} 分钟")
                    if (route.poiCount > 0) add("${route.poiCount} 个景点")
                }.joinToString(" · ")
                if (meta.isNotBlank()) {
                    Text(
                        text = meta,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
            }
            Text(
                text = "查看详情",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(start = 12.dp),
            )
        }
    }
}
