package com.theoslms.app.core.design

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.theoslms.app.core.model.WeeklyActivity

@Composable
fun WeeklyLineChart(data: List<WeeklyActivity>, modifier: Modifier = Modifier) {
    val line = MaterialTheme.colorScheme.primary
    val grid = MaterialTheme.colorScheme.onSurface.copy(alpha = .08f)
    Canvas(modifier.fillMaxWidth().height(150.dp)) {
        repeat(4) { index ->
            val y = size.height * index / 3f
            drawLine(grid, Offset(0f, y), Offset(size.width, y), strokeWidth = 1.dp.toPx())
        }
        if (data.isEmpty()) return@Canvas
        val max = data.maxOf { it.minutes }.coerceAtLeast(1)
        val path = Path()
        data.forEachIndexed { index, item ->
            val x = if (data.size == 1) size.width / 2 else size.width * index / (data.size - 1f)
            val y = size.height - (item.minutes / max.toFloat()) * (size.height * .85f)
            if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
            drawCircle(line, radius = 4.dp.toPx(), center = Offset(x, y))
        }
        drawPath(path, line, style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round))
    }
}
