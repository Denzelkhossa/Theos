package com.theoslms.app.features.auth

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AppRegistration
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.theoslms.app.AuthUiState
import com.theoslms.app.core.design.GlassCard
import com.theoslms.app.core.design.PremiumButton
import com.theoslms.app.core.design.TheosTopBar

@Composable
fun AdmissionPublicScreen(
    state: AuthUiState,
    onBack: () -> Unit,
    onSubmit: (String, String, String, String, String, String, String, String, String) -> Unit
) {
    var name by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var phone by rememberSaveable { mutableStateOf("") }
    var birthDate by rememberSaveable { mutableStateOf("") }
    var guardianName by rememberSaveable { mutableStateOf("") }
    var guardianEmail by rememberSaveable { mutableStateOf("") }
    var guardianPhone by rememberSaveable { mutableStateOf("") }
    var courseId by rememberSaveable { mutableStateOf("course-systematic") }
    var notes by rememberSaveable { mutableStateOf("") }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        TheosTopBar("Solicitar matrícula", "A secretaria analisará os dados e enviará o convite.", onBack)
        Column(Modifier.padding(20.dp)) {
            GlassCard(Modifier.fillMaxWidth()) {
                Text("Dados do candidato", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(14.dp))
                OutlinedTextField(name, { name = it }, Modifier.fillMaxWidth(), label = { Text("Nome completo") }, leadingIcon = { Icon(Icons.Rounded.Person, null) }, shape = RoundedCornerShape(16.dp))
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(email, { email = it }, Modifier.fillMaxWidth(), label = { Text("E-mail") }, leadingIcon = { Icon(Icons.Rounded.Email, null) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email), shape = RoundedCornerShape(16.dp))
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(phone, { phone = it }, Modifier.fillMaxWidth(), label = { Text("Telefone") }, leadingIcon = { Icon(Icons.Rounded.Phone, null) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), shape = RoundedCornerShape(16.dp))
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(birthDate, { birthDate = it }, Modifier.fillMaxWidth(), label = { Text("Data de nascimento (AAAA-MM-DD)") }, shape = RoundedCornerShape(16.dp))
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(courseId, { courseId = it }, Modifier.fillMaxWidth(), label = { Text("Código do curso") }, supportingText = { Text("Demo: course-systematic, course-hermeneutics") }, shape = RoundedCornerShape(16.dp))
            }
            Spacer(Modifier.height(14.dp))
            GlassCard(Modifier.fillMaxWidth()) {
                Text("Responsável (opcional)", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(14.dp))
                OutlinedTextField(guardianName, { guardianName = it }, Modifier.fillMaxWidth(), label = { Text("Nome") }, shape = RoundedCornerShape(16.dp))
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(guardianEmail, { guardianEmail = it }, Modifier.fillMaxWidth(), label = { Text("E-mail") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email), shape = RoundedCornerShape(16.dp))
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(guardianPhone, { guardianPhone = it }, Modifier.fillMaxWidth(), label = { Text("Telefone") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), shape = RoundedCornerShape(16.dp))
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(notes, { notes = it }, Modifier.fillMaxWidth(), label = { Text("Observações") }, minLines = 3, shape = RoundedCornerShape(16.dp))
                state.error?.let { Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(top = 10.dp)) }
                state.message?.let { Text(it, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(top = 10.dp)) }
                Spacer(Modifier.height(16.dp))
                PremiumButton(
                    text = if (state.loading) "A enviar…" else "Enviar candidatura",
                    onClick = { onSubmit(name, email, phone, birthDate, guardianName, guardianEmail, guardianPhone, courseId, notes) },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !state.loading,
                    icon = Icons.Rounded.AppRegistration
                )
            }
            Spacer(Modifier.height(30.dp))
        }
    }
}
