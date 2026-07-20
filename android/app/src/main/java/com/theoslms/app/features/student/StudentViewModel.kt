package com.theoslms.app.features.student

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.theoslms.app.core.model.SessionUser
import com.theoslms.app.data.local.*
import com.theoslms.app.data.repository.TheosRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ActionState(val loading: Boolean = false, val success: String? = null, val error: String? = null)

class StudentViewModel(
    private val repository: TheosRepository,
    val user: SessionUser
) : ViewModel() {
    val courses: StateFlow<List<CourseEntity>> = repository.courses().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val enrollments: StateFlow<List<EnrollmentEntity>> = repository.enrollments(user.id).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val notes: StateFlow<List<NoteEntity>> = repository.notes(user.id).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val certificates: StateFlow<List<CertificateEntity>> = repository.certificates(user.id).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val notifications: StateFlow<List<NotificationEntity>> = repository.notifications(user.id).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val actionState = kotlinx.coroutines.flow.MutableStateFlow(ActionState())

    fun course(id: String): Flow<CourseEntity?> = repository.course(id)
    fun modules(courseId: String): Flow<List<ModuleEntity>> = repository.modules(courseId)
    fun lessons(courseId: String): Flow<List<LessonEntity>> = repository.lessons(courseId)
    fun lesson(id: String): Flow<LessonEntity?> = repository.lesson(id)
    fun questions(lessonId: String): Flow<List<QuizQuestionEntity>> = repository.questions(lessonId)
    fun flashcards(courseId: String): Flow<List<FlashcardEntity>> = repository.flashcards(courseId)

    fun purchase(course: CourseEntity, method: String, coupon: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            actionState.value = ActionState(loading = true)
            repository.purchaseCourse(user, course, method, coupon)
                .onSuccess { actionState.value = ActionState(success = "Pagamento aprovado e matrícula criada."); onSuccess() }
                .onFailure { actionState.value = ActionState(error = it.message) }
        }
    }

    fun markLessonComplete(courseId: String, lessonId: String, totalLessons: Int) {
        viewModelScope.launch {
            repository.markLessonComplete(user.id, courseId, lessonId, totalLessons)
            actionState.value = ActionState(success = "Aula concluída.")
        }
    }

    fun saveNote(courseId: String?, lessonId: String?, title: String, body: String) {
        viewModelScope.launch {
            runCatching { repository.saveNote(user.id, courseId, lessonId, title, body) }
                .onSuccess { actionState.value = ActionState(success = "Anotação guardada.") }
                .onFailure { actionState.value = ActionState(error = it.message) }
        }
    }

    fun deleteNote(id: String) = viewModelScope.launch { repository.deleteNote(user.id, id) }
    fun markNotificationRead(id: String) = viewModelScope.launch { repository.markNotificationRead(user.id, id) }
    fun clearMessage() { actionState.value = ActionState() }

    class Factory(private val repository: TheosRepository, private val user: SessionUser) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = StudentViewModel(repository, user) as T
    }
}
