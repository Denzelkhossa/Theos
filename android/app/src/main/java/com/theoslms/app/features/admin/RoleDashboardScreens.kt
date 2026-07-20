package com.theoslms.app.features.admin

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
import com.theoslms.app.core.model.UserRole
import com.theoslms.app.core.model.WeeklyActivity
import com.theoslms.app.data.local.CourseEntity
import com.theoslms.app.data.local.PaymentEntity
import com.theoslms.app.data.local.SchoolEntity
import com.theoslms.app.data.local.UserEntity

@Composable
fun RoleDashboardScreen(
    user: SessionUser,
    courses: List<CourseEntity>,
    users: List<UserEntity>,
    payments: List<PaymentEntity>,
    schools: List<SchoolEntity>,
    contentPadding: PaddingValues,
    onCourses: () -> Unit,
    onUsers: () -> Unit,
    onPayments: () -> Unit,
    onBranding: () -> Unit
) {
    when (user.role) {
        UserRole.STUDENT -> Unit
        UserRole.GUARDIAN -> GuardianDashboard(user, payments, contentPadding, onPayments)
        UserRole.TEACHER -> TeacherDashboard(user, courses, users, contentPadding, onCourses, onUsers)
        UserRole.SECRETARY -> SecretaryDashboard(user, users, courses, contentPadding, onUsers)
        UserRole.FINANCE -> FinanceDashboard(user, users, payments, contentPadding, onPayments)
        UserRole.SCHOOL_ADMIN, UserRole.SCHOOL_OWNER -> SchoolDashboard(user, courses, users, payments, contentPadding, onCourses, onUsers, onPayments, onBranding)
        UserRole.SUPER_ADMIN -> SuperAdminDashboard(user, schools, users, payments, contentPadding, onUsers, onPayments)
    }
}

@Composable
private fun DashboardHeader(user: SessionUser, eyebrow: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(eyebrow.uppercase(), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            Text("Olá, ${user.name.substringBefore(' ')}", style = MaterialTheme.typography.headlineLarge)
            Text(user.role.label, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Box(Modifier.size(52.dp).background(Brush.linearGradient(listOf(MaterialTheme.colorScheme.primary, NavyDeep)), CircleShape), contentAlignment = Alignment.Center) {
            Text(user.name.split(' ').take(2).map { it.first() }.joinToString(""), color = Color.White, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun GuardianDashboard(user: SessionUser, payments: List<PaymentEntity>, padding: PaddingValues, onPayments: () -> Unit) {
    val approved = payments.filter { it.status == "APPROVED" }.sumOf { it.amountCents }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(20.dp, padding.calculateTopPadding() + 18.dp, 20.dp, padding.calculateBottomPadding() + 100.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item { DashboardHeader(user, "Acompanhamento familiar") }
        item { GlassCard(Modifier.fillMaxWidth()) { Text("Resumo do estudante", style = MaterialTheme.typography.titleLarge); Text("Acompanhe avisos, frequência e situação financeira vinculados ao seu educando.", color = MaterialTheme.colorScheme.onSurfaceVariant) } }
        item { Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) { MetricCard(Icons.Rounded.FactCheck, "Frequência", "96%", "Período atual", Modifier.weight(1f), Success); MetricCard(Icons.Rounded.Grade, "Média", "8,4", "Últimas avaliações", Modifier.weight(1f), Info) } }
        item { Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) { MetricCard(Icons.Rounded.NotificationsActive, "Avisos", "3", "1 novo", Modifier.weight(1f), Warning); MetricCard(Icons.Rounded.ReceiptLong, "Pagamentos", formatMoney(approved), "Confirmados", Modifier.weight(1f), Gold) } }
        item { SectionTitle("Próximos compromissos") }
        items(listOf("Reunião de responsáveis — sexta-feira", "Avaliação de Teologia Sistemática", "Vencimento da próxima mensalidade")) { text ->
            GlassCard(Modifier.fillMaxWidth(), padding = PaddingValues(15.dp)) { Row(verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Rounded.Event, null, tint = MaterialTheme.colorScheme.primary); Spacer(Modifier.width(12.dp)); Text(text, Modifier.weight(1f)); Icon(Icons.Rounded.ChevronRight, null) } }
        }
    }
}

@Composable
private fun SecretaryDashboard(user: SessionUser, users: List<UserEntity>, courses: List<CourseEntity>, padding: PaddingValues, onUsers: () -> Unit) {
    val students = users.count { it.role == UserRole.STUDENT.name }
    val applicants = users.count { it.status == "INVITED" }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(20.dp, padding.calculateTopPadding() + 18.dp, 20.dp, padding.calculateBottomPadding() + 100.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item { DashboardHeader(user, "Secretaria acadêmica") }
        item { Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) { MetricCard(Icons.Rounded.Groups, "Alunos", "$students", "Cadastros ativos", Modifier.weight(1f), Info); MetricCard(Icons.Rounded.HowToReg, "Pendências", "$applicants", "Aguardando revisão", Modifier.weight(1f), Warning) } }
        item { Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) { MetricCard(Icons.Rounded.Class, "Turmas", "${courses.size}", "Operação atual", Modifier.weight(1f), Success); MetricCard(Icons.Rounded.FactCheck, "Chamadas", "4", "Hoje", Modifier.weight(1f), Gold) } }
        item { SectionTitle("Ações prioritárias", "Abrir alunos", onUsers) }
        items(listOf("Revisar documentos de matrícula", "Confirmar transferências pendentes", "Enviar aviso sobre o calendário letivo")) { text ->
            GlassCard(Modifier.fillMaxWidth(), padding = PaddingValues(15.dp)) { Row(verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Rounded.AssignmentTurnedIn, null, tint = MaterialTheme.colorScheme.primary); Spacer(Modifier.width(12.dp)); Text(text, Modifier.weight(1f)); Icon(Icons.Rounded.ChevronRight, null) } }
        }
    }
}

@Composable
private fun TeacherDashboard(user: SessionUser, courses: List<CourseEntity>, users: List<UserEntity>, padding: PaddingValues, onCourses: () -> Unit, onUsers: () -> Unit) {
    val students = users.count { it.role == UserRole.STUDENT.name }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(20.dp, padding.calculateTopPadding() + 18.dp, 20.dp, padding.calculateBottomPadding() + 100.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item { DashboardHeader(user, "Painel do professor") }
        item { Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) { MetricCard(Icons.Rounded.VideoLibrary, "Cursos atribuídos", "${courses.size}", "1 em edição", Modifier.weight(1f), Info); MetricCard(Icons.Rounded.Groups, "Estudantes", "$students", "+12 este mês", Modifier.weight(1f), Success) } }
        item { Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) { MetricCard(Icons.Rounded.Assignment, "Por corrigir", "8", "3 com prazo hoje", Modifier.weight(1f), Warning); MetricCard(Icons.Rounded.Grade, "Média das turmas", "84%", "+4% no período", Modifier.weight(1f), Gold) } }
        item {
            GlassCard(Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) { Column(Modifier.weight(1f)) { Text("Engajamento das turmas", style = MaterialTheme.typography.titleLarge); Text("Minutos estudados nos últimos 7 dias", color = MaterialTheme.colorScheme.onSurfaceVariant) }; StatusPill("+11%") }
                WeeklyLineChart(listOf(WeeklyActivity("S", 180), WeeklyActivity("T", 240), WeeklyActivity("Q", 220), WeeklyActivity("Q", 310), WeeklyActivity("S", 275), WeeklyActivity("S", 350), WeeklyActivity("D", 290)))
            }
        }
        item { SectionTitle("Ações rápidas") }
        item { Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) { QuickAction(Icons.Rounded.AddCircle, "Nova aula", Info, Modifier.weight(1f), onCourses); QuickAction(Icons.Rounded.AssignmentAdd, "Criar tarefa", Warning, Modifier.weight(1f), {}); QuickAction(Icons.Rounded.Campaign, "Aviso", Success, Modifier.weight(1f), {}) } }
        item { SectionTitle("Próximas atividades", "Ver alunos", onUsers) }
        items(listOf("Corrigir trabalhos de Cristologia", "Aula ao vivo: A Trindade", "Publicar material de Soteriologia")) { text ->
            GlassCard(Modifier.fillMaxWidth(), padding = PaddingValues(15.dp)) { Row(verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Rounded.EventNote, null, tint = MaterialTheme.colorScheme.primary); Spacer(Modifier.width(12.dp)); Text(text, Modifier.weight(1f)); Icon(Icons.Rounded.ChevronRight, null) } }
        }
    }
}

@Composable
private fun SchoolDashboard(user: SessionUser, courses: List<CourseEntity>, users: List<UserEntity>, payments: List<PaymentEntity>, padding: PaddingValues, onCourses: () -> Unit, onUsers: () -> Unit, onPayments: () -> Unit, onBranding: () -> Unit) {
    val revenue = payments.filter { it.status == "APPROVED" }.sumOf { it.amountCents }
    val students = users.count { it.role == UserRole.STUDENT.name }
    val teachers = users.count { it.role == UserRole.TEACHER.name }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(20.dp, padding.calculateTopPadding() + 18.dp, 20.dp, padding.calculateBottomPadding() + 100.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item { DashboardHeader(user, "Instituto Bereano de Teologia") }
        item { GlassCard(Modifier.fillMaxWidth()) { Row(verticalAlignment = Alignment.CenterVertically) { Column(Modifier.weight(1f)) { Text("Receita do mês", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant); Text(formatMoney(revenue), style = MaterialTheme.typography.displaySmall); Text("+18,4% em relação ao mês passado", color = Success, style = MaterialTheme.typography.labelMedium) }; Box(Modifier.size(66.dp).background(Success.copy(alpha = .14f), RoundedCornerShape(22.dp)), contentAlignment = Alignment.Center) { Icon(Icons.Rounded.TrendingUp, null, tint = Success, modifier = Modifier.size(34.dp)) } } } }
        item { Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) { MetricCard(Icons.Rounded.Groups, "Alunos ativos", "$students", "+23 no mês", Modifier.weight(1f), Info); MetricCard(Icons.Rounded.VideoLibrary, "Cursos", "${courses.size}", "${courses.count { it.status == "PUBLISHED" }} publicados", Modifier.weight(1f), Gold) } }
        item { Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) { MetricCard(Icons.Rounded.CoPresent, "Professores", "$teachers", "Equipe académica", Modifier.weight(1f), Success); MetricCard(Icons.Rounded.TaskAlt, "Conclusão média", "68%", "+6% no trimestre", Modifier.weight(1f), Warning) } }
        item { GlassCard(Modifier.fillMaxWidth()) { Row(verticalAlignment = Alignment.CenterVertically) { Column(Modifier.weight(1f)) { Text("Matrículas", style = MaterialTheme.typography.titleLarge); Text("Evolução semanal", color = MaterialTheme.colorScheme.onSurfaceVariant) }; Surface(color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = .7f), shape = RoundedCornerShape(12.dp)) { Text("Últimos 7 dias", style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)) } }; WeeklyLineChart(listOf(WeeklyActivity("S", 8), WeeklyActivity("T", 12), WeeklyActivity("Q", 10), WeeklyActivity("Q", 19), WeeklyActivity("S", 16), WeeklyActivity("S", 22), WeeklyActivity("D", 18))) } }
        item { SectionTitle("Ações rápidas") }
        item { LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) { item { QuickAction(Icons.Rounded.Add, "Novo curso", Info, Modifier.width(130.dp), onCourses) }; item { QuickAction(Icons.Rounded.PersonAdd, "Convidar", Success, Modifier.width(130.dp), onUsers) }; item { QuickAction(Icons.Rounded.ReceiptLong, "Pagamentos", Warning, Modifier.width(130.dp), onPayments) }; item { QuickAction(Icons.Rounded.Palette, "Marca", Gold, Modifier.width(130.dp), onBranding) } } }
        item { SectionTitle("Cursos em destaque", "Gerir cursos", onCourses) }
        items(courses.take(3)) { course ->
            GlassCard(Modifier.fillMaxWidth(), padding = PaddingValues(15.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) { Box(Modifier.size(48.dp).background(Color(course.accent).copy(alpha = .16f), RoundedCornerShape(15.dp)), contentAlignment = Alignment.Center) { Icon(Icons.Rounded.AutoStories, null, tint = Color(course.accent)) }; Spacer(Modifier.width(12.dp)); Column(Modifier.weight(1f)) { Text(course.title, style = MaterialTheme.typography.titleMedium); Text("${course.studentsCount} alunos • ${course.rating} estrelas", color = MaterialTheme.colorScheme.onSurfaceVariant) }; StatusPill(course.status.lowercase().replaceFirstChar { it.uppercase() }) }
            }
        }
    }
}

@Composable
private fun FinanceDashboard(user: SessionUser, users: List<UserEntity>, payments: List<PaymentEntity>, padding: PaddingValues, onPayments: () -> Unit) {
    val approved = payments.filter { it.status == "APPROVED" }
    val revenue = approved.sumOf { it.amountCents }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(20.dp, padding.calculateTopPadding() + 18.dp, 20.dp, padding.calculateBottomPadding() + 100.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item { DashboardHeader(user, "Operações financeiras") }
        item { GlassCard(Modifier.fillMaxWidth()) { Text("Receita processada", color = MaterialTheme.colorScheme.onSurfaceVariant); Text(formatMoney(revenue), style = MaterialTheme.typography.displaySmall); Spacer(Modifier.height(10.dp)); LinearProgressIndicator({ .82f }, Modifier.fillMaxWidth().height(8.dp), strokeCap = androidx.compose.ui.graphics.StrokeCap.Round); Text("82% da meta mensal", style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(top = 7.dp)) } }
        item { Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) { MetricCard(Icons.Rounded.CheckCircle, "Aprovados", "${approved.size}", "Transações", Modifier.weight(1f), Success); MetricCard(Icons.Rounded.PendingActions, "Pendentes", "${payments.count { it.status == "PENDING" }}", "Requer atenção", Modifier.weight(1f), Warning) } }
        item { Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) { MetricCard(Icons.Rounded.PersonOff, "Inadimplentes", "4", "2 novos", Modifier.weight(1f), Danger); MetricCard(Icons.Rounded.ConfirmationNumber, "Cupons usados", "18", "Neste mês", Modifier.weight(1f), Info) } }
        item { SectionTitle("Últimas transações", "Ver todas", onPayments) }
        items(payments.take(5)) { payment -> TransactionRow(payment, users.firstOrNull { it.id == payment.userId }?.name ?: "Estudante") }
    }
}

@Composable
private fun SuperAdminDashboard(user: SessionUser, schools: List<SchoolEntity>, users: List<UserEntity>, payments: List<PaymentEntity>, padding: PaddingValues, onUsers: () -> Unit, onPayments: () -> Unit) {
    val revenue = payments.sumOf { it.amountCents }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(20.dp, padding.calculateTopPadding() + 18.dp, 20.dp, padding.calculateBottomPadding() + 100.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item { DashboardHeader(user, "Plataforma Theos") }
        item { Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) { MetricCard(Icons.Rounded.Domain, "Escolas", "${schools.size}", "${schools.count { it.isActive }} ativas", Modifier.weight(1f), Info); MetricCard(Icons.Rounded.Groups, "Utilizadores", "${users.size}", "Em todos os tenants", Modifier.weight(1f), Success) } }
        item { Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) { MetricCard(Icons.Rounded.Payments, "MRR demo", formatMoney(revenue), "+12,8%", Modifier.weight(1f), Gold); MetricCard(Icons.Rounded.TrendingDown, "Churn", "1,7%", "−0,3%", Modifier.weight(1f), Warning) } }
        item { GlassCard(Modifier.fillMaxWidth()) { Row { Column(Modifier.weight(1f)) { Text("Crescimento da plataforma", style = MaterialTheme.typography.titleLarge); Text("Novas escolas e receita recorrente", color = MaterialTheme.colorScheme.onSurfaceVariant) }; StatusPill("Saudável") }; WeeklyLineChart(listOf(WeeklyActivity("Jan", 20), WeeklyActivity("Fev", 28), WeeklyActivity("Mar", 38), WeeklyActivity("Abr", 46), WeeklyActivity("Mai", 61), WeeklyActivity("Jun", 78), WeeklyActivity("Jul", 92))) } }
        item { SectionTitle("Escolas recentes") }
        items(schools) { school -> GlassCard(Modifier.fillMaxWidth(), padding = PaddingValues(15.dp)) { Row(verticalAlignment = Alignment.CenterVertically) { Box(Modifier.size(48.dp).background(MaterialTheme.colorScheme.primary.copy(alpha = .12f), RoundedCornerShape(15.dp)), contentAlignment = Alignment.Center) { Icon(Icons.Rounded.Domain, null, tint = MaterialTheme.colorScheme.primary) }; Spacer(Modifier.width(12.dp)); Column(Modifier.weight(1f)) { Text(school.name, style = MaterialTheme.typography.titleMedium); Text("Plano ${school.plan} • ${school.slug}.theos.demo", color = MaterialTheme.colorScheme.onSurfaceVariant) }; StatusPill(if (school.isActive) "Ativa" else "Suspensa", school.isActive) } } }
        item { Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) { PremiumButton("Utilizadores", onUsers, Modifier.weight(1f), icon = Icons.Rounded.Groups); OutlinedButton(onPayments, Modifier.weight(1f).height(54.dp), shape = RoundedCornerShape(18.dp)) { Icon(Icons.Rounded.ReceiptLong, null); Spacer(Modifier.width(8.dp)); Text("Faturação") } } }
    }
}

@Composable
private fun QuickAction(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, color: Color, modifier: Modifier, onClick: () -> Unit) {
    GlassCard(modifier, onClick = onClick, padding = PaddingValues(14.dp)) { Box(Modifier.size(42.dp).background(color.copy(alpha = .14f), RoundedCornerShape(14.dp)), contentAlignment = Alignment.Center) { Icon(icon, null, tint = color) }; Spacer(Modifier.height(10.dp)); Text(label, style = MaterialTheme.typography.labelLarge) }
}

@Composable
fun TransactionRow(payment: PaymentEntity, studentName: String) {
    GlassCard(Modifier.fillMaxWidth(), padding = PaddingValues(15.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(44.dp).background(if (payment.status == "APPROVED") Success.copy(alpha = .12f) else Warning.copy(alpha = .12f), RoundedCornerShape(15.dp)), contentAlignment = Alignment.Center) { Icon(Icons.Rounded.ReceiptLong, null, tint = if (payment.status == "APPROVED") Success else Warning) }
            Spacer(Modifier.width(12.dp)); Column(Modifier.weight(1f)) { Text(studentName, style = MaterialTheme.typography.titleMedium); Text(payment.method, color = MaterialTheme.colorScheme.onSurfaceVariant) }; Column(horizontalAlignment = Alignment.End) { Text(formatMoney(payment.amountCents), fontWeight = FontWeight.Bold); StatusPill(payment.status.lowercase().replaceFirstChar { it.uppercase() }, payment.status == "APPROVED") }
        }
    }
}
