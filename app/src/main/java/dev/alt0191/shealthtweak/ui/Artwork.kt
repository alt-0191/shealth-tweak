package dev.alt0191.shealthtweak.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.unit.dp

internal enum class Symbol {
    CODE,
    GLOBE,
    VISIBILITY,
    THEME,
    LANGUAGE,
    HELP,
    BACK,
    NEXT,
    EXTERNAL,
    PERSON,
    HEART,
    RESTORE,
    RELOAD,
    CHECK,
}

@Composable
internal fun Glyph(symbol: Symbol, color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier.size(24.dp)) {
        val line = Stroke(2f, cap = StrokeCap.Round)
        scale(size.minDimension / 24, pivot = Offset.Zero) {
            fun segment(x1: Float, y1: Float, x2: Float, y2: Float) =
                drawLine(color, Offset(x1, y1), Offset(x2, y2), 2f, StrokeCap.Round)

            when (symbol) {
                Symbol.CODE -> {
                    segment(7f, 7f, 2f, 12f)
                    segment(2f, 12f, 7f, 17f)
                    segment(17f, 7f, 22f, 12f)
                    segment(22f, 12f, 17f, 17f)
                    segment(14f, 4f, 10f, 20f)
                }
                Symbol.GLOBE -> {
                    drawCircle(color, 9f, Offset(12f, 12f), style = line)
                    drawOval(color, Offset(8f, 3f), Size(8f, 18f), style = line)
                    segment(3f, 12f, 21f, 12f)
                    segment(5f, 7.5f, 19f, 7.5f)
                    segment(5f, 16.5f, 19f, 16.5f)
                }
                Symbol.VISIBILITY -> {
                    drawPath(
                        Path().apply {
                            moveTo(2f, 12f)
                            cubicTo(6f, 5f, 18f, 5f, 22f, 12f)
                            cubicTo(18f, 19f, 6f, 19f, 2f, 12f)
                            close()
                        },
                        color,
                        style = line,
                    )
                    drawCircle(color, 3.2f, Offset(12f, 12f), style = line)
                }
                Symbol.THEME -> {
                    drawCircle(color, 9f, Offset(12f, 12f), style = line)
                    drawArc(color, 90f, 180f, true, Offset(3f, 3f), Size(18f, 18f))
                }
                Symbol.LANGUAGE -> {
                    drawCircle(color, 9f, Offset(12f, 12f), style = line)
                    drawOval(color, Offset(8f, 3f), Size(8f, 18f), style = line)
                    segment(3f, 12f, 21f, 12f)
                }
                Symbol.HELP -> {
                    drawCircle(color, 9f, Offset(12f, 12f), style = line)
                    segment(12f, 11f, 12f, 16f)
                    drawCircle(color, 1.2f, Offset(12f, 7.6f))
                }
                Symbol.BACK -> {
                    segment(4f, 12f, 20f, 12f)
                    segment(4f, 12f, 10f, 6f)
                    segment(4f, 12f, 10f, 18f)
                }
                Symbol.NEXT -> {
                    segment(9f, 6f, 15f, 12f)
                    segment(15f, 12f, 9f, 18f)
                }
                Symbol.EXTERNAL -> {
                    segment(5f, 19f, 18f, 6f)
                    segment(7f, 5f, 19f, 5f)
                    segment(19f, 5f, 19f, 17f)
                }
                Symbol.PERSON -> {
                    drawCircle(color, 3.5f, Offset(12f, 7.5f), style = line)
                    drawPath(
                        Path().apply {
                            moveTo(4f, 20f)
                            cubicTo(4f, 12f, 20f, 12f, 20f, 20f)
                            close()
                        },
                        color,
                        style = line,
                    )
                }
                Symbol.HEART -> drawPath(
                    Path().apply {
                        moveTo(12f, 21f)
                        cubicTo(10f, 19f, 2f, 14f, 2f, 8.5f)
                        cubicTo(2f, 3f, 9f, 1f, 12f, 6f)
                        cubicTo(15f, 1f, 22f, 3f, 22f, 8.5f)
                        cubicTo(22f, 14f, 14f, 19f, 12f, 21f)
                        close()
                    },
                    color,
                )
                Symbol.RESTORE -> {
                    segment(3f, 10f, 7f, 6f)
                    segment(3f, 10f, 7f, 14f)
                    segment(3f, 10f, 15f, 10f)
                    drawArc(color, -90f, 180f, false, Offset(11f, 10f), Size(9f, 9f), style = line)
                    segment(8f, 19f, 15.5f, 19f)
                }
                Symbol.RELOAD -> {
                    drawArc(color, -64f, 295f, false, Offset(4f, 4f), Size(16f, 16f), style = line)
                    segment(5f, 4f, 5f, 9f)
                    segment(5f, 9f, 10f, 9f)
                }
                Symbol.CHECK -> {
                    segment(4f, 12.5f, 9.5f, 18f)
                    segment(9.5f, 18f, 20f, 6.5f)
                }
            }
        }
    }
}
