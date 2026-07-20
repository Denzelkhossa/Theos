package com.theoslms.app.features.student

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.theoslms.app.core.design.*
import com.theoslms.app.core.model.SessionUser
import com.theoslms.app.data.local.CourseEntity
import com.theoslms.app.data.local.EnrollmentEntity
import com.theoslms.app.data.local.NotificationEntity

@Composable
fun StudentDashboardScreen(
    user: SessionUser,
    courses: List<CourseEntity>,
    enrollments: List<EnrollmentEntity>,
    notifications: List<NotificationEntity>,
    contentPadding: PaddingValues,
    onCourse: (String) -> Unit,
    onContinue: (String) -> Unit,
    onNotifications: () -> Unit,
    onProgress: () -> Unit
) {
    val enrolled = enrollments.mapNotNull { enrollment -> courses.firstOrNull { it.id == enrollment.courseId }?.let { it to enrollment } }
    val featured = courses.filter { it.featured }.take(4)
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 20.dp,
            end = 20.dp,
            top = contentPadding.calculateTopPadding() + 16.dp,
            bottom = contentPadding.calculateBottomPadding() + 110.dp
        ),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(52.dp).background(MaterialTheme.colorScheme.primary, CircleShape), contentAlignment = Alignment.Center) {
                    Text(user.name.split(' ').take(2).mapNotNull { it.firstOrNull()?.toString() }.joinToString(""), color = Color.White, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("Olá, ${user.name.substringBefore(' ')} 👋", style = MaterialTheme.typography.headlineMedium)
                    Text("Continue crescendo no conhecimento da Palavra.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                GlassIconButton(Icons.Rounded.Notifications, "Notificações", onNotifications, badge = notifications.any { !it.read })
            }
        }

        item {
            GlassCard(
                Modifier.fillMaxWidth().background(
                    Brush.linearGradient(listOf(MaterialTheme.colorScheme.primary.copy(alpha = .1f), Gold.copy(alpha = .05f))),
                    RoundedCornerShape(24.dp)
                )
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("META SEMANAL", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.height(8.dp))
                        Text("4h30 de 7h", style = MaterialTheme.typography.headlineLarge)
                        Spacer(Modifier.height(5.dp))
                        Text("Mais 2h30 para completar a sua meta", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(16.dp))
                        LinearProgressIndicator(
                            progress = { .64f },
                            modifier = Modifier.fillMaxWidth().height(9.dp),
                            color = Gold,
                            trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = .08f),
                            strokeCap = androidx.compose.ui.graphics.StrokeCap.Round
                        )
                        Spacer(Modifier.height(12.dp))
                        TextButton(onClick = onProgress, contentPadding = PaddingValues(0.dp)) {
                            Text("Ver progresso")
                            Icon(Icons.Rounded.ArrowForward, null, Modifier.size(18.dp))
                        }
                    }
                    Spacer(Modifier.width(14.dp))
                    CircularProgress(.64f, "64%")
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MetricCard(Icons.Rounded.LocalFireDepartment, "Sequência", "7 dias", "Recorde: 12 dias", Modifier.weight(1f), Warning)
                MetricCard(Icons.Rounded.Style, "Revisões", "24", "5 para hoje", Modifier.weight(1f), Info)
            }
        }

        if (enrolled.isNotEmpty()) {
            item { SectionTitle("Continuar estudando", "Ver todos") { } }
            item {
                val (course, enrollment) = enrolled.first()
                GlassCard(Modifier.fillMaxWidth(), onClick = { onContinue(enrollment.lastLessonId ?: course.id) }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier.size(76.dp).background(Brush.linearGradient(listOf(Color(course.accent), NavyDeep)), RoundedCornerShape(20.dp)),
                            contentAlignment = Alignment.Center
                        ) { Icon(Icons.Rounded.AutoStories, null, tint = Color.White, modifier = Modifier.size(34.dp)) }
                        Spacer(Modifier.width(16.dp))
                        Column(Modifier.weight(1f)) {
                            Text(course.title, style = MaterialTheme.typography.titleMedium)
                            Text("Próxima aula disponível", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.height(10.dp))
                            LinearProgressIndicator(progress = { enrollment.progress }, modifier = Modifier.fillMaxWidth().height(7.dp), strokeCap = androidx.compose.ui.graphics.StrokeCap.Round)
                            Spacer(Modifier.height(6.dp))
                            Text("${(enrollment.progress * 100).toInt()}% concluído", style = MaterialTheme.typography.labelMedium)
                        }
                        Icon(Icons.Rounded.PlayCircle, "Continuar", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(38.dp))
                    }
                }
            }
        }

        item { SectionTitle("Para você", "Catálogo") { } }
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp), contentPadding = PaddingValues(end = 4.dp)) {
                items(featured) { course -> CourseCard(course, { onCourse(course.id) }, Modifier.width(302.dp)) }
            }
        }

        item { SectionTitle("Agenda") }
        item {
            GlassCard(Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(48.dp).background(Success.copy(alpha = .14f), RoundedCornerShape(16.dp)), contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.VideoCall, null, tint = Success)
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Aula ao vivo: Trindade", style = MaterialTheme.typography.titleMedium)
                        Text("Sábado, 19:00 • Sala virtual", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    StatusPill("Em 2 dias")
                }
            }
        }
    }
}
