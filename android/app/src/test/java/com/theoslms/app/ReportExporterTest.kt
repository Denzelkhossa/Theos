package com.theoslms.app

import com.theoslms.app.core.business.ReportExporter
import com.theoslms.app.data.local.*
import org.junit.Assert.assertTrue
import org.junit.Test

class ReportExporterTest {
    @Test fun exportsFinancialAndAcademicSections() {
        val payment = PaymentEntity("p1", "s1", "u1", "c1", 10000, "APPROVED", "Card")
        val invoice = InvoiceEntity("i1", "s1", "u1", "c1", null, "INV-1", "Monthly", 10000, 1L)
        val attendance = AttendanceRecordEntity("a1", "u1", "PRESENT")
        val grade = GradeEntity("g1", "s1", "class1", "u1", "Quiz", 18.0, 20.0, createdBy = "teacher", term = "T1")
        val csv = ReportExporter.buildSchoolCsv(listOf(payment), listOf(invoice), listOf(attendance), listOf(grade))
        assertTrue(csv.contains("PAGAMENTOS"))
        assertTrue(csv.contains("FATURAS"))
        assertTrue(csv.contains("PRESENÇA"))
        assertTrue(csv.contains("NOTAS"))
    }
}
