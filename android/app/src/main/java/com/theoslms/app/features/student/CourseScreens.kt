package com.theoslms.app.features.student

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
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
import com.theoslms.app.core.business.CouponValidator
import com.theoslms.app.core.design.*
import com.theoslms.app.data.local.CourseEntity
import com.theoslms.app.data.local.EnrollmentEntity
import com.theoslms.app.data.local.LessonEntity
import com.theoslms.app.data.local.ModuleEntity

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CatalogScreen(
    courses: List<CourseEntity>,
    contentPadding: PaddingValues,
    onCourse: (String) -> Unit
) {
    var query by rememberSaveable { mutableStateOf("") }
    var category by rememberSaveable { mutableStateOf("Todos") }
    var sortByRating by rememberSaveable { mutableStateOf(true) }
    val categories = listOf("Todos") + courses.map { it.category }.distinct()
    val filtered = courses.filter {
        (category == "Todos" || it.category == category) &&
            (query.isBlank() || it.title.contains(query, true) || it.subtitle.contains(query, true))
    }.let { items -> if (sortByRating) items.sortedByDescending { it.rating } else items.sortedBy { it.priceCents } }
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp, contentPadding.calculateTopPadding() + 16.dp, 20.dp, contentPadding.calculateBottomPadding() + 100.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text("Catálogo", style = MaterialTheme.typography.headlineLarge)
            Text("Encontre o próximo passo da sua formação teológica.", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Buscar cursos, temas ou professores") },
                leadingIcon = { Icon(Icons.Rounded.Search, null) },
                trailingIcon = { if (query.isNotBlank()) IconButton(onClick = { query = "" }) { Icon(Icons.Rounded.Close, "Limpar busca") } },
                singleLine = true,
                shape = RoundedCornerShape(18.dp)
            )
        }
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(categories) { item ->
                    FilterChip(selected = category == item, onClick = { category = item }, label = { Text(item) }, leadingIcon = if (category == item) { { Icon(Icons.Rounded.Check, null, Modifier.size(16.dp)) } } else null)
                }
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("${filtered.size} cursos", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                AssistChip(onClick = { sortByRating = !sortByRating }, label = { Text(if (sortByRating) "Mais relevantes" else "Menor preço") }, leadingIcon = { Icon(Icons.Rounded.Sort, null, Modifier.size(16.dp)) })
            }
        }
        items(filtered, key = { it.id }) { course ->
            CourseCard(course, { onCourse(course.id) }, Modifier.fillMaxWidth())
        }
        if (filtered.isEmpty()) item { AppEmptyState(Icons.Rounded.SearchOff, "Nenhum curso encontrado", "Tente alterar a busca ou os filtros.") }
    }
}

@Composable
fun CourseDetailScreen(
    course: CourseEntity?,
    modules: List<ModuleEntity>,
    lessons: List<LessonEntity>,
    enrollment: EnrollmentEntity?,
    onBack: () -> Unit,
    onCheckout: () -> Unit,
    onLesson: (String) -> Unit
) {
    if (course == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        return
    }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 110.dp)) {
        item {
            Box(Modifier.fillMaxWidth().height(310.dp).background(Brush.linearGradient(listOf(Color(course.accent), NavyDeep)))) {
                androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
                    drawCircle(Color.White.copy(alpha = .08f), size.minDimension * .55f, androidx.compose.ui.geometry.Offset(size.width * .88f, size.height * .22f))
                    drawCircle(Color.White.copy(alpha = .05f), size.minDimension * .42f, androidx.compose.ui.geometry.Offset(size.width * .14f, size.height * .9f))
                }
                IconButton(onClick = onBack, modifier = Modifier.padding(WindowInsets.statusBars.asPaddingValues()).padding(14.dp).background(Color.Black.copy(alpha = .22f), RoundedCornerShape(15.dp)).align(Alignment.TopStart)) {
                    Icon(Icons.Rounded.ArrowBack, "Voltar", tint = Color.White)
                }
                Column(Modifier.align(Alignment.BottomStart).padding(22.dp)) {
                    Text(course.category.uppercase(), color = GoldSoft, style = MaterialTheme.typography.labelLarge)
                    Spacer(Modifier.height(6.dp))
                    Text(course.title, style = MaterialTheme.typography.headlineLarge, color = Color.White)
                    Text(course.subtitle, style = MaterialTheme.typography.bodyLarge, color = Color.White.copy(alpha = .82f))
                }
            }
        }
        item {
            Column(Modifier.padding(20.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    InfoChip(Icons.Rounded.Schedule, "${course.durationHours}h")
                    InfoChip(Icons.Rounded.SignalCellularAlt, course.level)
                    InfoChip(Icons.Rounded.Star, "${course.rating}")
                    if (course.certificateEnabled) InfoChip(Icons.Rounded.WorkspacePremium, "Certificado")
                }
                Spacer(Modifier.height(22.dp))
                Text("Sobre o curso", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(8.dp))
                Text(course.description, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(22.dp))
                GlassCard(Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(54.dp).background(MaterialTheme.colorScheme.primary, RoundedCornerShape(18.dp)), contentAlignment = Alignment.Center) {
                            Text("SC", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text("Pr. Samuel Costa", style = MaterialTheme.typography.titleMedium)
                            Text("Professor e autor do curso", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Icon(Icons.Rounded.Verified, null, tint = Info)
                    }
                }
                Spacer(Modifier.height(24.dp))
                Text("Conteúdo do curso", style = MaterialTheme.typography.titleLarge)
                Text("${modules.size} módulos • ${lessons.size} aulas", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        items(modules, key = { it.id }) { module ->
            val moduleLessons = lessons.filter { it.moduleId == module.id }
            var expanded by rememberSaveable(module.id) { mutableStateOf(module.position == 1) }
            GlassCard(Modifier.padding(horizontal = 20.dp, vertical = 6.dp).fillMaxWidth(), onClick = { expanded = !expanded }, padding = PaddingValues(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(38.dp).background(MaterialTheme.colorScheme.primary.copy(alpha = .12f), RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) { Text("${module.position}", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary) }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(module.title.substringAfter(". "), style = MaterialTheme.typography.titleMedium)
                        Text("${moduleLessons.size} aulas", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Icon(if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, null)
                }
                AnimatedVisibility(expanded) {
                    Column(Modifier.padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        moduleLessons.forEach { lesson ->
                            Row(Modifier.fillMaxWidth().padding(vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(lessonIcon(lesson.type), null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(10.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(lesson.title, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${lesson.durationMinutes} min", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                if (enrollment != null || lesson.isPreview) IconButton(onClick = { onLesson(lesson.id) }) { Icon(Icons.Rounded.PlayArrow, "Abrir") } else Icon(Icons.Rounded.Lock, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
        item {
            Spacer(Modifier.height(16.dp))
            GlassCard(Modifier.padding(horizontal = 20.dp).fillMaxWidth()) {
                Text("O que vai aprender", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(12.dp))
                listOf("Construir uma visão integrada das doutrinas", "Relacionar teologia e vida cristã", "Explicar conceitos com clareza e rigor", "Aplicar o conteúdo ao ministério e à igreja").forEach {
                    Row(Modifier.padding(vertical = 5.dp)) { Icon(Icons.Rounded.CheckCircle, null, tint = Success, modifier = Modifier.size(20.dp)); Spacer(Modifier.width(10.dp)); Text(it, style = MaterialTheme.typography.bodyMedium) }
                }
            }
        }
        item {
            Surface(shadowElevation = 16.dp, color = MaterialTheme.colorScheme.surface.copy(alpha = .96f), modifier = Modifier.fillMaxWidth().padding(top = 22.dp)) {
                Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(if (enrollment != null) "Já matriculado" else "Investimento", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(if (enrollment != null) "${(enrollment.progress * 100).toInt()}% concluído" else formatMoney(course.priceCents), style = MaterialTheme.typography.headlineMedium)
                    }
                    PremiumButton(
                        if (enrollment != null) "Continuar" else "Comprar curso",
                        onClick = {
                            if (enrollment != null) {
                                enrollment.lastLessonId?.let(onLesson) ?: lessons.firstOrNull()?.id?.let(onLesson)
                            } else onCheckout()
                        },
                        icon = if (enrollment != null) Icons.Rounded.PlayArrow else Icons.Rounded.ShoppingBag
                    )
                }
            }
        }
    }
}

@Composable
private fun InfoChip(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = .72f),
        shape = RoundedCornerShape(12.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = .06f))
    ) {
        Row(Modifier.padding(horizontal = 10.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(6.dp))
            Text(text, style = MaterialTheme.typography.labelMedium)
        }
    }
}

private fun lessonIcon(type: String) = when (type) {
    "AUDIO" -> Icons.Rounded.Headphones
    "TEXT" -> Icons.Rounded.Article
    "PDF" -> Icons.Rounded.PictureAsPdf
    "QUIZ" -> Icons.Rounded.Quiz
    "ASSIGNMENT" -> Icons.Rounded.Assignment
    "LIVE" -> Icons.Rounded.VideoCall
    else -> Icons.Rounded.PlayCircle
}

@Composable
fun CheckoutScreen(
    course: CourseEntity?,
    actionState: ActionState,
    onBack: () -> Unit,
    onPay: (CourseEntity, String, String) -> Unit
) {
    if (course == null) { Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }; return }
    var method by rememberSaveable { mutableStateOf("Cartão") }
    var coupon by rememberSaveable { mutableStateOf("") }
    var couponFeedback by rememberSaveable { mutableStateOf<String?>(null) }
    var discount by rememberSaveable { mutableIntStateOf(0) }
    val finalPrice = (course.priceCents * (100 - discount) / 100f).toInt()
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 36.dp)) {
        item { TheosTopBar("Finalizar matrícula", "Pagamento demonstrativo e aprovação imediata.", onBack) }
        item {
            Column(Modifier.padding(horizontal = 20.dp)) {
                GlassCard(Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(64.dp).background(Brush.linearGradient(listOf(Color(course.accent), NavyDeep)), RoundedCornerShape(18.dp)), contentAlignment = Alignment.Center) { Icon(Icons.Rounded.AutoStories, null, tint = Color.White) }
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) { Text(course.title, style = MaterialTheme.typography.titleMedium); Text("Acesso completo + certificado", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                        Text(formatMoney(course.priceCents), fontWeight = FontWeight.Bold)
                    }
                }
                Spacer(Modifier.height(18.dp))
                Text("Plano", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(10.dp))
                GlassCard(Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) { RadioButton(true, null); Column { Text("Pagamento único", style = MaterialTheme.typography.titleMedium); Text("Acesso completo e permanente", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }; Spacer(Modifier.weight(1f)); Text(formatMoney(course.priceCents), fontWeight = FontWeight.Bold) }
                }
                Spacer(Modifier.height(18.dp))
                Text("Método de pagamento", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(10.dp))
                listOf("Cartão", "Transferência", "Referência bancária").forEach { item ->
                    GlassCard(Modifier.fillMaxWidth().padding(vertical = 4.dp), onClick = { method = item }, padding = PaddingValues(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(selected = method == item, onClick = { method = item })
                            Icon(when (item) { "Cartão" -> Icons.Rounded.CreditCard; "Transferência" -> Icons.Rounded.AccountBalance; else -> Icons.Rounded.Receipt }, null)
                            Spacer(Modifier.width(10.dp)); Text(item, modifier = Modifier.weight(1f)); if (method == item) StatusPill("Selecionado")
                        }
                    }
                }
                Spacer(Modifier.height(18.dp))
                Text("Cupom", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(coupon, { coupon = it.uppercase() }, Modifier.weight(1f), label = { Text("Código") }, singleLine = true, shape = RoundedCornerShape(16.dp))
                    Spacer(Modifier.width(10.dp))
                    FilledTonalButton(onClick = {
                        val result = CouponValidator.validate(coupon)
                        couponFeedback = result.message
                        discount = if (result.valid) result.discountPercent else 0
                    }, modifier = Modifier.height(56.dp)) { Text("Aplicar") }
                }
                couponFeedback?.let { Text(it, color = if (discount > 0) Success else MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 6.dp)) }
                Spacer(Modifier.height(18.dp))
                GlassCard(Modifier.fillMaxWidth()) {
                    Text("Resumo", style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(14.dp))
                    SummaryRow("Curso", formatMoney(course.priceCents))
                    if (discount > 0) SummaryRow("Desconto ($discount%)", "− ${formatMoney(course.priceCents - finalPrice)}", Success)
                    HorizontalDivider(Modifier.padding(vertical = 12.dp))
                    SummaryRow("Total", formatMoney(finalPrice), MaterialTheme.colorScheme.primary, bold = true)
                }
                actionState.error?.let { Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(top = 12.dp)) }
                actionState.success?.let { Text(it, color = Success, modifier = Modifier.padding(top = 12.dp)) }
                Spacer(Modifier.height(18.dp))
                PremiumButton(if (actionState.loading) "A processar…" else "Pagar e matricular", { onPay(course, method, coupon) }, Modifier.fillMaxWidth(), enabled = !actionState.loading, icon = Icons.Rounded.Lock)
                Text("Modo demonstração: nenhum valor real será cobrado.", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 10.dp).align(Alignment.CenterHorizontally))
            }
        }
    }
}

@Composable
private fun SummaryRow(label: String, value: String, color: Color = MaterialTheme.colorScheme.onSurface, bold: Boolean = false) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp)) { Text(label, modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurfaceVariant); Text(value, color = color, fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium) }
}
