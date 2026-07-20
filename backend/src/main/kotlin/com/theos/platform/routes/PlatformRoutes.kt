package com.theos.platform.routes

import com.theos.platform.domain.*
import com.theos.platform.repositories.*
import com.theos.platform.security.Permission
import com.theos.platform.security.appPrincipal
import com.theos.platform.security.require
import com.theos.platform.security.requireAny
import io.ktor.http.HttpStatusCode
import io.ktor.server.auth.authenticate
import io.ktor.server.request.receive
import io.ktor.server.routing.*

fun Route.platformRoutes(
    dashboard: DashboardRepository,
    academic: AcademicRepository,
    finance: FinanceRepository,
    lms: LmsRepository,
    sync: SyncRepository,
    audit: AuditRepository
) {
    authenticate("auth-jwt") {
        route("/api/v1") {
            get("/dashboard/summary") {
                val principal = call.require(Permission.READ_DASHBOARD)
                call.respondData(dashboard.summary(principal))
            }

            route("/academic") {
                get("/setup") {
                    val principal = call.requireAny(Permission.MANAGE_CLASSES, Permission.TAKE_ATTENDANCE, Permission.MANAGE_GRADES)
                    call.respondData(academic.setup(principal))
                }
                get("/students") {
                    val principal = call.require(Permission.MANAGE_STUDENTS)
                    val (items, next) = academic.listStudents(principal, call.request.queryParameters["cursor"], call.request.queryParameters["limit"]?.toIntOrNull() ?: 20)
                    call.respondData(items, nextCursor = next)
                }
                post("/students") {
                    val principal = call.require(Permission.MANAGE_STUDENTS)
                    val created = academic.createStudent(principal, call.receive<CreateStudentRequest>())
                    audit.record(principal, "STUDENT_CREATED", "STUDENT", created.id, afterJson = "{\"name\":\"${created.name.replace("\"", "") }\"}")
                    call.respondData(created, HttpStatusCode.Created)
                }
                get("/classes") {
                    val principal = call.require(Permission.READ_DASHBOARD)
                    call.respondData(academic.listClasses(principal))
                }
                post("/classes") {
                    val principal = call.require(Permission.MANAGE_CLASSES)
                    val created = academic.createClass(principal, call.receive<CreateClassRequest>())
                    audit.record(principal, "CLASS_CREATED", "CLASS", created.id)
                    call.respondData(created, HttpStatusCode.Created)
                }
                get("/classes/{id}/students") {
                    val principal = call.requireAny(Permission.TAKE_ATTENDANCE, Permission.MANAGE_STUDENTS)
                    val id = call.parameters["id"] ?: throw ValidationException("Identificador da turma ausente.")
                    call.respondData(academic.listClassStudents(principal, id))
                }
                post("/enrollments") {
                    val principal = call.require(Permission.MANAGE_STUDENTS)
                    val enrollment = academic.enrollStudent(principal, call.receive<CreateEnrollmentRequest>())
                    audit.record(principal, "STUDENT_ENROLLED", "ENROLLMENT", enrollment.id)
                    call.respondData(enrollment, HttpStatusCode.Created)
                }
                post("/attendance/sessions") {
                    val principal = call.require(Permission.TAKE_ATTENDANCE)
                    val created = academic.openAttendance(principal, call.receive<OpenAttendanceRequest>())
                    audit.record(principal, "ATTENDANCE_OPENED", "ATTENDANCE_SESSION", created.id)
                    call.respondData(created, HttpStatusCode.Created)
                }
                put("/attendance/sessions/{id}/records") {
                    val principal = call.require(Permission.TAKE_ATTENDANCE)
                    val id = call.parameters["id"] ?: throw ValidationException("Identificador da chamada ausente.")
                    val marks = call.receive<List<AttendanceMarkRequest>>()
                    val result = academic.markAttendance(principal, id, marks)
                    audit.record(principal, "ATTENDANCE_MARKED", "ATTENDANCE_SESSION", id)
                    call.respondData(result)
                }
                post("/attendance/sessions/{id}/close") {
                    val principal = call.require(Permission.TAKE_ATTENDANCE)
                    val id = call.parameters["id"] ?: throw ValidationException("Identificador da chamada ausente.")
                    val closed = academic.closeAttendance(principal, id)
                    audit.record(principal, "ATTENDANCE_CLOSED", "ATTENDANCE_SESSION", id)
                    call.respondData(closed)
                }
                get("/classes/{id}/diary") {
                    val principal = call.requireAny(Permission.TAKE_ATTENDANCE, Permission.MANAGE_CLASSES)
                    val id = call.parameters["id"] ?: throw ValidationException("Identificador da turma ausente.")
                    call.respondData(academic.listDiary(principal, id))
                }
                post("/diary") {
                    val principal = call.require(Permission.TAKE_ATTENDANCE)
                    val entry = academic.saveDiary(principal, call.receive<ClassDiaryRequest>())
                    audit.record(principal, "CLASS_DIARY_SAVED", "CLASS_DIARY", entry.id)
                    call.respondData(entry, HttpStatusCode.Created)
                }
                post("/grades") {
                    val principal = call.require(Permission.MANAGE_GRADES)
                    val created = academic.recordGrade(principal, call.receive<GradeRequest>())
                    audit.record(principal, "GRADE_RECORDED", "GRADE", created.id)
                    call.respondData(created, HttpStatusCode.Created)
                }
                get("/students/{id}/grades") {
                    val principal = call.require(Permission.MANAGE_GRADES)
                    val id = call.parameters["id"] ?: throw ValidationException("Identificador do aluno ausente.")
                    call.respondData(academic.listGrades(principal, id))
                }
            }

            route("/finance") {
                get("/invoices") {
                    val principal = call.require(Permission.MANAGE_FINANCE)
                    call.respondData(finance.listInvoices(principal, call.request.queryParameters["status"]))
                }
                post("/invoices") {
                    val principal = call.require(Permission.MANAGE_FINANCE)
                    val created = finance.createInvoices(principal, call.receive<CreateInvoiceRequest>())
                    created.forEach { audit.record(principal, "INVOICE_CREATED", "INVOICE", it.id) }
                    call.respondData(created, HttpStatusCode.Created)
                }
                post("/payments/confirm") {
                    val principal = call.require(Permission.MANAGE_FINANCE)
                    val invoice = finance.recordPayment(principal, call.receive<RecordPaymentRequest>())
                    audit.record(principal, "PAYMENT_CONFIRMED", "INVOICE", invoice.id)
                    call.respondData(invoice)
                }
            }

            route("/lms") {
                get("/courses") {
                    val principal = call.appPrincipal()
                    call.respondData(lms.listCourses(principal))
                }
                post("/courses") {
                    val principal = call.require(Permission.MANAGE_COURSES)
                    val created = lms.createCourse(principal, call.receive<CreateCourseRequest>())
                    audit.record(principal, "COURSE_CREATED", "COURSE", created.id)
                    call.respondData(created, HttpStatusCode.Created)
                }
                post("/courses/{id}/publish") {
                    val principal = call.require(Permission.MANAGE_COURSES)
                    val id = call.parameters["id"] ?: throw ValidationException("Identificador do curso ausente.")
                    val published = lms.publish(principal, id)
                    audit.record(principal, "COURSE_PUBLISHED", "COURSE", id)
                    call.respondData(published)
                }
            }

            route("/sync") {
                post("/push") {
                    val principal = call.require(Permission.SYNC_DATA)
                    call.respondData(sync.push(principal, call.receive<SyncPushRequest>()))
                }
                get("/pull") {
                    val principal = call.require(Permission.SYNC_DATA)
                    call.respondData(sync.pull(principal, call.request.queryParameters["cursor"]))
                }
            }
        }
    }
}
