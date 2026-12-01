package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.protocol.AcousticTelemetrySnapshot
import com.example.protocol.AdaptiveLinkController
import com.example.protocol.ChunkSolveState
import com.example.protocol.OpticalMatrixFrame
import com.example.ui.theme.AcousticAmber
import com.example.ui.theme.LiquidGlassFillBottom
import com.example.ui.theme.LiquidGlassFillTop
import com.example.ui.theme.LiquidGlassHighlight
import com.example.ui.theme.LiquidGlassSpecularBottom
import com.example.ui.theme.LiquidGlassSpecularMid
import com.example.ui.theme.LiquidGlassSpecularTop
import com.example.ui.theme.MatrixEmerald
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.OpticalCyan
import com.example.ui.theme.SignalCrimson
import com.example.ui.theme.TelemetryBorder
import com.example.ui.theme.TelemetryTextMuted
import com.example.ui.theme.TelemetryTextPrimary
import com.example.ui.theme.TelemetryTextSecondary
import com.example.ui.theme.VirtualViolet
import com.example.viewmodel.LabProgressPoint
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/**
 * Ambient Deep Iridescent Liquid Glass Backdrop with radial caustic light pools.
 */
@Composable
fun LiquidGlassBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianVoid)
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            OpticalCyan.copy(alpha = 0.14f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.15f, size.height * 0.12f),
                        radius = size.width * 0.65f
                    ),
                    radius = size.width * 0.65f,
                    center = Offset(size.width * 0.15f, size.height * 0.12f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            VirtualViolet.copy(alpha = 0.11f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.88f, size.height * 0.48f),
                        radius = size.width * 0.58f
                    ),
                    radius = size.width * 0.58f,
                    center = Offset(size.width * 0.88f, size.height * 0.48f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            MatrixEmerald.copy(alpha = 0.08f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.22f, size.height * 0.86f),
                        radius = size.width * 0.55f
                    ),
                    radius = size.width * 0.55f,
                    center = Offset(size.width * 0.22f, size.height * 0.86f)
                )
            }
    ) {
        content()
    }
}

/**
 * Deep Iridescent Dark Liquid Glassmorphism Container with translucent frosted gradient fill,
 * top-edge inner specular sheen, and diagonal refractive border stroke.
 */
@Composable
fun LiquidGlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 16.dp,
    accentTint: Color = OpticalCyan,
    contentPadding: Dp = 11.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    val specularBorder = Brush.linearGradient(
        colors = listOf(
            accentTint.copy(alpha = 0.52f),
            LiquidGlassSpecularMid,
            LiquidGlassSpecularBottom
        )
    )
    val glassFill = Brush.verticalGradient(
        colors = listOf(
            LiquidGlassFillTop,
            LiquidGlassFillBottom
        )
    )

    Box(
        modifier = modifier
            .clip(shape)
            .background(brush = glassFill, shape = shape)
            .border(width = 1.dp, brush = specularBorder, shape = shape)
            .drawBehind {
                drawLine(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color.Transparent,
                            LiquidGlassHighlight,
                            accentTint.copy(alpha = 0.28f),
                            Color.Transparent
                        )
                    ),
                    start = Offset(size.width * 0.08f, 1.dp.toPx()),
                    end = Offset(size.width * 0.92f, 1.dp.toPx()),
                    strokeWidth = 1.2.dp.toPx()
                )
            }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(contentPadding),
            content = content
        )
    }
}

/**
 * Continuous Looping Optical QR Matrix Canvas renderer with live frame-tick pulse bar
 * and pass progress indicator so the continuous loop animation is unmistakably visible at 60Hz.
 */
@Composable
fun OpticalQrMatrixCanvas(
    matrixFrame: OpticalMatrixFrame?,
    isStreaming: Boolean,
    frameSequenceNumber: Int = 0,
    passProgressFraction: Float = 0f,
    maxSideDp: Dp = 228.dp,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(14.dp)
    val pulsePhase = (frameSequenceNumber % 2 == 0)
    val borderBrush = Brush.linearGradient(
        colors = if (isStreaming) {
            if (pulsePhase) {
                listOf(OpticalCyan, MatrixEmerald, OpticalCyan.copy(alpha = 0.45f))
            } else {
                listOf(MatrixEmerald, OpticalCyan, VirtualViolet.copy(alpha = 0.55f))
            }
        } else {
            listOf(LiquidGlassSpecularTop, LiquidGlassSpecularBottom)
        }
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = maxSideDp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .aspectRatio(1f)
                    .fillMaxHeight()
                    .clip(shape)
                    .background(ObsidianVoid.copy(alpha = 0.88f))
                    .border(
                        width = if (isStreaming) 2.dp else 1.dp,
                        brush = borderBrush,
                        shape = shape
                    )
                    .padding(10.dp),
                contentAlignment = Alignment.Center
            ) {
                // High-contrast white QR quiet-zone plate for maximum optical camera SNR
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFFF8FAFC))
                        .padding(9.dp)
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val frame = matrixFrame ?: return@Canvas
                        val dim = frame.dimension.coerceAtLeast(21)
                        val canvasSide = min(size.width, size.height)
                        val cellSize = canvasSide / dim.toFloat()
                        val offsetX = (size.width - canvasSide) / 2f
                        val offsetY = (size.height - canvasSide) / 2f

                        for (r in 0 until dim) {
                            for (c in 0 until dim) {
                                val idx = r * dim + c
                                if (frame.modules[idx]) {
                                    val isFinderCorner = (r < 7 && c < 7) ||
                                        (r < 7 && c >= dim - 7) ||
                                        (r >= dim - 7 && c < 7)
                                    val moduleColor = if (isFinderCorner) {
                                        Color(0xFF03141E)
                                    } else {
                                        Color(0xFF070A0E)
                                    }
                                    drawRect(
                                        color = moduleColor,
                                        topLeft = Offset(
                                            x = offsetX + c * cellSize,
                                            y = offsetY + r * cellSize
                                        ),
                                        size = Size(cellSize + 0.45f, cellSize + 0.45f)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Animated Loop Cycle Pass Progress Bar directly below QR matrix
        if (isStreaming) {
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth(0.84f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(if (pulsePhase) MatrixEmerald else OpticalCyan)
                )
                Canvas(
                    modifier = Modifier
                        .weight(1f)
                        .height(5.dp)
                        .clip(RoundedCornerShape(3.dp))
                ) {
                    drawRoundRect(
                        color = TelemetryBorder.copy(alpha = 0.4f),
                        size = size,
                        cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                    )
                    drawRoundRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(OpticalCyan, MatrixEmerald)
                        ),
                        size = Size(size.width * passProgressFraction.coerceIn(0.05f, 1f), size.height),
                        cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                    )
                }
                Text(
                    text = "LOOPING #${frameSequenceNumber}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MatrixEmerald
                )
            }
        }
    }
}

/**
 * Live Hill-Climbing PID Sweet-Spot Frame-Rate Gauge Canvas.
 * Visualizes:
 * - Sub-Optimal Zone (4..12 FPS)
 * - Optimal Sweet-Spot Zone (green/cyan glowing target band around sweetSpotFps)
 * - Camera Buffer Saturation Zone (23..28 FPS)
 * - Current Animated QR FPS marker vs Receiver Processed FPS marker
 */
@Composable
fun SweetSpotFpsGaugeCanvas(
    currentFps: Int,
    sweetSpotFps: Int,
    rxProcessedFps: Float,
    sweetSpotConfidencePercent: Int,
    pidP: Float,
    pidI: Float,
    pidD: Float,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(ObsidianVoid.copy(alpha = 0.65f))
            .border(1.dp, TelemetryBorder.copy(alpha = 0.75f), RoundedCornerShape(12.dp))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp)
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
                Text(
                    text = "SWEET SPOT LOCK: $sweetSpotFps FPS",
                    style = MaterialTheme.typography.labelMedium,
                    color = MatrixEmerald,
                    fontWeight = FontWeight.Bold
                )
                StatusPillBadge("$sweetSpotConfidencePercent% LOCK", OpticalCyan)
            }
            Text(
                text = "RX PROCESSED: ${"%.1f".format(rxProcessedFps)} FPS",
                style = MaterialTheme.typography.labelSmall,
                color = OpticalCyan
            )
        }

        // Sweet-Spot Spectrum Gauge Bar (4 FPS to 28 FPS)
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(22.dp)
        ) {
            val w = size.width
            val h = size.height
            val minFps = AdaptiveLinkController.MIN_FPS.toFloat()
            val maxFps = AdaptiveLinkController.MAX_FPS.toFloat()
            val range = (maxFps - minFps).coerceAtLeast(1f)

            fun fpsToX(fpsVal: Float): Float {
                return (((fpsVal - minFps) / range).coerceIn(0f, 1f)) * w
            }

            val trackTop = h * 0.30f
            val trackHeight = h * 0.40f

            // Background spectrum track: Under-utilized (Cyan) -> Sweet Spot (Emerald) -> Buffer Saturation (Crimson)
            drawRoundRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        OpticalCyan.copy(alpha = 0.35f),
                        MatrixEmerald.copy(alpha = 0.65f),
                        AcousticAmber.copy(alpha = 0.55f),
                        SignalCrimson.copy(alpha = 0.65f)
                    )
                ),
                topLeft = Offset(0f, trackTop),
                size = Size(w, trackHeight),
                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
            )

            // Highlighted Sweet Spot Target Zone Band (+/- 2 FPS around sweetSpotFps)
            val sweetLeft = fpsToX((sweetSpotFps - 2).toFloat())
            val sweetRight = fpsToX((sweetSpotFps + 2).toFloat())
            drawRoundRect(
                color = MatrixEmerald.copy(alpha = 0.35f),
                topLeft = Offset(sweetLeft, trackTop - 3.dp.toPx()),
                size = Size((sweetRight - sweetLeft).coerceAtLeast(10f), trackHeight + 6.dp.toPx()),
                cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx())
            )
            drawRoundRect(
                color = MatrixEmerald,
                topLeft = Offset(sweetLeft, trackTop - 3.dp.toPx()),
                size = Size((sweetRight - sweetLeft).coerceAtLeast(10f), trackHeight + 6.dp.toPx()),
                cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx()),
                style = Stroke(width = 1.4.dp.toPx())
            )

            // Current QR Generator FPS Needle
            val currentX = fpsToX(currentFps.toFloat())
            drawCircle(
                color = OpticalCyan,
                radius = 7.dp.toPx(),
                center = Offset(currentX, h / 2f)
            )
            drawCircle(
                color = ObsidianVoid,
                radius = 3.dp.toPx(),
                center = Offset(currentX, h / 2f)
            )
        }

        // PID Controller Telemetry Readout Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "PID P:${"%+.2f".format(pidP)}  I:${"%+.2f".format(pidI)}  D:${"%+.2f".format(pidD)}",
                style = MaterialTheme.typography.labelSmall,
                color = VirtualViolet
            )
            Text(
                text = "QR SPEED: $currentFps FPS (4..28 FPS RANGE)",
                style = MaterialTheme.typography.labelSmall,
                color = TelemetryTextSecondary
            )
        }
    }
}

/**
 * Chart.js-Style Real-Time Telemetry Dashboard for the Receiver Engine:
 * 1. Smooth Cubic-Bézier Live FPS Area Line Chart
 * 2. Unique vs. Duplicate vs. CRC-Fault Doughnut Chart with center ratio readout
 * 3. Multi-Stage Segmented Peeling Decoder Progress Bar (Direct Degree-1 + Ripple Cascade + Pending)
 */
@Composable
fun ReceiverChartTelemetryDashboard(
    currentFps: Float,
    fpsHistory: List<Float>,
    uniqueCount: Int,
    duplicateCount: Int,
    corruptCount: Int,
    directSolvedChunks: Int,
    rippleSolvedChunks: Int,
    pendingEquations: Int,
    totalChunks: Int,
    solveFraction: Float,
    overheadPercent: Float,
    modifier: Modifier = Modifier
) {
    LiquidGlassCard(
        modifier = modifier.fillMaxWidth(),
        accentTint = OpticalCyan,
        contentPadding = 11.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "REAL-TIME RECEIVER TELEMETRY DASHBOARD",
                    style = MaterialTheme.typography.titleSmall,
                    color = TelemetryTextPrimary
                )
                Text(
                    text = "Live FPS Spline • Unique vs. Duplicate Ratio • Peeling Progress",
                    style = MaterialTheme.typography.labelSmall,
                    color = TelemetryTextSecondary
                )
            }
            StatusPillBadge(
                text = "${"%.1f".format(currentFps)} FPS",
                color = OpticalCyan
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Chart 1: Live FPS Area Spline Chart
            Box(
                modifier = Modifier
                    .weight(1.25f)
                    .height(126.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(ObsidianVoid.copy(alpha = 0.65f))
                    .border(1.dp, TelemetryBorder.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
                    .padding(8.dp)
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "CAPTURE FPS",
                            style = MaterialTheme.typography.labelSmall,
                            color = OpticalCyan
                        )
                        val peakFps = (fpsHistory.maxOrNull() ?: currentFps).coerceAtLeast(1f)
                        Text(
                            text = "PK ${"%.0f".format(peakFps)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TelemetryTextMuted
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    RealtimeFpsSplineChartCanvas(
                        samples = fpsHistory,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            // Chart 2: Unique vs Duplicate Packet Doughnut Chart
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(126.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(ObsidianVoid.copy(alpha = 0.65f))
                    .border(1.dp, TelemetryBorder.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
                    .padding(8.dp)
            ) {
                UniqueVsDuplicateDoughnutChart(
                    uniqueCount = uniqueCount,
                    duplicateCount = duplicateCount,
                    corruptCount = corruptCount,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        PeelingDecoderSegmentedProgressBar(
            directSolved = directSolvedChunks,
            rippleSolved = rippleSolvedChunks,
            pendingEquations = pendingEquations,
            totalChunks = totalChunks,
            solveFraction = solveFraction,
            overheadPercent = overheadPercent
        )
    }
}

@Composable
private fun RealtimeFpsSplineChartCanvas(
    samples: List<Float>,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val maxFps = max(25f, (samples.maxOrNull() ?: 20f) * 1.15f)

        for (i in 1..3) {
            val y = h * (i / 4f)
            drawLine(
                color = TelemetryBorder.copy(alpha = 0.45f),
                start = Offset(0f, y),
                end = Offset(w, y),
                strokeWidth = 1f
            )
        }

        val pts = if (samples.size >= 2) samples else listOf(0f, samples.firstOrNull() ?: 12f)
        val stepX = w / (pts.size - 1).coerceAtLeast(1).toFloat()

        val linePath = Path()
        val fillPath = Path()

        val coordinates = pts.mapIndexed { idx, value ->
            val x = idx * stepX
            val y = h - ((value.coerceIn(0f, maxFps) / maxFps) * (h * 0.88f)) - (h * 0.05f)
            Offset(x, y)
        }

        linePath.moveTo(coordinates.first().x, coordinates.first().y)
        fillPath.moveTo(coordinates.first().x, h)
        fillPath.lineTo(coordinates.first().x, coordinates.first().y)

        for (i in 0 until coordinates.size - 1) {
            val p0 = coordinates[i]
            val p1 = coordinates[i + 1]
            val controlX1 = (p0.x + p1.x) / 2f
            val controlX2 = (p0.x + p1.x) / 2f
            linePath.cubicTo(controlX1, p0.y, controlX2, p1.y, p1.x, p1.y)
            fillPath.cubicTo(controlX1, p0.y, controlX2, p1.y, p1.x, p1.y)
        }

        fillPath.lineTo(coordinates.last().x, h)
        fillPath.close()

        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                colors = listOf(
                    OpticalCyan.copy(alpha = 0.36f),
                    OpticalCyan.copy(alpha = 0.02f)
                )
            )
        )

        drawPath(
            path = linePath,
            color = OpticalCyan,
            style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round)
        )

        val lastPt = coordinates.last()
        drawCircle(
            color = OpticalCyan,
            radius = 3.5.dp.toPx(),
            center = lastPt
        )
    }
}

@Composable
private fun UniqueVsDuplicateDoughnutChart(
    uniqueCount: Int,
    duplicateCount: Int,
    corruptCount: Int,
    modifier: Modifier = Modifier
) {
    val total = (uniqueCount + duplicateCount + corruptCount).coerceAtLeast(1)
    val uniqueRatio = uniqueCount.toFloat() / total.toFloat()
    val dupRatio = duplicateCount.toFloat() / total.toFloat()
    val corruptRatio = corruptCount.toFloat() / total.toFloat()

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "UNIQUE VS DUP",
                style = MaterialTheme.typography.labelSmall,
                color = MatrixEmerald
            )
            Text(
                text = "${"%.0f".format(uniqueRatio * 100f)}% UNQ",
                style = MaterialTheme.typography.labelSmall,
                color = TelemetryTextSecondary
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier.size(68.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokeW = 8.dp.toPx()
                    val diameter = min(size.width, size.height) - strokeW
                    val topLeft = Offset((size.width - diameter) / 2f, (size.height - diameter) / 2f)
                    val arcSize = Size(diameter, diameter)

                    drawArc(
                        color = TelemetryBorder.copy(alpha = 0.4f),
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeW)
                    )

                    var startAngle = -90f
                    val uniqueSweep = uniqueRatio * 360f
                    val dupSweep = dupRatio * 360f
                    val corruptSweep = corruptRatio * 360f

                    if (uniqueSweep > 0f) {
                        drawArc(
                            color = MatrixEmerald,
                            startAngle = startAngle,
                            sweepAngle = uniqueSweep,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokeW, cap = StrokeCap.Butt)
                        )
                        startAngle += uniqueSweep
                    }
                    if (dupSweep > 0f) {
                        drawArc(
                            color = AcousticAmber,
                            startAngle = startAngle,
                            sweepAngle = dupSweep,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokeW, cap = StrokeCap.Butt)
                        )
                        startAngle += dupSweep
                    }
                    if (corruptSweep > 0f) {
                        drawArc(
                            color = SignalCrimson,
                            startAngle = startAngle,
                            sweepAngle = corruptSweep,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokeW, cap = StrokeCap.Butt)
                        )
                    }
                }
                Text(
                    text = "${uniqueCount}/${total}",
                    style = MaterialTheme.typography.labelSmall,
                    color = TelemetryTextPrimary,
                    fontWeight = FontWeight.Bold
                )
            }

            Column(
                verticalArrangement = Arrangement.spacedBy(3.dp),
                modifier = Modifier.padding(start = 6.dp)
            ) {
                LegendDot("UNQ $uniqueCount", MatrixEmerald)
                LegendDot("DUP $duplicateCount", AcousticAmber)
                LegendDot("CRC $corruptCount", SignalCrimson)
            }
        }
    }
}

@Composable
private fun PeelingDecoderSegmentedProgressBar(
    directSolved: Int,
    rippleSolved: Int,
    pendingEquations: Int,
    totalChunks: Int,
    solveFraction: Float,
    overheadPercent: Float
) {
    val safeTotal = totalChunks.coerceAtLeast(1)
    val directFrac = (directSolved.toFloat() / safeTotal.toFloat()).coerceIn(0f, 1f)
    val rippleFrac = (rippleSolved.toFloat() / safeTotal.toFloat()).coerceIn(0f, 1f - directFrac)
    val pendingFrac = (pendingEquations.toFloat() / safeTotal.toFloat()).coerceIn(0f, 1f - directFrac - rippleFrac)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(ObsidianVoid.copy(alpha = 0.6f))
            .border(1.dp, TelemetryBorder.copy(alpha = 0.7f), RoundedCornerShape(10.dp))
            .padding(9.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "PEELING DECODER PROGRESS (${directSolved + rippleSolved}/$totalChunks CHUNKS)",
                style = MaterialTheme.typography.labelSmall,
                color = TelemetryTextPrimary
            )
            Text(
                text = "${"%.0f".format(solveFraction * 100f)}% • ε +${"%.1f".format(overheadPercent)}%",
                style = MaterialTheme.typography.labelSmall,
                color = MatrixEmerald,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(RoundedCornerShape(5.dp))
        ) {
            val w = size.width
            val h = size.height

            drawRoundRect(
                color = TelemetryBorder.copy(alpha = 0.38f),
                size = Size(w, h),
                cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx())
            )

            var cursorX = 0f
            val directW = w * directFrac
            if (directW > 0f) {
                drawRect(
                    color = OpticalCyan,
                    topLeft = Offset(cursorX, 0f),
                    size = Size(directW, h)
                )
                cursorX += directW
            }

            val rippleW = w * rippleFrac
            if (rippleW > 0f) {
                drawRect(
                    color = MatrixEmerald,
                    topLeft = Offset(cursorX, 0f),
                    size = Size(rippleW, h)
                )
                cursorX += rippleW
            }

            val pendingW = w * pendingFrac
            if (pendingW > 0f) {
                drawRect(
                    color = AcousticAmber.copy(alpha = 0.75f),
                    topLeft = Offset(cursorX, 0f),
                    size = Size(pendingW, h)
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            LegendDot("DEG-1 DIRECT ($directSolved)", OpticalCyan)
            LegendDot("RIPPLE CASCADE ($rippleSolved)", MatrixEmerald)
            LegendDot("PENDING GRAPH ($pendingEquations)", AcousticAmber)
        }
    }
}

/**
 * Dual-view Acoustic FSK Waveform Oscilloscope & 16-Bin Goertzel Frequency Spectrum Analyzer.
 */
@Composable
fun AcousticOscilloscopeCanvas(
    snapshot: AcousticTelemetrySnapshot?,
    accentColor: Color = AcousticAmber,
    modifier: Modifier = Modifier
) {
    LiquidGlassCard(
        modifier = modifier.fillMaxWidth(),
        accentTint = accentColor,
        contentPadding = 10.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "16-MFSK SPECTRUM & OSCILLOSCOPE",
                style = MaterialTheme.typography.labelMedium,
                color = accentColor
            )
            val carrierText = snapshot?.let { "${it.activeCarrierHz} Hz | ${"%.1f".format(it.peakDb)} dBFS" }
                ?: "STANDBY"
            Text(
                text = carrierText,
                style = MaterialTheme.typography.labelSmall,
                color = TelemetryTextSecondary
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(104.dp)
        ) {
            val w = size.width
            val h = size.height
            val midY = h * 0.36f

            val gridColor = TelemetryBorder.copy(alpha = 0.45f)
            for (i in 1..3) {
                val y = (h / 4f) * i
                drawLine(
                    color = gridColor,
                    start = Offset(0f, y),
                    end = Offset(w, y),
                    strokeWidth = 1f
                )
            }

            val wave = snapshot?.waveformSamples
            if (wave != null && wave.size > 2) {
                val path = Path()
                val stepX = w / (wave.size - 1).toFloat()
                for (i in wave.indices) {
                    val x = i * stepX
                    val y = midY - (wave[i].coerceIn(-1f, 1f) * (h * 0.28f))
                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                drawPath(
                    path = path,
                    color = accentColor,
                    style = Stroke(width = 2.2.dp.toPx())
                )
            }

            val bins = snapshot?.spectrumBins ?: FloatArray(16) { 0.1f }
            val barAreaTop = h * 0.65f
            val maxBarHeight = h * 0.32f
            val barSlotWidth = w / bins.size.toFloat()
            val barWidth = (barSlotWidth * 0.68f).coerceAtLeast(4f)

            for (i in bins.indices) {
                val norm = bins[i].coerceIn(0.06f, 1f)
                val barH = norm * maxBarHeight
                val left = i * barSlotWidth + (barSlotWidth - barWidth) / 2f
                val top = barAreaTop + (maxBarHeight - barH)
                drawRoundRect(
                    color = if (norm > 0.75f) OpticalCyan else accentColor.copy(alpha = 0.85f),
                    topLeft = Offset(left, top),
                    size = Size(barWidth, barH),
                    cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                )
            }
        }
    }
}

/**
 * Real-time Peeling Decoder Chunk State Lattice in Liquid Glass card.
 */
@Composable
fun ChunkPeelingMatrixCanvas(
    chunkStates: List<ChunkSolveState>,
    modifier: Modifier = Modifier
) {
    LiquidGlassCard(
        modifier = modifier.fillMaxWidth(),
        accentTint = MatrixEmerald,
        contentPadding = 11.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "PEELING CHUNK LATTICE (K=${chunkStates.size})",
                style = MaterialTheme.typography.labelMedium,
                color = TelemetryTextPrimary
            )
            val solved = chunkStates.count {
                it == ChunkSolveState.SOLVED_DIRECT || it == ChunkSolveState.SOLVED_RIPPLE
            }
            Text(
                text = "$solved / ${chunkStates.size} SOLVED",
                style = MaterialTheme.typography.labelMedium,
                color = MatrixEmerald
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(86.dp)
        ) {
            val count = chunkStates.size
            if (count == 0) return@Canvas

            val aspect = size.width / size.height.coerceAtLeast(1f)
            val cols = ceil(sqrt(count * aspect)).toInt().coerceIn(8, 32)
            val rows = ceil(count.toDouble() / cols.toDouble()).toInt().coerceAtLeast(1)

            val cellW = size.width / cols.toFloat()
            val cellH = size.height / rows.toFloat()
            val gap = 2.dp.toPx()

            for (idx in chunkStates.indices) {
                val r = idx / cols
                val c = idx % cols
                val color = when (chunkStates[idx]) {
                    ChunkSolveState.UNRESOLVED -> TelemetryBorder.copy(alpha = 0.55f)
                    ChunkSolveState.IN_PENDING_GRAPH -> AcousticAmber
                    ChunkSolveState.SOLVED_DIRECT -> OpticalCyan
                    ChunkSolveState.SOLVED_RIPPLE -> MatrixEmerald
                }
                drawRoundRect(
                    color = color,
                    topLeft = Offset(c * cellW + gap / 2f, r * cellH + gap / 2f),
                    size = Size(
                        width = (cellW - gap).coerceAtLeast(3f),
                        height = (cellH - gap).coerceAtLeast(3f)
                    ),
                    cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            LegendDot("UNRESOLVED", TelemetryBorder)
            LegendDot("PENDING XOR", AcousticAmber)
            LegendDot("DEG-1 DIRECT", OpticalCyan)
            LegendDot("RIPPLE SOLVE", MatrixEmerald)
        }
    }
}

@Composable
private fun LegendDot(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = TelemetryTextSecondary,
            maxLines = 1
        )
    }
}

/**
 * Robust Soliton Degree Distribution Histogram Bar Chart in Liquid Glass card.
 */
@Composable
fun SolitonDegreeHistogramCard(
    histogram: List<Int>,
    modifier: Modifier = Modifier
) {
    val labels = listOf("d=1", "d=2", "d=3", "d=4", "d=5-8", "d=9+")
    val maxVal = (histogram.maxOrNull() ?: 1).coerceAtLeast(1)

    LiquidGlassCard(
        modifier = modifier.fillMaxWidth(),
        accentTint = VirtualViolet,
        contentPadding = 11.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "ROBUST SOLITON DEGREE DISTRIBUTION",
                style = MaterialTheme.typography.labelMedium,
                color = TelemetryTextPrimary
            )
            Text(
                text = "Σ=${histogram.sum()} SYMBOLS",
                style = MaterialTheme.typography.labelSmall,
                color = OpticalCyan
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(62.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.Bottom
        ) {
            for (i in labels.indices) {
                val count = histogram.getOrElse(i) { 0 }
                val frac = (count.toFloat() / maxVal.toFloat()).coerceIn(0.08f, 1f)
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = count.toString(),
                        style = MaterialTheme.typography.labelSmall,
                        color = TelemetryTextSecondary
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Box(
                        modifier = Modifier
                            .width(20.dp)
                            .height((34.dp * frac))
                            .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                            .background(
                                when (i) {
                                    0 -> OpticalCyan
                                    1 -> MatrixEmerald
                                    else -> VirtualViolet
                                }
                            )
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = labels[i],
                        style = MaterialTheme.typography.labelSmall,
                        color = TelemetryTextMuted
                    )
                }
            }
        }
    }
}

/**
 * Protocol Lab Convergence Curve Canvas showing Solve % vs. Packet Overhead Ratio.
 */
@Composable
fun LabConvergenceCurveCanvas(
    points: List<LabProgressPoint>,
    sourceChunksK: Int,
    modifier: Modifier = Modifier
) {
    LiquidGlassCard(
        modifier = modifier.fillMaxWidth(),
        accentTint = OpticalCyan,
        contentPadding = 11.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "PEELING CONVERGENCE S-CURVE (SOLVE % VS PACKETS)",
                style = MaterialTheme.typography.labelMedium,
                color = OpticalCyan
            )
            Text(
                text = "K=$sourceChunksK CHUNKS",
                style = MaterialTheme.typography.labelSmall,
                color = MatrixEmerald
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(110.dp)
        ) {
            val w = size.width
            val h = size.height

            for (step in 1..4) {
                val y = h - (h * (step / 4f))
                drawLine(
                    color = TelemetryBorder.copy(alpha = 0.45f),
                    start = Offset(0f, y),
                    end = Offset(w, y),
                    strokeWidth = 1f
                )
            }

            if (points.isEmpty()) return@Canvas

            val maxPackets = max(sourceChunksK + 4, points.last().packetsSent)
            val solvePath = Path()

            val idealX = ((sourceChunksK.toFloat() / maxPackets.toFloat()) * w).coerceIn(0f, w)
            drawLine(
                color = AcousticAmber.copy(alpha = 0.6f),
                start = Offset(idealX, 0f),
                end = Offset(idealX, h),
                strokeWidth = 1.5.dp.toPx()
            )

            points.forEachIndexed { idx, pt ->
                val x = (pt.packetsSent.toFloat() / maxPackets.toFloat()) * w
                val y = h - ((pt.solvePercent.coerceIn(0f, 100f) / 100f) * h)
                if (idx == 0) solvePath.moveTo(x, y) else solvePath.lineTo(x, y)
            }

            drawPath(
                path = solvePath,
                color = MatrixEmerald,
                style = Stroke(width = 2.6.dp.toPx())
            )
        }
    }
}

/**
 * Compact adjusted-size Liquid Glass metric tile for telemetry dashboards.
 */
@Composable
fun TelemetryStatTile(
    label: String,
    value: String,
    accentColor: Color = OpticalCyan,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(10.dp)
    val borderBrush = Brush.linearGradient(
        colors = listOf(
            accentColor.copy(alpha = 0.45f),
            TelemetryBorder.copy(alpha = 0.65f)
        )
    )
    Column(
        modifier = modifier
            .clip(shape)
            .background(ObsidianVoid.copy(alpha = 0.58f))
            .border(1.dp, borderBrush, shape)
            .padding(horizontal = 8.dp, vertical = 6.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = TelemetryTextMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(1.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = accentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Liquid Glass pill badge for status indicators.
 */
@Composable
fun StatusPillBadge(
    text: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(7.dp),
        color = color.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.55f))
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
        )
    }
}
