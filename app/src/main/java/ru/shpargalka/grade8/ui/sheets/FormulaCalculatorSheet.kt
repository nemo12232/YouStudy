package ru.shpargalka.grade8.ui.sheets

import android.widget.Toast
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.chrisbanes.haze.HazeState
import ru.shpargalka.grade8.data.calculator.FormulaCalculatorEngine
import ru.shpargalka.grade8.data.calculator.FormulaTemplate
import ru.shpargalka.grade8.data.calculator.UnitOption
import ru.shpargalka.grade8.ui.components.LiquidGlassSheet
import ru.shpargalka.grade8.ui.theme.JetBrainsMonoFamily

data class CalculatorRequest(
    val sourceFormula: String,
    val subject: String,
    val paragraphNumber: Int
)

@Composable
fun FormulaCalculatorSheet(
    request: CalculatorRequest?,
    hazeState: HazeState,
    onDismiss: () -> Unit
) {
    val visible = request != null
    val haptic = LocalHapticFeedback.current
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current

    var activeTemplate by remember { mutableStateOf(FormulaCalculatorEngine.templates.first()) }
    var targetKey by remember { mutableStateOf(activeTemplate.variables.first().key) }
    val rawInputs = remember { mutableStateMapOf<String, String>() }
    val selectedUnits = remember { mutableStateMapOf<String, UnitOption>() }

    fun applyTemplate(template: FormulaTemplate) {
        activeTemplate = template
        targetKey = template.variables.first().key
        rawInputs.clear()
        selectedUnits.clear()
        template.variables.forEach { v ->
            rawInputs[v.key] = v.defaultValue
            selectedUnits[v.key] = v.units.first()
        }
    }

    LaunchedEffect(request) {
        if (request != null) {
            val resolved = FormulaCalculatorEngine.resolveForCard(
                formulaText = request.sourceFormula,
                subject = request.subject,
                paragraphNumber = request.paragraphNumber
            )
            applyTemplate(resolved)
        }
    }

    val subjectTemplates = remember(request?.subject) {
        val subj = request?.subject
        if (subj != null) {
            FormulaCalculatorEngine.templates.filter { it.subject.equals(subj, ignoreCase = true) }
                .ifEmpty { FormulaCalculatorEngine.templates }
        } else {
            FormulaCalculatorEngine.templates
        }
    }

    val result = FormulaCalculatorEngine.calculate(
        template = activeTemplate,
        targetKey = targetKey,
        rawInputs = rawInputs.toMap(),
        selectedUnits = selectedUnits.toMap()
    )

    LiquidGlassSheet(
        visible = visible,
        hazeState = hazeState,
        title = "Калькулятор формул",
        subtitle = activeTemplate.title,
        maxHeightFraction = 0.86f,
        onDismiss = onDismiss
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Compact horizontal formula selector pills
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                subjectTemplates.forEach { tpl ->
                    val selected = tpl.id == activeTemplate.id
                    Surface(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            applyTemplate(tpl)
                        },
                        shape = RoundedCornerShape(50),
                        color = if (selected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            Color.White.copy(alpha = 0.07f)
                        }
                    ) {
                        Text(
                            text = tpl.displayFormula,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = if (selected) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                Color.White.copy(alpha = 0.82f)
                            },
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
                }
            }

            // Target variable selector ("Найти:")
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Что найти:",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.62f)
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    activeTemplate.variables.forEach { v ->
                        val isTarget = v.key == targetKey
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    if (isTarget) MaterialTheme.colorScheme.secondaryContainer
                                    else Color.White.copy(alpha = 0.06f)
                                )
                                .border(
                                    width = if (isTarget) 1.dp else 0.6.dp,
                                    color = if (isTarget) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.14f),
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    targetKey = v.key
                                }
                                .padding(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = v.symbol,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = if (isTarget) {
                                    MaterialTheme.colorScheme.onSecondaryContainer
                                } else {
                                    Color.White.copy(alpha = 0.85f)
                                }
                            )
                        }
                    }
                }
            }

            // Glass input fields with inline SI unit switcher pills
            activeTemplate.variables
                .filter { it.key != targetKey }
                .forEach { v ->
                    val currentText = rawInputs[v.key].orEmpty()
                    val currentUnit = selectedUnits[v.key] ?: v.units.first()

                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${v.symbol} — ${v.name}",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White.copy(alpha = 0.85f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )

                            if (v.units.size > 1) {
                                Spacer(modifier = Modifier.width(8.dp))
                                // Translucent glass unit switcher (e.g. г / кг, мин / с, см² / м²)
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(Color.White.copy(alpha = 0.06f))
                                        .border(0.6.dp, Color.White.copy(alpha = 0.15f), RoundedCornerShape(50))
                                        .padding(2.dp),
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    v.units.forEach { option ->
                                        val isChosen = option.label == currentUnit.label
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(50))
                                                .background(
                                                    if (isChosen) MaterialTheme.colorScheme.primary
                                                    else Color.Transparent
                                                )
                                                .clickable {
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    selectedUnits[v.key] = option
                                                }
                                                .padding(horizontal = 9.dp, vertical = 4.dp)
                                        ) {
                                            Text(
                                                text = option.label,
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontFamily = JetBrainsMonoFamily,
                                                    fontWeight = if (isChosen) FontWeight.Bold else FontWeight.Medium,
                                                    fontSize = 11.sp
                                                ),
                                                color = if (isChosen) {
                                                    MaterialTheme.colorScheme.onPrimary
                                                } else {
                                                    Color.White.copy(alpha = 0.75f)
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        OutlinedTextField(
                            value = currentText,
                            onValueChange = { input ->
                                val filtered = input.filter { it.isDigit() || it == '.' || it == ',' || it == '-' || it == 'e' || it == 'E' }
                                rawInputs[v.key] = filtered
                            },
                            modifier = Modifier.fillMaxWidth(),
                            placeholder = {
                                Text(
                                    text = "Введите значение (${currentUnit.label})",
                                    color = Color.White.copy(alpha = 0.42f),
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            },
                            suffix = {
                                Text(
                                    text = currentUnit.label,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontFamily = JetBrainsMonoFamily
                                    ),
                                    color = Color.White.copy(alpha = 0.65f)
                                )
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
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
                    }
                }

            // Output unit selector if target variable has multiple units
            val targetVar = activeTemplate.variables.first { it.key == targetKey }
            if (targetVar.units.size > 1) {
                val targetUnit = selectedUnits[targetKey] ?: targetVar.units.first()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Единица ответа (${targetVar.symbol}):",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.65f)
                    )
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Color.White.copy(alpha = 0.06f))
                            .border(0.6.dp, Color.White.copy(alpha = 0.15f), RoundedCornerShape(50))
                            .padding(2.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        targetVar.units.forEach { option ->
                            val isChosen = option.label == targetUnit.label
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(
                                        if (isChosen) MaterialTheme.colorScheme.primary
                                        else Color.Transparent
                                    )
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        selectedUnits[targetKey] = option
                                    }
                                    .padding(horizontal = 9.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = option.label,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontFamily = JetBrainsMonoFamily,
                                        fontWeight = if (isChosen) FontWeight.Bold else FontWeight.Medium,
                                        fontSize = 11.sp
                                    ),
                                    color = if (isChosen) {
                                        MaterialTheme.colorScheme.onPrimary
                                    } else {
                                        Color.White.copy(alpha = 0.75f)
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // Glass Answer Card with JetBrains Mono & "Скопировать решение" button
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(Color.White.copy(alpha = 0.09f))
                    .border(
                        width = 0.9.dp,
                        color = if (result != null) {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.50f)
                        } else {
                            Color.White.copy(alpha = 0.14f)
                        },
                        shape = RoundedCornerShape(22.dp)
                    )
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (result != null) {
                    result.steps.forEach { step ->
                        Text(
                            text = step,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 12.sp
                            ),
                            color = Color.White.copy(alpha = 0.68f)
                        )
                    }

                    Text(
                        text = result.answerLine,
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 22.sp
                        ),
                        color = MaterialTheme.colorScheme.primary
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Button(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            clipboard.setText(AnnotatedString(result.fullCopyText))
                            Toast.makeText(context, "Решение скопировано", Toast.LENGTH_SHORT).show()
                        },
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Скопировать решение",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.SemiBold
                            )
                        )
                    }
                } else {
                    val allFilledWithNumbers = activeTemplate.variables
                        .filter { it.key != targetKey }
                        .all { v ->
                            val t = rawInputs[v.key]?.trim()?.replace(',', '.')
                            t != null && t.toDoubleOrNull()?.isFinite() == true
                        }
                    Text(
                        text = if (allFilledWithNumbers) {
                            "Невозможно вычислить: деление на 0 или недопустимое значение (например, отрицательный корень)"
                        } else {
                            "Заполни известные поля сверху — ответ и перевод в СИ появятся мгновенно"
                        },
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 12.5.sp
                        ),
                        color = if (allFilledWithNumbers) Color(0xFFE89B9B) else Color.White.copy(alpha = 0.56f)
                    )
                }
            }
        }
    }
}
