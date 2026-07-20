package com.theoslms.app.features.admin

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.theoslms.app.core.design.*
import com.theoslms.app.data.local.*
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private fun money(cents: Int): String = NumberFormat.getCurrencyInstance(Locale("pt", "MZ")).format(cents / 100.0)
private fun dateLabel(epoch: Long): String = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date(epoch))

@Composable
private fun OperationFeedback(state: ManagementActionState, onClear: () -> Unit) {
    val text = state.error ?: state.message ?: return
    val tint = if (state.error != null) MaterialTheme.colorScheme.error else Success
    Surface(Modifier.fillMaxWidth(), color = tint.copy(alpha = .12f), shape = RoundedCornerShape(16.dp)) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(if (state.error != null) Icons.Rounded.ErrorOutline else Icons.Rounded.CheckCircle, null, tint = tint)
            Spacer(Modifier.width(10.dp))
            Text(text, Modifier.weight(1f), color = tint)
            IconButton(onClick = onClear) { Icon(Icons.Rounded.Close, "Fechar") }
        }
    }
}

@Composable
private fun OperationHeader(title: String, subtitle: String, icon: ImageVector, action: (@Composable () -> Unit)? = null) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(52.dp).background(MaterialTheme.colorScheme.primary.copy(alpha = .13f), RoundedCornerShape(17.dp)), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.primary)
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.headlineMedium)
            Text(subtitle, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        action?.invoke()
    }
}

@Composable
fun OperationsHubScreen(contentPadding: PaddingValues, onNavigate: (String) -> Unit) {
    val items = listOf(
        Triple("admissions", "Admissões e matrículas", Icons.Rounded.HowToReg),
        Triple("tuition", "Mensalidades e faturas", Icons.Rounded.ReceiptLong),
        Triple("attendance", "Turmas e presença", Icons.Rounded.FactCheck),
        Triple("grades", "Notas e boletins", Icons.Rounded.Grading),
        Triple("videos", "Vídeos e materiais", Icons.Rounded.VideoLibrary),
        Triple("communications", "Responsáveis e avisos", Icons.Rounded.MarkEmailRead),
        Triple("coupons", "Cupons e bolsas", Icons.Rounded.ConfirmationNumber),
        Triple("integrations", "Integrações", Icons.Rounded.Hub),
        Triple("branding", "Marca da escola", Icons.Rounded.Palette)
    )
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp, contentPadding.calculateTopPadding() + 20.dp, 20.dp, contentPadding.calculateBottomPadding() + 100.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item { OperationHeader("Operações escolares", "Do pedido de matrícula ao boletim e à cobrança.", Icons.Rounded.AccountTree) }
        item {
            GlassCard(Modifier.fillMaxWidth()) {
                Text("Fluxo integrado", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(10.dp))
                Text("Admissão → matrícula → turma → presença → notas → faturação → certificado", color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(14.dp))
                LinearProgressIndicator(progress = { .82f }, Modifier.fillMaxWidth())
                Spacer(Modifier.height(7.dp))
                Text("Modo demonstração offline • preparado para API e gateways reais", style = MaterialTheme.typography.labelMedium)
            }
        }
        items(items) { item ->
            GlassCard(Modifier.fillMaxWidth(), onClick = { onNavigate(item.first) }, padding = PaddingValues(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(46.dp).background(MaterialTheme.colorScheme.secondaryContainer, RoundedCornerShape(15.dp)), contentAlignment = Alignment.Center) {
                        Icon(item.third, null, tint = MaterialTheme.colorScheme.onSecondaryContainer)
                    }
                    Spacer(Modifier.width(13.dp))
                    Text(item.second, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                    Icon(Icons.Rounded.ChevronRight, "Abrir")
                }
            }
        }
    }
}

@Composable
fun AdmissionsScreen(
    applications: List<AdmissionApplicationEntity>,
    courses: List<CourseEntity>,
    contentPadding: PaddingValues,
    state: ManagementActionState,
    onClear: () -> Unit,
    onReview: (String, Boolean) -> Unit
) {
    var selectedStatus by rememberSaveable { mutableStateOf("ALL") }
    val filtered = applications.filter { selectedStatus == "ALL" || it.status == selectedStatus }
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp, contentPadding.calculateTopPadding() + 20.dp, 20.dp, contentPadding.calculateBottomPadding() + 100.dp),
        verticalArrangement = Arrangement.spacedBy(13.dp)
    ) {
        item { OperationHeader("Admissões", "Analise inscrições e prepare contas de estudantes.", Icons.Rounded.HowToReg) }
        item { OperationFeedback(state, onClear) }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("ALL" to "Todas", "SUBMITTED" to "Novas", "UNDER_REVIEW" to "Em análise", "APPROVED" to "Aprovadas").forEach { pair ->
                    FilterChip(selectedStatus == pair.first, { selectedStatus = pair.first }, label = { Text(pair.second) })
                }
            }
        }
        items(filtered, key = { it.id }) { item ->
            val course = courses.firstOrNull { it.id == item.courseId }
            GlassCard(Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.Top) {
                    Box(Modifier.size(44.dp).background(MaterialTheme.colorScheme.primary.copy(alpha = .12f), RoundedCornerShape(14.dp)), contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.PersonAdd, null, tint = MaterialTheme.colorScheme.primary)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(item.applicantName, style = MaterialTheme.typography.titleMedium)
                        Text(item.email, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(course?.title ?: "Curso não encontrado", style = MaterialTheme.typography.bodyMedium)
                        Spacer(Modifier.height(8.dp))
                        StatusPill(item.status.replace('_', ' ').lowercase().replaceFirstChar(Char::uppercase), item.status == "APPROVED")
                    }
                }
                if (item.status in listOf("SUBMITTED", "UNDER_REVIEW")) {
                    Spacer(Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton({ onReview(item.id, false) }, Modifier.weight(1f)) { Text("Recusar") }
                        Button({ onReview(item.id, true) }, Modifier.weight(1f)) { Text("Aprovar") }
                    }
                }
            }
        }
        if (filtered.isEmpty()) item { AppEmptyState(Icons.Rounded.Inbox, "Nenhuma candidatura", "Novos formulários aparecerão aqui.") }
    }
}

@Composable
fun TuitionScreen(
    plans: List<TuitionPlanEntity>,
    invoices: List<InvoiceEntity>,
    users: List<UserEntity>,
    courses: List<CourseEntity>,
    contentPadding: PaddingValues,
    state: ManagementActionState,
    onClear: () -> Unit,
    onCreatePlan: (String, String, Int, Int, Int, () -> Unit) -> Unit,
    onCreateInvoice: (String, String, String?, String, Int, Long, () -> Unit) -> Unit,
    onMarkPaid: (String, String) -> Unit
) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var showPlan by rememberSaveable { mutableStateOf(false) }
    var showInvoice by rememberSaveable { mutableStateOf(false) }
    val revenue = invoices.filter { it.status == "PAID" }.sumOf { it.amountCents }
    val open = invoices.filter { it.status != "PAID" }.sumOf { it.amountCents }
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp, contentPadding.calculateTopPadding() + 20.dp, 20.dp, contentPadding.calculateBottomPadding() + 100.dp),
        verticalArrangement = Arrangement.spacedBy(13.dp)
    ) {
        item { OperationHeader("Mensalidades", "Planos, faturas, inadimplência e matrícula automática.", Icons.Rounded.ReceiptLong) {
            FloatingActionButton(onClick = { if (tab == 0) showInvoice = true else showPlan = true }) { Icon(Icons.Rounded.Add, "Adicionar") }
        } }
        item { OperationFeedback(state, onClear) }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricMiniCard("Recebido", money(revenue), Success, Modifier.weight(1f))
                MetricMiniCard("Em aberto", money(open), Warning, Modifier.weight(1f))
            }
        }
        item {
            TabRow(selectedTabIndex = tab) {
                Tab(tab == 0, { tab = 0 }, text = { Text("Faturas") })
                Tab(tab == 1, { tab = 1 }, text = { Text("Planos") })
            }
        }
        if (tab == 0) {
            items(invoices, key = { it.id }) { invoice ->
                val student = users.firstOrNull { it.id == invoice.userId }
                GlassCard(Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(invoice.number, style = MaterialTheme.typography.labelLarge)
                            Text(student?.name ?: "Estudante", style = MaterialTheme.typography.titleMedium)
                            Text("${invoice.description} • vence ${dateLabel(invoice.dueAt)}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(money(invoice.amountCents), fontWeight = FontWeight.Bold)
                            StatusPill(invoice.status, invoice.status == "PAID")
                        }
                    }
                    if (invoice.status != "PAID") {
                        Spacer(Modifier.height(12.dp))
                        Button({ onMarkPaid(invoice.id, "Pagamento manual") }, Modifier.fillMaxWidth()) { Icon(Icons.Rounded.CheckCircle, null); Spacer(Modifier.width(8.dp)); Text("Confirmar pagamento") }
                    }
                }
            }
        } else {
            items(plans, key = { it.id }) { plan ->
                GlassCard(Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.CalendarMonth, null, tint = Gold)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(plan.name, style = MaterialTheme.typography.titleMedium)
                            Text("${plan.billingCycle} • ${plan.installments} parcela(s)", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(money(plan.amountCents), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
    if (showPlan) TuitionPlanDialog({ showPlan = false }) { name, cycle, amount, installments, discount ->
        onCreatePlan(name, cycle, amount, installments, discount) { showPlan = false }
    }
    if (showInvoice) InvoiceDialog(users.filter { it.role == "STUDENT" }, courses, plans, { showInvoice = false }) { student, course, plan, description, amount ->
        onCreateInvoice(student, course, plan, description, amount, System.currentTimeMillis() + 7 * 86_400_000L) { showInvoice = false }
    }
}

@Composable
private fun MetricMiniCard(label: String, value: String, tint: Color, modifier: Modifier = Modifier) {
    GlassCard(modifier, padding = PaddingValues(14.dp)) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.titleLarge, color = tint)
    }
}

@Composable
private fun TuitionPlanDialog(onDismiss: () -> Unit, onSave: (String, String, Int, Int, Int) -> Unit) {
    var name by rememberSaveable { mutableStateOf("") }
    var amount by rememberSaveable { mutableStateOf("") }
    var cycle by rememberSaveable { mutableStateOf("MONTHLY") }
    var installments by rememberSaveable { mutableStateOf("12") }
    var discount by rememberSaveable { mutableStateOf("0") }
    AlertDialog(onDismissRequest = onDismiss, title = { Text("Novo plano") }, text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(name, { name = it }, label = { Text("Nome") })
            OutlinedTextField(amount, { amount = it.filter(Char::isDigit) }, label = { Text("Valor em MZN") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
            OutlinedTextField(cycle, { cycle = it.uppercase() }, label = { Text("Ciclo: MONTHLY ou ANNUAL") })
            OutlinedTextField(installments, { installments = it.filter(Char::isDigit) }, label = { Text("Parcelas") })
            OutlinedTextField(discount, { discount = it.filter(Char::isDigit) }, label = { Text("Desconto anual %") })
        }
    }, confirmButton = { Button({ onSave(name, cycle, (amount.toIntOrNull() ?: 0) * 100, installments.toIntOrNull() ?: 1, discount.toIntOrNull() ?: 0) }) { Text("Guardar") } }, dismissButton = { TextButton(onDismiss) { Text("Cancelar") } })
}

@Composable
private fun InvoiceDialog(users: List<UserEntity>, courses: List<CourseEntity>, plans: List<TuitionPlanEntity>, onDismiss: () -> Unit, onSave: (String, String, String?, String, Int) -> Unit) {
    var student by rememberSaveable { mutableStateOf(users.firstOrNull()?.id.orEmpty()) }
    var course by rememberSaveable { mutableStateOf(courses.firstOrNull()?.id.orEmpty()) }
    var plan by rememberSaveable { mutableStateOf(plans.firstOrNull()?.id.orEmpty()) }
    var description by rememberSaveable { mutableStateOf("Mensalidade") }
    var amount by rememberSaveable { mutableStateOf((plans.firstOrNull()?.amountCents?.div(100) ?: 200).toString()) }
    AlertDialog(onDismissRequest = onDismiss, title = { Text("Emitir fatura") }, text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SimpleDropdown("Estudante", student, users.map { it.id to it.name }) { student = it }
            SimpleDropdown("Curso", course, courses.map { it.id to it.title }) { course = it }
            SimpleDropdown("Plano", plan, plans.map { it.id to it.name }) { id -> plan = id; plans.firstOrNull { it.id == id }?.let { amount = (it.amountCents / 100).toString() } }
            OutlinedTextField(description, { description = it }, label = { Text("Descrição") })
            OutlinedTextField(amount, { amount = it.filter(Char::isDigit) }, label = { Text("Valor em MZN") })
        }
    }, confirmButton = { Button({ onSave(student, course, plan.takeIf { it.isNotBlank() }, description, (amount.toIntOrNull() ?: 0) * 100) }) { Text("Emitir") } }, dismissButton = { TextButton(onDismiss) { Text("Cancelar") } })
}

@Composable
fun AttendanceScreen(
    groups: List<ClassGroupEntity>,
    sessions: List<AttendanceSessionEntity>,
    records: List<AttendanceRecordEntity>,
    users: List<UserEntity>,
    courses: List<CourseEntity>,
    contentPadding: PaddingValues,
    state: ManagementActionState,
    onClear: () -> Unit,
    onCreateClass: (String, String, String, String, String, String, () -> Unit) -> Unit,
    onAddStudent: (String, String) -> Unit,
    onOpen: (String, String, () -> Unit) -> Unit,
    onMark: (String, String, String) -> Unit
) {
    var showClass by rememberSaveable { mutableStateOf(false) }
    var addToClass by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedSession by rememberSaveable { mutableStateOf(sessions.firstOrNull()?.id.orEmpty()) }
    val students = users.filter { it.role == "STUDENT" }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(20.dp, contentPadding.calculateTopPadding() + 20.dp, 20.dp, contentPadding.calculateBottomPadding() + 100.dp), verticalArrangement = Arrangement.spacedBy(13.dp)) {
        item { OperationHeader("Turmas e presença", "Chamada manual, atrasos e avisos automáticos.", Icons.Rounded.FactCheck) { FloatingActionButton({ showClass = true }) { Icon(Icons.Rounded.Add, "Nova turma") } } }
        item { OperationFeedback(state, onClear) }
        item {
            Text("Turmas", style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(8.dp))
            groups.forEach { group ->
                GlassCard(Modifier.fillMaxWidth().padding(bottom = 9.dp), padding = PaddingValues(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Groups, null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) { Text(group.name, fontWeight = FontWeight.SemiBold); Text(group.term, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                        IconButton({ addToClass = group.id }) { Icon(Icons.Rounded.PersonAdd, "Adicionar aluno") }
                        Button({ onOpen(group.id, "Hoje") { } }) { Text("Chamada") }
                    }
                }
            }
        }
        item {
            Text("Sessão de presença", style = MaterialTheme.typography.titleLarge)
            SimpleDropdown("Sessão", selectedSession, sessions.map { it.id to "${it.date} • ${groups.firstOrNull { g -> g.id == it.classId }?.name ?: it.classId}" }) { selectedSession = it }
        }
        items(students, key = { it.id }) { student ->
            val record = records.firstOrNull { it.sessionId == selectedSession && it.studentId == student.id }
            GlassCard(Modifier.fillMaxWidth(), padding = PaddingValues(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AvatarBubble(student.avatarSeed)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) { Text(student.name, fontWeight = FontWeight.SemiBold); Text(record?.status ?: "Não marcado", color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    listOf("PRESENT" to Icons.Rounded.Check, "LATE" to Icons.Rounded.Schedule, "ABSENT" to Icons.Rounded.Close).forEach { option ->
                        IconButton({ if (selectedSession.isNotBlank()) onMark(selectedSession, student.id, option.first) }) { Icon(option.second, option.first, tint = if (record?.status == option.first) MaterialTheme.colorScheme.primary else LocalContentColor.current) }
                    }
                }
            }
        }
    }
    if (showClass) ClassDialog(courses, users.filter { it.role == "TEACHER" }, { showClass = false }) { name, course, teacher, term, start, end -> onCreateClass(name, course, teacher, term, start, end) { showClass = false } }
    addToClass?.let { classId ->
        AddStudentDialog(students, { addToClass = null }) { studentId -> onAddStudent(classId, studentId); addToClass = null }
    }
}

@Composable
private fun AddStudentDialog(students: List<UserEntity>, onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var student by rememberSaveable { mutableStateOf(students.firstOrNull()?.id.orEmpty()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Adicionar aluno à turma") },
        text = { SimpleDropdown("Aluno", student, students.map { it.id to it.name }) { student = it } },
        confirmButton = { Button({ onSave(student) }, enabled = student.isNotBlank()) { Text("Adicionar") } },
        dismissButton = { TextButton(onDismiss) { Text("Cancelar") } }
    )
}

@Composable
private fun ClassDialog(courses: List<CourseEntity>, teachers: List<UserEntity>, onDismiss: () -> Unit, onSave: (String, String, String, String, String, String) -> Unit) {
    var name by rememberSaveable { mutableStateOf("") }
    var course by rememberSaveable { mutableStateOf(courses.firstOrNull()?.id.orEmpty()) }
    var teacher by rememberSaveable { mutableStateOf(teachers.firstOrNull()?.id.orEmpty()) }
    var term by rememberSaveable { mutableStateOf("2.º semestre 2026") }
    var start by rememberSaveable { mutableStateOf("2026-07-01") }
    var end by rememberSaveable { mutableStateOf("2026-12-18") }
    AlertDialog(onDismissRequest = onDismiss, title = { Text("Nova turma") }, text = { Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
        OutlinedTextField(name, { name = it }, label = { Text("Nome") }); SimpleDropdown("Curso", course, courses.map { it.id to it.title }) { course = it }; SimpleDropdown("Professor", teacher, teachers.map { it.id to it.name }) { teacher = it }; OutlinedTextField(term, { term = it }, label = { Text("Período") }); OutlinedTextField(start, { start = it }, label = { Text("Início") }); OutlinedTextField(end, { end = it }, label = { Text("Fim") })
    } }, confirmButton = { Button({ onSave(name, course, teacher, term, start, end) }) { Text("Criar") } }, dismissButton = { TextButton(onDismiss) { Text("Cancelar") } })
}

@Composable
fun GradesScreen(
    grades: List<GradeEntity>,
    groups: List<ClassGroupEntity>,
    users: List<UserEntity>,
    contentPadding: PaddingValues,
    state: ManagementActionState,
    onClear: () -> Unit,
    onSave: (String, String, String, Double, Double, String, String, () -> Unit) -> Unit
) {
    var show by rememberSaveable { mutableStateOf(false) }
    val students = users.filter { it.role == "STUDENT" }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(20.dp, contentPadding.calculateTopPadding() + 20.dp, 20.dp, contentPadding.calculateBottomPadding() + 100.dp), verticalArrangement = Arrangement.spacedBy(13.dp)) {
        item { OperationHeader("Notas e boletins", "Avaliações, médias e feedback do professor.", Icons.Rounded.Grading) { FloatingActionButton({ show = true }) { Icon(Icons.Rounded.Add, "Nova nota") } } }
        item { OperationFeedback(state, onClear) }
        items(grades, key = { it.id }) { grade ->
            val student = students.firstOrNull { it.id == grade.studentId }
            val percent = if (grade.maxScore > 0) grade.score / grade.maxScore else 0.0
            GlassCard(Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) { Text(grade.assessmentName, style = MaterialTheme.typography.titleMedium); Text("${student?.name ?: "Aluno"} • ${grade.term}", color = MaterialTheme.colorScheme.onSurfaceVariant); if (grade.feedback.isNotBlank()) Text(grade.feedback, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis) }
                    Text("${grade.score.toInt()}/${grade.maxScore.toInt()}", style = MaterialTheme.typography.titleLarge, color = if (percent >= .6) Success else MaterialTheme.colorScheme.error)
                }
            }
        }
    }
    if (show) GradeDialog(groups, students, { show = false }) { classId, studentId, assessment, score, max, term, feedback -> onSave(classId, studentId, assessment, score, max, term, feedback) { show = false } }
}

@Composable
private fun GradeDialog(groups: List<ClassGroupEntity>, students: List<UserEntity>, onDismiss: () -> Unit, onSave: (String, String, String, Double, Double, String, String) -> Unit) {
    var group by rememberSaveable { mutableStateOf(groups.firstOrNull()?.id.orEmpty()) }; var student by rememberSaveable { mutableStateOf(students.firstOrNull()?.id.orEmpty()) }; var assessment by rememberSaveable { mutableStateOf("") }; var score by rememberSaveable { mutableStateOf("") }; var max by rememberSaveable { mutableStateOf("20") }; var term by rememberSaveable { mutableStateOf("2.º semestre 2026") }; var feedback by rememberSaveable { mutableStateOf("") }
    AlertDialog(onDismissRequest = onDismiss, title = { Text("Registar nota") }, text = { Column(verticalArrangement = Arrangement.spacedBy(9.dp)) { SimpleDropdown("Turma", group, groups.map { it.id to it.name }) { group = it }; SimpleDropdown("Aluno", student, students.map { it.id to it.name }) { student = it }; OutlinedTextField(assessment, { assessment = it }, label = { Text("Avaliação") }); OutlinedTextField(score, { score = it }, label = { Text("Nota") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)); OutlinedTextField(max, { max = it }, label = { Text("Máximo") }); OutlinedTextField(term, { term = it }, label = { Text("Período") }); OutlinedTextField(feedback, { feedback = it }, label = { Text("Feedback") }, minLines = 2) } }, confirmButton = { Button({ onSave(group, student, assessment, score.toDoubleOrNull() ?: 0.0, max.toDoubleOrNull() ?: 20.0, term, feedback) }) { Text("Guardar") } }, dismissButton = { TextButton(onDismiss) { Text("Cancelar") } })
}

@Composable
fun VideosScreen(
    videos: List<VideoAssetEntity>,
    watchProgress: List<VideoWatchProgressEntity>,
    courses: List<CourseEntity>,
    contentPadding: PaddingValues,
    state: ManagementActionState,
    onClear: () -> Unit,
    onAdd: (String, String, String, String, () -> Unit) -> Unit,
    onAdvance: (String) -> Unit
) {
    var show by rememberSaveable { mutableStateOf(false) }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(20.dp, contentPadding.calculateTopPadding() + 20.dp, 20.dp, contentPadding.calculateBottomPadding() + 100.dp), verticalArrangement = Arrangement.spacedBy(13.dp)) {
        item { OperationHeader("Vídeos e materiais", "Upload, transcodificação, legendas e publicação.", Icons.Rounded.VideoLibrary) { FloatingActionButton({ show = true }) { Icon(Icons.Rounded.Upload, "Adicionar vídeo") } } }
        item { OperationFeedback(state, onClear) }
        items(videos, key = { it.id }) { video ->
            val analytics = watchProgress.filter { it.videoId == video.id }
            val completed = analytics.count { it.completed }
            val average = analytics.takeIf { it.isNotEmpty() }?.map { if (it.totalSeconds > 0) it.watchedSeconds * 100.0 / it.totalSeconds else 0.0 }?.average() ?: 0.0
            GlassCard(Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(52.dp).background(MaterialTheme.colorScheme.primary.copy(alpha = .12f), RoundedCornerShape(16.dp)), contentAlignment = Alignment.Center) { Icon(Icons.Rounded.Movie, null, tint = MaterialTheme.colorScheme.primary) }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(video.title, style = MaterialTheme.typography.titleMedium)
                        Text("${video.sourceType} • ${video.status}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("${analytics.size} visualizador(es) • $completed conclusão(ões) • média ${"%.0f".format(average)}%", style = MaterialTheme.typography.labelMedium)
                        Spacer(Modifier.height(7.dp)); LinearProgressIndicator(progress = { video.progressPercent / 100f }, Modifier.fillMaxWidth())
                    }
                    if (video.progressPercent < 100) IconButton({ onAdvance(video.id) }) { Icon(Icons.Rounded.Sync, "Avançar processamento") }
                }
            }
        }
    }
    if (show) VideoDialog(courses, { show = false }) { course, title, type, url -> onAdd(course, title, type, url) { show = false } }
}

@Composable
private fun VideoDialog(courses: List<CourseEntity>, onDismiss: () -> Unit, onSave: (String, String, String, String) -> Unit) {
    var course by rememberSaveable { mutableStateOf(courses.firstOrNull()?.id.orEmpty()) }
    var title by rememberSaveable { mutableStateOf("") }
    var type by rememberSaveable { mutableStateOf("UPLOAD") }
    var url by rememberSaveable { mutableStateOf("") }
    val context = LocalContext.current
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching { context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            url = uri.toString()
            if (title.isBlank()) title = uri.lastPathSegment?.substringAfterLast('/') ?: "Nova videoaula"
        }
    }
    AlertDialog(onDismissRequest = onDismiss, title = { Text("Adicionar vídeo") }, text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SimpleDropdown("Curso", course, courses.map { it.id to it.title }) { course = it }
            OutlinedTextField(title, { title = it }, label = { Text("Título") })
            SimpleDropdown("Origem", type, listOf("UPLOAD" to "Upload local", "YOUTUBE" to "YouTube não listado", "VIMEO" to "Vimeo")) { type = it }
            if (type == "UPLOAD") {
                OutlinedButton({ picker.launch(arrayOf("video/*")) }, Modifier.fillMaxWidth()) { Icon(Icons.Rounded.FolderOpen, null); Spacer(Modifier.width(8.dp)); Text(if (url.isBlank()) "Escolher vídeo" else "Vídeo selecionado") }
            } else {
                OutlinedTextField(url, { url = it }, label = { Text("URL privada") })
            }
        }
    }, confirmButton = { Button({ onSave(course, title, type, url) }, enabled = title.isNotBlank() && url.isNotBlank()) { Text("Adicionar") } }, dismissButton = { TextButton(onDismiss) { Text("Cancelar") } })
}

@Composable
fun CommunicationsScreen(
    notifications: List<ParentNotificationEntity>, guardians: List<GuardianEntity>, users: List<UserEntity>, contentPadding: PaddingValues,
    state: ManagementActionState, onClear: () -> Unit,
    onSend: (String, String?, String, String, String, () -> Unit) -> Unit
) {
    var show by rememberSaveable { mutableStateOf(false) }
    val students = users.filter { it.role == "STUDENT" }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(20.dp, contentPadding.calculateTopPadding() + 20.dp, 20.dp, contentPadding.calculateBottomPadding() + 100.dp), verticalArrangement = Arrangement.spacedBy(13.dp)) {
        item { OperationHeader("Comunicações", "E-mail, push e avisos aos responsáveis.", Icons.Rounded.MarkEmailRead) { FloatingActionButton({ show = true }) { Icon(Icons.Rounded.Send, "Enviar") } } }
        item { OperationFeedback(state, onClear) }
        items(notifications, key = { it.id }) { item ->
            GlassCard(Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.Top) {
                    Icon(Icons.Rounded.NotificationsActive, null, tint = Gold)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) { Text(item.title, style = MaterialTheme.typography.titleMedium); Text(item.message, color = MaterialTheme.colorScheme.onSurfaceVariant); Text("${item.channel} • ${item.status}", style = MaterialTheme.typography.labelMedium) }
                }
            }
        }
    }
    if (show) NotificationDialog(students, guardians, { show = false }) { student, guardian, title, message, channel -> onSend(student, guardian, title, message, channel) { show = false } }
}

@Composable
private fun NotificationDialog(students: List<UserEntity>, guardians: List<GuardianEntity>, onDismiss: () -> Unit, onSave: (String, String?, String, String, String) -> Unit) {
    var student by rememberSaveable { mutableStateOf(students.firstOrNull()?.id.orEmpty()) }; var guardian by rememberSaveable { mutableStateOf(guardians.firstOrNull()?.id.orEmpty()) }; var title by rememberSaveable { mutableStateOf("") }; var message by rememberSaveable { mutableStateOf("") }; var channel by rememberSaveable { mutableStateOf("EMAIL") }
    AlertDialog(onDismissRequest = onDismiss, title = { Text("Avisar responsável") }, text = { Column(verticalArrangement = Arrangement.spacedBy(9.dp)) { SimpleDropdown("Aluno", student, students.map { it.id to it.name }) { student = it }; SimpleDropdown("Responsável", guardian, guardians.map { it.id to it.name }) { guardian = it }; SimpleDropdown("Canal", channel, listOf("EMAIL" to "E-mail", "PUSH" to "Notificação", "SMS" to "SMS")) { channel = it }; OutlinedTextField(title, { title = it }, label = { Text("Título") }); OutlinedTextField(message, { message = it }, label = { Text("Mensagem") }, minLines = 3) } }, confirmButton = { Button({ onSave(student, guardian.takeIf { it.isNotBlank() }, title, message, channel) }) { Text("Enviar") } }, dismissButton = { TextButton(onDismiss) { Text("Cancelar") } })
}

@Composable
fun IntegrationsScreen(configs: List<IntegrationConfigEntity>, contentPadding: PaddingValues, state: ManagementActionState, onClear: () -> Unit, onToggle: (String) -> Unit) {
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(20.dp, contentPadding.calculateTopPadding() + 20.dp, 20.dp, contentPadding.calculateBottomPadding() + 100.dp), verticalArrangement = Arrangement.spacedBy(13.dp)) {
        item { OperationHeader("Integrações", "Pagamentos, vídeo, e-mail e sistemas escolares.", Icons.Rounded.Hub) }
        item { OperationFeedback(state, onClear) }
        items(configs, key = { it.id }) { config ->
            GlassCard(Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(46.dp).background(if (config.enabled) Success.copy(alpha = .13f) else MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(15.dp)), contentAlignment = Alignment.Center) { Icon(if (config.category == "PAYMENT") Icons.Rounded.Payments else if (config.category == "VIDEO") Icons.Rounded.VideoSettings else Icons.Rounded.AlternateEmail, null, tint = if (config.enabled) Success else MaterialTheme.colorScheme.onSurfaceVariant) }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) { Text(config.provider, style = MaterialTheme.typography.titleMedium); Text(config.credentialHint, color = MaterialTheme.colorScheme.onSurfaceVariant); Text(config.status, style = MaterialTheme.typography.labelMedium) }
                    Switch(config.enabled, { onToggle(config.id) })
                }
            }
        }
        item {
            GlassCard(Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Rounded.Security, null, tint = Warning); Spacer(Modifier.width(10.dp)); Text("O modo demo não armazena chaves reais. Em produção, credenciais devem ficar no servidor/secret manager.") }
            }
        }
    }
}

@Composable
private fun SimpleDropdown(label: String, selected: String, options: List<Pair<String, String>>, onSelect: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        OutlinedTextField(
            value = options.firstOrNull { it.first == selected }?.second ?: "Selecionar",
            onValueChange = {}, readOnly = true, label = { Text(label) },
            trailingIcon = { Icon(Icons.Rounded.ArrowDropDown, null) },
            modifier = Modifier.fillMaxWidth().clickable { expanded = true }
        )
        DropdownMenu(expanded, { expanded = false }) {
            options.forEach { option -> DropdownMenuItem({ Text(option.second) }, { onSelect(option.first); expanded = false }) }
        }
    }
}

@Composable
private fun AvatarBubble(seed: String) {
    Box(Modifier.size(42.dp).background(MaterialTheme.colorScheme.primary.copy(alpha = .13f), RoundedCornerShape(14.dp)), contentAlignment = Alignment.Center) { Text(seed.take(2), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary) }
}

@Composable
fun SchoolReportsScreen(
    payments: List<PaymentEntity>,
    invoices: List<InvoiceEntity>,
    attendance: List<AttendanceRecordEntity>,
    grades: List<GradeEntity>,
    contentPadding: PaddingValues
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val paid = invoices.count { it.status == "PAID" }
    val overdue = invoices.count { it.status == "OVERDUE" }
    val present = attendance.count { it.status == "PRESENT" }
    val absent = attendance.count { it.status == "ABSENT" }
    val gradeAverage = grades.takeIf { it.isNotEmpty() }?.map { (it.score / it.maxScore) * 100 }?.average() ?: 0.0
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp, contentPadding.calculateTopPadding() + 20.dp, 20.dp, contentPadding.calculateBottomPadding() + 100.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item { OperationHeader("Relatórios", "Indicadores financeiros, académicos e de frequência.", Icons.Rounded.Assessment) }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricMiniCard("Faturas pagas", "$paid", Success, Modifier.weight(1f))
                MetricMiniCard("Em atraso", "$overdue", Danger, Modifier.weight(1f))
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricMiniCard("Presenças", "$present", Info, Modifier.weight(1f))
                MetricMiniCard("Ausências", "$absent", Warning, Modifier.weight(1f))
            }
        }
        item {
            GlassCard(Modifier.fillMaxWidth()) {
                Text("Desempenho académico", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(12.dp))
                LinearProgressIndicator(progress = { (gradeAverage / 100.0).toFloat().coerceIn(0f, 1f) }, Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                Text("Média geral: ${"%.1f".format(gradeAverage)}%", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        item {
            GlassCard(Modifier.fillMaxWidth()) {
                Text("Exportação consolidada", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(8.dp))
                Text("Gera um CSV com pagamentos, faturas, presença e notas. O ficheiro pode ser partilhado com a contabilidade ou secretaria.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(14.dp))
                PremiumButton(
                    "Exportar CSV",
                    { com.theoslms.app.core.util.ReportShareService.exportAndShare(context, payments, invoices, attendance, grades) },
                    Modifier.fillMaxWidth(),
                    icon = Icons.Rounded.Download
                )
            }
        }
    }
}

@Composable
fun CouponsScreen(
    coupons: List<SchoolCouponEntity>,
    contentPadding: PaddingValues,
    state: ManagementActionState,
    onClear: () -> Unit,
    onCreate: (String, String, Int, Long, Int, () -> Unit) -> Unit
) {
    var show by rememberSaveable { mutableStateOf(false) }
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp, contentPadding.calculateTopPadding() + 20.dp, 20.dp, contentPadding.calculateBottomPadding() + 100.dp),
        verticalArrangement = Arrangement.spacedBy(13.dp)
    ) {
        item { OperationHeader("Cupons e bolsas", "Descontos por percentagem, valor fixo e campanhas.", Icons.Rounded.ConfirmationNumber) { FloatingActionButton({ show = true }) { Icon(Icons.Rounded.Add, "Novo cupom") } } }
        item { OperationFeedback(state, onClear) }
        items(coupons, key = { it.id }) { coupon ->
            GlassCard(Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(48.dp).background(Gold.copy(alpha = .15f), RoundedCornerShape(16.dp)), contentAlignment = Alignment.Center) { Icon(Icons.Rounded.LocalOffer, null, tint = Gold) }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(coupon.code, style = MaterialTheme.typography.titleMedium)
                        Text(if (coupon.discountType == "PERCENTAGE") "${coupon.value}% de desconto" else money(coupon.value), color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("${coupon.usedCount}/${coupon.maxUses} utilizações", style = MaterialTheme.typography.labelMedium)
                    }
                    StatusPill(if (coupon.active) "Ativo" else "Inativo", coupon.active)
                }
            }
        }
    }
    if (show) CouponDialog({ show = false }) { code, type, value, days, maxUses ->
        onCreate(code, type, value, System.currentTimeMillis() + days * 86_400_000L, maxUses) { show = false }
    }
}

@Composable
private fun CouponDialog(onDismiss: () -> Unit, onSave: (String, String, Int, Long, Int) -> Unit) {
    var code by rememberSaveable { mutableStateOf("") }
    var type by rememberSaveable { mutableStateOf("PERCENTAGE") }
    var value by rememberSaveable { mutableStateOf("") }
    var days by rememberSaveable { mutableStateOf("90") }
    var maxUses by rememberSaveable { mutableStateOf("100") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Novo cupom") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                OutlinedTextField(code, { code = it.uppercase() }, label = { Text("Código") })
                SimpleDropdown("Tipo", type, listOf("PERCENTAGE" to "Percentagem", "FIXED" to "Valor fixo em centavos")) { type = it }
                OutlinedTextField(value, { value = it.filter(Char::isDigit) }, label = { Text("Valor") })
                OutlinedTextField(days, { days = it.filter(Char::isDigit) }, label = { Text("Validade em dias") })
                OutlinedTextField(maxUses, { maxUses = it.filter(Char::isDigit) }, label = { Text("Máximo de utilizações") })
            }
        },
        confirmButton = { Button({ onSave(code, type, value.toIntOrNull() ?: 0, days.toLongOrNull() ?: 90L, maxUses.toIntOrNull() ?: 100) }) { Text("Criar") } },
        dismissButton = { TextButton(onDismiss) { Text("Cancelar") } }
    )
}
