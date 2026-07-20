package com.theos.platform.repositories

import com.theos.platform.database.DatabaseFactory
import com.theos.platform.database.execute
import com.theos.platform.database.queryList
import com.theos.platform.database.queryOne
import com.theos.platform.database.uuid
import com.theos.platform.domain.*
import com.theos.platform.security.AppPrincipal
import kotlinx.serialization.json.Json
import java.util.UUID

class GrowthRepository(private val database: DatabaseFactory) {
    private val json = Json { ignoreUnknownKeys = true }
    fun listLeads(principal: AppPrincipal): List<LeadDto> = database.tenant(principal) { connection ->
        connection.queryList(
            "SELECT id, name, email, phone, source, status, notes FROM crm_leads WHERE tenant_id = ? ORDER BY created_at DESC LIMIT 500",
            { setObject(1, UUID.fromString(principal.tenantId)) }
        ) { LeadDto(uuid("id"), getString("name"), getString("email"), getString("phone"), getString("source"), getString("status"), getString("notes")) }
    }

    fun createLead(principal: AppPrincipal, request: CreateLeadRequest): LeadDto = database.tenant(principal) { connection ->
        if (request.name.trim().length < 3) throw ValidationException("Informe o nome do interessado.")
        if (!request.email.isNullOrBlank() && (!request.email.contains('@') || !request.email.substringAfter('@').contains('.'))) {
            throw ValidationException("Informe um e-mail válido para o interessado.")
        }
        if (request.source.trim().length !in 2..40) throw ValidationException("Origem do lead inválida.")
        val id = UUID.randomUUID()
        connection.execute(
            """
            INSERT INTO crm_leads(id, tenant_id, name, email, phone, source, interested_course_id, status, owner_user_id, notes)
            VALUES (?, ?, ?, ?, ?, ?, ?, 'NEW', ?, ?)
            """.trimIndent()
        ) {
            setObject(1, id); setObject(2, UUID.fromString(principal.tenantId)); setString(3, request.name.trim())
            setString(4, request.email?.trim()); setString(5, request.phone?.trim()); setString(6, request.source.trim().uppercase())
            setObject(7, request.interestedCourseId?.let(UUID::fromString)); setObject(8, UUID.fromString(principal.userId)); setString(9, request.notes)
        }
        LeadDto(id.toString(), request.name.trim(), request.email?.trim(), request.phone?.trim(), request.source.uppercase(), "NEW", request.notes)
    }

    fun updateLeadStatus(principal: AppPrincipal, leadId: String, status: String): LeadDto = database.tenant(principal) { connection ->
        val allowed = setOf("NEW", "CONTACTED", "QUALIFIED", "APPLIED", "ENROLLED", "LOST")
        if (status !in allowed) throw ValidationException("Status de lead inválido.")
        val changed = connection.execute("UPDATE crm_leads SET status = ?, updated_at = now() WHERE tenant_id = ? AND id = ?") {
            setString(1, status); setObject(2, UUID.fromString(principal.tenantId)); setObject(3, UUID.fromString(leadId))
        }
        if (changed == 0) throw NotFoundException("Lead não encontrado.")
        connection.queryOne(
            "SELECT id, name, email, phone, source, status, notes FROM crm_leads WHERE tenant_id = ? AND id = ?",
            { setObject(1, UUID.fromString(principal.tenantId)); setObject(2, UUID.fromString(leadId)) }
        ) { LeadDto(uuid("id"), getString("name"), getString("email"), getString("phone"), getString("source"), getString("status"), getString("notes")) }!!
    }

    fun createAiJob(principal: AppPrincipal, request: CreateAiJobRequest): AiJobDto = database.tenant(principal) { connection ->
        val allowed = setOf("LESSON_PLAN", "QUIZ", "FLASHCARDS", "SUMMARY", "SLIDES", "STUDENT_TUTOR", "RISK_ANALYSIS")
        if (request.jobType !in allowed) throw ValidationException("Tipo de tarefa de IA inválido.")
        if (request.inputJson.toByteArray().size > 128 * 1024) throw ValidationException("A entrada da IA excede 128 KiB.")
        runCatching { json.parseToJsonElement(request.inputJson) }
            .getOrElse { throw ValidationException("A entrada da IA deve ser um JSON válido.") }
        val id = UUID.randomUUID()
        connection.execute(
            "INSERT INTO ai_jobs(id, tenant_id, requested_by, job_type, input, status) VALUES (?, ?, ?, ?, ?::jsonb, 'QUEUED')"
        ) {
            setObject(1, id); setObject(2, UUID.fromString(principal.tenantId)); setObject(3, UUID.fromString(principal.userId))
            setString(4, request.jobType); setString(5, request.inputJson)
        }
        AiJobDto(id.toString(), request.jobType, "QUEUED", request.inputJson, null, java.time.Instant.now().toString())
    }

    fun listAiJobs(principal: AppPrincipal): List<AiJobDto> = database.tenant(principal) { connection ->
        connection.queryList(
            "SELECT id, job_type, status, input::text, output::text, created_at FROM ai_jobs WHERE tenant_id = ? ORDER BY created_at DESC LIMIT 100",
            { setObject(1, UUID.fromString(principal.tenantId)) }
        ) { AiJobDto(uuid("id"), getString("job_type"), getString("status"), getString("input"), getString("output"), getTimestamp("created_at").toInstant().toString()) }
    }

    fun listMarketplaceOffers(principal: AppPrincipal): List<MarketplaceOfferDto> = database.tenant(principal) { connection ->
        connection.queryList(
            """
            SELECT id, seller_name, course_id, title, description, license_type, price_cents, status, updated_at
            FROM public_marketplace_catalog()
            UNION ALL
            SELECT o.id, t.name AS seller_name, o.course_id, o.title, o.description, o.license_type,
                   o.price_cents, o.status, o.updated_at
            FROM marketplace_offers o
            JOIN tenants t ON t.id = o.tenant_id
            WHERE o.tenant_id = ? AND o.status <> 'PUBLISHED'
            ORDER BY updated_at DESC
            LIMIT 200
            """.trimIndent(),
            { setObject(1, UUID.fromString(principal.tenantId)) }
        ) { MarketplaceOfferDto(uuid("id"), getString("seller_name"), uuid("course_id"), getString("title"), getString("description"), getString("license_type"), getLong("price_cents"), getString("status")) }
    }

    fun createMarketplaceOffer(principal: AppPrincipal, request: CreateMarketplaceOfferRequest): MarketplaceOfferDto = database.tenant(principal) { connection ->
        val allowed = setOf("PER_STUDENT", "PER_TERM", "UNLIMITED")
        if (request.licenseType !in allowed) throw ValidationException("Tipo de licença inválido.")
        if (request.priceCents < 0) throw ValidationException("O preço da licença não pode ser negativo.")
        if (request.description.trim().length < 20) throw ValidationException("Descreva claramente os termos da licença.")
        val courseExists = connection.queryOne(
            "SELECT title FROM courses WHERE tenant_id = ? AND id = ?",
            { setObject(1, UUID.fromString(principal.tenantId)); setObject(2, UUID.fromString(request.courseId)) }
        ) { getString("title") } ?: throw NotFoundException("Curso não encontrado.")
        val id = UUID.randomUUID()
        connection.execute(
            """
            INSERT INTO marketplace_offers(id, tenant_id, course_id, title, description, license_type, price_cents, status)
            VALUES (?, ?, ?, ?, ?, ?, ?, 'DRAFT')
            """.trimIndent()
        ) {
            setObject(1, id); setObject(2, UUID.fromString(principal.tenantId)); setObject(3, UUID.fromString(request.courseId))
            setString(4, request.title.trim().ifBlank { courseExists }); setString(5, request.description.trim()); setString(6, request.licenseType); setLong(7, request.priceCents)
        }
        MarketplaceOfferDto(id.toString(), "Instituição atual", request.courseId, request.title.trim().ifBlank { courseExists }, request.description.trim(), request.licenseType, request.priceCents, "DRAFT")
    }

    fun currentBrand(principal: AppPrincipal): TenantBrandDto = database.raw { connection ->
        connection.queryOne(
            "SELECT id, slug, name, primary_color, secondary_color, logo_url, locale, timezone FROM tenants WHERE id = ?",
            { setObject(1, UUID.fromString(principal.tenantId)) }
        ) { TenantBrandDto(uuid("id"), getString("slug"), getString("name"), getString("primary_color"), getString("secondary_color"), getString("logo_url"), getString("locale"), getString("timezone")) }
            ?: throw NotFoundException("Instituição não encontrada.")
    }

    fun updateBrand(principal: AppPrincipal, request: UpdateTenantBrandRequest): TenantBrandDto = database.raw { connection ->
        if (request.name.trim().length < 3) throw ValidationException("Informe o nome da instituição.")
        if (!request.primaryColor.matches(Regex("#[0-9A-Fa-f]{6}")) || !request.secondaryColor.matches(Regex("#[0-9A-Fa-f]{6}"))) {
            throw ValidationException("As cores devem usar o formato hexadecimal #RRGGBB.")
        }
        if (!request.locale.matches(Regex("[a-z]{2}(-[A-Z]{2})?"))) throw ValidationException("Localidade inválida.")
        if (!request.timezone.contains('/')) throw ValidationException("Fuso horário IANA inválido.")
        if (!request.logoUrl.isNullOrBlank() && !request.logoUrl.startsWith("https://")) throw ValidationException("O logotipo deve usar HTTPS.")
        connection.execute(
            "UPDATE tenants SET name=?, primary_color=?, secondary_color=?, logo_url=?, locale=?, timezone=?, updated_at=now() WHERE id=?"
        ) {
            setString(1, request.name.trim()); setString(2, request.primaryColor); setString(3, request.secondaryColor); setString(4, request.logoUrl)
            setString(5, request.locale); setString(6, request.timezone); setObject(7, UUID.fromString(principal.tenantId))
        }
        connection.queryOne(
            "SELECT id, slug, name, primary_color, secondary_color, logo_url, locale, timezone FROM tenants WHERE id = ?",
            { setObject(1, UUID.fromString(principal.tenantId)) }
        ) { TenantBrandDto(uuid("id"), getString("slug"), getString("name"), getString("primary_color"), getString("secondary_color"), getString("logo_url"), getString("locale"), getString("timezone")) }
            ?: throw NotFoundException("Instituição não encontrada.")
    }
}
