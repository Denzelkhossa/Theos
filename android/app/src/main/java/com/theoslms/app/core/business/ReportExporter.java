package com.theoslms.app.core.business;

import com.theoslms.app.data.local.AttendanceRecordEntity;
import com.theoslms.app.data.local.GradeEntity;
import com.theoslms.app.data.local.InvoiceEntity;
import com.theoslms.app.data.local.PaymentEntity;
import java.util.List;

public final class ReportExporter {
    private ReportExporter() {}

    private static String safe(String value) {
        if (value == null) return "";
        String escaped = value.replace("\"", "\"\"");
        return "\"" + escaped + "\"";
    }

    public static String buildSchoolCsv(
            List<PaymentEntity> payments,
            List<InvoiceEntity> invoices,
            List<AttendanceRecordEntity> attendance,
            List<GradeEntity> grades
    ) {
        StringBuilder csv = new StringBuilder("sep=,\n");
        csv.append("PAGAMENTOS\nID,Aluno,Curso,Valor centavos,Estado,Método,Data\n");
        for (PaymentEntity item : payments) {
            csv.append(safe(item.getId())).append(',').append(safe(item.getUserId())).append(',')
                    .append(safe(item.getCourseId())).append(',').append(item.getAmountCents()).append(',')
                    .append(safe(item.getStatus())).append(',').append(safe(item.getMethod())).append(',')
                    .append(item.getCreatedAt()).append('\n');
        }
        csv.append("\nFATURAS\nNúmero,Aluno,Curso,Descrição,Valor centavos,Vencimento,Estado\n");
        for (InvoiceEntity item : invoices) {
            csv.append(safe(item.getNumber())).append(',').append(safe(item.getUserId())).append(',')
                    .append(safe(item.getCourseId())).append(',').append(safe(item.getDescription())).append(',')
                    .append(item.getAmountCents()).append(',').append(item.getDueAt()).append(',')
                    .append(safe(item.getStatus())).append('\n');
        }
        csv.append("\nPRESENÇA\nSessão,Aluno,Estado,Observação,Marcado em\n");
        for (AttendanceRecordEntity item : attendance) {
            csv.append(safe(item.getSessionId())).append(',').append(safe(item.getStudentId())).append(',')
                    .append(safe(item.getStatus())).append(',').append(safe(item.getNote())).append(',')
                    .append(item.getMarkedAt()).append('\n');
        }
        csv.append("\nNOTAS\nTurma,Aluno,Avaliação,Nota,Máximo,Peso,Período,Feedback\n");
        for (GradeEntity item : grades) {
            csv.append(safe(item.getClassId())).append(',').append(safe(item.getStudentId())).append(',')
                    .append(safe(item.getAssessmentName())).append(',').append(item.getScore()).append(',')
                    .append(item.getMaxScore()).append(',').append(item.getWeight()).append(',')
                    .append(safe(item.getTerm())).append(',').append(safe(item.getFeedback())).append('\n');
        }
        return csv.toString();
    }
}
