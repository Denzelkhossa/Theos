package com.theoslms.app.features.auth

import com.theoslms.app.BuildConfig

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.theoslms.app.AuthUiState
import com.theoslms.app.core.design.*
import com.theoslms.app.core.model.UserRole

@Composable
fun OnboardingScreen(onFinish: () -> Unit) {
    var page by rememberSaveable { mutableIntStateOf(0) }
    val pages = listOf(
        Triple(Icons.Rounded.AutoStories, "Estude com profundidade", "Cursos organizados, aulas, quizzes, flashcards e certificados num só lugar."),
        Triple(Icons.Rounded.Insights, "Acompanhe cada avanço", "Metas, sequência de estudo, notas e progresso para manter a aprendizagem consistente."),
        Triple(Icons.Rounded.Domain, "Feito para escolas", "Uma plataforma white-label para estudantes, professores, gestores e proprietários.")
    )
    LiquidBackground {
        Column(
            Modifier.fillMaxSize().padding(WindowInsets.safeDrawing.asPaddingValues()).padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                BrandMark()
                Spacer(Modifier.width(10.dp))
                Text("Theos LMS", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.weight(1f))
                TextButton(onClick = onFinish) { Text("Saltar") }
            }
            Spacer(Modifier.weight(1f))
            AnimatedContent(page, label = "onboarding") { index ->
                val item = pages[index]
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        Modifier.size(150.dp).background(
                            Brush.radialGradient(listOf(MaterialTheme.colorScheme.primary.copy(alpha = .24f), Color.Transparent)),
                            CircleShape
                        ),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(Modifier.size(92.dp).background(MaterialTheme.colorScheme.surface.copy(alpha = .55f), RoundedCornerShape(30.dp)), contentAlignment = Alignment.Center) {
                            Icon(item.first, null, modifier = Modifier.size(48.dp), tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                    Spacer(Modifier.height(32.dp))
                    Text(item.second, style = MaterialTheme.typography.headlineLarge, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(14.dp))
                    Text(item.third, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
                }
            }
            Spacer(Modifier.weight(1f))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                pages.indices.forEach { index ->
                    Box(
                        Modifier.height(8.dp).width(if (page == index) 28.dp else 8.dp)
                            .background(if (page == index) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = .14f), CircleShape)
                    )
                }
            }
            Spacer(Modifier.height(24.dp))
            PremiumButton(
                text = if (page == pages.lastIndex) "Começar" else "Continuar",
                onClick = { if (page == pages.lastIndex) onFinish() else page++ },
                modifier = Modifier.fillMaxWidth(),
                icon = Icons.Rounded.ArrowForward
            )
        }
    }
}

@Composable
fun LoginScreen(
    state: AuthUiState,
    onLogin: (String, String) -> Unit,
    onQuickLogin: (UserRole) -> Unit,
    onRegister: () -> Unit,
    onAdmission: () -> Unit
) {
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var showPassword by rememberSaveable { mutableStateOf(false) }
    var showDemoAccounts by rememberSaveable { mutableStateOf(false) }
    var showRecovery by rememberSaveable { mutableStateOf(false) }

    LiquidBackground {
        Column(
            Modifier.fillMaxSize().padding(WindowInsets.safeDrawing.asPaddingValues()).padding(horizontal = 22.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(34.dp))
            BrandMark(76.dp)
            Spacer(Modifier.height(18.dp))
            Text("Bem-vindo ao Theos", style = MaterialTheme.typography.headlineLarge)
            Text("Conhecimento bíblico para uma fé sólida.", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
            Spacer(Modifier.height(30.dp))

            GlassCard(Modifier.fillMaxWidth()) {
                Text("Iniciar sessão", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(6.dp))
                Text("O sistema abre automaticamente o painel correto para cada perfil.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(20.dp))
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("E-mail") },
                    leadingIcon = { Icon(Icons.Rounded.Email, null) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    shape = RoundedCornerShape(17.dp)
                )
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Senha") },
                    leadingIcon = { Icon(Icons.Rounded.Lock, null) },
                    trailingIcon = {
                        IconButton(onClick = { showPassword = !showPassword }) {
                            Icon(if (showPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility, "Mostrar senha")
                        }
                    },
                    visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                    singleLine = true,
                    shape = RoundedCornerShape(17.dp)
                )
                TextButton(onClick = { showRecovery = true }, modifier = Modifier.align(Alignment.End)) { Text("Esqueci a senha") }
                AnimatedVisibility(state.error != null) {
                    Text(state.error.orEmpty(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(bottom = 10.dp))
                }
                PremiumButton(
                    text = if (state.loading) "A entrar…" else "Entrar",
                    onClick = { onLogin(email, password) },
                    enabled = !state.loading,
                    modifier = Modifier.fillMaxWidth(),
                    icon = Icons.Rounded.Login
                )
                Spacer(Modifier.height(10.dp))
                OutlinedButton(onClick = onRegister, modifier = Modifier.fillMaxWidth().height(52.dp), shape = RoundedCornerShape(17.dp)) {
                    Text("Criar conta de estudante")
                }
                Spacer(Modifier.height(9.dp))
                TextButton(onClick = onAdmission, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Rounded.AppRegistration, null); Spacer(Modifier.width(8.dp)); Text("Solicitar matrícula à escola")
                }
            }

            if (BuildConfig.DEMO_MODE) {
            Spacer(Modifier.height(16.dp))
            GlassCard(Modifier.fillMaxWidth(), onClick = { showDemoAccounts = !showDemoAccounts }, padding = PaddingValues(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.AdminPanelSettings, null, tint = Gold)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Acessos de demonstração", fontWeight = FontWeight.SemiBold)
                        Text("Aluno, responsável, professor, secretaria e gestão", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Icon(if (showDemoAccounts) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, null)
                }
                AnimatedVisibility(showDemoAccounts) {
                    Column(Modifier.padding(top = 14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        DemoRoleButton(UserRole.STUDENT, Icons.Rounded.School, onQuickLogin)
                        DemoRoleButton(UserRole.GUARDIAN, Icons.Rounded.FamilyRestroom, onQuickLogin)
                        DemoRoleButton(UserRole.TEACHER, Icons.Rounded.CoPresent, onQuickLogin)
                        DemoRoleButton(UserRole.SECRETARY, Icons.Rounded.Badge, onQuickLogin)
                        DemoRoleButton(UserRole.SCHOOL_ADMIN, Icons.Rounded.SettingsSuggest, onQuickLogin)
                        DemoRoleButton(UserRole.SCHOOL_OWNER, Icons.Rounded.Domain, onQuickLogin)
                        DemoRoleButton(UserRole.FINANCE, Icons.Rounded.AccountBalanceWallet, onQuickLogin)
                        DemoRoleButton(UserRole.SUPER_ADMIN, Icons.Rounded.Hub, onQuickLogin)
                        Text("Senha das contas demo: 123456", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            }
            Spacer(Modifier.height(28.dp))
            Text("Ao continuar, concorda com os Termos de Uso e a Política de Privacidade.", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
            Spacer(Modifier.height(30.dp))
        }
        if (showRecovery) AlertDialog(
            onDismissRequest = { showRecovery = false },
            confirmButton = { TextButton(onClick = { showRecovery = false }) { Text("Entendido") } },
            title = { Text("Recuperar senha") },
            text = { Text("No modo demonstração, use os acessos rápidos. Em produção, a escola pode ligar um serviço de e-mail para enviar um código temporário e permitir a redefinição segura da senha.") }
        )
    }
}

@Composable
private fun DemoRoleButton(role: UserRole, icon: androidx.compose.ui.graphics.vector.ImageVector, onQuickLogin: (UserRole) -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = .5f))
            .clickable { onQuickLogin(role) }.padding(13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, modifier = Modifier.size(20.dp), tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.width(10.dp))
        Text("Entrar como ${role.label}", modifier = Modifier.weight(1f), style = MaterialTheme.typography.labelLarge)
        Icon(Icons.Rounded.ChevronRight, null, modifier = Modifier.size(18.dp))
    }
}

@Composable
fun RegisterScreen(state: AuthUiState, onRegister: (String, String, String) -> Unit, onBack: () -> Unit) {
    var name by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var accepted by rememberSaveable { mutableStateOf(false) }

    LiquidBackground {
        Column(
            Modifier.fillMaxSize().padding(WindowInsets.safeDrawing.asPaddingValues()).verticalScroll(rememberScrollState())
        ) {
            TheosTopBar("Criar conta", "A conta pública é sempre criada como estudante.", onBack)
            Column(Modifier.padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                GlassCard(Modifier.fillMaxWidth()) {
                    Text("Comece a sua jornada", style = MaterialTheme.typography.headlineMedium)
                    Spacer(Modifier.height(18.dp))
                    OutlinedTextField(name, { name = it }, Modifier.fillMaxWidth(), label = { Text("Nome completo") }, leadingIcon = { Icon(Icons.Rounded.Person, null) }, shape = RoundedCornerShape(17.dp), singleLine = true)
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(email, { email = it }, Modifier.fillMaxWidth(), label = { Text("E-mail") }, leadingIcon = { Icon(Icons.Rounded.Email, null) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email), shape = RoundedCornerShape(17.dp), singleLine = true)
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(password, { password = it }, Modifier.fillMaxWidth(), label = { Text("Senha") }, leadingIcon = { Icon(Icons.Rounded.Lock, null) }, visualTransformation = PasswordVisualTransformation(), shape = RoundedCornerShape(17.dp), singleLine = true)
                    Spacer(Modifier.height(14.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(accepted, { accepted = it })
                        Text("Aceito os Termos de Uso e a Política de Privacidade.", style = MaterialTheme.typography.bodyMedium)
                    }
                    state.error?.let { Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(vertical = 8.dp)) }
                    Spacer(Modifier.height(10.dp))
                    PremiumButton("Criar conta", { onRegister(name, email, password) }, Modifier.fillMaxWidth(), enabled = accepted && !state.loading, icon = Icons.Rounded.PersonAdd)
                }
                Spacer(Modifier.height(16.dp))
                GlassCard(Modifier.fillMaxWidth(), padding = PaddingValues(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Security, null, tint = Success)
                        Spacer(Modifier.width(12.dp))
                        Text("Professores e administradores entram por convite da escola. O aluno não pode promover a própria conta.", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
    }
}

@Composable
fun BrandMark(size: androidx.compose.ui.unit.Dp = 52.dp) {
    Box(
        Modifier.size(size).background(Brush.linearGradient(listOf(Navy, Color(0xFF263E73))), RoundedCornerShape(size * .3f)),
        contentAlignment = Alignment.Center
    ) {
        Icon(Icons.Rounded.AutoStories, null, tint = GoldSoft, modifier = Modifier.size(size * .55f))
    }
}
