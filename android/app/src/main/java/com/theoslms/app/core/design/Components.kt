package com.theoslms.app.core.design

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.theoslms.app.data.local.CourseEntity
import java.text.NumberFormat
import java.util.Locale

@Composable
fun LiquidBackground(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    val dark = LocalTheosDarkMode.current
    val background = if (dark) {
        Brush.linearGradient(listOf(Color(0xFF050812), Color(0xFF091125), Color(0xFF07101C)))
    } else {
        Brush.linearGradient(listOf(Color(0xFFF8FAFF), Color(0xFFF4F6FB), Color(0xFFFFFBF1)))
    }
    Box(modifier.fillMaxSize().background(background)) {
        Canvas(Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(listOf(Color(0x55375DFB), Color.Transparent)),
                radius = size.minDimension * .58f,
                center = Offset(size.width * .86f, size.height * .12f)
            )
            drawCircle(
                brush = Brush.radialGradient(listOf(Color(0x42D4A017), Color.Transparent)),
                radius = size.minDimension * .50f,
                center = Offset(size.width * .1f, size.height * .68f)
            )
            if (dark) drawCircle(
                brush = Brush.radialGradient(listOf(Color(0x332B79FF), Color.Transparent)),
                radius = size.minDimension * .46f,
                center = Offset(size.width * .78f, size.height * .84f)
            )
        }
        content()
    }
}


@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    padding: PaddingValues = PaddingValues(20.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val dark = LocalTheosDarkMode.current
    val shape = RoundedCornerShape(24.dp)
    val container = if (dark) Color.White.copy(alpha = .075f) else Color.White.copy(alpha = .88f)
    val border = if (dark) Color.White.copy(alpha = .14f) else Navy.copy(alpha = .08f)
    val base = modifier
        .shadow(if (dark) 2.dp else 10.dp, shape, ambientColor = Color.Black.copy(alpha = .1f), spotColor = Color.Black.copy(alpha = .12f))
        .clip(shape)
        .background(container)
        .border(1.dp, border, shape)
        .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
    Column(base.padding(padding), content = content)
}

@Composable
fun PremiumButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null
) {
    Button(
        onClick = onClick,
        modifier = modifier.height(54.dp),
        enabled = enabled,
        shape = RoundedCornerShape(18.dp),
        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
        elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp, pressedElevation = 0.dp)
    ) {
        icon?.let { Icon(it, null, Modifier.size(20.dp)); Spacer(Modifier.width(9.dp)) }
        Text(text, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun GlassIconButton(icon: ImageVector, contentDescription: String, onClick: () -> Unit, badge: Boolean = false) {
    Box {
        IconButton(
            onClick = onClick,
            modifier = Modifier.size(46.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surface.copy(alpha = .55f)).border(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = .08f), CircleShape)
        ) { Icon(icon, contentDescription) }
        if (badge) Box(Modifier.size(9.dp).background(Danger, CircleShape).align(Alignment.TopEnd))
    }
}

@Composable
fun SectionTitle(title: String, action: String? = null, onAction: (() -> Unit)? = null) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
        if (action != null && onAction != null) TextButton(onClick = onAction) { Text(action) }
    }
}

@Composable
fun MetricCard(
    icon: ImageVector,
    label: String,
    value: String,
    supportingText: String,
    modifier: Modifier = Modifier,
    accent: Color = MaterialTheme.colorScheme.primary
) {
    GlassCard(modifier = modifier, padding = PaddingValues(16.dp)) {
        Box(Modifier.size(42.dp).background(accent.copy(alpha = .14f), RoundedCornerShape(14.dp)), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = accent, modifier = Modifier.size(22.dp))
        }
        Spacer(Modifier.height(14.dp))
        Text(value, style = MaterialTheme.typography.headlineMedium)
        Text(label, style = MaterialTheme.typography.labelLarge)
        if (supportingText.isNotBlank()) Text(supportingText, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun CircularProgress(value: Float, label: String, modifier: Modifier = Modifier, color: Color = Gold) {
    val animated by animateFloatAsState(value.coerceIn(0f, 1f), label = "progress")
    val track = MaterialTheme.colorScheme.onSurface.copy(alpha = .09f)
    Box(modifier.size(88.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            drawArc(track, -90f, 360f, false, style = Stroke(8.dp.toPx(), cap = StrokeCap.Round))
            drawArc(color, -90f, 360f * animated, false, style = Stroke(8.dp.toPx(), cap = StrokeCap.Round))
        }
        Text(label, fontWeight = FontWeight.Bold, fontSize = 16.sp)
    }
}

@Composable
fun CourseCard(course: CourseEntity, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val accent = Color(course.accent)
    GlassCard(modifier = modifier, onClick = onClick, padding = PaddingValues(0.dp)) {
        Box(
            Modifier.fillMaxWidth().height(132.dp).background(
                Brush.linearGradient(listOf(accent.copy(alpha = .95f), NavyDeep))
            )
        ) {
            Canvas(Modifier.fillMaxSize()) {
                drawCircle(Color.White.copy(alpha = .08f), radius = size.minDimension * .55f, center = Offset(size.width * .9f, size.height * .2f))
                drawCircle(Color.White.copy(alpha = .05f), radius = size.minDimension * .4f, center = Offset(size.width * .18f, size.height * .88f))
            }
            Column(Modifier.padding(18.dp).align(Alignment.BottomStart)) {
                Surface(color = Color.White.copy(alpha = .18f), contentColor = Color.White, shape = RoundedCornerShape(12.dp)) {
                    Text(course.category, maxLines = 1, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                }
            }
        }
        Column(Modifier.padding(18.dp)) {
            Text(course.title, style = MaterialTheme.typography.titleLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(5.dp))
            Text(course.subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(14.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Star, null, tint = Gold, modifier = Modifier.size(17.dp))
                Text(" ${course.rating}", style = MaterialTheme.typography.labelLarge)
                Text("  •  ${course.durationHours}h  •  ${course.level}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                Text(formatMoney(course.priceCents), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

fun formatMoney(cents: Int): String = NumberFormat.getCurrencyInstance(Locale("pt", "MZ")).format(cents / 100.0)

@Composable
fun AppEmptyState(icon: ImageVector, title: String, message: String, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(70.dp).background(MaterialTheme.colorScheme.primary.copy(alpha = .1f), CircleShape), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(32.dp))
        }
        Spacer(Modifier.height(16.dp))
        Text(title, style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(6.dp))
        Text(message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun StatusPill(text: String, positive: Boolean = true) {
    val color = if (positive) Success else Warning
    Text(text, color = color, style = MaterialTheme.typography.labelMedium, modifier = Modifier.background(color.copy(alpha = .12f), RoundedCornerShape(50)).padding(horizontal = 10.dp, vertical = 5.dp))
}

@Composable
fun TheosTopBar(title: String, subtitle: String? = null, onBack: (() -> Unit)? = null, actions: @Composable RowScope.() -> Unit = {}) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        if (onBack != null) {
            GlassIconButton(Icons.Rounded.ArrowBack, "Voltar", onBack)
            Spacer(Modifier.width(12.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleLarge)
            subtitle?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
        actions()
    }
}
