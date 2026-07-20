package com.theoslms.app.features.student

import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.theoslms.app.core.design.*
import com.theoslms.app.data.local.FlashcardEntity
import com.theoslms.app.data.local.LessonEntity
import com.theoslms.app.data.local.QuizQuestionEntity
import kotlinx.coroutines.delay

@Composable
fun LessonScreen(
    lesson: LessonEntity?,
    courseLessons: List<LessonEntity>,
    onBack: () -> Unit,
    onOpenLesson: (String) -> Unit,
    onQuiz: (String) -> Unit,
    onComplete: (LessonEntity, Int) -> Unit,
    onSaveNote: (String, String) -> Unit
) {
    if (lesson == null) { Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }; return }
    var noteTitle by rememberSaveable { mutableStateOf("") }
    var noteBody by rememberSaveable { mutableStateOf("") }
    var showCurriculum by rememberSaveable { mutableStateOf(false) }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 36.dp)) {
        item { TheosTopBar(lesson.title, "${lesson.durationMinutes} min • ${lesson.type.lowercase().replaceFirstChar { it.uppercase() }}", onBack, actions = { GlassIconButton(Icons.Rounded.List, "Currículo", { showCurriculum = !showCurriculum }) }) }
        item {
            AnimatedVisibility(showCurriculum) {
                GlassCard(Modifier.padding(horizontal = 20.dp).fillMaxWidth()) {
                    Text("Aulas do curso", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(10.dp))
                    courseLessons.forEachIndexed { index, item ->
                        Row(
                            Modifier.fillMaxWidth().clickable { onOpenLesson(item.id) }.padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(Modifier.size(30.dp).background(if (item.id == lesson.id) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(9.dp)), contentAlignment = Alignment.Center) { Text("${index + 1}", color = if (item.id == lesson.id) Color.White else MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.labelMedium) }
                            Spacer(Modifier.width(10.dp)); Text(item.title, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium); Icon(Icons.Rounded.ChevronRight, null, Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
        item {
            when (lesson.type) {
                "VIDEO" -> VideoLessonPlayer(lesson)
                "AUDIO" -> AudioLessonPlayer(lesson)
                "QUIZ" -> QuizCallout { onQuiz(lesson.id) }
                "ASSIGNMENT" -> AssignmentCallout()
                else -> ArticleHero(lesson.type)
            }
        }
        item {
            Column(Modifier.padding(20.dp)) {
                Text(lesson.title, style = MaterialTheme.typography.headlineMedium)
                Spacer(Modifier.height(8.dp))
                Text(lesson.description, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(20.dp))
                GlassCard(Modifier.fillMaxWidth()) {
                    Text("Conteúdo da aula", style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(12.dp))
                    Text(lesson.content, style = MaterialTheme.typography.bodyLarge)
                    Spacer(Modifier.height(16.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.MenuBook, null, tint = Gold)
                        Spacer(Modifier.width(10.dp))
                        Text("Referências sugeridas: 2 Timóteo 3:16–17; Romanos 12:1–2", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Spacer(Modifier.height(20.dp))
                Text("As minhas anotações", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(10.dp))
                GlassCard(Modifier.fillMaxWidth()) {
                    OutlinedTextField(noteTitle, { noteTitle = it }, Modifier.fillMaxWidth(), label = { Text("Título") }, shape = RoundedCornerShape(15.dp), singleLine = true)
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(noteBody, { noteBody = it }, Modifier.fillMaxWidth().heightIn(min = 120.dp), label = { Text("Escreva o que aprendeu") }, shape = RoundedCornerShape(15.dp))
                    Spacer(Modifier.height(12.dp))
                    FilledTonalButton(onClick = { onSaveNote(noteTitle, noteBody); noteTitle = ""; noteBody = "" }, modifier = Modifier.align(Alignment.End)) { Icon(Icons.Rounded.Save, null); Spacer(Modifier.width(8.dp)); Text("Guardar nota") }
                }
                Spacer(Modifier.height(20.dp))
                PremiumButton("Marcar aula como concluída", { onComplete(lesson, courseLessons.size) }, Modifier.fillMaxWidth(), icon = Icons.Rounded.CheckCircle)
            }
        }
    }
}

@Composable
private fun VideoLessonPlayer(lesson: LessonEntity) {
    val context = LocalContext.current
    if (lesson.mediaUrl.isNullOrBlank()) {
        Box(Modifier.fillMaxWidth().height(235.dp).padding(horizontal = 20.dp).background(Brush.linearGradient(listOf(NavyDeep, Color(0xFF263E73))), RoundedCornerShape(24.dp)), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.size(72.dp).background(Color.White.copy(alpha = .14f), RoundedCornerShape(24.dp)), contentAlignment = Alignment.Center) { Icon(Icons.Rounded.PlayArrow, null, tint = Color.White, modifier = Modifier.size(42.dp)) }
                Spacer(Modifier.height(12.dp)); Text("Vídeo demonstrativo", color = Color.White, fontWeight = FontWeight.SemiBold); Text("Adicione uma URL ou ficheiro no painel do curso", color = Color.White.copy(alpha = .7f), style = MaterialTheme.typography.bodyMedium)
            }
        }
    } else {
        val exoPlayer = remember(lesson.mediaUrl) { ExoPlayer.Builder(context).build().apply { setMediaItem(MediaItem.fromUri(lesson.mediaUrl)); prepare() } }
        DisposableEffect(exoPlayer) { onDispose { exoPlayer.release() } }
        AndroidView(
            factory = { PlayerView(it).apply { this.player = exoPlayer; layoutParams = FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT) } },
            modifier = Modifier.fillMaxWidth().height(235.dp).padding(horizontal = 20.dp)
        )
    }
}

@Composable
private fun AudioLessonPlayer(lesson: LessonEntity) {
    val durationSeconds = (lesson.durationMinutes.coerceAtLeast(1) * 60)
    var playing by rememberSaveable(lesson.id) { mutableStateOf(false) }
    var position by rememberSaveable(lesson.id) { mutableIntStateOf(0) }
    LaunchedEffect(playing, lesson.id) {
        while (playing && position < durationSeconds) {
            delay(1_000)
            position = (position + 1).coerceAtMost(durationSeconds)
            if (position >= durationSeconds) playing = false
        }
    }
    fun clock(seconds: Int) = "%02d:%02d".format(seconds / 60, seconds % 60)
    GlassCard(Modifier.padding(horizontal = 20.dp).fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(58.dp).background(MaterialTheme.colorScheme.primary.copy(alpha = .14f), RoundedCornerShape(19.dp)), contentAlignment = Alignment.Center) { Icon(Icons.Rounded.Headphones, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(30.dp)) }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) { Text("Aula em áudio", style = MaterialTheme.typography.titleMedium); Text("${clock(position)} / ${clock(durationSeconds)}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            IconButton(onClick = { playing = !playing }) { Icon(if (playing) Icons.Rounded.PauseCircle else Icons.Rounded.PlayCircle, if (playing) "Pausar" else "Reproduzir", modifier = Modifier.size(40.dp)) }
        }
        Slider(value = position.toFloat(), onValueChange = { position = it.toInt() }, valueRange = 0f..durationSeconds.toFloat(), modifier = Modifier.fillMaxWidth())
        Text("Player local demonstrativo. Uma URL autorizada pode ser ligada pelo painel da escola.", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun ArticleHero(type: String) {
    Box(Modifier.fillMaxWidth().height(150.dp).padding(horizontal = 20.dp).background(Brush.linearGradient(listOf(MaterialTheme.colorScheme.primary, NavyDeep)), RoundedCornerShape(24.dp)), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) { Icon(if (type == "PDF") Icons.Rounded.PictureAsPdf else Icons.Rounded.Article, null, tint = Color.White, modifier = Modifier.size(44.dp)); Spacer(Modifier.height(8.dp)); Text(if (type == "PDF") "Material em PDF" else "Aula em texto", color = Color.White, style = MaterialTheme.typography.titleMedium) }
    }
}

@Composable
private fun QuizCallout(onStart: () -> Unit) {
    GlassCard(Modifier.padding(horizontal = 20.dp).fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Rounded.Quiz, null, tint = Info, modifier = Modifier.size(42.dp)); Spacer(Modifier.width(14.dp)); Column(Modifier.weight(1f)) { Text("Quiz do módulo", style = MaterialTheme.typography.titleLarge); Text("3 perguntas • nota mínima 70%", color = MaterialTheme.colorScheme.onSurfaceVariant) } }
        Spacer(Modifier.height(14.dp)); PremiumButton("Iniciar quiz", onStart, Modifier.fillMaxWidth(), icon = Icons.Rounded.PlayArrow)
    }
}

@Composable
private fun AssignmentCallout() {
    var answer by rememberSaveable { mutableStateOf("") }
    var submitted by rememberSaveable { mutableStateOf(false) }
    GlassCard(Modifier.padding(horizontal = 20.dp).fillMaxWidth()) {
        Text("Tarefa prática", style = MaterialTheme.typography.titleLarge)
        Text("Compare justificação e santificação em até 500 palavras.", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(14.dp))
        OutlinedTextField(answer, { if (!submitted) answer = it.take(3_000) }, Modifier.fillMaxWidth().height(140.dp), label = { Text("Sua resposta") }, enabled = !submitted)
        Text("${answer.trim().split(Regex("\\s+")).count { it.isNotBlank() }} / 500 palavras", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.align(Alignment.End))
        Spacer(Modifier.height(12.dp))
        if (submitted) {
            Row(verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Rounded.CheckCircle, null, tint = Success); Spacer(Modifier.width(8.dp)); Text("Tarefa enviada • Em análise", color = Success, fontWeight = FontWeight.SemiBold) }
        } else {
            PremiumButton("Enviar tarefa", { submitted = answer.trim().length >= 30 }, Modifier.fillMaxWidth(), enabled = answer.trim().length >= 30, icon = Icons.Rounded.Upload)
        }
    }
}

@Composable
fun QuizScreen(questions: List<QuizQuestionEntity>, onBack: () -> Unit) {
    var index by rememberSaveable { mutableIntStateOf(0) }
    var selected by rememberSaveable { mutableIntStateOf(-1) }
    var score by rememberSaveable { mutableIntStateOf(0) }
    var answered by rememberSaveable { mutableStateOf(false) }
    var finished by rememberSaveable { mutableStateOf(false) }
    if (questions.isEmpty()) { Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }; return }
    val question = questions[index]
    LiquidBackground {
        Column(Modifier.fillMaxSize().padding(WindowInsets.safeDrawing.asPaddingValues())) {
            TheosTopBar("Quiz do módulo", "Pergunta ${index + 1} de ${questions.size}", onBack)
            if (finished) {
                val percentage = score * 100 / questions.size
                Column(Modifier.fillMaxSize().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    CircularProgress(percentage / 100f, "$percentage%", Modifier.size(130.dp), if (percentage >= 70) Success else Warning)
                    Spacer(Modifier.height(24.dp)); Text(if (percentage >= 70) "Parabéns, você foi aprovado!" else "Continue estudando", style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
                    Text("Acertou $score de ${questions.size} perguntas.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(24.dp)); PremiumButton("Voltar à aula", onBack, Modifier.fillMaxWidth(), icon = Icons.Rounded.Check)
                }
            } else {
                Column(Modifier.padding(20.dp)) {
                    LinearProgressIndicator(progress = { (index + 1f) / questions.size }, Modifier.fillMaxWidth().height(8.dp), strokeCap = androidx.compose.ui.graphics.StrokeCap.Round)
                    Spacer(Modifier.height(22.dp))
                    GlassCard(Modifier.fillMaxWidth()) {
                        Text(question.prompt, style = MaterialTheme.typography.headlineMedium)
                        Spacer(Modifier.height(20.dp))
                        question.options.split('|').forEachIndexed { optionIndex, option ->
                            val correct = optionIndex == question.correctIndex
                            val container = when { answered && correct -> Success.copy(alpha = .12f); answered && selected == optionIndex -> MaterialTheme.colorScheme.error.copy(alpha = .12f); selected == optionIndex -> MaterialTheme.colorScheme.primary.copy(alpha = .1f); else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = .45f) }
                            Row(Modifier.fillMaxWidth().padding(vertical = 5.dp).background(container, RoundedCornerShape(16.dp)).clickable(enabled = !answered) { selected = optionIndex }.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                RadioButton(selected == optionIndex, { selected = optionIndex }, enabled = !answered); Spacer(Modifier.width(8.dp)); Text(option, Modifier.weight(1f)); if (answered && correct) Icon(Icons.Rounded.CheckCircle, null, tint = Success)
                            }
                        }
                        AnimatedVisibility(answered) {
                            Column(Modifier.padding(top = 14.dp)) { HorizontalDivider(); Spacer(Modifier.height(12.dp)); Text(question.explanation, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                        }
                    }
                    Spacer(Modifier.height(18.dp))
                    PremiumButton(
                        if (!answered) "Confirmar resposta" else if (index == questions.lastIndex) "Ver resultado" else "Próxima pergunta",
                        onClick = {
                            if (!answered) { if (selected >= 0) { answered = true; if (selected == question.correctIndex) score++ } }
                            else if (index == questions.lastIndex) finished = true
                            else { index++; selected = -1; answered = false }
                        },
                        modifier = Modifier.fillMaxWidth(), enabled = selected >= 0 || answered,
                        icon = Icons.Rounded.ArrowForward
                    )
                }
            }
        }
    }
}

@Composable
fun FlashcardsScreen(cards: List<FlashcardEntity>, onBack: () -> Unit) {
    var index by rememberSaveable { mutableIntStateOf(0) }
    var revealed by rememberSaveable { mutableStateOf(false) }
    var reviewed by rememberSaveable { mutableIntStateOf(0) }
    val card = cards.getOrNull(index)
    Column(Modifier.fillMaxSize().padding(WindowInsets.safeDrawing.asPaddingValues())) {
        TheosTopBar("Revisão inteligente", "$reviewed revistos • ${cards.size - reviewed} restantes", onBack)
        if (card == null) {
            AppEmptyState(Icons.Rounded.Style, "Revisão concluída", "Você terminou os flashcards de hoje.", Modifier.weight(1f))
        } else {
            Column(Modifier.fillMaxSize().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                LinearProgressIndicator({ reviewed / cards.size.toFloat() }, Modifier.fillMaxWidth().height(8.dp), strokeCap = androidx.compose.ui.graphics.StrokeCap.Round)
                Spacer(Modifier.weight(1f))
                GlassCard(Modifier.fillMaxWidth().height(340.dp).clickable { revealed = !revealed }) {
                    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                        Text(if (revealed) "RESPOSTA" else "PERGUNTA", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.height(22.dp))
                        Text(if (revealed) card.back else card.front, style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
                        Spacer(Modifier.height(24.dp))
                        Text(if (revealed) "Como foi esta revisão?" else "Toque no cartão para revelar", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Spacer(Modifier.height(20.dp))
                AnimatedVisibility(revealed) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        ReviewButton("Difícil", Danger, Modifier.weight(1f)) { reviewed++; index++; revealed = false }
                        ReviewButton("Médio", Warning, Modifier.weight(1f)) { reviewed++; index++; revealed = false }
                        ReviewButton("Fácil", Success, Modifier.weight(1f)) { reviewed++; index++; revealed = false }
                    }
                }
                Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun ReviewButton(text: String, color: Color, modifier: Modifier, onClick: () -> Unit) {
    OutlinedButton(onClick, modifier.height(50.dp), colors = ButtonDefaults.outlinedButtonColors(contentColor = color), border = androidx.compose.foundation.BorderStroke(1.dp, color.copy(alpha = .4f))) { Text(text) }
}
