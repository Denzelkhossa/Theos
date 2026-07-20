package com.theoslms.app.features.admin

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.theoslms.app.core.design.*
import com.theoslms.app.core.model.SessionUser
import com.theoslms.app.core.model.UserRole
import com.theoslms.app.data.local.CourseEntity
import com.theoslms.app.data.local.PaymentEntity
import com.theoslms.app.data.local.SchoolEntity
import com.theoslms.app.data.local.UserEntity

@Composable
private fun ManagementFeedback(state: ManagementActionState, onClear: () -> Unit) {
    if (state.message != null || state.error != null) {
        val text = state.error ?: state.message.orEmpty()
        val color = if (state.error != null) MaterialTheme.colorScheme.error else Success
        Surface(color = color.copy(alpha = .12f), shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
            Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(if (state.error != null) Icons.Rounded.ErrorOutline else Icons.Rounded.CheckCircle, null, tint = color)
                Spacer(Modifier.width(10.dp)); Text(text, Modifier.weight(1f), color = color)
                IconButton(onClick = onClear) { Icon(Icons.Rounded.Close, "Fechar") }
            }
        }
    }
}

@Composable
fun ManageCoursesScreen(
    courses: List<CourseEntity>,
    contentPadding: PaddingValues,
    canEdit: Boolean,
    actionState: ManagementActionState,
    onClearFeedback: () -> Unit,
    onCreate: (String, String, String, Int, Boolean, () -> Unit) -> Unit
) {
    var query by rememberSaveable { mutableStateOf("") }
    var status by rememberSaveable { mutableStateOf("ALL") }
    var showCreate by rememberSaveable { mutableStateOf(false) }
    var selected by remember { mutableStateOf<CourseEntity?>(null) }
    val filtered = courses.filter {
        (status == "ALL" || it.status == status) && (query.isBlank() || it.title.contains(query, true))
    }
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp, contentPadding.calculateTopPadding() + 18.dp, 20.dp, contentPadding.calculateBottomPadding() + 100.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) { Text("Gestão de cursos", style = MaterialTheme.typography.headlineLarge); Text("Currículo, publicação e desempenho.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
                if (canEdit) FloatingActionButton(onClick = { showCreate = true }, containerColor = MaterialTheme.colorScheme.primary) { Icon(Icons.Rounded.Add, "Novo curso", tint = Color.White) }
            }
        }
        item { ManagementFeedback(actionState, onClearFeedback) }
        item {
            OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth(), placeholder = { Text("Buscar curso") }, leadingIcon = { Icon(Icons.Rounded.Search, null) }, trailingIcon = { if (query.isNotBlank()) IconButton(onClick = { query = "" }) { Icon(Icons.Rounded.Close, "Limpar") } }, shape = RoundedCornerShape(18.dp), singleLine = true)
        }
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(listOf("ALL" to "Todos ${courses.size}", "PUBLISHED" to "Publicados ${courses.count { it.status == "PUBLISHED" }}", "DRAFT" to "Rascunhos ${courses.count { it.status == "DRAFT" }}")) { item ->
                    FilterChip(selected = status == item.first, onClick = { status = item.first }, label = { Text(item.second) })
                }
            }
        }
        items(filtered, key = { it.id }) { course ->
            GlassCard(Modifier.fillMaxWidth(), onClick = { selected = course }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(68.dp).background(Brush.linearGradient(listOf(Color(course.accent), NavyDeep)), RoundedCornerShape(20.dp)), contentAlignment = Alignment.Center) { Icon(Icons.Rounded.AutoStories, null, tint = Color.White, modifier = Modifier.size(30.dp)) }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(course.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("${course.studentsCount} alunos • ${course.durationHours}h", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(7.dp)); StatusPill(course.status.lowercase().replaceFirstChar { it.uppercase() }, course.status == "PUBLISHED")
                    }
                    Icon(Icons.Rounded.ChevronRight, "Detalhes")
                }
            }
        }
        if (filtered.isEmpty()) item { AppEmptyState(Icons.Rounded.SearchOff, "Nenhum curso", "Altere os filtros ou crie um novo curso.") }
    }
    if (showCreate) CourseBuilderDialog(
        loading = actionState.loading,
        onDismiss = { showCreate = false },
        onSave = { title, description, category, price, certificate -> onCreate(title, description, category, price, certificate) { showCreate = false } }
    )
    selected?.let { course ->
        AlertDialog(
            onDismissRequest = { selected = null },
            confirmButton = { TextButton(onClick = { selected = null }) { Text("Fechar") } },
            icon = { Icon(Icons.Rounded.AutoStories, null) },
            title = { Text(course.title) },
            text = { Text("Estado: ${course.status}\nCategoria: ${course.category}\nCarga horária: ${course.durationHours}h\nAlunos: ${course.studentsCount}\n\nO editor de módulos, aulas e avaliações usa o mesmo domínio e sincroniza com a API multi-tenant na variante cloud.") }
        )
    }
}

@Composable
private fun CourseBuilderDialog(
    loading: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, String, String, Int, Boolean) -> Unit
) {
    var step by rememberSaveable { mutableIntStateOf(0) }
    var title by rememberSaveable { mutableStateOf("") }
    var description by rememberSaveable { mutableStateOf("") }
    var category by rememberSaveable { mutableStateOf("") }
    var price by rememberSaveable { mutableStateOf("0") }
    var certificate by rememberSaveable { mutableStateOf(true) }
    val steps = listOf("Informações", "Currículo", "Preço", "Publicação")
    AlertDialog(
        onDismissRequest = { if (!loading) onDismiss() },
        title = { Text("Novo curso • ${steps[step]}") },
        text = {
            Column {
                LinearProgressIndicator(progress = { (step + 1f) / steps.size }, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(16.dp))
                when (step) {
                    0 -> {
                        OutlinedTextField(title, { title = it }, Modifier.fillMaxWidth(), label = { Text("Título do curso") })
                        Spacer(Modifier.height(10.dp)); OutlinedTextField(description, { description = it }, Modifier.fillMaxWidth(), label = { Text("Descrição") }, minLines = 3)
                        Spacer(Modifier.height(10.dp)); OutlinedTextField(category, { category = it }, Modifier.fillMaxWidth(), label = { Text("Categoria") })
                    }
                    1 -> {
                        Text("Estrutura inicial")
                        Spacer(Modifier.height(10.dp))
                        listOf("Módulo 1 — Introdução", "Aula 1 — Apresentação", "Quiz inicial").forEachIndexed { index, value ->
                            Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) { Box(Modifier.size(30.dp).background(MaterialTheme.colorScheme.primary.copy(alpha = .12f), RoundedCornerShape(9.dp)), contentAlignment = Alignment.Center) { Text("${index + 1}") }; Spacer(Modifier.width(10.dp)); Text(value) }
                        }
                        Text("Após guardar, módulos e aulas podem ser organizados no editor do curso.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    2 -> {
                        OutlinedTextField(price, { price = it.filter(Char::isDigit) }, Modifier.fillMaxWidth(), label = { Text("Preço") }, prefix = { Text("MZN ") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                        Spacer(Modifier.height(8.dp)); Row(verticalAlignment = Alignment.CenterVertically) { Switch(certificate, { certificate = it }); Spacer(Modifier.width(8.dp)); Text("Emitir certificado") }
                    }
                    else -> Text("O curso será guardado como rascunho. A equipa poderá rever o conteúdo antes de publicar.")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { if (step == steps.lastIndex) onSave(title, description, category, (price.toIntOrNull() ?: 0) * 100, certificate) else step++ },
                enabled = !loading && (step != 0 || (title.length >= 4 && description.length >= 12 && category.isNotBlank()))
            ) { Text(if (loading) "A guardar…" else if (step == steps.lastIndex) "Guardar rascunho" else "Continuar") }
        },
        dismissButton = { TextButton(onClick = { if (step > 0) step-- else onDismiss() }, enabled = !loading) { Text(if (step > 0) "Voltar" else "Cancelar") } }
    )
}

@Composable
fun ManageUsersScreen(
    users: List<UserEntity>,
    currentUser: SessionUser,
    contentPadding: PaddingValues,
    actionState: ManagementActionState,
    onClearFeedback: () -> Unit,
    onInvite: (String, String, UserRole, () -> Unit) -> Unit
) {
    var query by rememberSaveable { mutableStateOf("") }
    var selectedRole by rememberSaveable { mutableStateOf("Todos") }
    var showInvite by rememberSaveable { mutableStateOf(false) }
    var selected by remember { mutableStateOf<UserEntity?>(null) }
    val roles = listOf("Todos", "STUDENT", "TEACHER", "SCHOOL_ADMIN", "FINANCE")
    val filtered = users.filter { (selectedRole == "Todos" || it.role == selectedRole) && (query.isBlank() || it.name.contains(query, true) || it.email.contains(query, true)) }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(20.dp, contentPadding.calculateTopPadding() + 18.dp, 20.dp, contentPadding.calculateBottomPadding() + 100.dp), verticalArrangement = Arrangement.spacedBy(13.dp)) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) { Text(if (currentUser.role == UserRole.TEACHER) "Meus alunos" else "Pessoas e equipa", style = MaterialTheme.typography.headlineLarge); Text("Perfis, convites e permissões.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
                if (currentUser.role != UserRole.TEACHER) FloatingActionButton(onClick = { showInvite = true }) { Icon(Icons.Rounded.PersonAdd, "Convidar") }
            }
        }
        item { ManagementFeedback(actionState, onClearFeedback) }
        item { OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth(), placeholder = { Text("Buscar por nome ou e-mail") }, leadingIcon = { Icon(Icons.Rounded.Search, null) }, shape = RoundedCornerShape(18.dp), singleLine = true) }
        item { LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) { items(roles) { role -> FilterChip(selectedRole == role, { selectedRole = role }, label = { Text(if (role == "Todos") role else runCatching { UserRole.valueOf(role).label }.getOrDefault(role)) }) } } }
        items(filtered, key = { it.id }) { person ->
            GlassCard(Modifier.fillMaxWidth(), onClick = { selected = person }, padding = PaddingValues(15.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(48.dp).background(MaterialTheme.colorScheme.primary.copy(alpha = .12f), CircleShape), contentAlignment = Alignment.Center) { Text(person.avatarSeed, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary) }
                    Spacer(Modifier.width(12.dp)); Column(Modifier.weight(1f)) { Text(person.name, style = MaterialTheme.typography.titleMedium); Text(person.email, maxLines = 1, overflow = TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.onSurfaceVariant); Spacer(Modifier.height(5.dp)); StatusPill(runCatching { UserRole.valueOf(person.role).label }.getOrDefault(person.role), person.status == "ACTIVE") }
                    Icon(Icons.Rounded.ChevronRight, "Detalhes")
                }
            }
        }
    }
    if (showInvite) InviteDialog(actionState.loading, { showInvite = false }) { name, email, role -> onInvite(name, email, role) { showInvite = false } }
    selected?.let { person -> AlertDialog(onDismissRequest = { selected = null }, confirmButton = { TextButton(onClick = { selected = null }) { Text("Fechar") } }, title = { Text(person.name) }, text = { Text("${person.email}\n${runCatching { UserRole.valueOf(person.role).label }.getOrDefault(person.role)}\nEstado: ${person.status}\n\nA função e o tenant definem as permissões disponíveis.") }) }
}

@Composable
private fun InviteDialog(loading: Boolean, onDismiss: () -> Unit, onInvite: (String, String, UserRole) -> Unit) {
    var name by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var role by rememberSaveable { mutableStateOf(UserRole.TEACHER) }
    AlertDialog(
        onDismissRequest = { if (!loading) onDismiss() },
        title = { Text("Convidar membro") },
        text = {
            Column {
                OutlinedTextField(name, { name = it }, Modifier.fillMaxWidth(), label = { Text("Nome") })
                Spacer(Modifier.height(10.dp)); OutlinedTextField(email, { email = it }, Modifier.fillMaxWidth(), label = { Text("E-mail") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email))
                Spacer(Modifier.height(10.dp)); Text("Função", style = MaterialTheme.typography.labelLarge)
                listOf(UserRole.TEACHER, UserRole.SCHOOL_ADMIN, UserRole.FINANCE).forEach { item -> Row(Modifier.fillMaxWidth().clickable { role = item }.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) { RadioButton(role == item, { role = item }); Text(item.label) } }
                Text("A conta nasce como INVITED e recebe as permissões definidas pela escola.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
        confirmButton = { Button(onClick = { onInvite(name, email, role) }, enabled = !loading && name.length >= 3 && email.contains('@')) { Text(if (loading) "A criar…" else "Criar convite") } },
        dismissButton = { TextButton(onClick = onDismiss, enabled = !loading) { Text("Cancelar") } }
    )
}

@Composable
fun PaymentsScreen(payments: List<PaymentEntity>, users: List<UserEntity>, contentPadding: PaddingValues) {
    var query by rememberSaveable { mutableStateOf("") }
    var selected by remember { mutableStateOf<PaymentEntity?>(null) }
    val names = users.associateBy { it.id }
    val filtered = payments.filter { payment -> query.isBlank() || payment.id.contains(query, true) || names[payment.userId]?.name?.contains(query, true) == true }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(20.dp, contentPadding.calculateTopPadding() + 18.dp, 20.dp, contentPadding.calculateBottomPadding() + 100.dp), verticalArrangement = Arrangement.spacedBy(13.dp)) {
        item { Text("Pagamentos", style = MaterialTheme.typography.headlineLarge); Text("Transações, recibos e estados.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        item { Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) { MetricCard(Icons.Rounded.Payments, "Receita", formatMoney(payments.filter { it.status == "APPROVED" }.sumOf { it.amountCents }), "Modo demo", Modifier.weight(1f), Success); MetricCard(Icons.Rounded.ReceiptLong, "Transações", "${payments.size}", "Registos", Modifier.weight(1f), Info) } }
        item { OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth(), placeholder = { Text("Buscar transação ou aluno") }, leadingIcon = { Icon(Icons.Rounded.Search, null) }, shape = RoundedCornerShape(18.dp), singleLine = true) }
        items(filtered, key = { it.id }) { payment -> GlassCard(Modifier.fillMaxWidth(), onClick = { selected = payment }) { TransactionRowContent(payment, names[payment.userId]?.name ?: "Estudante") } }
    }
    selected?.let { payment -> AlertDialog(onDismissRequest = { selected = null }, confirmButton = { TextButton(onClick = { selected = null }) { Text("Fechar") } }, title = { Text("Detalhes da transação") }, text = { Text("ID: ${payment.id}\nAluno: ${names[payment.userId]?.name ?: payment.userId}\nMétodo: ${payment.method}\nValor: ${formatMoney(payment.amountCents)}\nEstado: ${payment.status}\nCupom: ${payment.couponCode ?: "—"}") }) }
}

@Composable
private fun TransactionRowContent(payment: PaymentEntity, studentName: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(44.dp).background(if (payment.status == "APPROVED") Success.copy(alpha = .12f) else Warning.copy(alpha = .12f), RoundedCornerShape(15.dp)), contentAlignment = Alignment.Center) { Icon(Icons.Rounded.ReceiptLong, null, tint = if (payment.status == "APPROVED") Success else Warning) }
        Spacer(Modifier.width(12.dp)); Column(Modifier.weight(1f)) { Text(studentName, style = MaterialTheme.typography.titleMedium); Text(payment.method, color = MaterialTheme.colorScheme.onSurfaceVariant) }; Column(horizontalAlignment = Alignment.End) { Text(formatMoney(payment.amountCents), fontWeight = FontWeight.Bold); StatusPill(payment.status.lowercase().replaceFirstChar { it.uppercase() }, payment.status == "APPROVED") }
    }
}

@Composable
fun ReportsScreen(contentPadding: PaddingValues) {
    var selected by rememberSaveable { mutableStateOf<String?>(null) }
    val reports = listOf(
        Triple(Icons.Rounded.TrendingUp, "Vendas e receita", "Receita por curso, período e método"),
        Triple(Icons.Rounded.School, "Progresso dos alunos", "Conclusão, tempo de estudo e notas"),
        Triple(Icons.Rounded.Groups, "Engajamento", "Alunos ativos, retenção e frequência"),
        Triple(Icons.Rounded.Grade, "Avaliações", "Médias, tentativas e desempenho"),
        Triple(Icons.Rounded.WorkspacePremium, "Certificados", "Emissões e validações")
    )
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(20.dp, contentPadding.calculateTopPadding() + 18.dp, 20.dp, contentPadding.calculateBottomPadding() + 100.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item { Text("Relatórios", style = MaterialTheme.typography.headlineLarge); Text("Dados académicos, financeiros e de engajamento.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        items(reports) { item -> GlassCard(Modifier.fillMaxWidth(), onClick = { selected = item.second }) { Row(verticalAlignment = Alignment.CenterVertically) { Box(Modifier.size(48.dp).background(MaterialTheme.colorScheme.primary.copy(alpha = .12f), RoundedCornerShape(16.dp)), contentAlignment = Alignment.Center) { Icon(item.first, null, tint = MaterialTheme.colorScheme.primary) }; Spacer(Modifier.width(12.dp)); Column(Modifier.weight(1f)) { Text(item.second, style = MaterialTheme.typography.titleMedium); Text(item.third, color = MaterialTheme.colorScheme.onSurfaceVariant) }; Icon(Icons.Rounded.Download, "Exportar") } } }
    }
    selected?.let { title -> AlertDialog(onDismissRequest = { selected = null }, confirmButton = { Button(onClick = { selected = null }) { Text("Exportar CSV") } }, dismissButton = { TextButton(onClick = { selected = null }) { Text("Cancelar") } }, title = { Text(title) }, text = { Text("O relatório demonstrativo está pronto para exportação local. Na versão conectada, os dados são filtrados por período, curso, turma e tenant.") }) }
}

@Composable
fun TasksScreen(contentPadding: PaddingValues) {
    var selected by rememberSaveable { mutableStateOf<String?>(null) }
    val tasks = listOf("Ensaio: atributos de Deus", "Quiz: fundamentos da teologia", "Exegese de Romanos 5", "Plano de sermão expositivo")
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(20.dp, contentPadding.calculateTopPadding() + 18.dp, 20.dp, contentPadding.calculateBottomPadding() + 100.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item { Text("Avaliações e tarefas", style = MaterialTheme.typography.headlineLarge); Text("Crie atividades e acompanhe envios.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        item { Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) { MetricCard(Icons.Rounded.PendingActions, "Aguardando", "8", "Para corrigir", Modifier.weight(1f), Warning); MetricCard(Icons.Rounded.TaskAlt, "Corrigidas", "42", "Este mês", Modifier.weight(1f), Success) } }
        items(tasks) { title -> GlassCard(Modifier.fillMaxWidth(), onClick = { selected = title }) { Row(verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Rounded.Assignment, null, tint = MaterialTheme.colorScheme.primary); Spacer(Modifier.width(12.dp)); Column(Modifier.weight(1f)) { Text(title, style = MaterialTheme.typography.titleMedium); Text("Teologia Sistemática • 3 envios", color = MaterialTheme.colorScheme.onSurfaceVariant) }; StatusPill("Pendente", false) } } }
    }
    selected?.let { title -> TaskReviewDialog(title) { selected = null } }
}

@Composable
fun BrandingScreen(
    contentPadding: PaddingValues,
    actionState: ManagementActionState,
    onClearFeedback: () -> Unit,
    onSave: (String, String, Long, String, String) -> Unit
) {
    var schoolName by rememberSaveable { mutableStateOf("Instituto Bereano de Teologia") }
    var slogan by rememberSaveable { mutableStateOf("Conhecimento bíblico para uma fé sólida.") }
    var email by rememberSaveable { mutableStateOf("contato@bereano.demo") }
    var phone by rememberSaveable { mutableStateOf("+258 84 000 0000") }
    var selectedColor by rememberSaveable { mutableLongStateOf(0xFF14213D) }
    val palette = listOf(0xFF14213D, 0xFF375DFB, 0xFF6941C6, 0xFF067647, 0xFFB54708, 0xFF912018)
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(20.dp, contentPadding.calculateTopPadding() + 18.dp, 20.dp, contentPadding.calculateBottomPadding() + 100.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item { Text("Marca da escola", style = MaterialTheme.typography.headlineLarge); Text("Personalize a experiência white-label.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        item { ManagementFeedback(actionState, onClearFeedback) }
        item {
            GlassCard(Modifier.fillMaxWidth()) {
                Text("Identidade", style = MaterialTheme.typography.titleLarge); Spacer(Modifier.height(14.dp))
                OutlinedTextField(schoolName, { schoolName = it }, Modifier.fillMaxWidth(), label = { Text("Nome da instituição") })
                Spacer(Modifier.height(10.dp)); OutlinedTextField(slogan, { slogan = it }, Modifier.fillMaxWidth(), label = { Text("Slogan") })
                Spacer(Modifier.height(16.dp)); Text("Cor principal", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(top = 10.dp)) { palette.forEach { color -> Box(Modifier.size(if (selectedColor == color) 46.dp else 40.dp).background(Color(color), CircleShape).clickable { selectedColor = color }.then(if (selectedColor == color) Modifier.padding(5.dp).background(Color.White.copy(alpha = .25f), CircleShape) else Modifier)) } }
            }
        }
        item {
            Text("Pré-visualização", style = MaterialTheme.typography.titleLarge)
            GlassCard(Modifier.fillMaxWidth()) { Box(Modifier.fillMaxWidth().height(190.dp).background(Brush.linearGradient(listOf(Color(selectedColor), NavyDeep)), RoundedCornerShape(20.dp))) { Column(Modifier.padding(20.dp).align(Alignment.BottomStart)) { Icon(Icons.Rounded.AutoStories, null, tint = GoldSoft, modifier = Modifier.size(38.dp)); Spacer(Modifier.height(12.dp)); Text(schoolName, color = Color.White, style = MaterialTheme.typography.headlineMedium); Text(slogan, color = Color.White.copy(alpha = .75f)) } } }
        }
        item { GlassCard(Modifier.fillMaxWidth()) { Text("Domínio e contacto", style = MaterialTheme.typography.titleLarge); Spacer(Modifier.height(12.dp)); OutlinedTextField("bereano.theos.demo", {}, Modifier.fillMaxWidth(), label = { Text("Subdomínio") }, enabled = false); Spacer(Modifier.height(10.dp)); OutlinedTextField(email, { email = it }, Modifier.fillMaxWidth(), label = { Text("E-mail") }); Spacer(Modifier.height(10.dp)); OutlinedTextField(phone, { phone = it }, Modifier.fillMaxWidth(), label = { Text("Telefone") }) } }
        item { PremiumButton(if (actionState.loading) "A guardar…" else "Guardar identidade", { onSave(schoolName, slogan, selectedColor, email, phone) }, Modifier.fillMaxWidth(), enabled = !actionState.loading, icon = Icons.Rounded.Save) }
    }
}

@Composable
fun SchoolsScreen(
    schools: List<SchoolEntity>,
    contentPadding: PaddingValues,
    actionState: ManagementActionState,
    onClearFeedback: () -> Unit,
    onCreate: (String, String, () -> Unit) -> Unit,
    onToggle: (SchoolEntity) -> Unit
) {
    var showCreate by rememberSaveable { mutableStateOf(false) }
    var selected by remember { mutableStateOf<SchoolEntity?>(null) }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(20.dp, contentPadding.calculateTopPadding() + 18.dp, 20.dp, contentPadding.calculateBottomPadding() + 100.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item { Row(verticalAlignment = Alignment.CenterVertically) { Column(Modifier.weight(1f)) { Text("Escolas", style = MaterialTheme.typography.headlineLarge); Text("Tenants, planos e utilização.", color = MaterialTheme.colorScheme.onSurfaceVariant) }; FloatingActionButton(onClick = { showCreate = true }) { Icon(Icons.Rounded.AddBusiness, "Nova escola") } } }
        item { ManagementFeedback(actionState, onClearFeedback) }
        items(schools, key = { it.id }) { school -> GlassCard(Modifier.fillMaxWidth(), onClick = { selected = school }) { Row(verticalAlignment = Alignment.CenterVertically) { Box(Modifier.size(58.dp).background(MaterialTheme.colorScheme.primary.copy(alpha = .12f), RoundedCornerShape(19.dp)), contentAlignment = Alignment.Center) { Icon(Icons.Rounded.Domain, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(30.dp)) }; Spacer(Modifier.width(14.dp)); Column(Modifier.weight(1f)) { Text(school.name, style = MaterialTheme.typography.titleMedium); Text("${school.slug}.theos.demo • ${school.plan}", color = MaterialTheme.colorScheme.onSurfaceVariant); Spacer(Modifier.height(6.dp)); StatusPill(if (school.isActive) "Ativa" else "Suspensa", school.isActive) }; Icon(Icons.Rounded.ChevronRight, "Detalhes") } } }
    }
    if (showCreate) CreateSchoolDialog(actionState.loading, { showCreate = false }) { name, email -> onCreate(name, email) { showCreate = false } }
    selected?.let { school -> AlertDialog(onDismissRequest = { selected = null }, confirmButton = { Button(onClick = { onToggle(school); selected = null }) { Text(if (school.isActive) "Suspender" else "Ativar") } }, dismissButton = { TextButton(onClick = { selected = null }) { Text("Fechar") } }, title = { Text(school.name) }, text = { Text("Tenant: ${school.slug}\nPlano: ${school.plan}\nContacto: ${school.email}\nEstado: ${if (school.isActive) "Ativa" else "Suspensa"}") }) }
}

@Composable
private fun CreateSchoolDialog(loading: Boolean, onDismiss: () -> Unit, onCreate: (String, String) -> Unit) {
    var name by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = { if (!loading) onDismiss() },
        title = { Text("Criar escola") },
        text = { Column { OutlinedTextField(name, { name = it }, Modifier.fillMaxWidth(), label = { Text("Nome") }); Spacer(Modifier.height(10.dp)); OutlinedTextField(email, { email = it }, Modifier.fillMaxWidth(), label = { Text("E-mail do proprietário") }); Spacer(Modifier.height(10.dp)); Text("Será criada uma conta INVITED com a função SCHOOL_OWNER.", color = MaterialTheme.colorScheme.onSurfaceVariant) } },
        confirmButton = { Button(onClick = { onCreate(name, email) }, enabled = !loading && name.length >= 3 && email.contains('@')) { Text(if (loading) "A criar…" else "Criar e convidar") } },
        dismissButton = { TextButton(onClick = onDismiss, enabled = !loading) { Text("Cancelar") } }
    )
}

@Composable
fun PlansScreen(contentPadding: PaddingValues) {
    var selected by rememberSaveable { mutableStateOf<String?>(null) }
    val plans = listOf(
        Triple("Starter", "4.900 MZN/mês", listOf("100 estudantes", "5 cursos", "2 administradores")),
        Triple("Professional", "14.900 MZN/mês", listOf("1.000 estudantes", "50 cursos", "10 administradores", "Domínio próprio")),
        Triple("Enterprise", "Sob consulta", listOf("Limites personalizados", "SLA e suporte", "Integrações avançadas", "White-label total"))
    )
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(20.dp, contentPadding.calculateTopPadding() + 18.dp, 20.dp, contentPadding.calculateBottomPadding() + 100.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item { Text("Planos SaaS", style = MaterialTheme.typography.headlineLarge); Text("Defina limites, preços e benefícios.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        items(plans) { plan -> GlassCard(Modifier.fillMaxWidth(), onClick = { selected = plan.first }) { Row(verticalAlignment = Alignment.CenterVertically) { Column(Modifier.weight(1f)) { Text(plan.first, style = MaterialTheme.typography.headlineMedium); Text(plan.second, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold); Spacer(Modifier.height(12.dp)); plan.third.forEach { Row(Modifier.padding(vertical = 3.dp)) { Icon(Icons.Rounded.CheckCircle, null, tint = Success, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)); Text(it) } } }; Icon(Icons.Rounded.Edit, "Editar") } } }
    }
    selected?.let { plan -> PlanEditorDialog(plan) { selected = null } }
}


@Composable
private fun TaskReviewDialog(title: String, onDismiss: () -> Unit) {
    var feedback by rememberSaveable { mutableStateOf("") }
    var grade by rememberSaveable { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { Button(onClick = onDismiss, enabled = grade.toIntOrNull() in 0..100) { Text("Guardar avaliação") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Fechar") } },
        title = { Text(title) },
        text = { Column { Text("3 respostas aguardam correção."); Spacer(Modifier.height(10.dp)); OutlinedTextField(feedback, { feedback = it }, Modifier.fillMaxWidth(), label = { Text("Feedback do professor") }); Spacer(Modifier.height(10.dp)); OutlinedTextField(grade, { grade = it.filter(Char::isDigit).take(3) }, Modifier.fillMaxWidth(), label = { Text("Nota (0–100)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)) } }
    )
}

@Composable
private fun PlanEditorDialog(plan: String, onDismiss: () -> Unit) {
    var price by rememberSaveable { mutableStateOf("") }
    var studentLimit by rememberSaveable { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { Button(onClick = onDismiss, enabled = price.isNotBlank() && studentLimit.isNotBlank()) { Text("Guardar") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
        title = { Text("Editar plano $plan") },
        text = { Column { OutlinedTextField(price, { price = it.filter(Char::isDigit) }, Modifier.fillMaxWidth(), label = { Text("Preço mensal") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)); Spacer(Modifier.height(10.dp)); OutlinedTextField(studentLimit, { studentLimit = it.filter(Char::isDigit) }, Modifier.fillMaxWidth(), label = { Text("Limite de estudantes") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)) } }
    )
}
