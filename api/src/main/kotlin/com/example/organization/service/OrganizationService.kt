package com.example.organization.service

import com.example.model.Organization
import com.example.organization.dto.CreateOrganizationRequest
import com.example.organization.dto.OrganizationResponse
import com.example.organization.repository.OrganizationRepository
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.server.ResponseStatusException
import java.util.UUID

/** Applies organization rules and coordinates organization persistence. */
@Service
class OrganizationService(private val organizationRepository: OrganizationRepository) {

    /** Lists organizations that [userId] belongs to, newest first. */
    fun listForUser(userId: UUID): List<OrganizationResponse> =
        organizationRepository.findAllForUser(userId).map { it.toResponse() }

    /** Validates and creates an organization owned by [userId]. */
    @Transactional
    fun createForUser(userId: UUID, request: CreateOrganizationRequest): OrganizationResponse {
        val name = request.name.trim()
        val description = request.description.trim()
        if (name.isEmpty()) {
            throw ResponseStatusException(HttpStatus.BAD_REQUEST, "Organization name is required.")
        }
        if (name.length > MAX_NAME_LENGTH) {
            throw ResponseStatusException(HttpStatus.BAD_REQUEST, "Organization name must be 120 characters or fewer.")
        }
        if (description.length > MAX_DESCRIPTION_LENGTH) {
            throw ResponseStatusException(HttpStatus.BAD_REQUEST, "Description must be 1000 characters or fewer.")
        }
        return organizationRepository.create(userId, name, description).toResponse()
    }

    private fun Organization.toResponse() = OrganizationResponse(
        id = id,
        name = name,
        description = description,
        role = role,
        createdAt = createdAt
    )

    private companion object {
        const val MAX_NAME_LENGTH = 120
        const val MAX_DESCRIPTION_LENGTH = 1000
    }
}
