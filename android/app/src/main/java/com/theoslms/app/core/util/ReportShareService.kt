package com.theoslms.app.core.util

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.theoslms.app.core.business.ReportExporter
import com.theoslms.app.data.local.AttendanceRecordEntity
import com.theoslms.app.data.local.GradeEntity
import com.theoslms.app.data.local.InvoiceEntity
import com.theoslms.app.data.local.PaymentEntity
import java.io.File

object ReportShareService {
    fun exportAndShare(
        context: Context,
        payments: List<PaymentEntity>,
        invoices: List<InvoiceEntity>,
        attendance: List<AttendanceRecordEntity>,
        grades: List<GradeEntity>
    ) {
        val csv = ReportExporter.buildSchoolCsv(payments, invoices, attendance, grades)
        val file = File(context.cacheDir, "relatorio-theos-${System.currentTimeMillis()}.csv")
        file.writeText(csv, Charsets.UTF_8)
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Relatório Theos LMS")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Partilhar relatório"))
    }
}
