package com.theos.platform.repositories

import com.theos.platform.database.DatabaseFactory
import com.theos.platform.database.execute
import com.theos.platform.database.queryList
import com.theos.platform.database.queryOne
import com.theos.platform.database.uuid
import com.theos.platform.domain.*
import com.theos.platform.security.AppPrincipal
import java.sql.Date
import java.util.UUID

class FinanceRepository(private val database: DatabaseFactory) {
    fun listInvoices(principal: AppPrincipal, status: String?): List<InvoiceDto> = database.tenant(principal) { connection ->
        connection.queryList(
            """
            SELECT id, number, student_id, description, amount_cents + fine_cents + interest_cents - discount_cents AS total_cents,
                   due_date, status, pix_copy_paste, boleto_url
            FROM invoices
            WHERE tenant_id = ? AND (? IS NULL OR status = ?)
            ORDER BY due_date DESC, created_at DESC
            LIMIT 500
            """.trimIndent(),
            {
                setObject(1, UUID.fromString(principal.tenantId)); setString(2, status); setString(3, status)
            }
        ) {
            InvoiceDto(uuid("id"), getString("number"), uuid("student_id"), getString("description"), getLong("total_cents"), getDate("due_date").toString(), getString("status"), getString("pix_copy_paste"), getString("boleto_url"))
        }
    }

    fun createInvoices(principal: AppPrincipal, request: CreateInvoiceRequest): List<InvoiceDto> = database.tenant(principal) { connection ->
        if (request.amountCents <= 0) throw ValidationException("O valor da cobrança deve ser maior que zero.")
        if (request.discountCents < 0 || request.discountCents > request.amountCents) throw ValidationException("Desconto inválido.")
        if (request.installments !in 1..24) throw ValidationException("Quantidade de parcelas inválida.")
        if (request.description.trim().length < 3) throw ValidationException("Informe a descrição da cobrança.")
        val studentExists = connection.queryOne(
            "SELECT 1 FROM students WHERE tenant_id = ? AND id = ?",
            { setObject(1, UUID.fromString(principal.tenantId)); setObject(2, UUID.fromString(request.studentId)) }
        ) { getInt(1) } != null
        if (!studentExists) throw NotFoundException("Aluno não encontrado.")

        val grossBase = request.amountCents / request.installments
        val grossRemainder = request.amountCents % request.installments
        val discountBase = request.discountCents / request.installments
        val discountRemainder = request.discountCents % request.installments
        val startDate = runCatching { java.time.LocalDate.parse(request.dueDate) }
            .getOrElse { throw ValidationException("Data de vencimento inválida. Use AAAA-MM-DD.") }
        buildList {
            repeat(request.installments) { index ->
                val id = UUID.randomUUID()
                val grossAmount = grossBase + if (index == request.installments - 1) grossRemainder else 0
                val installmentDiscount = discountBase + if (index == request.installments - 1) discountRemainder else 0
                val due = startDate.plusMonths(index.toLong())
                val number = "TH-${java.time.Year.now().value}-${id.toString().take(8).uppercase()}"
                val description = if (request.installments > 1) "${request.description.trim()} — ${index + 1}/${request.installments}" else request.description.trim()
                connection.execute(
                    """
                    INSERT INTO invoices(id, tenant_id, student_id, number, description, amount_cents, discount_cents, due_date, status)
                    VALUES (?, ?, ?, ?, ?, ?, ?, ?, 'OPEN')
                    """.trimIndent()
                ) {
                    setObject(1, id); setObject(2, UUID.fromString(principal.tenantId)); setObject(3, UUID.fromString(request.studentId))
                    setString(4, number); setString(5, description); setLong(6, grossAmount); setLong(7, installmentDiscount); setDate(8, Date.valueOf(due))
                }
                add(InvoiceDto(id.toString(), number, request.studentId, description, grossAmount - installmentDiscount, due.toString(), "OPEN"))
            }
        }
    }

    fun recordPayment(principal: AppPrincipal, request: RecordPaymentRequest): InvoiceDto = database.tenant(principal) { connection ->
        val invoice = connection.queryOne(
            "SELECT id, number, student_id, description, amount_cents + fine_cents + interest_cents - discount_cents total_cents, due_date, status, pix_copy_paste, boleto_url FROM invoices WHERE tenant_id = ? AND id = ? FOR UPDATE",
            { setObject(1, UUID.fromString(principal.tenantId)); setObject(2, UUID.fromString(request.invoiceId)) }
        ) {
            InvoiceDto(uuid("id"), getString("number"), uuid("student_id"), getString("description"), getLong("total_cents"), getDate("due_date").toString(), getString("status"), getString("pix_copy_paste"), getString("boleto_url"))
        } ?: throw NotFoundException("Fatura não encontrada.")
        if (invoice.status == "PAID") return@tenant invoice
        if (request.gateway.isBlank() || request.gatewayPaymentId.isBlank() || request.method.isBlank()) {
            throw ValidationException("Gateway, identificador externo e método são obrigatórios.")
        }
        if (request.amountCents < invoice.amountCents) throw ValidationException("O valor confirmado é inferior ao total da fatura.")
        val inserted = connection.execute(
            "INSERT INTO payments(tenant_id, invoice_id, gateway, gateway_payment_id, method, amount_cents, status, paid_at) VALUES (?, ?, ?, ?, ?, ?, 'CONFIRMED', now()) ON CONFLICT (tenant_id, gateway, gateway_payment_id) DO NOTHING"
        ) {
            setObject(1, UUID.fromString(principal.tenantId)); setObject(2, UUID.fromString(request.invoiceId)); setString(3, request.gateway.trim().uppercase())
            setString(4, request.gatewayPaymentId.trim()); setString(5, request.method.trim().uppercase()); setLong(6, request.amountCents)
        }
        if (inserted == 0) {
            val existingInvoiceId = connection.queryOne(
                "SELECT invoice_id FROM payments WHERE tenant_id = ? AND gateway = ? AND gateway_payment_id = ?",
                {
                    setObject(1, UUID.fromString(principal.tenantId)); setString(2, request.gateway.trim().uppercase()); setString(3, request.gatewayPaymentId.trim())
                }
            ) { uuid("invoice_id") }
            if (existingInvoiceId != request.invoiceId) throw ConflictException("Este pagamento externo já foi associado a outra fatura.")
        }
        connection.execute("UPDATE invoices SET status = 'PAID', paid_at = now(), updated_at = now() WHERE tenant_id = ? AND id = ?") {
            setObject(1, UUID.fromString(principal.tenantId)); setObject(2, UUID.fromString(request.invoiceId))
        }
        invoice.copy(status = "PAID")
    }

    fun markOverdue(): Int {
        val tenants = database.raw { connection ->
            connection.queryList("SELECT id FROM tenants WHERE status IN ('TRIAL','ACTIVE')") { uuid("id") }
        }
        return tenants.sumOf { tenantId ->
            database.tenant(tenantId) { connection ->
                connection.execute(
                    "UPDATE invoices SET status = 'OVERDUE', updated_at = now() WHERE tenant_id = ? AND status = 'OPEN' AND due_date < current_date"
                ) { setObject(1, UUID.fromString(tenantId)) }
            }
        }
    }
}
