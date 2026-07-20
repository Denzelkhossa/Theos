package com.theoslms.app.navigation

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.*
import androidx.navigation.navArgument
import com.theoslms.app.*
import com.theoslms.app.core.design.*
import com.theoslms.app.core.model.UserRole
import com.theoslms.app.core.security.AccessRuleEngine
import com.theoslms.app.features.admin.*
import com.theoslms.app.features.auth.*
import com.theoslms.app.features.common.AdaptiveAppShell
import com.theoslms.app.features.student.*

@Composable
fun TheosApp() {
    val application = LocalContext.current.applicationContext as TheosApplication
    val appViewModel: AppViewModel = viewModel(factory = AppViewModel.Factory(application.repository))
    val state by appViewModel.state.collectAsState()
    val authState by appViewModel.authState.collectAsState()
    val theme = (state as? AppLoadState.Ready)?.themeMode ?: com.theoslms.app.core.model.AppThemeMode.SYSTEM

    TheosTheme(theme) {
        LiquidBackground {
            AnimatedContent(state, label = "app-state") { current ->
                when (current) {
                    AppLoadState.Loading -> SplashContent()
                    is AppLoadState.Failed -> FatalError(current.message)
                    is AppLoadState.Ready -> when {
                        !current.onboardingDone -> OnboardingScreen(appViewModel::finishOnboarding)
                        current.user == null -> AuthNavigation(
                            state = authState,
                            onLogin = appViewModel::login,
                            onQuickLogin = appViewModel::quickLogin,
                            onRegister = appViewModel::register,
                            onAdmission = appViewModel::submitAdmission
                        )
                        else -> MainNavigation(
                            user = current.user,
                            themeMode = current.themeMode,
                            repository = application.repository,
                            onTheme = appViewModel::setTheme,
                            onLogout = appViewModel::logout
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SplashContent() {
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        BrandMark(84.dp)
        Spacer(Modifier.height(22.dp))
        Text("Theos LMS", style = MaterialTheme.typography.headlineLarge)
        Text("A preparar a sua experiência…", color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(24.dp))
        CircularProgressIndicator()
    }
}

@Composable
private fun FatalError(message: String) {
    AppEmptyState(Icons.Rounded.AutoStories, "Não foi possível iniciar", message, Modifier.fillMaxSize())
}

@Composable
private fun AuthNavigation(
    state: AuthUiState,
    onLogin: (String, String) -> Unit,
    onQuickLogin: (UserRole) -> Unit,
    onRegister: (String, String, String) -> Unit,
    onAdmission: (String, String, String, String, String, String, String, String, String) -> Unit
) {
    val nav = rememberNavController()
    NavHost(navController = nav, startDestination = "login") {
        composable("login") {
            LoginScreen(state, onLogin, onQuickLogin, onRegister = { nav.navigate("register") }, onAdmission = { nav.navigate("admission") })
        }
        composable("register") { RegisterScreen(state, onRegister, onBack = { nav.popBackStack() }) }
        composable("admission") { AdmissionPublicScreen(state, { nav.popBackStack() }, onAdmission) }
    }
}

@Composable
private fun PermissionGate(
    user: com.theoslms.app.core.model.SessionUser,
    vararg permissions: AccessRuleEngine.Permission,
    content: @Composable () -> Unit
) {
    val allowed = permissions.isEmpty() || permissions.any { AccessRuleEngine.can(user.role, it) }
    if (allowed) content() else AppEmptyState(
        Icons.Rounded.AutoStories,
        "Acesso restrito",
        "A sua função não possui permissão para abrir esta área.",
        Modifier.fillMaxSize()
    )
}

@Composable
private fun MainNavigation(
    user: com.theoslms.app.core.model.SessionUser,
    themeMode: com.theoslms.app.core.model.AppThemeMode,
    repository: com.theoslms.app.data.repository.TheosRepository,
    onTheme: (com.theoslms.app.core.model.AppThemeMode) -> Unit,
    onLogout: () -> Unit
) {
    val nav = rememberNavController()
    val backStack by nav.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route?.substringBefore('/') ?: "home"
    val studentViewModel: StudentViewModel = viewModel(key = "student-${user.id}", factory = StudentViewModel.Factory(repository, user))
    val managementViewModel: ManagementViewModel = viewModel(key = "management-${user.id}", factory = ManagementViewModel.Factory(repository, user))

    val courses by studentViewModel.courses.collectAsState()
    val enrollments by studentViewModel.enrollments.collectAsState()
    val notes by studentViewModel.notes.collectAsState()
    val certificates by studentViewModel.certificates.collectAsState()
    val notifications by studentViewModel.notifications.collectAsState()
    val actionState by studentViewModel.actionState.collectAsState()

    val managedCourses by managementViewModel.courses.collectAsState()
    val users by managementViewModel.users.collectAsState()
    val payments by managementViewModel.payments.collectAsState()
    val schools by managementViewModel.schools.collectAsState()
    val managementAction by managementViewModel.actionState.collectAsState()
    val guardians by managementViewModel.guardians.collectAsState()
    val applications by managementViewModel.applications.collectAsState()
    val classGroups by managementViewModel.classGroups.collectAsState()
    val attendanceSessions by managementViewModel.attendanceSessions.collectAsState()
    val attendanceRecords by managementViewModel.attendanceRecords.collectAsState()
    val tuitionPlans by managementViewModel.tuitionPlans.collectAsState()
    val invoices by managementViewModel.invoices.collectAsState()
    val coupons by managementViewModel.coupons.collectAsState()
    val grades by managementViewModel.grades.collectAsState()
    val parentNotifications by managementViewModel.parentNotifications.collectAsState()
    val videoAssets by managementViewModel.videoAssets.collectAsState()
    val videoProgress by managementViewModel.videoProgress.collectAsState()
    val integrations by managementViewModel.integrations.collectAsState()

    AdaptiveAppShell(
        user = user,
        currentRoute = currentRoute,
        onNavigate = { route ->
            nav.navigate(route) {
                popUpTo("home") { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        }
    ) { shellPadding ->
        NavHost(navController = nav, startDestination = "home", modifier = Modifier.fillMaxSize()) {
            composable("home") {
                if (user.role == UserRole.STUDENT) {
                    StudentDashboardScreen(
                        user, courses, enrollments, notifications, shellPadding,
                        onCourse = { nav.navigate("course/$it") },
                        onContinue = { nav.navigate("lesson/$it") },
                        onNotifications = { nav.navigate("notifications") },
                        onProgress = { nav.navigate("progress") }
                    )
                } else {
                    RoleDashboardScreen(
                        user, managedCourses, users, payments, schools, shellPadding,
                        onCourses = { nav.navigate("manage_courses") },
                        onUsers = { nav.navigate("manage_users") },
                        onPayments = { nav.navigate("payments") },
                        onBranding = { nav.navigate("branding") }
                    )
                }
            }
            composable("catalog") { PermissionGate(user, AccessRuleEngine.Permission.STUDY_COURSES) { CatalogScreen(courses, shellPadding) { nav.navigate("course/$it") } } }
            composable("study") { PermissionGate(user, AccessRuleEngine.Permission.STUDY_COURSES) { StudyScreen(courses, enrollments, shellPadding, { nav.navigate("course/$it") }, { nav.navigate("lesson/$it") }, { nav.navigate("flashcards/$it") }) } }
            composable("library") { PermissionGate(user, AccessRuleEngine.Permission.STUDY_COURSES) { LibraryScreen(notes, shellPadding, studentViewModel::deleteNote) } }
            composable("profile") { ProfileScreen(user, themeMode, shellPadding, onTheme, { nav.navigate("certificates") }, { nav.navigate("progress") }, onLogout) }
            composable("notifications") { NotificationsScreen(notifications, { nav.popBackStack() }, studentViewModel::markNotificationRead) }
            composable("progress") { ProgressScreen(enrollments) { nav.popBackStack() } }
            composable("certificates") { CertificatesScreen(certificates, courses, user) { nav.popBackStack() } }

            composable("course/{courseId}", arguments = listOf(navArgument("courseId") { type = NavType.StringType })) { entry ->
                val id = entry.arguments?.getString("courseId").orEmpty()
                val course by studentViewModel.course(id).collectAsState(initial = null)
                val modules by studentViewModel.modules(id).collectAsState(initial = emptyList())
                val lessons by studentViewModel.lessons(id).collectAsState(initial = emptyList())
                val enrollment = enrollments.firstOrNull { it.courseId == id }
                CourseDetailScreen(course, modules, lessons, enrollment, { nav.popBackStack() }, { nav.navigate("checkout/$id") }, { nav.navigate("lesson/$it") })
            }
            composable("checkout/{courseId}", arguments = listOf(navArgument("courseId") { type = NavType.StringType })) { entry ->
                val id = entry.arguments?.getString("courseId").orEmpty()
                val course by studentViewModel.course(id).collectAsState(initial = null)
                CheckoutScreen(course, actionState, { nav.popBackStack() }) { selected, method, coupon ->
                    studentViewModel.purchase(selected, method, coupon) { nav.popBackStack() }
                }
            }
            composable("lesson/{lessonId}", arguments = listOf(navArgument("lessonId") { type = NavType.StringType })) { entry ->
                val id = entry.arguments?.getString("lessonId").orEmpty()
                val lesson by studentViewModel.lesson(id).collectAsState(initial = null)
                val courseLessons = lesson?.let { current -> studentViewModel.lessons(current.courseId).collectAsState(initial = emptyList()).value }.orEmpty()
                LessonScreen(
                    lesson, courseLessons, { nav.popBackStack() },
                    onOpenLesson = { nav.navigate("lesson/$it") },
                    onQuiz = { nav.navigate("quiz/$it") },
                    onComplete = { item, total -> studentViewModel.markLessonComplete(item.courseId, item.id, total) },
                    onSaveNote = { title, body -> studentViewModel.saveNote(lesson?.courseId, lesson?.id, title, body) }
                )
            }
            composable("quiz/{lessonId}", arguments = listOf(navArgument("lessonId") { type = NavType.StringType })) { entry ->
                val id = entry.arguments?.getString("lessonId").orEmpty()
                val questions by studentViewModel.questions(id).collectAsState(initial = emptyList())
                QuizScreen(questions) { nav.popBackStack() }
            }
            composable("flashcards/{courseId}", arguments = listOf(navArgument("courseId") { type = NavType.StringType })) { entry ->
                val id = entry.arguments?.getString("courseId").orEmpty()
                val cards by studentViewModel.flashcards(id).collectAsState(initial = emptyList())
                FlashcardsScreen(cards) { nav.popBackStack() }
            }

            composable("operations") { PermissionGate(user, AccessRuleEngine.Permission.MANAGE_ADMISSIONS, AccessRuleEngine.Permission.MANAGE_TUITION, AccessRuleEngine.Permission.MANAGE_ATTENDANCE) { OperationsHubScreen(shellPadding) { nav.navigate(it) } } }
            composable("admissions") { PermissionGate(user, AccessRuleEngine.Permission.MANAGE_ADMISSIONS) { AdmissionsScreen(applications, managedCourses, shellPadding, managementAction, managementViewModel::clearFeedback, managementViewModel::reviewAdmission) } }
            composable("tuition") {
                PermissionGate(user, AccessRuleEngine.Permission.MANAGE_TUITION) {
                    TuitionScreen(tuitionPlans, invoices, users, managedCourses, shellPadding, managementAction, managementViewModel::clearFeedback,
                        managementViewModel::createTuitionPlan, managementViewModel::createInvoice, managementViewModel::markInvoicePaid)
                }
            }
            composable("attendance") {
                PermissionGate(user, AccessRuleEngine.Permission.MANAGE_ATTENDANCE) {
                    AttendanceScreen(classGroups, attendanceSessions, attendanceRecords, users, managedCourses, shellPadding, managementAction,
                        managementViewModel::clearFeedback, managementViewModel::createClass, managementViewModel::addStudent, managementViewModel::openAttendance, managementViewModel::markAttendance)
                }
            }
            composable("grades") { PermissionGate(user, AccessRuleEngine.Permission.MANAGE_GRADES) { GradesScreen(grades, classGroups, users, shellPadding, managementAction, managementViewModel::clearFeedback, managementViewModel::saveGrade) } }
            composable("videos") { PermissionGate(user, AccessRuleEngine.Permission.MANAGE_VIDEO) { VideosScreen(videoAssets, videoProgress, managedCourses, shellPadding, managementAction, managementViewModel::clearFeedback, managementViewModel::registerVideo, managementViewModel::advanceVideo) } }
            composable("communications") { PermissionGate(user, AccessRuleEngine.Permission.NOTIFY_GUARDIANS) { CommunicationsScreen(parentNotifications, guardians, users, shellPadding, managementAction, managementViewModel::clearFeedback, managementViewModel::notifyGuardian) } }
            composable("coupons") { PermissionGate(user, AccessRuleEngine.Permission.MANAGE_TUITION) { CouponsScreen(coupons, shellPadding, managementAction, managementViewModel::clearFeedback, managementViewModel::createCoupon) } }
            composable("integrations") { PermissionGate(user, AccessRuleEngine.Permission.MANAGE_INTEGRATIONS) { IntegrationsScreen(integrations, shellPadding, managementAction, managementViewModel::clearFeedback, managementViewModel::toggleIntegration) } }

            composable("manage_courses") {
                PermissionGate(user, AccessRuleEngine.Permission.CREATE_COURSES) {
                    ManageCoursesScreen(
                        courses = managedCourses,
                        contentPadding = shellPadding,
                        canEdit = true,
                        actionState = managementAction,
                        onClearFeedback = managementViewModel::clearFeedback,
                        onCreate = managementViewModel::createCourse
                    )
                }
            }
            composable("manage_users") { PermissionGate(user, AccessRuleEngine.Permission.MANAGE_STUDENTS, AccessRuleEngine.Permission.MANAGE_TEAM) { ManageUsersScreen(users, user, shellPadding, managementAction, managementViewModel::clearFeedback, managementViewModel::invite) } }
            composable("payments") { PermissionGate(user, AccessRuleEngine.Permission.VIEW_FINANCE, AccessRuleEngine.Permission.MANAGE_PLATFORM) { PaymentsScreen(payments, users, shellPadding) } }
            composable("reports") { PermissionGate(user, AccessRuleEngine.Permission.VIEW_FINANCE, AccessRuleEngine.Permission.MANAGE_PLATFORM) { SchoolReportsScreen(payments, invoices, attendanceRecords, grades, shellPadding) } }
            composable("tasks") { TasksScreen(shellPadding) }
            composable("branding") { PermissionGate(user, AccessRuleEngine.Permission.MANAGE_BRANDING) { BrandingScreen(shellPadding, managementAction, managementViewModel::clearFeedback, managementViewModel::saveBrand) } }
            composable("schools") { PermissionGate(user, AccessRuleEngine.Permission.MANAGE_PLATFORM) { SchoolsScreen(schools, shellPadding, managementAction, managementViewModel::clearFeedback, managementViewModel::createSchool, managementViewModel::toggleSchool) } }
            composable("plans") { PermissionGate(user, AccessRuleEngine.Permission.MANAGE_PLATFORM) { PlansScreen(shellPadding) } }
        }
    }
}
