package com.theoslms.app.features.student

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.theoslms.app.core.design.*
import com.theoslms.app.core.model.AppThemeMode
import com.theoslms.app.core.model.SessionUser
import com.theoslms.app.core.model.WeeklyActivity
import com.theoslms.app.core.util.CertificatePdfGenerator
import androidx.core.content.FileProvider
import com.theoslms.app.data.local.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun StudyScreen(
    courses: List<CourseEntity>,
    enrollments: List<EnrollmentEntity>,
    contentPadding: PaddingValues,
    onCourse: (String) -> Unit,
    onLesson: (String) -> Unit,
    onFlashcards: (String) -> Unit
) {
    val enrolled = enrollments.mapNotNull { e -> courses.firstOrNull { it.id == e.courseId }?.let { it to e } }
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp, contentPadding.calculateTopPadding() + 16.dp, 20.dp, contentPadding.calculateBottomPadding() + 100.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text("Meu estudo", style = MaterialTheme.typography.headlineLarge)
            Text("Retome aulas, revisões e metas.", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        item {
            GlassCard(Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(54.dp).background(Warning.copy(alpha = .14f), RoundedCornerShape(18.dp)), contentAlignment = Alignment.Center) { Icon(Icons.Rounded.Style, null, tint = Warning, modifier = Modifier.size(28.dp)) }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) { Text("Revisão diária", style = MaterialTheme.typography.titleMedium); Text("5 flashcards prontos", color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    FilledTonalButton(onClick = { enrolled.firstOrNull()?.first?.id?.let(onFlashcards) }) { Text("Revisar") }
                }
            }
        }
        item { SectionTitle("Cursos em andamento") }
        items(enrolled) { (course, enrollment) ->
            GlassCard(Modifier.fillMaxWidth(), onClick = { onCourse(course.id) }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(68.dp).background(Brush.linearGradient(listOf(Color(course.accent), NavyDeep)), RoundedCornerShape(20.dp)), contentAlignment = Alignment.Center) { Icon(Icons.Rounded.AutoStories, null, tint = Color.White) }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(course.title, style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(7.dp))
                        LinearProgressIndicator({ enrollment.progress }, Modifier.fillMaxWidth().height(7.dp), strokeCap = androidx.compose.ui.graphics.StrokeCap.Round)
                        Spacer(Modifier.height(5.dp))
                        Text("${(enrollment.progress * 100).toInt()}% concluído", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = { enrollment.lastLessonId?.let(onLesson) }) { Icon(Icons.Rounded.PlayCircle, "Continuar", modifier = Modifier.size(36.dp), tint = MaterialTheme.colorScheme.primary) }
                }
            }
        }
        if (enrolled.isEmpty()) item { AppEmptyState(Icons.Rounded.School, "Nenhum curso ativo", "Escolha um curso no catálogo para começar.") }
    }
}

@Composable
fun LibraryScreen(
    notes: List<NoteEntity>,
    contentPadding: PaddingValues,
    onDeleteNote: (String) -> Unit
) {
    var query by rememberSaveable { mutableStateOf("") }
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val tabs = listOf("Notas", "Artigos", "E-books", "Favoritos")
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp, contentPadding.calculateTopPadding() + 16.dp, 20.dp, contentPadding.calculateBottomPadding() + 100.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item { Text("Biblioteca", style = MaterialTheme.typography.headlineLarge); Text("Tudo o que guardou para estudar depois.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        item { OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth(), placeholder = { Text("Buscar na biblioteca") }, leadingIcon = { Icon(Icons.Rounded.Search, null) }, shape = RoundedCornerShape(18.dp), singleLine = true) }
        item { ScrollableTabRow(tab, containerColor = Color.Transparent, edgePadding = 0.dp) { tabs.forEachIndexed { index, title -> Tab(tab == index, { tab = index }, text = { Text(title) }) } } }
        when (tab) {
            0 -> {
                val filtered = notes.filter { query.isBlank() || it.title.contains(query, true) || it.body.contains(query, true) }
                items(filtered, key = { it.id }) { note ->
                    GlassCard(Modifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.Top) {
                            Box(Modifier.size(42.dp).background(Gold.copy(alpha = .14f), RoundedCornerShape(14.dp)), contentAlignment = Alignment.Center) { Icon(if (note.pinned) Icons.Rounded.PushPin else Icons.Rounded.StickyNote2, null, tint = Gold) }
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) { Text(note.title, style = MaterialTheme.typography.titleMedium); Text(note.body, maxLines = 3, overflow = TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.onSurfaceVariant); if (note.tags.isNotBlank()) Text(note.tags.replace(",", " • "), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(top = 8.dp)) }
                            IconButton(onClick = { onDeleteNote(note.id) }) { Icon(Icons.Rounded.DeleteOutline, "Excluir") }
                        }
                    }
                }
                if (filtered.isEmpty()) item { AppEmptyState(Icons.Rounded.NoteAdd, "Sem anotações", "As notas criadas nas aulas aparecerão aqui.") }
            }
            1 -> items(listOf("Como ler um texto no seu contexto", "Trindade: unidade e distinção", "Teologia que forma caráter")) { title -> ResourceCard(title, "Artigo • 8 min", Icons.Rounded.Article) }
            2 -> items(listOf("Guia de Hermenêutica", "Panorama da História da Igreja", "Vocabulário Grego Essencial")) { title -> ResourceCard(title, "E-book demonstrativo", Icons.Rounded.MenuBook) }
            else -> item { AppEmptyState(Icons.Rounded.BookmarkBorder, "Nenhum favorito", "Marque cursos, aulas e materiais para encontrá-los aqui.") }
        }
    }
}

@Composable
private fun ResourceCard(title: String, subtitle: String, icon: androidx.compose.ui.graphics.vector.ImageVector) {
    var open by rememberSaveable { mutableStateOf(false) }
    GlassCard(Modifier.fillMaxWidth(), onClick = { open = true }) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(50.dp).background(MaterialTheme.colorScheme.primary.copy(alpha = .12f), RoundedCornerShape(16.dp)), contentAlignment = Alignment.Center) { Icon(icon, null, tint = MaterialTheme.colorScheme.primary) }
            Spacer(Modifier.width(14.dp)); Column(Modifier.weight(1f)) { Text(title, style = MaterialTheme.typography.titleMedium); Text(subtitle, color = MaterialTheme.colorScheme.onSurfaceVariant) }; Icon(Icons.Rounded.ChevronRight, null)
        }
    }
    if (open) AlertDialog(
        onDismissRequest = { open = false },
        confirmButton = { TextButton(onClick = { open = false }) { Text("Fechar") } },
        icon = { Icon(icon, null) },
        title = { Text(title) },
        text = { Text("Conteúdo demonstrativo original da biblioteca Theos. Na versão conectada, esta área apresenta o texto completo, progresso de leitura, favoritos e materiais para download autorizados pela escola.") }
    )
}

@Composable
fun ProgressScreen(enrollments: List<EnrollmentEntity>, onBack: () -> Unit) {
    val average = if (enrollments.isEmpty()) 0 else (enrollments.map { it.progress }.average() * 100).toInt()
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 40.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item { TheosTopBar("Meu progresso", "Consistência, aprendizagem e conquistas.", onBack) }
        item {
            Row(Modifier.padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MetricCard(Icons.Rounded.Schedule, "Tempo total", "36h", "+4h esta semana", Modifier.weight(1f), Info)
                MetricCard(Icons.Rounded.School, "Cursos ativos", "${enrollments.size}", "$average% em média", Modifier.weight(1f), Success)
            }
        }
        item {
            GlassCard(Modifier.padding(horizontal = 20.dp).fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) { Column(Modifier.weight(1f)) { Text("Atividade semanal", style = MaterialTheme.typography.titleLarge); Text("Minutos estudados por dia", color = MaterialTheme.colorScheme.onSurfaceVariant) }; StatusPill("+18%") }
                Spacer(Modifier.height(12.dp))
                WeeklyLineChart(listOf(WeeklyActivity("S", 20), WeeklyActivity("T", 45), WeeklyActivity("Q", 32), WeeklyActivity("Q", 58), WeeklyActivity("S", 26), WeeklyActivity("S", 70), WeeklyActivity("D", 40)))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { listOf("S", "T", "Q", "Q", "S", "S", "D").forEach { Text(it, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) } }
            }
        }
        item {
            GlassCard(Modifier.padding(horizontal = 20.dp).fillMaxWidth()) {
                Text("Conquistas", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Achievement(Icons.Rounded.LocalFireDepartment, "7 dias", Warning, Modifier.weight(1f))
                    Achievement(Icons.Rounded.Quiz, "10 quizzes", Info, Modifier.weight(1f))
                    Achievement(Icons.Rounded.WorkspacePremium, "1 certificado", Gold, Modifier.weight(1f))
                }
            }
        }
        item {
            GlassCard(Modifier.padding(horizontal = 20.dp).fillMaxWidth()) {
                Text("Metas", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(14.dp))
                GoalRow("Estudar 7 horas", .64f, "4h30 / 7h")
                GoalRow("Concluir 12 aulas", .58f, "7 / 12")
                GoalRow("Revisar 40 flashcards", .75f, "30 / 40")
            }
        }
    }
}

@Composable
private fun Achievement(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, color: Color, modifier: Modifier) {
    Column(modifier.background(color.copy(alpha = .1f), RoundedCornerShape(18.dp)).padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally) { Icon(icon, null, tint = color, modifier = Modifier.size(28.dp)); Spacer(Modifier.height(8.dp)); Text(label, style = MaterialTheme.typography.labelLarge) }
}

@Composable
private fun GoalRow(title: String, progress: Float, value: String) {
    Column(Modifier.padding(vertical = 8.dp)) { Row { Text(title, Modifier.weight(1f), style = MaterialTheme.typography.labelLarge); Text(value, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }; Spacer(Modifier.height(7.dp)); LinearProgressIndicator({ progress }, Modifier.fillMaxWidth().height(7.dp), strokeCap = androidx.compose.ui.graphics.StrokeCap.Round) }
}

@Composable
fun CertificatesScreen(certificates: List<CertificateEntity>, courses: List<CourseEntity>, user: SessionUser, onBack: () -> Unit) {
    val context = LocalContext.current
    var feedback by rememberSaveable { mutableStateOf<String?>(null) }
    fun shareCertificate(certificate: CertificateEntity, courseName: String) {
        runCatching {
            val file = CertificatePdfGenerator.generate(context, user.name, courseName, "Instituto Bereano de Teologia", certificate.code)
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "Partilhar certificado"))
        }.onFailure { feedback = it.message ?: "Não foi possível gerar o certificado." }
    }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 36.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item { TheosTopBar("Certificados", "Documentos emitidos após a conclusão.", onBack) }
        feedback?.let { message -> item { Text(message, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(horizontal = 20.dp)) } }
        if (certificates.isEmpty()) item { AppEmptyState(Icons.Rounded.WorkspacePremium, "Nenhum certificado", "Conclua um curso e alcance a nota mínima para emitir o certificado.") }
        items(certificates) { certificate ->
            val course = courses.firstOrNull { it.id == certificate.courseId }
            val courseName = course?.title ?: "Curso concluído"
            GlassCard(Modifier.padding(horizontal = 20.dp).fillMaxWidth()) {
                Box(Modifier.fillMaxWidth().height(185.dp).background(Brush.linearGradient(listOf(NavyDeep, Navy)), RoundedCornerShape(18.dp))) {
                    Column(Modifier.padding(20.dp).align(Alignment.CenterStart)) { Text("CERTIFICADO", color = GoldSoft, style = MaterialTheme.typography.labelLarge); Spacer(Modifier.height(8.dp)); Text(courseName, color = Color.White, style = MaterialTheme.typography.headlineMedium); Text("Instituto Bereano de Teologia", color = Color.White.copy(alpha = .72f)) }
                    Icon(Icons.Rounded.WorkspacePremium, null, tint = GoldSoft, modifier = Modifier.size(62.dp).align(Alignment.CenterEnd).padding(end = 18.dp))
                }
                Spacer(Modifier.height(14.dp))
                Text("Código: ${certificate.code}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("Emitido em ${formatDate(certificate.issuedAt)}", style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    FilledTonalButton(onClick = { shareCertificate(certificate, courseName) }, Modifier.weight(1f)) { Icon(Icons.Rounded.PictureAsPdf, null); Spacer(Modifier.width(6.dp)); Text("Gerar PDF") }
                    OutlinedButton(onClick = { shareCertificate(certificate, courseName) }, Modifier.weight(1f)) { Icon(Icons.Rounded.Share, null); Spacer(Modifier.width(6.dp)); Text("Partilhar") }
                }
            }
        }
    }
}

@Composable
fun NotificationsScreen(notifications: List<NotificationEntity>, onBack: () -> Unit, onRead: (String) -> Unit) {
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 30.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item { TheosTopBar("Notificações", "Atualizações da sua jornada.", onBack) }
        items(notifications) { item ->
            GlassCard(Modifier.padding(horizontal = 20.dp).fillMaxWidth(), onClick = { onRead(item.id) }, padding = PaddingValues(16.dp)) {
                Row(verticalAlignment = Alignment.Top) {
                    Box(Modifier.size(42.dp).background(if (item.read) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.primary.copy(alpha = .14f), RoundedCornerShape(14.dp)), contentAlignment = Alignment.Center) { Icon(Icons.Rounded.Notifications, null, tint = if (item.read) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary) }
                    Spacer(Modifier.width(12.dp)); Column(Modifier.weight(1f)) { Text(item.title, fontWeight = if (item.read) FontWeight.Medium else FontWeight.Bold); Text(item.message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant); Text(formatDate(item.createdAt), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp)) }
                    if (!item.read) Box(Modifier.size(8.dp).background(Info, CircleShape))
                }
            }
        }
    }
}

@Composable
fun ProfileScreen(
    user: SessionUser,
    themeMode: AppThemeMode,
    contentPadding: PaddingValues,
    onTheme: (AppThemeMode) -> Unit,
    onCertificates: () -> Unit,
    onProgress: () -> Unit,
    onLogout: () -> Unit
) {
    var showTheme by rememberSaveable { mutableStateOf(false) }
    var dialog by rememberSaveable { mutableStateOf<String?>(null) }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(20.dp, contentPadding.calculateTopPadding() + 18.dp, 20.dp, contentPadding.calculateBottomPadding() + 100.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item { Text("Perfil", style = MaterialTheme.typography.headlineLarge) }
        item {
            GlassCard(Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(76.dp).background(Brush.linearGradient(listOf(MaterialTheme.colorScheme.primary, NavyDeep)), CircleShape), contentAlignment = Alignment.Center) { Text(user.name.split(' ').take(2).map { it.first() }.joinToString(""), color = Color.White, style = MaterialTheme.typography.headlineMedium) }
                    Spacer(Modifier.width(16.dp)); Column(Modifier.weight(1f)) { Text(user.name, style = MaterialTheme.typography.titleLarge); Text(user.email, color = MaterialTheme.colorScheme.onSurfaceVariant); Spacer(Modifier.height(6.dp)); StatusPill(user.role.label) }; IconButton(onClick = { dialog = "Editar perfil" }) { Icon(Icons.Rounded.Edit, "Editar") }
                }
            }
        }
        item { ProfileItem(Icons.Rounded.Insights, "Meu progresso", "Metas, atividade e conquistas", onProgress) }
        item { ProfileItem(Icons.Rounded.WorkspacePremium, "Certificados", "Documentos e validação", onCertificates) }
        item { ProfileItem(Icons.Rounded.DarkMode, "Aparência", when (themeMode) { AppThemeMode.SYSTEM -> "Seguir sistema"; AppThemeMode.LIGHT -> "Modo claro"; AppThemeMode.DARK -> "Modo escuro" }, { showTheme = true }) }
        item { ProfileItem(Icons.Rounded.Notifications, "Notificações", "Lembretes e preferências", { dialog = "Notificações" }) }
        item { ProfileItem(Icons.Rounded.Security, "Segurança", "Senha e sessões", { dialog = "Segurança" }) }
        item { ProfileItem(Icons.Rounded.HelpOutline, "Ajuda e suporte", "FAQ e contacto", { dialog = "Ajuda e suporte" }) }
        item { OutlinedButton(onClick = onLogout, Modifier.fillMaxWidth().height(52.dp), colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)) { Icon(Icons.Rounded.Logout, null); Spacer(Modifier.width(8.dp)); Text("Terminar sessão") } }
        item { Text("Theos LMS 1.0.0 • Modo demonstração", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.fillMaxWidth(), textAlign = androidx.compose.ui.text.style.TextAlign.Center) }
    }
    if (showTheme) AlertDialog(onDismissRequest = { showTheme = false }, confirmButton = { TextButton(onClick = { showTheme = false }) { Text("Fechar") } }, title = { Text("Aparência") }, text = { Column { AppThemeMode.entries.forEach { mode -> Row(Modifier.fillMaxWidth().clickable { onTheme(mode); showTheme = false }.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) { RadioButton(themeMode == mode, onClick = null); Spacer(Modifier.width(8.dp)); Text(when (mode) { AppThemeMode.SYSTEM -> "Seguir o sistema"; AppThemeMode.LIGHT -> "Modo claro"; AppThemeMode.DARK -> "Modo escuro (Liquid Glass)" }) } } } })
    dialog?.let { title ->
        AlertDialog(
            onDismissRequest = { dialog = null },
            confirmButton = { TextButton(onClick = { dialog = null }) { Text("Concluir") } },
            dismissButton = { TextButton(onClick = { dialog = null }) { Text("Cancelar") } },
            title = { Text(title) },
            text = {
                Text(when (title) {
                    "Editar perfil" -> "Na demonstração local, o perfil está protegido. Em produção, esta tela permite editar nome, telefone, fotografia e preferências com validação da escola."
                    "Notificações" -> "Lembretes de aulas, tarefas, flashcards, pagamentos e avisos institucionais podem ser configurados aqui."
                    "Segurança" -> "A sessão usa hash de senha e armazenamento local. A versão conectada adiciona redefinição por e-mail, MFA e gestão de dispositivos."
                    else -> "Central de suporte da escola, perguntas frequentes e contacto com a equipa administrativa."
                })
            }
        )
    }
}

@Composable
private fun ProfileItem(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, subtitle: String, onClick: () -> Unit) {
    GlassCard(Modifier.fillMaxWidth(), onClick = onClick, padding = PaddingValues(16.dp)) { Row(verticalAlignment = Alignment.CenterVertically) { Box(Modifier.size(42.dp).background(MaterialTheme.colorScheme.primary.copy(alpha = .11f), RoundedCornerShape(14.dp)), contentAlignment = Alignment.Center) { Icon(icon, null, tint = MaterialTheme.colorScheme.primary) }; Spacer(Modifier.width(12.dp)); Column(Modifier.weight(1f)) { Text(title, style = MaterialTheme.typography.titleMedium); Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }; Icon(Icons.Rounded.ChevronRight, null) } }
}

private fun formatDate(time: Long): String = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date(time))
