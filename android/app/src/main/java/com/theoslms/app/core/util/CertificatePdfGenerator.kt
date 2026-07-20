package com.theoslms.app.core.util

import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import java.io.File
import java.io.FileOutputStream

object CertificatePdfGenerator {
    fun generate(
        context: Context,
        studentName: String,
        courseName: String,
        schoolName: String,
        code: String
    ): File {
        val document = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(1123, 794, 1).create()
        val page = document.startPage(pageInfo)
        val canvas = page.canvas
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        canvas.drawColor(Color.rgb(248, 246, 238))
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 8f
        paint.color = Color.rgb(20, 33, 61)
        canvas.drawRect(34f, 34f, 1089f, 760f, paint)
        paint.strokeWidth = 2f
        paint.color = Color.rgb(212, 160, 23)
        canvas.drawRect(50f, 50f, 1073f, 744f, paint)

        paint.style = Paint.Style.FILL
        paint.textAlign = Paint.Align.CENTER
        paint.color = Color.rgb(20, 33, 61)
        paint.textSize = 40f
        paint.isFakeBoldText = true
        canvas.drawText("CERTIFICADO DE CONCLUSÃO", 561f, 170f, paint)

        paint.textSize = 22f
        paint.isFakeBoldText = false
        canvas.drawText("Certificamos que", 561f, 238f, paint)
        paint.textSize = 42f
        paint.isFakeBoldText = true
        paint.color = Color.rgb(71, 84, 103)
        canvas.drawText(studentName, 561f, 310f, paint)

        paint.textSize = 22f
        paint.isFakeBoldText = false
        paint.color = Color.rgb(20, 33, 61)
        canvas.drawText("concluiu com aproveitamento o curso", 561f, 365f, paint)
        paint.textSize = 34f
        paint.isFakeBoldText = true
        canvas.drawText(courseName, 561f, 425f, paint)

        paint.textSize = 20f
        paint.isFakeBoldText = false
        canvas.drawText(schoolName, 561f, 495f, paint)
        paint.textSize = 16f
        paint.color = Color.DKGRAY
        canvas.drawText("Código de validação: $code", 561f, 650f, paint)

        document.finishPage(page)
        val output = File(context.cacheDir, "certificado-$code.pdf")
        FileOutputStream(output).use(document::writeTo)
        document.close()
        return output
    }
}
