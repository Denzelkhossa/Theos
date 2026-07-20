package com.theos.platform.routes

import com.theos.platform.domain.*
import com.theos.platform.repositories.AuditRepository
import com.theos.platform.repositories.GrowthRepository
import com.theos.platform.security.Permission
import com.theos.platform.security.require
import io.ktor.http.HttpStatusCode
import io.ktor.server.auth.authenticate
import io.ktor.server.request.receive
import io.ktor.server.routing.*

fun Route.growthRoutes(growth: GrowthRepository, audit: AuditRepository) {
    authenticate("auth-jwt") {
        route("/api/v1") {
            route("/crm/leads") {
                get { val p = call.require(Permission.MANAGE_STUDENTS); call.respondData(growth.listLeads(p)) }
                post {
                    val p = call.require(Permission.MANAGE_STUDENTS)
                    val lead = growth.createLead(p, call.receive<CreateLeadRequest>())
                    audit.record(p, "LEAD_CREATED", "CRM_LEAD", lead.id)
                    call.respondData(lead, HttpStatusCode.Created)
                }
                patch("/{id}/status") {
                    val p = call.require(Permission.MANAGE_STUDENTS)
                    val id = call.parameters["id"] ?: throw ValidationException("Identificador do lead ausente.")
                    val lead = growth.updateLeadStatus(p, id, call.receive<UpdateLeadStatusRequest>().status)
                    audit.record(p, "LEAD_STATUS_UPDATED", "CRM_LEAD", lead.id)
                    call.respondData(lead)
                }
            }
            route("/ai/jobs") {
                get { val p = call.require(Permission.READ_DASHBOARD); call.respondData(growth.listAiJobs(p)) }
                post {
                    val p = call.require(Permission.READ_DASHBOARD)
                    val job = growth.createAiJob(p, call.receive<CreateAiJobRequest>())
                    audit.record(p, "AI_JOB_QUEUED", "AI_JOB", job.id)
                    call.respondData(job, HttpStatusCode.Accepted)
                }
            }
            route("/marketplace/offers") {
                get { val p = call.require(Permission.READ_DASHBOARD); call.respondData(growth.listMarketplaceOffers(p)) }
                post {
                    val p = call.require(Permission.MANAGE_COURSES)
                    val offer = growth.createMarketplaceOffer(p, call.receive<CreateMarketplaceOfferRequest>())
                    audit.record(p, "MARKETPLACE_OFFER_CREATED", "MARKETPLACE_OFFER", offer.id)
                    call.respondData(offer, HttpStatusCode.Created)
                }
            }
            route("/tenant/brand") {
                get { val p = call.require(Permission.READ_DASHBOARD); call.respondData(growth.currentBrand(p)) }
                put {
                    val p = call.require(Permission.MANAGE_BRANDING)
                    val brand = growth.updateBrand(p, call.receive<UpdateTenantBrandRequest>())
                    audit.record(p, "TENANT_BRAND_UPDATED", "TENANT", brand.id)
                    call.respondData(brand)
                }
            }
        }
    }
}
