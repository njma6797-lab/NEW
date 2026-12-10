package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.CategoryAnalyticsPoint
import com.example.ui.theme.NegmCrimson
import com.example.ui.theme.NegmCrimsonDeep
import com.example.ui.theme.NegmLiveEmerald
import com.example.ui.theme.NegmWhite
import kotlin.math.ceil
import kotlin.math.max

enum class AnalyticsChartSeriesFilter(val label: String) {
    BOTH("الكل"),
    READS("القراءات"),
    INTERACTIONS("التفاعلات")
}

@Composable
fun CategoryAnalyticsChartCard(
    data: List<CategoryAnalyticsPoint>,
    modifier: Modifier = Modifier
) {
    var seriesFilter by remember { mutableStateOf(AnalyticsChartSeriesFilter.BOTH) }
    var selectedCategoryId by remember(data) {
        mutableStateOf(
            data.maxByOrNull { it.readsCount + it.interactionsCount }?.categoryId
                ?: data.firstOrNull()?.categoryId.orEmpty()
        )
    }

    val totalReads = remember(data) { data.sumOf { it.readsCount } }
    val totalInteractions = remember(data) { data.sumOf { it.interactionsCount } }
    val topCategory = remember(data) {
        data.maxByOrNull { it.readsCount + it.interactionsCount }
    }
    val selectedPoint = remember(data, selectedCategoryId) {
        data.firstOrNull { it.categoryId == selectedCategoryId } ?: data.firstOrNull()
    }

    val rawMax = remember(data, seriesFilter) {
        when (seriesFilter) {
            AnalyticsChartSeriesFilter.BOTH -> data.maxOfOrNull { max(it.readsCount, it.interactionsCount) } ?: 0L
            AnalyticsChartSeriesFilter.READS -> data.maxOfOrNull { it.readsCount } ?: 0L
            AnalyticsChartSeriesFilter.INTERACTIONS -> data.maxOfOrNull { it.interactionsCount } ?: 0L
        }
    }
    val chartMax = remember(rawMax) {
        if (rawMax <= 0L) 4L else ceil(rawMax * 1.15).toLong().coerceAtLeast(4L)
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("admin_category_analytics_chart"),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        color = NegmCrimson.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.BarChart,
                            contentDescription = "رسم بياني للتصنيفات",
                            tint = NegmCrimson,
                            modifier = Modifier
                                .padding(8.dp)
                                .size(22.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "تحليلات القراءات والتفاعلات حسب التصنيف",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "رسم بياني تفاعلي يقارن المشاهدات بالتفاعلات (حفظ، مشاركة، تعليق، نسخ)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Summary KPI pills
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AnalyticsKpiBadge(
                    label = "إجمالي القراءات",
                    value = "$totalReads",
                    accentColor = NegmCrimson,
                    modifier = Modifier.weight(1f)
                )
                AnalyticsKpiBadge(
                    label = "إجمالي التفاعلات",
                    value = "$totalInteractions",
                    accentColor = NegmLiveEmerald,
                    modifier = Modifier.weight(1f)
                )
                AnalyticsKpiBadge(
                    label = "الأعلى نشاطاً",
                    value = topCategory?.categoryName ?: "—",
                    accentColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
            }

            // Series Filter + Legend
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AnalyticsChartSeriesFilter.entries.forEach { mode ->
                    val tag = when (mode) {
                        AnalyticsChartSeriesFilter.BOTH -> "analytics_metric_filter_all"
                        AnalyticsChartSeriesFilter.READS -> "analytics_metric_filter_reads"
                        AnalyticsChartSeriesFilter.INTERACTIONS -> "analytics_metric_filter_interactions"
                    }
                    FilterChip(
                        selected = seriesFilter == mode,
                        onClick = { seriesFilter = mode },
                        label = { Text(mode.label, style = MaterialTheme.typography.labelMedium) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = NegmCrimson,
                            selectedLabelColor = NegmWhite
                        ),
                        modifier = Modifier.testTag(tag)
                    )
                }
            }

            // Color Legend Row
            Row(
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (seriesFilter != AnalyticsChartSeriesFilter.INTERACTIONS) {
                    ChartLegendDot(color = NegmCrimson, label = "قراءات المقالات")
                }
                if (seriesFilter != AnalyticsChartSeriesFilter.READS) {
                    ChartLegendDot(color = NegmLiveEmerald, label = "التفاعلات")
                }
            }

            if (data.isEmpty()) {
                EmptyNewsState(
                    title = "لا توجد تصنيفات متاحة للرسم البياني",
                    subtitle = "أضف تصنيفات أو قم بمزامنة الأخبار لعرض إحصائيات القراءات والتفاعلات."
                )
            } else {
                // Chart Canvas + Y-Axis + Scrollable Category Bars
                val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)
                val highlightBg = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                ) {
                    // Fixed Y-Axis labels
                    Column(
                        modifier = Modifier
                            .width(40.dp)
                            .fillMaxHeight()
                            .padding(bottom = 36.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                        horizontalAlignment = Alignment.End
                    ) {
                        val step = chartMax / 4.0
                        for (i in 4 downTo 0) {
                            val tick = (step * i).toLong()
                            Text(
                                text = formatCompactCount(tick),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(Modifier.width(6.dp))

                    // Scrollable plot area
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    ) {
                        // Horizontal dashed gridlines behind bars
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .fillMaxHeight()
                                .padding(bottom = 36.dp)
                                .testTag("analytics_chart_canvas")
                        ) {
                            val dashEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
                            for (i in 0..4) {
                                val y = size.height * (i / 4f)
                                drawLine(
                                    color = gridColor,
                                    start = Offset(0f, y),
                                    end = Offset(size.width, y),
                                    strokeWidth = 1.2f,
                                    pathEffect = if (i == 4) null else dashEffect
                                )
                            }
                        }

                        // Category columns
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .fillMaxHeight()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.Bottom
                        ) {
                            data.forEach { point ->
                                val isSelected = point.categoryId == selectedPoint?.categoryId
                                CategoryBarGroupColumn(
                                    point = point,
                                    chartMax = chartMax,
                                    seriesFilter = seriesFilter,
                                    isSelected = isSelected,
                                    highlightColor = highlightBg,
                                    onClick = { selectedCategoryId = point.categoryId }
                                )
                            }
                        }
                    }
                }

                if (rawMax == 0L) {
                    Text(
                        text = "تتحدّث الأعمدة تلقائياً مع كل قراءة مقال أو تفاعل (حفظ، مشاركة، تعليق، نسخ رابط).",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Selected Category Tooltip Breakdown Card
                AnimatedVisibility(visible = selectedPoint != null) {
                    selectedPoint?.let { sp ->
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, NegmCrimson.copy(alpha = 0.4f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("analytics_selected_category_card")
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.TouchApp,
                                            contentDescription = null,
                                            tint = NegmCrimson,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = "تفاصيل تصنيف: ${sp.categoryName}",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Text(
                                        text = "${sp.articleCount} مقال",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "القراءات: ${sp.readsCount}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = NegmCrimson,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "التفاعلات: ${sp.interactionsCount}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = NegmLiveEmerald,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Text(
                                    text = "حفظ: ${sp.bookmarksCount} • مشاركة: ${sp.sharesCount} • تعليقات: ${sp.commentsCount} • نسخ رابط: ${sp.linkCopiesCount}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoryBarGroupColumn(
    point: CategoryAnalyticsPoint,
    chartMax: Long,
    seriesFilter: AnalyticsChartSeriesFilter,
    isSelected: Boolean,
    highlightColor: Color,
    onClick: () -> Unit
) {
    val readsRatio by animateFloatAsState(
        targetValue = (point.readsCount.toFloat() / chartMax.toFloat()).coerceIn(0f, 1f),
        animationSpec = spring(),
        label = "reads_bar_${point.categoryId}"
    )
    val interactionsRatio by animateFloatAsState(
        targetValue = (point.interactionsCount.toFloat() / chartMax.toFloat()).coerceIn(0f, 1f),
        animationSpec = spring(),
        label = "interactions_bar_${point.categoryId}"
    )

    Column(
        modifier = Modifier
            .width(74.dp)
            .fillMaxHeight()
            .clip(RoundedCornerShape(10.dp))
            .background(if (isSelected) highlightColor else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Bottom
    ) {
        // Numeric top indicators when > 0
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.BottomCenter
        ) {
            Canvas(modifier = Modifier.fillMaxWidth().fillMaxHeight()) {
                val plotHeight = size.height
                val showReads = seriesFilter != AnalyticsChartSeriesFilter.INTERACTIONS
                val showInter = seriesFilter != AnalyticsChartSeriesFilter.READS

                val barWidth = if (showReads && showInter) (size.width * 0.34f).coerceAtLeast(12f)
                else (size.width * 0.52f).coerceAtLeast(16f)
                val gap = if (showReads && showInter) 6f else 0f
                val totalBarsW = (if (showReads && showInter) barWidth * 2f + gap else barWidth)
                val startX = (size.width - totalBarsW) / 2f
                val radius = CornerRadius(8f, 8f)

                var cursorX = startX
                if (showReads) {
                    val h = (plotHeight * readsRatio).coerceAtLeast(if (point.readsCount > 0) 8f else 3f)
                    drawRoundRect(
                        brush = Brush.verticalGradient(listOf(NegmCrimson, NegmCrimsonDeep)),
                        topLeft = Offset(cursorX, plotHeight - h),
                        size = Size(barWidth, h),
                        cornerRadius = radius
                    )
                    cursorX += barWidth + gap
                }
                if (showInter) {
                    val h = (plotHeight * interactionsRatio).coerceAtLeast(if (point.interactionsCount > 0) 8f else 3f)
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            listOf(NegmLiveEmerald, NegmLiveEmerald.copy(alpha = 0.65f))
                        ),
                        topLeft = Offset(cursorX, plotHeight - h),
                        size = Size(barWidth, h),
                        cornerRadius = radius
                    )
                }
            }
        }

        Spacer(Modifier.height(4.dp))
        Text(
            text = point.categoryName.removePrefix("الأخبار "),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            color = if (isSelected) NegmCrimson else MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier.height(32.dp)
        )
    }
}

@Composable
private fun AnalyticsKpiBadge(
    label: String,
    value: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                color = accentColor,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ChartLegendDot(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

private fun formatCompactCount(count: Long): String = when {
    count >= 1_000_000L -> String.format("%.1fM", count / 1_000_000.0)
    count >= 1_000L -> String.format("%.1fK", count / 1_000.0)
    else -> count.toString()
}
