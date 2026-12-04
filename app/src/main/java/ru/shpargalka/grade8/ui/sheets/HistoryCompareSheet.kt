package ru.shpargalka.grade8.ui.sheets

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.chrisbanes.haze.HazeState
import ru.shpargalka.grade8.data.model.Paragraph
import ru.shpargalka.grade8.ui.components.LiquidGlassSheet
import ru.shpargalka.grade8.ui.theme.JetBrainsMonoFamily

private enum class PickerSide { LEFT, RIGHT }

private data class IconicComparisonPair(
    val label: String,
    val leftId: String,
    val rightId: String
)

private val iconicPairs = listOf(
    IconicComparisonPair("Пётр I vs Екатерина II", "history_10", "history_23"),
    IconicComparisonPair("Северная война vs 1812 г.", "history_5", "history_49"),
    IconicComparisonPair("Екатерина II vs Павел I", "history_23", "history_38"),
    IconicComparisonPair("Дворцовые перевороты vs Александр I", "history_19", "history_46")
)

@Composable
fun HistoryCompareSheet(
    visible: Boolean,
    historyParagraphs: List<Paragraph>,
    hazeState: HazeState,
    onOpenParagraph: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val haptic = LocalHapticFeedback.current

    var leftId by remember { mutableStateOf("") }
    var rightId by remember { mutableStateOf("") }
    var pickingFor by remember { mutableStateOf<PickerSide?>(null) }

    LaunchedEffect(visible, historyParagraphs) {
        if (visible && historyParagraphs.size >= 2) {
            if (leftId.isEmpty() || historyParagraphs.none { it.id == leftId }) {
                leftId = historyParagraphs.firstOrNull { it.id == "history_10" }?.id
                    ?: historyParagraphs.first().id
            }
            if (rightId.isEmpty() || historyParagraphs.none { it.id == rightId }) {
                rightId = historyParagraphs.firstOrNull { it.id == "history_23" }?.id
                    ?: historyParagraphs[1].id
            }
            pickingFor = null
        }
    }

    val left = remember(historyParagraphs, leftId) {
        historyParagraphs.firstOrNull { it.id == leftId } ?: historyParagraphs.firstOrNull()
    }
    val right = remember(historyParagraphs, rightId) {
        historyParagraphs.firstOrNull { it.id == rightId } ?: historyParagraphs.getOrNull(1)
    }

    LiquidGlassSheet(
        visible = visible,
        hazeState = hazeState,
        title = if (pickingFor != null) {
            if (pickingFor == PickerSide.LEFT) "Выбор: левая колонка" else "Выбор: правая колонка"
        } else {
            "Сравниватель эпох"
        },
        subtitle = "Сравнение правителей, войн и реформ в два столбца",
        maxHeightFraction = 0.90f,
        onDismiss = onDismiss
    ) {
        if (left == null || right == null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Недостаточно параграфов по Истории для сравнения",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.65f)
                )
            }
            return@LiquidGlassSheet
        }

        if (pickingFor != null) {
            val currentChosenId = if (pickingFor == PickerSide.LEFT) left.id else right.id
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .padding(horizontal = 14.dp)
                    .padding(bottom = 14.dp),
                contentPadding = PaddingValues(vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                items(historyParagraphs, key = { it.id }) { p ->
                    val selected = p.id == currentChosenId
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(
                                if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
                                else Color.White.copy(alpha = 0.06f)
                            )
                            .border(
                                0.8.dp,
                                if (selected) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.12f),
                                RoundedCornerShape(16.dp)
                            )
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                if (pickingFor == PickerSide.LEFT) leftId = p.id else rightId = p.id
                                pickingFor = null
                            }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "§${p.paragraphNumber}",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.width(42.dp)
                        )
                        Text(
                            text = p.title,
                            style = MaterialTheme.typography.bodyLarge,
                            color = Color.White,
                            modifier = Modifier.weight(1f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (selected) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
            return@LiquidGlassSheet
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp)
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Iconic preset pairs chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                iconicPairs.forEach { pair ->
                    val isActive = left.id == pair.leftId && right.id == pair.rightId
                    Surface(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            if (historyParagraphs.any { it.id == pair.leftId }) leftId = pair.leftId
                            if (historyParagraphs.any { it.id == pair.rightId }) rightId = pair.rightId
                        },
                        shape = RoundedCornerShape(50),
                        color = if (isActive) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.08f)
                    ) {
                        Text(
                            text = pair.label,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Medium
                            ),
                            color = if (isActive) MaterialTheme.colorScheme.onPrimary else Color.White.copy(alpha = 0.85f),
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            // Two parallel selector headers + swap button
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CompareTopicSelector(
                    paragraph = left,
                    accent = MaterialTheme.colorScheme.primary,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        pickingFor = PickerSide.LEFT
                    },
                    modifier = Modifier.weight(1f)
                )

                IconButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        val tmp = leftId
                        leftId = rightId
                        rightId = tmp
                    },
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color.White.copy(alpha = 0.08f))
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SwapHoriz,
                        contentDescription = "Поменять местами",
                        tint = Color.White.copy(alpha = 0.85f),
                        modifier = Modifier.size(18.dp)
                    )
                }

                CompareTopicSelector(
                    paragraph = right,
                    accent = MaterialTheme.colorScheme.tertiary,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        pickingFor = PickerSide.RIGHT
                    },
                    modifier = Modifier.weight(1f)
                )
            }

            // Synchronized vertically-scrollable parallel 2-column comparison rows
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // 1. Ключевые даты
                CompareSectionHeader(Icons.Rounded.CalendarMonth, "Ключевые даты и события")
                CompareTwoColumnRow(
                    leftItems = left.dates.map { "${it.year} — ${it.event}" },
                    rightItems = right.dates.map { "${it.year} — ${it.event}" },
                    emptyText = "Нет дат"
                )

                // 2. Главные реформы, термины и институты
                CompareSectionHeader(Icons.Rounded.BookmarkBorder, "Термины, реформы и понятия")
                CompareTwoColumnRow(
                    leftItems = left.definitions.map { "${it.term} — ${it.description}" },
                    rightItems = right.definitions.map { "${it.term} — ${it.description}" },
                    emptyText = "Нет терминов"
                )

                // 3. Суть и итоги
                CompareSectionHeader(Icons.AutoMirrored.Rounded.MenuBook, "Главные события и итоги")
                CompareTwoColumnRow(
                    leftItems = left.summary,
                    rightItems = right.summary,
                    emptyText = "Нет конспекта"
                )

                // 4. Что спросят на самостоятельной
                CompareSectionHeader(Icons.Rounded.Bolt, "Что спросят на самостоятельной")
                CompareTwoColumnRow(
                    leftItems = left.examTips,
                    rightItems = right.examTips,
                    emptyText = "Нет подсказок"
                )

                // Quick open buttons for either paragraph
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        onClick = {
                            onDismiss()
                            onOpenParagraph(left.id)
                        },
                        shape = RoundedCornerShape(50),
                        color = Color.White.copy(alpha = 0.08f),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier.padding(vertical = 9.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Открыть §${left.paragraphNumber}",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    Surface(
                        onClick = {
                            onDismiss()
                            onOpenParagraph(right.id)
                        },
                        shape = RoundedCornerShape(50),
                        color = Color.White.copy(alpha = 0.08f),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier.padding(vertical = 9.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Открыть §${right.paragraphNumber}",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.tertiary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CompareTopicSelector(
    paragraph: Paragraph,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White.copy(alpha = 0.08f))
            .border(0.8.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "§${paragraph.paragraphNumber}",
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = accent
            )
            Text(
                text = paragraph.title,
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp, lineHeight = 15.sp),
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        Icon(
            imageVector = Icons.Rounded.ArrowDropDown,
            contentDescription = "Выбрать параграф",
            tint = Color.White.copy(alpha = 0.7f),
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun CompareSectionHeader(icon: ImageVector, title: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.padding(top = 4.dp, start = 2.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = Color.White
        )
    }
}

@Composable
private fun CompareTwoColumnRow(
    leftItems: List<String>,
    rightItems: List<String>,
    emptyText: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        CompareColumnCard(
            items = leftItems,
            emptyText = emptyText,
            accent = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
        )
        CompareColumnCard(
            items = rightItems,
            emptyText = emptyText,
            accent = MaterialTheme.colorScheme.tertiary,
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
        )
    }
}

@Composable
private fun CompareColumnCard(
    items: List<String>,
    emptyText: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(Color.White.copy(alpha = 0.06f))
            .border(0.6.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(18.dp))
            .padding(11.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        if (items.isEmpty()) {
            Text(
                text = emptyText,
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.45f)
            )
        } else {
            items.forEach { text ->
                Row(verticalAlignment = Alignment.Top) {
                    Box(
                        modifier = Modifier
                            .padding(top = 6.dp)
                            .size(5.dp)
                            .clip(RoundedCornerShape(50))
                            .background(accent)
                    )
                    Spacer(modifier = Modifier.width(7.dp))
                    Text(
                        text = text,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = 12.5.sp,
                            lineHeight = 17.5.sp
                        ),
                        color = Color.White.copy(alpha = 0.90f)
                    )
                }
            }
        }
    }
}
