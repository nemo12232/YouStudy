package ru.shpargalka.grade8.ui.sheets

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.chrisbanes.haze.HazeState
import ru.shpargalka.grade8.data.chemistry.ChemicalElement
import ru.shpargalka.grade8.data.chemistry.ChemistryAnalysisEngine
import ru.shpargalka.grade8.data.chemistry.ChemistryMathEngine
import ru.shpargalka.grade8.data.chemistry.ChemistryReferenceData
import ru.shpargalka.grade8.data.chemistry.ElementCategory
import ru.shpargalka.grade8.data.chemistry.SolubilityCode
import ru.shpargalka.grade8.data.chemistry.SolubilitySelection
import ru.shpargalka.grade8.ui.components.LiquidGlassSheet
import ru.shpargalka.grade8.ui.theme.JetBrainsMonoFamily

private enum class ChemSheetTab(val label: String) {
    MENDELEEV("Менделеев"),
    SOLUBILITY("Растворимость"),
    REACTIONS("Реакции"),
    VALENCE("Валентности")
}

@Composable
fun ChemistryReferenceSheet(
    visible: Boolean,
    hazeState: HazeState,
    onDismiss: () -> Unit
) {
    var activeTab by remember { mutableStateOf(ChemSheetTab.MENDELEEV) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedElement by remember { mutableStateOf<ChemicalElement?>(null) }
    var selectedSolubility by remember { mutableStateOf<SolubilitySelection?>(null) }
    var mrFormulaInput by remember { mutableStateOf("H2SO4") }
    var reactionInput by remember { mutableStateOf("NaOH + H2SO4 -> Na2SO4 + H2O") }
    var valenceInput by remember { mutableStateOf("Al2(SO4)3") }

    LiquidGlassSheet(
        visible = visible,
        hazeState = hazeState,
        title = "Химический справочник",
        subtitle = "Менделеев, растворимость, реакции и валентности",
        maxHeightFraction = 0.88f,
        onDismiss = onDismiss
    ) {
        // Four horizontal glass pill tabs
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            ChemSheetTab.entries.forEach { tab ->
                val isSelected = tab == activeTab
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(
                            if (isSelected) MaterialTheme.colorScheme.primary
                            else Color.White.copy(alpha = 0.07f)
                        )
                        .border(
                            0.6.dp,
                            if (isSelected) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.14f),
                            RoundedCornerShape(50)
                        )
                        .clickable { activeTab = tab }
                        .padding(vertical = 8.dp, horizontal = 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                            fontSize = 12.5.sp
                        ),
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            Color.White.copy(alpha = 0.85f)
                        },
                        maxLines = 1
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        when (activeTab) {
            ChemSheetTab.MENDELEEV -> MendeleevTabContent(
                query = searchQuery,
                onQueryChange = { searchQuery = it },
                selectedElement = selectedElement,
                onSelectElement = { selectedElement = it }
            )

            ChemSheetTab.SOLUBILITY -> SolubilityTabContent(
                selected = selectedSolubility,
                onSelect = { selectedSolubility = it }
            )

            ChemSheetTab.REACTIONS -> ReactionsAndMrTabContent(
                mrFormulaInput = mrFormulaInput,
                onMrFormulaChange = { mrFormulaInput = it },
                reactionInput = reactionInput,
                onReactionChange = { reactionInput = it }
            )

            ChemSheetTab.VALENCE -> ValenceTabContent(
                formulaInput = valenceInput,
                onFormulaChange = { valenceInput = it }
            )
        }
    }
}

@Composable
private fun MendeleevTabContent(
    query: String,
    onQueryChange: (String) -> Unit,
    selectedElement: ChemicalElement?,
    onSelectElement: (ChemicalElement) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val trimmed = query.trim()

    val filtered = remember(trimmed) {
        if (trimmed.isEmpty()) {
            emptyList()
        } else {
            ChemistryReferenceData.elements.filter { el ->
                el.symbol.equals(trimmed, ignoreCase = true) ||
                    el.symbol.contains(trimmed, ignoreCase = true) ||
                    el.nameRu.contains(trimmed, ignoreCase = true) ||
                    el.number.toString() == trimmed
            }
        }
    }

    val elementByCell = remember {
        ChemistryReferenceData.elements.associateBy { it.row to it.col }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp)
            .padding(bottom = 14.dp)
    ) {
        // Glass quick search bar
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            modifier = Modifier.fillMaxWidth(),
            placeholder = {
                Text(
                    text = "Поиск: Fe, Хлор, 17…",
                    color = Color.White.copy(alpha = 0.48f),
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.65f),
                    modifier = Modifier.size(19.dp)
                )
            },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { onQueryChange("") }) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Очистить",
                            tint = Color.White.copy(alpha = 0.65f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(18.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = Color.White.copy(alpha = 0.08f),
                unfocusedContainerColor = Color.White.copy(alpha = 0.06f),
                focusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
                unfocusedBorderColor = Color.White.copy(alpha = 0.14f),
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White,
                cursorColor = MaterialTheme.colorScheme.primary
            )
        )

        Spacer(modifier = Modifier.height(10.dp))

        // Expandable frosted glass detail card for the selected element
        AnimatedVisibility(
            visible = selectedElement != null,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            selectedElement?.let { el ->
                ElementDetailGlassCard(
                    element = el,
                    modifier = Modifier.padding(bottom = 10.dp)
                )
            }
        }

        if (trimmed.isNotEmpty()) {
            // Quick search results grid
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (filtered.isEmpty()) {
                    Text(
                        text = "Элемент «$trimmed» не найден",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.6f),
                        modifier = Modifier.padding(vertical = 20.dp)
                    )
                } else {
                    filtered.forEach { el ->
                        val isSel = selectedElement?.number == el.number
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    if (isSel) MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
                                    else Color.White.copy(alpha = 0.06f)
                                )
                                .border(
                                    0.7.dp,
                                    if (isSel) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.12f),
                                    RoundedCornerShape(16.dp)
                                )
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelectElement(el)
                                }
                                .padding(horizontal = 14.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = el.symbol,
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = elementAccentColor(el.category),
                                modifier = Modifier.width(42.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${el.number}. ${el.nameRu}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White
                                )
                                Text(
                                    text = "Aᵣ = ${el.roundedMass} (${el.exactMass}) • ${el.period} пер., ${el.group}",
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontFamily = JetBrainsMonoFamily,
                                        fontSize = 12.sp
                                    ),
                                    color = Color.White.copy(alpha = 0.68f)
                                )
                            }
                        }
                    }
                }
            }
        } else {
            // Full interactive 2D scrollable Periodic Table grid
            Text(
                text = "Прокручивай таблицу в стороны и нажми на элемент",
                style = MaterialTheme.typography.labelMedium,
                color = Color.White.copy(alpha = 0.55f),
                modifier = Modifier.padding(bottom = 8.dp, start = 2.dp)
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .horizontalScroll(rememberScrollState())
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    // Column headers (groups 1..18)
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Spacer(modifier = Modifier.width(24.dp))
                        val groupLabels = listOf(
                            "IА", "IIА", "IIIБ", "IVБ", "VБ", "VIБ", "VIIБ",
                            "VIIIБ", "VIIIБ", "VIIIБ", "IБ", "IIБ",
                            "IIIА", "IVА", "VА", "VIА", "VIIА", "VIIIА"
                        )
                        groupLabels.forEach { label ->
                            Box(
                                modifier = Modifier.width(56.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontFamily = JetBrainsMonoFamily,
                                        fontSize = 10.5.sp
                                    ),
                                    color = Color.White.copy(alpha = 0.52f)
                                )
                            }
                        }
                    }

                    // Periods 1..7
                    for (period in 1..7) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier.width(24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "$period",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontFamily = JetBrainsMonoFamily,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = Color.White.copy(alpha = 0.52f)
                                )
                            }

                            for (col in 1..18) {
                                val el = elementByCell[period to col]
                                if (el != null) {
                                    PeriodicElementCell(
                                        element = el,
                                        isSelected = selectedElement?.number == el.number,
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onSelectElement(el)
                                        }
                                    )
                                } else {
                                    Spacer(modifier = Modifier.size(56.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PeriodicElementCell(
    element: ChemicalElement,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val accent = elementAccentColor(element.category)
    val bgColor = if (isSelected) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)
    } else {
        Color.White.copy(alpha = 0.06f)
    }
    val borderColor = if (isSelected) {
        MaterialTheme.colorScheme.primary
    } else {
        accent.copy(alpha = 0.30f)
    }

    Box(
        modifier = Modifier
            .size(56.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(bgColor)
            .border(if (isSelected) 1.2.dp else 0.6.dp, borderColor, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(4.dp)
    ) {
        Text(
            text = "${element.number}",
            style = MaterialTheme.typography.labelMedium.copy(
                fontFamily = JetBrainsMonoFamily,
                fontSize = 9.5.sp
            ),
            color = Color.White.copy(alpha = 0.65f),
            modifier = Modifier.align(Alignment.TopStart)
        )

        Text(
            text = element.symbol,
            style = MaterialTheme.typography.titleMedium.copy(
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp
            ),
            color = accent,
            modifier = Modifier.align(Alignment.Center)
        )

        Text(
            text = element.roundedMass,
            style = MaterialTheme.typography.labelMedium.copy(
                fontFamily = JetBrainsMonoFamily,
                fontSize = 9.sp
            ),
            color = Color.White.copy(alpha = 0.58f),
            maxLines = 1,
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
}

@Composable
private fun ElementDetailGlassCard(
    element: ChemicalElement,
    modifier: Modifier = Modifier
) {
    val accent = elementAccentColor(element.category)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Color.White.copy(alpha = 0.09f))
            .border(0.8.dp, Color.White.copy(alpha = 0.20f), RoundedCornerShape(20.dp))
            .padding(14.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(accent.copy(alpha = 0.18f))
                    .border(0.8.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = element.symbol,
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = accent
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${element.nameRu}  (Z = ${element.number})",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color.White
                )
                Text(
                    text = "${element.category.label} • Период ${element.period}, группа ${element.group}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.68f)
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            GlassStatPill(
                label = "Aᵣ (округл.)",
                value = element.roundedMass,
                modifier = Modifier.weight(1f)
            )
            GlassStatPill(
                label = "Aᵣ (точн.)",
                value = element.exactMass,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        GlassStatPill(
            label = "Степени окисления",
            value = element.oxidationStates,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun GlassStatPill(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White.copy(alpha = 0.06f))
            .padding(horizontal = 10.dp, vertical = 7.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = Color.White.copy(alpha = 0.60f)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge.copy(
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.SemiBold
            ),
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun SolubilityTabContent(
    selected: SolubilitySelection?,
    onSelect: (SolubilitySelection) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val cations = ChemistryReferenceData.cations
    val anions = ChemistryReferenceData.anions

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp)
            .padding(bottom = 14.dp)
    ) {
        // Legend pills
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            SolubilityLegendPill("Р", "раств.", Color(0xFF6DD4A6))
            SolubilityLegendPill("М", "малор.", Color(0xFFE8C170))
            SolubilityLegendPill("Н↓", "осадок", Color(0xFFE88686))
            SolubilityLegendPill("—", "гидрол.", Color(0xFF9A9AA6))
        }

        // 2D scrollable solubility matrix
        Box(
            modifier = Modifier
                .weight(1f, fill = false)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .horizontalScroll(rememberScrollState())
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                // Header row: Cation symbols
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Box(
                        modifier = Modifier
                            .width(62.dp)
                            .height(38.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color.White.copy(alpha = 0.08f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Ионы",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White.copy(alpha = 0.62f)
                        )
                    }

                    cations.forEach { cation ->
                        Box(
                            modifier = Modifier
                                .width(46.dp)
                                .height(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color.White.copy(alpha = 0.08f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = cation.symbol,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.5.sp
                                ),
                                color = Color.White,
                                maxLines = 1
                            )
                        }
                    }
                }

                // Anion rows
                anions.forEachIndexed { anionIdx, anion ->
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Box(
                            modifier = Modifier
                                .width(62.dp)
                                .height(42.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color.White.copy(alpha = 0.08f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = anion.symbol,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.5.sp
                                ),
                                color = Color.White,
                                maxLines = 1
                            )
                        }

                        cations.forEachIndexed { cationIdx, _ ->
                            val code = ChemistryReferenceData.solubilityAt(anionIdx, cationIdx)
                            val isSelected = selected?.anion == anion && selected.cation == cations[cationIdx]
                            val cellColor = solubilityCellColor(code)

                            Box(
                                modifier = Modifier
                                    .width(46.dp)
                                    .height(42.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        if (isSelected) cellColor.copy(alpha = 0.34f)
                                        else cellColor.copy(alpha = 0.11f)
                                    )
                                    .border(
                                        width = if (isSelected) 1.3.dp else 0.5.dp,
                                        color = if (isSelected) cellColor else cellColor.copy(alpha = 0.25f),
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onSelect(ChemistryReferenceData.selectionFor(anionIdx, cationIdx))
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (code == SolubilityCode.INSOLUBLE) "Н↓" else code.shortLabel,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontFamily = JetBrainsMonoFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp
                                    ),
                                    color = cellColor
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Bottom frosted callout card with formula & precipitate description
        val info = selected
        if (info != null) {
            val accent = solubilityCellColor(info.code)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color.White.copy(alpha = 0.09f))
                    .border(0.9.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = accent.copy(alpha = 0.20f)
                    ) {
                        Text(
                            text = info.formula,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = accent,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    Text(
                        text = info.code.fullLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.72f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = info.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.90f)
                )
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.White.copy(alpha = 0.05f))
                    .padding(vertical = 12.dp, horizontal = 14.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Нажми на любую ячейку, чтобы увидеть формулу и описание осадка",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.58f),
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun SolubilityLegendPill(code: String, label: String, color: Color) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(color.copy(alpha = 0.12f))
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = code,
            style = MaterialTheme.typography.labelMedium.copy(
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp
            ),
            color = color
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.sp),
            color = Color.White.copy(alpha = 0.75f)
        )
    }
}

private fun solubilityCellColor(code: SolubilityCode): Color = when (code) {
    SolubilityCode.SOLUBLE -> Color(0xFF6DD4A6)
    SolubilityCode.SLIGHTLY -> Color(0xFFE8C170)
    SolubilityCode.INSOLUBLE -> Color(0xFFE88686)
    SolubilityCode.DECOMPOSES -> Color(0xFF9A9AA6)
}

private fun elementAccentColor(category: ElementCategory): Color = when (category) {
    ElementCategory.NONMETAL -> Color(0xFF7FD1B9)
    ElementCategory.HALOGEN -> Color(0xFF8CC5FF)
    ElementCategory.NOBLE_GAS -> Color(0xFFC1A8F5)
    ElementCategory.ALKALI -> Color(0xFFF2A48E)
    ElementCategory.ALKALINE_EARTH -> Color(0xFFE8C882)
    ElementCategory.AMPHOTERIC -> Color(0xFFA7D98B)
    ElementCategory.TRANSITION -> Color(0xFFD6DAE6)
    ElementCategory.OTHER_METAL -> Color(0xFFB8C9DC)
    ElementCategory.LANTHANIDE_ACTINIDE -> Color(0xFFE5B3D9)
}

@Composable
private fun ReactionsAndMrTabContent(
    mrFormulaInput: String,
    onMrFormulaChange: (String) -> Unit,
    reactionInput: String,
    onReactionChange: (String) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current

    val mrResult = remember(mrFormulaInput) {
        if (mrFormulaInput.isBlank()) null else ChemistryMathEngine.calculateMolarMass(mrFormulaInput)
    }
    val eqResult = remember(reactionInput) {
        if (reactionInput.isBlank()) null else ChemistryAnalysisEngine.analyzeReaction(reactionInput)
    }

    val mrExamples = listOf("H2SO4", "Al2(SO4)3", "Ca(OH)2", "KMnO4", "CuSO4·5H2O")
    val eqExamples = listOf(
        "NaOH + H2SO4 -> Na2SO4 + H2O",
        "Cu + HCl -> CuCl2 + H2",
        "Fe + CuSO4 -> FeSO4 + Cu",
        "NaCl + KNO3 -> NaNO3 + KCl",
        "BaCl2 + Na2SO4 -> BaSO4 + NaCl",
        "AgNO3 + NaCl -> AgCl + NaNO3"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp)
            .padding(bottom = 18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // BLOCK 1: Калькулятор молярной массы (Mr) и массовых долей (ω)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(Color.White.copy(alpha = 0.06f))
                .border(0.7.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(22.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Молярная масса (Mᵣ) и доли (ω)",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = Color.White
            )

            OutlinedTextField(
                value = mrFormulaInput,
                onValueChange = onMrFormulaChange,
                modifier = Modifier.fillMaxWidth(),
                placeholder = {
                    Text(
                        text = "Например: H2SO4, Al2(SO4)3, Ca(OH)2",
                        color = Color.White.copy(alpha = 0.45f),
                        style = MaterialTheme.typography.bodyMedium
                    )
                },
                trailingIcon = {
                    if (mrFormulaInput.isNotEmpty()) {
                        IconButton(onClick = { onMrFormulaChange("") }) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Очистить",
                                tint = Color.White.copy(alpha = 0.6f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                textStyle = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = JetBrainsMonoFamily,
                    color = Color.White
                ),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = Color.White.copy(alpha = 0.09f),
                    unfocusedContainerColor = Color.White.copy(alpha = 0.07f),
                    focusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.75f),
                    unfocusedBorderColor = Color.White.copy(alpha = 0.14f),
                    cursorColor = MaterialTheme.colorScheme.primary
                )
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                mrExamples.forEach { sample ->
                    Surface(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onMrFormulaChange(sample)
                        },
                        shape = RoundedCornerShape(50),
                        color = Color.White.copy(alpha = 0.08f)
                    ) {
                        Text(
                            text = ChemistryMathEngine.toPrettyFormula(sample),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = JetBrainsMonoFamily
                            ),
                            color = Color.White.copy(alpha = 0.85f),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }

            mrResult?.onSuccess { res ->
                val mrStr = formatChemNumber(res.molarMass)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.White.copy(alpha = 0.07f))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Mᵣ(${res.normalizedFormula})",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontFamily = JetBrainsMonoFamily
                                ),
                                color = Color.White.copy(alpha = 0.72f)
                            )
                            Text(
                                text = "$mrStr г/моль",
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        IconButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                val summaryText = buildString {
                                    appendLine("Mᵣ(${res.normalizedFormula}) = $mrStr г/моль")
                                    res.breakdown.forEach { b ->
                                        appendLine(
                                            "ω(${b.symbol}) = ${formatChemNumber(b.massPercent)}% " +
                                                "(${b.atomCount} × ${formatChemNumber(b.atomicMass)})"
                                        )
                                    }
                                }.trim()
                                clipboard.setText(AnnotatedString(summaryText))
                                Toast.makeText(context, "Расчёт Mᵣ скопирован", Toast.LENGTH_SHORT).show()
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = "Копировать Mᵣ",
                                tint = Color.White.copy(alpha = 0.75f),
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }

                    res.breakdown.forEach { share ->
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${share.symbol} (${share.nameRu}) × ${share.atomCount}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.White.copy(alpha = 0.88f)
                                )
                                Text(
                                    text = "ω = ${formatChemNumber(share.massPercent)}%",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontFamily = JetBrainsMonoFamily,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            LinearProgressIndicator(
                                progress = { (share.massPercent / 100.0).toFloat().coerceIn(0f, 1f) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(50)),
                                color = MaterialTheme.colorScheme.primary,
                                trackColor = Color.White.copy(alpha = 0.10f),
                                strokeCap = StrokeCap.Round
                            )
                        }
                    }
                }
            }?.onFailure { err ->
                Text(
                    text = err.message ?: "Проверь формулу (регистр важен: Cu, Na, Cl)",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFFE89B9B)
                )
            }
        }

        // BLOCK 2: Уравнятор химических реакций (метод Гаусса)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(Color.White.copy(alpha = 0.06f))
                .border(0.7.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(22.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Уравнятор химических реакций",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = Color.White
            )

            OutlinedTextField(
                value = reactionInput,
                onValueChange = onReactionChange,
                modifier = Modifier.fillMaxWidth(),
                placeholder = {
                    Text(
                        text = "Fe + O2 -> Fe2O3",
                        color = Color.White.copy(alpha = 0.45f),
                        style = MaterialTheme.typography.bodyMedium
                    )
                },
                trailingIcon = {
                    if (reactionInput.isNotEmpty()) {
                        IconButton(onClick = { onReactionChange("") }) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Очистить",
                                tint = Color.White.copy(alpha = 0.6f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                textStyle = MaterialTheme.typography.bodyLarge.copy(
                    fontFamily = JetBrainsMonoFamily,
                    color = Color.White
                ),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = Color.White.copy(alpha = 0.09f),
                    unfocusedContainerColor = Color.White.copy(alpha = 0.07f),
                    focusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.75f),
                    unfocusedBorderColor = Color.White.copy(alpha = 0.14f),
                    cursorColor = MaterialTheme.colorScheme.primary
                )
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                eqExamples.forEach { sample ->
                    Surface(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onReactionChange(sample)
                        },
                        shape = RoundedCornerShape(50),
                        color = Color.White.copy(alpha = 0.08f)
                    ) {
                        Text(
                            text = sample,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 11.sp
                            ),
                            color = Color.White.copy(alpha = 0.85f),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }

            eqResult?.onSuccess { analysis ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color.White.copy(alpha = 0.08f))
                        .border(
                            0.8.dp,
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
                            RoundedCornerShape(18.dp)
                        )
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = analysis.balancedEquation,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold,
                                lineHeight = 23.sp
                            ),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        IconButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                clipboard.setText(AnnotatedString(analysis.balancedEquation))
                                Toast.makeText(context, "Уравнение скопировано", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = "Копировать уравнение",
                                tint = Color.White.copy(alpha = 0.82f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    // Reaction type + neutralization badge
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Text(
                                text = "${analysis.reactionType.title} (${analysis.reactionType.schema})",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }

                        if (analysis.isNeutralization) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.tertiaryContainer
                            ) {
                                Text(
                                    text = "Реакция нейтрализации",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }

                    Text(
                        text = analysis.reactionType.shortInfo,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.72f)
                    )

                    val feasibility = analysis.feasibility
                    if (feasibility != null) {
                        val accent = if (feasibility.goes) Color(0xFF4ADE80) else Color(0xFFFBBF24)
                        val bg = if (feasibility.goes) Color(0xFF22C55E).copy(alpha = 0.14f) else Color(0xFFF59E0B).copy(alpha = 0.14f)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(bg)
                                .border(0.8.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = if (feasibility.goes) Icons.Rounded.CheckCircle else Icons.Rounded.WarningAmber,
                                    contentDescription = null,
                                    tint = accent,
                                    modifier = Modifier.size(17.dp)
                                )
                                Text(
                                    text = feasibility.title,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = accent
                                )
                            }
                            Text(
                                text = feasibility.details,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.92f)
                            )
                        }
                    } else if (analysis.drivingForces.isNotEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color(0xFF22C55E).copy(alpha = 0.14f))
                                .border(0.7.dp, Color(0xFF4ADE80).copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Признак протекания реакции:",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color(0xFF4ADE80)
                            )
                            analysis.drivingForces.forEach { force ->
                                Text(
                                    text = "• $force",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.White.copy(alpha = 0.92f)
                                )
                            }
                        }
                    }
                }
            }?.onFailure { err ->
                Text(
                    text = err.message ?: "Не удалось уравнять реакцию",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFFE89B9B)
                )
            }
        }
    }
}

@Composable
private fun ValenceTabContent(
    formulaInput: String,
    onFormulaChange: (String) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val result = remember(formulaInput) {
        if (formulaInput.isBlank()) null else ChemistryAnalysisEngine.analyzeValence(formulaInput)
    }
    val examples = listOf("Fe2O3", "H2SO4", "Al2(SO4)3", "Ca(OH)2", "KMnO4", "NaHCO3")

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp)
            .padding(bottom = 18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        OutlinedTextField(
            value = formulaInput,
            onValueChange = onFormulaChange,
            modifier = Modifier.fillMaxWidth(),
            placeholder = {
                Text(
                    text = "Например: Fe2O3, H2SO4, Al2(SO4)3, KMnO4",
                    color = Color.White.copy(alpha = 0.45f),
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            trailingIcon = {
                if (formulaInput.isNotEmpty()) {
                    IconButton(onClick = { onFormulaChange("") }) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Очистить",
                            tint = Color.White.copy(alpha = 0.6f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            textStyle = MaterialTheme.typography.titleMedium.copy(
                fontFamily = JetBrainsMonoFamily,
                color = Color.White
            ),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = Color.White.copy(alpha = 0.09f),
                unfocusedContainerColor = Color.White.copy(alpha = 0.07f),
                focusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.75f),
                unfocusedBorderColor = Color.White.copy(alpha = 0.14f),
                cursorColor = MaterialTheme.colorScheme.primary
            )
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            examples.forEach { sample ->
                Surface(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onFormulaChange(sample)
                    },
                    shape = RoundedCornerShape(50),
                    color = Color.White.copy(alpha = 0.08f)
                ) {
                    Text(
                        text = ChemistryMathEngine.toPrettyFormula(sample),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = JetBrainsMonoFamily
                        ),
                        color = Color.White.copy(alpha = 0.85f),
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
                    )
                }
            }
        }

        result?.onSuccess { analysis ->
            // 1. Visual Formula with Roman Valences & Oxidation States above each element
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(Color.White.copy(alpha = 0.08f))
                    .border(0.9.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f), RoundedCornerShape(22.dp))
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = analysis.prettyFormula,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontFamily = JetBrainsMonoFamily
                    ),
                    color = Color.White.copy(alpha = 0.60f)
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally)
                ) {
                    analysis.elements.forEach { item ->
                        Column(
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .background(Color.White.copy(alpha = 0.07f))
                                .border(0.6.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(16.dp))
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = item.valenceRoman,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = MaterialTheme.colorScheme.tertiary
                            )
                            Text(
                                text = item.oxidationStateText,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "${item.symbol}${item.subscriptText}",
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = Color.White
                            )
                        }
                    }
                }
            }

            // 2. Step-by-step plain Russian explanation
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color.White.copy(alpha = 0.06f))
                    .border(0.6.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(20.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "Как посчитали:",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White
                )
                analysis.explanationSteps.forEachIndexed { idx, step ->
                    Text(
                        text = "${idx + 1}. $step",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                }
            }

            // 3. Паспорт вещества
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color.White.copy(alpha = 0.06f))
                    .border(0.6.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(20.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "Паспорт вещества",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White
                )
                GlassStatPill(
                    label = "Класс",
                    value = analysis.passport.compoundClass,
                    modifier = Modifier.fillMaxWidth()
                )
                GlassStatPill(
                    label = "Растворимость",
                    value = analysis.passport.solubilityInfo,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }?.onFailure { err ->
            Text(
                text = err.message ?: "Проверь формулу (регистр важен: Fe, Al, Cl)",
                style = MaterialTheme.typography.bodyMedium,
                color = Color(0xFFE89B9B)
            )
        }
    }
}

private fun formatChemNumber(value: Double): String {
    val rounded = "%.2f".format(value).trimEnd('0').trimEnd('.', ',').replace('.', ',')
    return if (rounded == "-0") "0" else rounded
}
