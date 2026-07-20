package com.theoslms.app.features.admin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.theoslms.app.core.model.SessionUser
import com.theoslms.app.core.model.UserRole
import com.theoslms.app.data.local.*
import com.theoslms.app.data.repository.TheosRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ManagementActionState(val loading: Boolean = false, val message: String? = null, val error: String? = null)

class ManagementViewModel(
    private val repository: TheosRepository,
    val user: SessionUser
) : ViewModel() {
    private val schoolId = user.schoolId

    val users: StateFlow<List<UserEntity>> = (schoolId?.let(repository::usersBySchool) ?: repository.allUsers())
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val courses: StateFlow<List<CourseEntity>> = (schoolId?.let(repository::coursesBySchool) ?: repository.courses())
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val payments: StateFlow<List<PaymentEntity>> = (schoolId?.let(repository::paymentsBySchool) ?: repository.allPayments())
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val schools: StateFlow<List<SchoolEntity>> = repository.schools()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val guardians = (schoolId?.let(repository::guardiansBySchool) ?: flowOf(emptyList()))
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val applications = (schoolId?.let(repository::admissionApplications) ?: flowOf(emptyList()))
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val classGroups = (schoolId?.let(repository::classGroups) ?: flowOf(emptyList()))
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val attendanceSessions = (schoolId?.let(repository::attendanceSessions) ?: flowOf(emptyList()))
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val attendanceRecords = (schoolId?.let(repository::attendanceRecords) ?: flowOf(emptyList()))
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val tuitionPlans = (schoolId?.let(repository::tuitionPlans) ?: flowOf(emptyList()))
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val invoices = (schoolId?.let(repository::invoices) ?: flowOf(emptyList()))
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val coupons = (schoolId?.let(repository::schoolCoupons) ?: flowOf(emptyList()))
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val grades = (schoolId?.let(repository::grades) ?: flowOf(emptyList()))
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val parentNotifications = (schoolId?.let(repository::parentNotifications) ?: flowOf(emptyList()))
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val videoAssets = (schoolId?.let(repository::videoAssets) ?: flowOf(emptyList()))
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val videoProgress = (schoolId?.let(repository::videoWatchProgress) ?: flowOf(emptyList()))
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val integrations = (schoolId?.let(repository::integrationConfigs) ?: flowOf(emptyList()))
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val actionState = MutableStateFlow(ManagementActionState())

    private fun launchAction(success: String, done: (() -> Unit)? = null, block: suspend () -> Result<*>) {
        viewModelScope.launch {
            actionState.value = ManagementActionState(loading = true)
            block().onSuccess {
                actionState.value = ManagementActionState(message = success)
                done?.invoke()
            }.onFailure { actionState.value = ManagementActionState(error = it.message) }
        }
    }

    fun createCourse(title: String, description: String, category: String, priceCents: Int, certificate: Boolean, done: () -> Unit) =
        launchAction("Curso guardado como rascunho.", done) { repository.createCourse(user, title, description, category, priceCents, certificate) }

    fun invite(name: String, email: String, role: UserRole, done: () -> Unit) =
        launchAction("Convite criado para $email.", done) { repository.inviteMember(user, name, email, role) }

    fun saveBrand(name: String, slogan: String, color: Long, email: String, phone: String) =
        launchAction("Identidade da escola atualizada.") { repository.updateSchoolBrand(user, name, slogan, color, email, phone) }

    fun createSchool(name: String, ownerEmail: String, done: () -> Unit) =
        launchAction("Escola e convite do proprietário criados.", done) { repository.createSchool(user, name, ownerEmail) }

    fun toggleSchool(school: SchoolEntity) = viewModelScope.launch {
        runCatching { repository.setSchoolActive(user, school, !school.isActive) }
            .onSuccess { actionState.value = ManagementActionState(message = if (school.isActive) "Escola suspensa." else "Escola ativada.") }
            .onFailure { actionState.value = ManagementActionState(error = it.message) }
    }

    fun reviewAdmission(id: String, approve: Boolean) =
        launchAction(if (approve) "Candidatura aprovada e conta de aluno preparada." else "Candidatura recusada.") { repository.reviewAdmission(user, id, approve) }

    fun createClass(name: String, courseId: String, teacherId: String, term: String, start: String, end: String, done: () -> Unit) =
        launchAction("Turma criada.", done) { repository.createClassGroup(user, name, courseId, teacherId, term, start, end) }

    fun addStudent(classId: String, studentId: String) =
        launchAction("Aluno adicionado à turma.") { repository.addStudentToClass(user, classId, studentId) }

    fun openAttendance(classId: String, date: String, done: () -> Unit) =
        launchAction("Lista de presença aberta.", done) { repository.openAttendance(user, classId, date) }

    fun markAttendance(sessionId: String, studentId: String, status: String) =
        launchAction("Presença atualizada.") { repository.markAttendance(user, sessionId, studentId, status) }

    fun createTuitionPlan(name: String, cycle: String, amountCents: Int, installments: Int, discount: Int, done: () -> Unit) =
        launchAction("Plano de mensalidade criado.", done) { repository.createTuitionPlan(user, name, cycle, amountCents, installments, discount) }

    fun createInvoice(studentId: String, courseId: String, planId: String?, description: String, amountCents: Int, dueAt: Long, done: () -> Unit) =
        launchAction("Fatura emitida.", done) { repository.createInvoice(user, studentId, courseId, planId, description, amountCents, dueAt) }

    fun markInvoicePaid(invoiceId: String, method: String) =
        launchAction("Pagamento confirmado e matrícula liberada.") { repository.markInvoicePaid(user, invoiceId, method) }

    fun createCoupon(code: String, type: String, value: Int, validUntil: Long, maxUses: Int, done: () -> Unit) =
        launchAction("Cupom criado.", done) { repository.createSchoolCoupon(user, code, type, value, validUntil, maxUses) }

    fun saveGrade(classId: String, studentId: String, assessment: String, score: Double, max: Double, term: String, feedback: String, done: () -> Unit) =
        launchAction("Nota guardada.", done) { repository.saveGrade(user, classId, studentId, assessment, score, max, term, feedback) }

    fun notifyGuardian(studentId: String, guardianId: String?, title: String, message: String, channel: String, done: () -> Unit) =
        launchAction("Notificação enviada ao responsável.", done) { repository.sendGuardianNotification(user, studentId, guardianId, title, message, channel) }

    fun registerVideo(courseId: String, title: String, sourceType: String, sourceUrl: String, done: () -> Unit) =
        launchAction("Vídeo adicionado à fila de processamento.", done) { repository.registerVideo(user, courseId, title, sourceType, sourceUrl) }

    fun advanceVideo(videoId: String) =
        launchAction("Processamento do vídeo atualizado.") { repository.advanceVideoProcessing(user, videoId) }

    fun toggleIntegration(id: String) =
        launchAction("Estado da integração atualizado.") { repository.toggleIntegration(user, id) }

    fun clearFeedback() { actionState.value = ManagementActionState() }

    class Factory(private val repository: TheosRepository, private val user: SessionUser) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = ManagementViewModel(repository, user) as T
    }
}
