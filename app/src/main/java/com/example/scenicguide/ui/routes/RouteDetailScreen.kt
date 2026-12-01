package com.example.scenicguide.ui.routes

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.scenicguide.data.model.RouteDetail
import com.example.scenicguide.data.model.RouteStep
import com.example.scenicguide.data.model.categoryDisplayName
import com.example.scenicguide.data.model.themeDisplayName
import com.example.scenicguide.ui.components.ErrorView
import com.example.scenicguide.ui.components.GuideCard
import com.example.scenicguide.ui.components.GuideTopBar
import com.example.scenicguide.ui.components.LoadingView
import com.example.scenicguide.ui.rememberAppContainer

@Composable
fun RouteDetailScreen(
    routeId: Int,
    onBack: () -> Unit,
    onOpenPoiDetail: (poiId: Int) -> Unit,
) {
    val container = rememberAppContainer()
    val viewModel: RouteDetailViewModel = viewModel(
        factory = RouteDetailViewModel.factory(container.routeRepository, routeId),
    )
    val state by viewModel.state.collectAsStateWithLifecycle()

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            GuideTopBar(
                title = "路线详情",
                onBack = onBack,
            )
        },
    ) { padding ->
        when (val current = state) {
            is RouteDetailViewModel.UiState.Loading -> LoadingView(
                text = "正在加载路线…",
                modifier = Modifier.padding(padding),
            )

            is RouteDetailViewModel.UiState.Error -> ErrorView(
                message = current.message,
                onRetry = viewModel::refresh,
                modifier = Modifier.padding(padding),
            )

            is RouteDetailViewModel.UiState.Success -> RouteDetailContent(
                detail = current.detail,
                onOpenPoiDetail = onOpenPoiDetail,
                modifier = Modifier.padding(padding),
            )
        }
    }
}

@Composable
private fun RouteDetailContent(
    detail: RouteDetail,
    onOpenPoiDetail: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { RouteHeaderCard(detail) }

        if (detail.steps.isEmpty()) {
            item {
                Text(
                    text = "该路线暂无途经景点",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
        } else {
            item {
                Text(
                    text = "途经景点",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
            itemsIndexed(detail.steps, key = { _, step -> step.seq }) { index, step ->
                StepRow(
                    step = step,
                    isLast = index == detail.steps.lastIndex,
                    onClick = { onOpenPoiDetail(step.poiId) },
                )
            }
        }
    }
}

@Composable
private fun RouteHeaderCard(detail: RouteDetail) {
    GuideCard(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = detail.name,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = detail.theme.themeDisplayName(),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(top = 6.dp),
        )

        val meta = buildList {
            if (detail.estimatedMinutes > 0) add("约 ${detail.estimatedMinutes} 分钟")
            if (detail.poiCount > 0) add("${detail.poiCount} 个景点")
            else if (detail.steps.isNotEmpty()) add("${detail.steps.size} 个景点")
        }.joinToString(" · ")
        if (meta.isNotBlank()) {
            Text(
                text = meta,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 6.dp),
            )
        }

        detail.description?.takeIf { it.isNotBlank() }?.let {
            Text(
                text = it,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 10.dp),
            )
        }
    }
}

@Composable
private fun StepRow(
    step: RouteStep,
    isLast: Boolean,
    onClick: () -> Unit,
) {
    Row(modifier = Modifier.height(IntrinsicSize.Min)) {
        // 时间轴：序号圆标 + 竖向连接线
        Column(
            modifier = Modifier
                .width(32.dp)
                .fillMaxHeight(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = step.seq.toString(),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onPrimary,
                    textAlign = TextAlign.Center,
                )
            }
            if (!isLast) {
                Box(
                    modifier = Modifier
                        .padding(vertical = 4.dp)
                        .width(2.dp)
                        .fillMaxHeight()
                        .background(MaterialTheme.colorScheme.outline),
                )
            }
        }

        GuideCard(
            modifier = Modifier
                .padding(start = 8.dp, bottom = if (isLast) 0.dp else 12.dp)
                .fillMaxWidth(),
            onClick = onClick,
        ) {
            Text(
                text = step.name,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            val tags = buildList {
                if (step.stayMinutes > 0) add("停留 ${step.stayMinutes} 分钟")
                add(step.category.categoryDisplayName())
            }.joinToString(" · ")
            Text(
                text = tags,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(top = 4.dp),
            )

            step.description?.takeIf { it.isNotBlank() }?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }

            step.location?.takeIf { it.isNotBlank() }?.let {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(top = 6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Place,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = it,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(start = 4.dp),
                    )
                }
            }
        }
    }
}
