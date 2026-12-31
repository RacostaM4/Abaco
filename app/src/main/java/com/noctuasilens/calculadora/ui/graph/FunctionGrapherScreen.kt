package com.noctuasilens.calculadora.ui.graph

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.noctuasilens.calculadora.domain.FunctionExpressionEvaluator
import com.noctuasilens.calculadora.ui.i18n.ctr
import com.noctuasilens.core.design.NoctuaThemeTokens
import com.noctuasilens.core.design.designsystem.NoctuaMonoFontFamily
import com.noctuasilens.core.design.designsystem.NoctuaPanel
import com.noctuasilens.core.design.designsystem.rememberNoctuaHaptics
import java.util.Locale
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.pow

@Composable
fun FunctionGrapherScreen(
    modifier: Modifier = Modifier
) {
    val colors = NoctuaThemeTokens.colors
    val shapes = NoctuaThemeTokens.shapes
    val haptics = rememberNoctuaHaptics()

    var exprText by remember { mutableStateOf("sin(x)") }
    var centerX by remember { mutableDoubleStateOf(0.0) }
    var centerY by remember { mutableDoubleStateOf(0.0) }
    var spanX by remember { mutableDoubleStateOf(12.0) }
    var cursorX by remember { mutableStateOf<Double?>(null) }

    val compiled = remember(exprText) { FunctionExpressionEvaluator.compile(exprText) }
    val cursorY = remember(compiled, cursorX) {
        val x = cursorX ?: return@remember null
        compiled?.evaluateAt(x)
    }

    val presets = remember {
        listOf("sin(x)", "cos(x)", "x^2 - 2", "sqrt(x)", "abs(x)", "1/x", "ln(x)")
    }

    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        OutlinedTextField(
            value = exprText,
            onValueChange = { exprText = it.take(FunctionExpressionEvaluator.MAX_EXPRESSION_LENGTH) },
            label = { Text(ctr("Función f(x)", "Function f(x)")) },
            singleLine = true,
            isError = exprText.isNotBlank() && compiled == null,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = colors.primary,
                unfocusedBorderColor = colors.border,
                errorBorderColor = colors.warning,
                focusedTextColor = colors.textPrimary,
                unfocusedTextColor = colors.textPrimary,
                focusedLabelColor = colors.primary,
                unfocusedLabelColor = colors.textSecondary
            ),
            modifier = Modifier.fillMaxWidth()
        )

        // Presets row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            presets.forEach { preset ->
                val active = exprText.trim() == preset
                Surface(
                    modifier = Modifier
                        .clip(shapes.indicator)
                        .clickable {
                            haptics.subtlePress()
                            exprText = preset
                            cursorX = null
                        },
                    shape = shapes.indicator,
                    color = if (active) colors.primary.copy(alpha = 0.16f) else colors.surface,
                    border = BorderStroke(1.dp, if (active) colors.primary else colors.border)
                ) {
                    Text(
                        text = preset,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = NoctuaMonoFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = if (active) colors.primary else colors.textSecondary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }

        // Interactive Graph Canvas
        NoctuaPanel(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            val gridColor = colors.textSecondary.copy(alpha = 0.18f)
            val axisColor = colors.textSecondary.copy(alpha = 0.65f)
            val curveColor = colors.primary
            val cursorColor = colors.warning

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(6.dp)
                    .clip(shapes.control)
                    .background(colors.background.copy(alpha = 0.55f))
                    .pointerInput(Unit) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            val w = size.width.toDouble().coerceAtLeast(1.0)
                            val h = size.height.toDouble().coerceAtLeast(1.0)
                            val newSpanX = (spanX / zoom.toDouble()).coerceIn(0.5, 200.0)
                            val spanY = newSpanX * (h / w)
                            centerX -= (pan.x / w) * newSpanX
                            centerY += (pan.y / h) * spanY
                            spanX = newSpanX
                        }
                    }
                    .pointerInput(spanX, centerX) {
                        detectTapGestures { tapOffset ->
                            val w = size.width.toDouble().coerceAtLeast(1.0)
                            val xMin = centerX - spanX / 2.0
                            val tappedX = xMin + (tapOffset.x / w) * spanX
                            cursorX = tappedX
                            haptics.subtlePress()
                        }
                    }
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    if (w <= 1f || h <= 1f) return@Canvas

                    val aspect = h.toDouble() / w.toDouble()
                    val spanY = spanX * aspect
                    val xMin = centerX - spanX / 2.0
                    val xMax = centerX + spanX / 2.0
                    val yMin = centerY - spanY / 2.0
                    val yMax = centerY + spanY / 2.0

                    fun toScreenX(x: Double): Float = (((x - xMin) / (xMax - xMin)) * w).toFloat()
                    fun toScreenY(y: Double): Float = (((yMax - y) / (yMax - yMin)) * h).toFloat()

                    val gridStep = niceGridStep(spanX / 6.0)
                    // Vertical grid lines
                    val startX = floor(xMin / gridStep) * gridStep
                    val endX = ceil(xMax / gridStep) * gridStep
                    var gx = startX
                    while (gx <= endX) {
                        val sx = toScreenX(gx)
                        drawLine(
                            color = gridColor,
                            start = Offset(sx, 0f),
                            end = Offset(sx, h),
                            strokeWidth = 1f
                        )
                        gx += gridStep
                    }
                    // Horizontal grid lines
                    val startY = floor(yMin / gridStep) * gridStep
                    val endY = ceil(yMax / gridStep) * gridStep
                    var gy = startY
                    while (gy <= endY) {
                        val sy = toScreenY(gy)
                        drawLine(
                            color = gridColor,
                            start = Offset(0f, sy),
                            end = Offset(w, sy),
                            strokeWidth = 1f
                        )
                        gy += gridStep
                    }

                    // Axes
                    if (0.0 in xMin..xMax) {
                        val ax = toScreenX(0.0)
                        drawLine(axisColor, Offset(ax, 0f), Offset(ax, h), strokeWidth = 2.5f)
                    }
                    if (0.0 in yMin..yMax) {
                        val ay = toScreenY(0.0)
                        drawLine(axisColor, Offset(0f, ay), Offset(w, ay), strokeWidth = 2.5f)
                    }

                    // Curve
                    val fn = compiled
                    if (fn != null) {
                        val path = Path()
                        var penDown = false
                        val samples = 260
                        val step = (xMax - xMin) / samples
                        var prevScreenY = 0f

                        for (i in 0..samples) {
                            val x = xMin + i * step
                            val y = fn.evaluateAt(x)
                            if (y == null || !y.isFinite()) {
                                penDown = false
                                continue
                            }
                            val sx = toScreenX(x)
                            val sy = toScreenY(y)
                            val offHuge = sy < -h * 2f || sy > h * 3f
                            val jumped = penDown && abs(sy - prevScreenY) > h * 0.85f
                            if (offHuge) {
                                penDown = false
                                continue
                            }
                            if (!penDown || jumped) {
                                path.moveTo(sx, sy)
                                penDown = true
                            } else {
                                path.lineTo(sx, sy)
                            }
                            prevScreenY = sy
                        }
                        drawPath(
                            path = path,
                            color = curveColor,
                            style = Stroke(width = 4.5f, cap = StrokeCap.Round)
                        )
                    }

                    // Touch coordinate cursor
                    val cx = cursorX
                    val cy = cursorY
                    if (cx != null && cx in xMin..xMax) {
                        val sx = toScreenX(cx)
                        drawLine(
                            color = cursorColor.copy(alpha = 0.6f),
                            start = Offset(sx, 0f),
                            end = Offset(sx, h),
                            strokeWidth = 2f
                        )
                        if (cy != null && cy.isFinite()) {
                            val sy = toScreenY(cy)
                            if (sy in 0f..h) {
                                drawCircle(
                                    color = cursorColor,
                                    radius = 8f,
                                    center = Offset(sx, sy)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Bottom info & controls bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            val readout = when {
                exprText.isNotBlank() && compiled == null -> ctr("Expresión inválida", "Invalid expression")
                cursorX != null && cursorY != null -> {
                    String.format(Locale.US, "x = %.2f   y = %.3f", cursorX, cursorY)
                }
                else -> ctr("Toca la gráfica para medir · Pellizca para zoom", "Tap graph to probe · Pinch to zoom")
            }
            Text(
                text = readout,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontFamily = if (cursorX != null) NoctuaMonoFontFamily else MaterialTheme.typography.bodySmall.fontFamily,
                    fontWeight = if (cursorX != null) FontWeight.Bold else FontWeight.Normal
                ),
                color = when {
                    exprText.isNotBlank() && compiled == null -> colors.warning
                    cursorX != null -> colors.primary
                    else -> colors.textSecondary
                },
                modifier = Modifier.weight(1f)
            )
            TextButton(
                onClick = {
                    haptics.subtlePress()
                    centerX = 0.0
                    centerY = 0.0
                    spanX = 12.0
                    cursorX = null
                }
            ) {
                Text(
                    text = ctr("Centrar", "Reset"),
                    color = colors.primary,
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

private fun niceGridStep(rawStep: Double): Double {
    if (rawStep <= 0.0 || !rawStep.isFinite()) return 1.0
    val exp = floor(log10(rawStep))
    val base = 10.0.pow(exp)
    val frac = rawStep / base
    val nice = when {
        frac <= 1.5 -> 1.0
        frac <= 3.5 -> 2.0
        frac <= 7.5 -> 5.0
        else -> 10.0
    }
    return nice * base
}
