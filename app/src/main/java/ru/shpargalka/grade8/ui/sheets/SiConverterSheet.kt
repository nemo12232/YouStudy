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
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.chrisbanes.haze.HazeState
import ru.shpargalka.grade8.data.calculator.FormulaCalculatorEngine
import ru.shpargalka.grade8.ui.components.LiquidGlassSheet
import ru.shpargalka.grade8.ui.theme.JetBrainsMonoFamily

private data class SiUnitSpec(
    val label: String,
    val isSiBase: Boolean = false,
    val toBase: (Double) -> Double,
    val fromBase: (Double) -> Double
)

private data class SiCategory(
    val id: String,
    val title: String,
    val ruleHint: String,
    val defaultInput: String,
    val defaultFromIndex: Int,
    val units: List<SiUnitSpec>
)

private fun linearUnit(label: String, factorToBase: Double, isSiBase: Boolean = false) = SiUnitSpec(
    label = label,
    isSiBase = isSiBase,
    toBase = { it * factorToBase },
    fromBase = { it / factorToBase }
)

private val siCategories: List<SiCategory> = listOf(
    SiCategory(
        id = "speed",
        title = "Скорость",
        ruleHint = "км/ч → м/с: раздели на 3,6  •  м/с → км/ч: умножь на 3,6",
        defaultInput = "36",
        defaultFromIndex = 1,
        units = listOf(
            linearUnit("м/с", 1.0, isSiBase = true),
            linearUnit("км/ч", 1.0 / 3.6),
            linearUnit("см/с", 0.01),
            linearUnit("км/с", 1000.0)
        )
    ),
    SiCategory(
        id = "density",
        title = "Плотность",
        ruleHint = "1 г/см³ = 1000 кг/м³  •  ρ(воды) = 1000 кг/м³ = 1 г/см³",
        defaultInput = "1",
        defaultFromIndex = 1,
        units = listOf(
            linearUnit("кг/м³", 1.0, isSiBase = true),
            linearUnit("г/см³", 1000.0),
            linearUnit("г/л", 1.0)
        )
    ),
    SiCategory(
        id = "area",
        title = "Площадь",
        ruleHint = "1 см² = 10⁻⁴ м²  •  1 мм² = 10⁻⁶ м²  •  1 дм² = 0,01 м²",
        defaultInput = "50",
        defaultFromIndex = 1,
        units = listOf(
            linearUnit("м²", 1.0, isSiBase = true),
            linearUnit("см²", 1e-4),
            linearUnit("мм²", 1e-6),
            linearUnit("дм²", 1e-2)
        )
    ),
    SiCategory(
        id = "volume",
        title = "Объём",
        ruleHint = "1 л = 1 дм³ = 0,001 м³  •  1 см³ = 1 мл = 10⁻⁶ м³",
        defaultInput = "2",
        defaultFromIndex = 1,
        units = listOf(
            linearUnit("м³", 1.0, isSiBase = true),
            linearUnit("л (дм³)", 1e-3),
            linearUnit("мл (см³)", 1e-6),
            linearUnit("мм³", 1e-9)
        )
    ),
    SiCategory(
        id = "energy",
        title = "Энергия",
        ruleHint = "1 кВт·ч = 3,6·10⁶ Дж  •  1 кДж = 1000 Дж  •  1 кал ≈ 4,19 Дж",
        defaultInput = "1",
        defaultFromIndex = 3,
        units = listOf(
            linearUnit("Дж", 1.0, isSiBase = true),
            linearUnit("кДж", 1e3),
            linearUnit("МДж", 1e6),
            linearUnit("кВт·ч", 3.6e6),
            linearUnit("кал", 4.1868),
            linearUnit("ккал", 4186.8)
        )
    ),
    SiCategory(
        id = "temp",
        title = "Температура",
        ruleHint = "T (К) = t (°С) + 273,15  •  0 °С = 273,15 К",
        defaultInput = "20",
        defaultFromIndex = 1,
        units = listOf(
            SiUnitSpec("К", isSiBase = true, toBase = { it }, fromBase = { it }),
            SiUnitSpec("°С", toBase = { it + 273.15 }, fromBase = { it - 273.15 }),
            SiUnitSpec("°F", toBase = { (it - 32.0) * 5.0 / 9.0 + 273.15 }, fromBase = { (it - 273.15) * 9.0 / 5.0 + 32.0 })
        )
    ),
    SiCategory(
        id = "mass",
        title = "Масса",
        ruleHint = "1 кг = 1000 г  •  1 т = 1000 кг  •  1 г = 0,001 кг",
        defaultInput = "250",
        defaultFromIndex = 1,
        units = listOf(
            linearUnit("кг", 1.0, isSiBase = true),
            linearUnit("г", 1e-3),
            linearUnit("мг", 1e-6),
            linearUnit("т", 1e3)
        )
    ),
    SiCategory(
        id = "length",
        title = "Длина",
        ruleHint = "1 км = 1000 м  •  1 см = 0,01 м  •  1 мм = 0,001 м",
        defaultInput = "25",
        defaultFromIndex = 2,
        units = listOf(
            linearUnit("м", 1.0, isSiBase = true),
            linearUnit("км", 1000.0),
            linearUnit("см", 0.01),
            linearUnit("мм", 0.001),
            linearUnit("дм", 0.1)
        )
    )
)

@Composable
fun SiConverterSheet(
    visible: Boolean,
    hazeState: HazeState,
    onDismiss: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current

    var activeCategory by remember { mutableStateOf(siCategories.first()) }
    var fromUnitIndex by remember { mutableStateOf(activeCategory.defaultFromIndex) }
    var inputText by remember { mutableStateOf(activeCategory.defaultInput) }

    val fromUnit = activeCategory.units.getOrElse(fromUnitIndex) { activeCategory.units.first() }
    val parsedValue = inputText.trim().replace(',', '.').toDoubleOrNull()
    val baseValue = parsedValue?.let { fromUnit.toBase(it) }

    LiquidGlassSheet(
        visible = visible,
        hazeState = hazeState,
        title = "Конвертер единиц СИ",
        subtitle = "Мгновенный перевод величин для задач по физике",
        maxHeightFraction = 0.86f,
        onDismiss = onDismiss
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Horizontal category pill strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                siCategories.forEach { cat ->
                    val isSelected = cat.id == activeCategory.id
                    Surface(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            activeCategory = cat
                            fromUnitIndex = cat.defaultFromIndex
                            inputText = cat.defaultInput
                        },
                        shape = RoundedCornerShape(50),
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            Color.White.copy(alpha = 0.07f)
                        }
                    ) {
                        Text(
                            text = cat.title,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                            ),
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                Color.White.copy(alpha = 0.85f)
                            },
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }
                }
            }

            // Input glass card
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color.White.copy(alpha = 0.06f))
                    .border(0.7.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(20.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Из какой единицы перевести:",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.62f)
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    activeCategory.units.forEachIndexed { idx, unit ->
                        val chosen = idx == fromUnitIndex
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(
                                    if (chosen) MaterialTheme.colorScheme.secondaryContainer
                                    else Color.White.copy(alpha = 0.06f)
                                )
                                .border(
                                    width = if (chosen) 1.dp else 0.6.dp,
                                    color = if (chosen) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.14f),
                                    shape = RoundedCornerShape(50)
                                )
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    fromUnitIndex = idx
                                }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = unit.label,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = if (chosen) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (chosen) {
                                    MaterialTheme.colorScheme.onSecondaryContainer
                                } else {
                                    Color.White.copy(alpha = 0.82f)
                                }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = inputText,
                    onValueChange = { raw ->
                        inputText = raw.filter { it.isDigit() || it == '.' || it == ',' || it == '-' }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = {
                        Text(
                            text = "Введите число…",
                            color = Color.White.copy(alpha = 0.45f)
                        )
                    },
                    suffix = {
                        Text(
                            text = fromUnit.label,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontFamily = JetBrainsMonoFamily
                            ),
                            color = Color.White.copy(alpha = 0.68f)
                        )
                    },
                    trailingIcon = {
                        if (inputText.isNotEmpty()) {
                            IconButton(onClick = { inputText = "" }) {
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
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(16.dp),
                    textStyle = MaterialTheme.typography.titleLarge.copy(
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

            // Live converted results (SI unit highlighted first)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                activeCategory.units.forEachIndexed { idx, targetUnit ->
                    if (idx == fromUnitIndex) return@forEachIndexed
                    val converted = baseValue?.let { targetUnit.fromBase(it) }
                    val valueStr = converted?.let { FormulaCalculatorEngine.formatNumber(it) } ?: "—"
                    val fullPair = "$valueStr ${targetUnit.label}"

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(
                                if (targetUnit.isSiBase) {
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                                } else {
                                    Color.White.copy(alpha = 0.06f)
                                }
                            )
                            .border(
                                width = if (targetUnit.isSiBase) 1.dp else 0.6.dp,
                                color = if (targetUnit.isSiBase) {
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
                                } else {
                                    Color.White.copy(alpha = 0.12f)
                                },
                                shape = RoundedCornerShape(18.dp)
                            )
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = targetUnit.label,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontFamily = JetBrainsMonoFamily
                                    ),
                                    color = Color.White.copy(alpha = 0.72f)
                                )
                                if (targetUnit.isSiBase) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = MaterialTheme.colorScheme.primary
                                    ) {
                                        Text(
                                            text = "СИ",
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 10.5.sp
                                            ),
                                            color = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = fullPair,
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = if (targetUnit.isSiBase) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    Color.White
                                }
                            )
                        }

                        if (converted != null) {
                            IconButton(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    val copyStr = "${inputText.trim()} ${fromUnit.label} = $fullPair"
                                    clipboard.setText(AnnotatedString(copyStr))
                                    Toast.makeText(context, "Скопировано: $copyStr", Toast.LENGTH_SHORT).show()
                                },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ContentCopy,
                                    contentDescription = "Копировать перевод",
                                    tint = Color.White.copy(alpha = 0.78f),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            // School rule hint pill
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.White.copy(alpha = 0.05f))
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Text(
                    text = activeCategory.ruleHint,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 11.5.sp
                    ),
                    color = Color.White.copy(alpha = 0.66f)
                )
            }
        }
    }
}
