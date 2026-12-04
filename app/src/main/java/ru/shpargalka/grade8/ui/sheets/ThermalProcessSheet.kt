package ru.shpargalka.grade8.ui.sheets

import android.graphics.Paint
import android.graphics.Typeface
import android.widget.Toast
import androidx.compose.foundation.Canvas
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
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
import ru.shpargalka.grade8.data.calculator.ThermalProcessEngine
import ru.shpargalka.grade8.data.calculator.ThermalProcessResult
import ru.shpargalka.grade8.data.calculator.ThermalSubstance
import ru.shpargalka.grade8.ui.components.LiquidGlassSheet
import ru.shpargalka.grade8.ui.theme.JetBrainsMonoFamily
import kotlin.math.abs

@Composable
fun ThermalProcessSheet(
    visible: Boolean,
    hazeState: HazeState,
    preselectedSubstanceId: String? = null,
    onDismiss: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current

    var selectedSubstance by remember { mutableStateOf(ThermalProcessEngine.substances.first()) }
    var massInput by remember { mutableStateOf("1") }
    var massInGrams by remember { mutableStateOf(false) }
    var t1Input by remember { mutableStateOf("-10") }
    var t2Input by remember { mutableStateOf("120") }

    LaunchedEffect(visible, preselectedSubstanceId) {
        if (visible && !preselectedSubstanceId.isNullOrBlank()) {
            val match = ThermalProcessEngine.substances.firstOrNull { it.id == preselectedSubstanceId }
            if (match != null) {
                selectedSubstance = match
                when (match.id) {
                    "water" -> {
                        t1Input = "-10"
                        t2Input = "120"
                    }
                    "alcohol", "kerosene" -> {
                        t1Input = "20"
                        t2Input = "100"
                    }
                    "paraffin" -> {
                        t1Input = "20"
                        t2Input = "90"
                    }
                    else -> {
                        t1Input = "20"
                        t2Input = FormulaCalculatorEngine.formatNumber(match.tMelt + 100)
                    }
                }
            }
        }
    }

    val parsedMass = massInput.trim().replace(',', '.').toDoubleOrNull()
    val massKg = parsedMass?.let { if (massInGrams) it / 1000.0 else it }?.takeIf { it.isFinite() && it > 0.0 }
    val parsedT1 = t1Input.trim().replace(',', '.').toDoubleOrNull()?.takeIf { it.isFinite() && it in -273.15..100_000.0 }
    val parsedT2 = t2Input.trim().replace(',', '.').toDoubleOrNull()?.takeIf { it.isFinite() && it in -273.15..100_000.0 }

    val result = remember(selectedSubstance, massKg, parsedT1, parsedT2) {
        if (massKg != null && parsedT1 != null && parsedT2 != null) {
            runCatching { ThermalProcessEngine.calculate(selectedSubstance, massKg, parsedT1, parsedT2) }.getOrNull()
        } else null
    }

    LiquidGlassSheet(
        visible = visible,
        hazeState = hazeState,
        title = "Тепловые процессы",
        subtitle = "Этапы нагревания/охлаждения и график t(Q)",
        maxHeightFraction = 0.90f,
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
            // 1. Substance selector pills
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ThermalProcessEngine.substances.forEach { sub ->
                    val isSelected = sub.id == selectedSubstance.id
                    Surface(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            selectedSubstance = sub
                            if (sub.id == "water") {
                                t1Input = "-10"
                                t2Input = "120"
                            } else if (sub.id == "alcohol") {
                                t1Input = "20"
                                t2Input = "100"
                            } else {
                                t1Input = "20"
                                t2Input = "${FormulaCalculatorEngine.formatNumber(sub.tMelt + 100)}"
                            }
                        },
                        shape = RoundedCornerShape(50),
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            Color.White.copy(alpha = 0.07f)
                        }
                    ) {
                        Text(
                            text = sub.name,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                            ),
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                Color.White.copy(alpha = 0.85f)
                            },
                            modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp)
                        )
                    }
                }
            }

            // Built-in table constants pill for selected substance
            SubstanceConstantsStrip(selectedSubstance)

            // 2. Inputs: m (with г/кг toggle), t₁, t₂ + quick presets
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color.White.copy(alpha = 0.06f))
                    .border(0.7.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(20.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Mass row + г / кг toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = massInput,
                        onValueChange = { raw ->
                            massInput = raw.filter { it.isDigit() || it == '.' || it == ',' }
                        },
                        modifier = Modifier.weight(1f),
                        label = {
                            Text("Масса m", style = MaterialTheme.typography.labelMedium)
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        shape = RoundedCornerShape(14.dp),
                        textStyle = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = JetBrainsMonoFamily,
                            color = Color.White
                        ),
                        colors = glassFieldColors()
                    )

                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Color.White.copy(alpha = 0.06f))
                            .border(0.6.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(50))
                            .padding(3.dp)
                    ) {
                        listOf(false to "кг", true to "г").forEach { (grams, label) ->
                            val active = massInGrams == grams
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(
                                        if (active) MaterialTheme.colorScheme.primary else Color.Transparent
                                    )
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        massInGrams = grams
                                    }
                                    .padding(horizontal = 13.dp, vertical = 9.dp)
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontFamily = JetBrainsMonoFamily,
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (active) MaterialTheme.colorScheme.onPrimary else Color.White.copy(alpha = 0.8f)
                                )
                            }
                        }
                    }
                }

                // t1 and t2 side by side
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = t1Input,
                        onValueChange = { raw ->
                            t1Input = raw.filter { it.isDigit() || it == '.' || it == ',' || it == '-' }
                        },
                        modifier = Modifier.weight(1f),
                        label = {
                            Text("Нач. t₁ (°С)", style = MaterialTheme.typography.labelMedium)
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                        shape = RoundedCornerShape(14.dp),
                        textStyle = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = JetBrainsMonoFamily,
                            color = Color.White
                        ),
                        colors = glassFieldColors()
                    )

                    OutlinedTextField(
                        value = t2Input,
                        onValueChange = { raw ->
                            t2Input = raw.filter { it.isDigit() || it == '.' || it == ',' || it == '-' }
                        },
                        modifier = Modifier.weight(1f),
                        label = {
                            Text("Кон. t₂ (°С)", style = MaterialTheme.typography.labelMedium)
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                        shape = RoundedCornerShape(14.dp),
                        textStyle = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = JetBrainsMonoFamily,
                            color = Color.White
                        ),
                        colors = glassFieldColors()
                    )
                }

                // Quick scenario chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PresetChip("Лёд −10 → +120°") {
                        selectedSubstance = ThermalProcessEngine.substances.first()
                        massInput = "1"
                        massInGrams = false
                        t1Input = "-10"
                        t2Input = "120"
                    }
                    PresetChip("Пар +120 → −10°") {
                        selectedSubstance = ThermalProcessEngine.substances.first()
                        massInput = "1"
                        massInGrams = false
                        t1Input = "120"
                        t2Input = "-10"
                    }
                    PresetChip("Перевернуть t₁ ↔ t₂") {
                        val tmp = t1Input
                        t1Input = t2Input
                        t2Input = tmp
                    }
                }
            }

            if (result != null) {
                // 3. Glowing Temperature vs Heat/Time Canvas Graph
                ThermalProcessGraphCard(result = result)

                // 4. Step-by-step Q₁, Q₂, Q₃... and Total Q
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(Color.White.copy(alpha = 0.08f))
                        .border(0.9.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f), RoundedCornerShape(22.dp))
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = if (result.totalQJoules >= 0) {
                            "Этапы поглощения теплоты (${result.stages.size})"
                        } else {
                            "Этапы выделения теплоты (${result.stages.size})"
                        },
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )

                    result.stages.forEach { st ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color.White.copy(alpha = 0.06f))
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${st.index}) ${st.title}",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = Color.White,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "Q${toSub(st.index)}",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontFamily = JetBrainsMonoFamily,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = MaterialTheme.colorScheme.tertiary
                                )
                            }
                            Text(
                                text = st.formula,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 12.sp
                                ),
                                color = Color.White.copy(alpha = 0.65f)
                            )
                            Text(
                                text = "Q${toSub(st.index)} = ${st.calculation}",
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 12.5.sp
                                ),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    HorizontalDivider(
                        thickness = 0.6.dp,
                        color = Color.White.copy(alpha = 0.15f)
                    )

                    val sign = if (result.totalQJoules < 0) "−" else ""
                    val absTotal = abs(result.totalQJoules)
                    val jStr = FormulaCalculatorEngine.formatNumber(absTotal)
                    val kjStr = FormulaCalculatorEngine.formatNumber(absTotal / 1000.0)

                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = if (result.totalQJoules < 0) {
                                "Выделившаяся теплота (Q < 0):"
                            } else {
                                "Необходимая теплота (Q > 0):"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White.copy(alpha = 0.65f)
                        )
                        Text(
                            text = "Q(общ) = $sign$kjStr кДж ($sign$jStr Дж)",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = if (result.totalQJoules >= 0) Color(0xFF4ADE80) else Color(0xFF60A5FA)
                        )
                    }

                    Button(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            clipboard.setText(AnnotatedString(result.toCopyText()))
                            Toast.makeText(context, "Тепловой расчёт скопирован", Toast.LENGTH_SHORT).show()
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
                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Скопировать решение",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                        )
                    }
                }
            } else {
                Text(
                    text = "Введи корректную массу (> 0) и температуры t₁, t₂",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFFE89B9B)
                )
            }
        }
    }
}

@Composable
private fun SubstanceConstantsStrip(sub: ThermalSubstance) {
    fun fmt(v: Double) = FormulaCalculatorEngine.formatNumber(v)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        ConstBadge("c(тв) = ${fmt(sub.cSolid)}")
        ConstBadge("t(пл) = ${fmt(sub.tMelt)}°C")
        ConstBadge("λ = ${fmt(sub.lambda)}")
        ConstBadge("c(ж) = ${fmt(sub.cLiquid)}")
        ConstBadge("t(кип) = ${fmt(sub.tBoil)}°C")
        ConstBadge("L = ${fmt(sub.lVapor)}")
    }
}

@Composable
private fun ConstBadge(text: String) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Color.White.copy(alpha = 0.05f))
            .border(0.5.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(10.dp))
            .padding(horizontal = 9.dp, vertical = 5.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium.copy(
                fontFamily = JetBrainsMonoFamily,
                fontSize = 11.sp
            ),
            color = Color.White.copy(alpha = 0.72f)
        )
    }
}

@Composable
private fun PresetChip(label: String, onClick: () -> Unit) {
    val haptic = LocalHapticFeedback.current
    Surface(
        onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        },
        shape = RoundedCornerShape(50),
        color = Color.White.copy(alpha = 0.08f)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontFamily = JetBrainsMonoFamily,
                fontSize = 11.sp
            ),
            color = Color.White.copy(alpha = 0.88f),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        )
    }
}

@Composable
private fun ThermalProcessGraphCard(result: ThermalProcessResult) {
    val isHeating = result.totalQJoules >= 0
    val lineColor = if (isHeating) Color(0xFFFB923C) else Color(0xFF60A5FA)
    val glowColor = lineColor.copy(alpha = 0.28f)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(Color.White.copy(alpha = 0.06f))
            .border(0.8.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(22.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "График t(Q, время)",
                style = MaterialTheme.typography.titleMedium,
                color = Color.White
            )
            Text(
                text = if (isHeating) "Нагревание ↑" else "Охлаждение ↓",
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = lineColor
            )
        }

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(210.dp)
        ) {
            val padLeft = 42.dp.toPx()
            val padRight = 18.dp.toPx()
            val padTop = 26.dp.toPx()
            val padBottom = 30.dp.toPx()
            val chartW = (size.width - padLeft - padRight).coerceAtLeast(10f)
            val chartH = (size.height - padTop - padBottom).coerceAtLeast(10f)

            val points = result.points
            if (points.size < 2) return@Canvas

            val minT = minOf(result.t1, result.t2)
            val maxT = maxOf(result.t1, result.t2)
            val rawSpan = (maxT - minT).takeIf { it > 1e-6 } ?: 20.0
            val padT = rawSpan * 0.15
            val yMin = minT - padT
            val yMax = maxT + padT
            val ySpan = (yMax - yMin).coerceAtLeast(1.0)

            // Blend proportional stage Q with a minimum segment weight so every slope & plateau is clearly visible
            val stageAbsQs = result.stages.map { abs(it.qJoules) }
            val maxStageQ = stageAbsQs.maxOrNull()?.takeIf { it > 0.0 } ?: 1.0
            val weights = if (stageAbsQs.size == points.size - 1) {
                stageAbsQs.map { q -> 0.35 + 0.65 * (q / maxStageQ) }
            } else {
                List(points.size - 1) { 1.0 }
            }
            val totalWeight = weights.sum().coerceAtLeast(1.0)

            val coords = mutableListOf<Offset>()
            var accW = 0.0
            for (idx in points.indices) {
                val x = padLeft + ((accW / totalWeight).toFloat() * chartW)
                val yNorm = ((points[idx].temperature - yMin) / ySpan).toFloat()
                val y = padTop + chartH * (1f - yNorm)
                coords += Offset(x, y)
                if (idx < weights.size) accW += weights[idx]
            }

            // Draw axes
            val axisPaint = Color.White.copy(alpha = 0.25f)
            drawLine(
                color = axisPaint,
                start = Offset(padLeft, padTop * 0.5f),
                end = Offset(padLeft, padTop + chartH),
                strokeWidth = 1.2.dp.toPx()
            )
            drawLine(
                color = axisPaint,
                start = Offset(padLeft, padTop + chartH),
                end = Offset(size.width - padRight * 0.4f, padTop + chartH),
                strokeWidth = 1.2.dp.toPx()
            )

            // Dashed horizontal reference lines for melting and boiling temperatures if inside range
            val dashEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
            val textPaint = Paint().apply {
                color = android.graphics.Color.argb(170, 234, 234, 239)
                textSize = 10.sp.toPx()
                typeface = Typeface.MONOSPACE
                isAntiAlias = true
            }
            val pointTextPaint = Paint().apply {
                color = android.graphics.Color.WHITE
                textSize = 10.5.sp.toPx()
                typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                isAntiAlias = true
                textAlign = Paint.Align.CENTER
            }
            val stageTextPaint = Paint().apply {
                color = if (isHeating) android.graphics.Color.rgb(253, 186, 116) else android.graphics.Color.rgb(147, 197, 253)
                textSize = 10.sp.toPx()
                typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                isAntiAlias = true
                textAlign = Paint.Align.CENTER
            }

            listOf(
                result.substance.tMelt to "tпл",
                result.substance.tBoil to "tкип"
            ).forEach { (tempRef, _) ->
                if (tempRef in (minT - 1e-6)..(maxT + 1e-6)) {
                    val yNorm = ((tempRef - yMin) / ySpan).toFloat()
                    val y = padTop + chartH * (1f - yNorm)
                    drawLine(
                        color = Color.White.copy(alpha = 0.22f),
                        start = Offset(padLeft, y),
                        end = Offset(padLeft + chartW, y),
                        strokeWidth = 1.dp.toPx(),
                        pathEffect = dashEffect
                    )
                    val tStr = "${FormulaCalculatorEngine.formatNumber(tempRef)}°"
                    drawContext.canvas.nativeCanvas.drawText(tStr, 4.dp.toPx(), y + 3.5.dp.toPx(), textPaint)
                }
            }

            // Area gradient fill under curve
            val fillPath = Path().apply {
                moveTo(coords.first().x, padTop + chartH)
                coords.forEach { lineTo(it.x, it.y) }
                lineTo(coords.last().x, padTop + chartH)
                close()
            }
            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(lineColor.copy(alpha = 0.24f), Color.Transparent),
                    startY = padTop,
                    endY = padTop + chartH
                )
            )

            // Main polyline path
            val linePath = Path().apply {
                moveTo(coords.first().x, coords.first().y)
                coords.drop(1).forEach { lineTo(it.x, it.y) }
            }

            // Soft outer glow stroke
            drawPath(
                path = linePath,
                color = glowColor,
                style = Stroke(width = 10.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )

            // Crisp bright inner stroke
            drawPath(
                path = linePath,
                color = lineColor,
                style = Stroke(width = 2.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )

            // Stage Q1, Q2... labels along segments
            for (i in result.stages.indices) {
                if (i + 1 < coords.size) {
                    val c1 = coords[i]
                    val c2 = coords[i + 1]
                    val mx = (c1.x + c2.x) / 2f
                    val my = (c1.y + c2.y) / 2f
                    val isPlateau = abs(c1.y - c2.y) < 1.5f
                    val labelY = if (isPlateau) my - 8.dp.toPx() else my + 14.dp.toPx()
                    drawContext.canvas.nativeCanvas.drawText(
                        "Q${toSub(result.stages[i].index)}",
                        mx,
                        labelY.coerceIn(12.dp.toPx(), padTop + chartH - 4.dp.toPx()),
                        stageTextPaint
                    )
                }
            }

            // Glowing nodes & temperature labels
            coords.forEachIndexed { idx, pt ->
                drawCircle(color = glowColor, radius = 8.dp.toPx(), center = pt)
                drawCircle(color = lineColor, radius = 4.2.dp.toPx(), center = pt)
                drawCircle(color = Color.White, radius = 1.8.dp.toPx(), center = pt)

                val isFirstOrLast = idx == 0 || idx == coords.lastIndex
                val temp = points[idx].temperature
                val showPointLabel = isFirstOrLast || (abs(temp - result.substance.tMelt) > 0.1 && abs(temp - result.substance.tBoil) > 0.1)
                if (showPointLabel) {
                    val labelY = if (pt.y > padTop + chartH * 0.5f) {
                        pt.y - 10.dp.toPx()
                    } else {
                        pt.y + 16.dp.toPx()
                    }
                    val clampedX = pt.x.coerceIn(padLeft + 10.dp.toPx(), size.width - padRight)
                    drawContext.canvas.nativeCanvas.drawText(
                        points[idx].label,
                        clampedX,
                        labelY.coerceIn(12.dp.toPx(), padTop + chartH - 4.dp.toPx()),
                        pointTextPaint
                    )
                }
            }

            // Axis labels t (°C) & Q
            drawContext.canvas.nativeCanvas.drawText("t,°C", 4.dp.toPx(), 13.dp.toPx(), textPaint)
            drawContext.canvas.nativeCanvas.drawText("Q, время →", size.width - 66.dp.toPx(), size.height - 6.dp.toPx(), textPaint)
        }
    }
}

@Composable
private fun glassFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = Color.White.copy(alpha = 0.09f),
    unfocusedContainerColor = Color.White.copy(alpha = 0.07f),
    focusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.75f),
    unfocusedBorderColor = Color.White.copy(alpha = 0.14f),
    focusedLabelColor = MaterialTheme.colorScheme.primary,
    unfocusedLabelColor = Color.White.copy(alpha = 0.62f),
    cursorColor = MaterialTheme.colorScheme.primary
)

private fun toSub(n: Int): String = n.toString().map {
    when (it) {
        '0' -> '₀'
        '1' -> '₁'
        '2' -> '₂'
        '3' -> '₃'
        '4' -> '₄'
        '5' -> '₅'
        '6' -> '₆'
        '7' -> '₇'
        '8' -> '₈'
        '9' -> '₉'
        else -> it
    }
}.joinToString("")
