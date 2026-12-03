package com.example.organization.service

import com.example.model.Organization
import com.example.organization.dto.CreateOrganizationRequest
import com.example.organization.dto.OrganizationResponse
import com.example.organization.dto.UpdateOrganizationRequest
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
        val (name, description) = validate(request.name, request.description)
        return organizationRepository.create(userId, name, description).toResponse()
    }

    /** Validates and updates an organization owned by [userId]. */
    @Transactional
    fun updateForUser(userId: UUID, organizationId: UUID, request: UpdateOrganizationRequest): OrganizationResponse {
        requireOwner(organizationId, userId)
        val (name, description) = validate(request.name, request.description)
        return organizationRepository.updateForUser(userId, organizationId, name, description)?.toResponse()
            ?: throw ResponseStatusException(HttpStatus.NOT_FOUND, "Organization not found.")
    }

    /** Deletes an organization owned by [userId]. */
    @Transactional
    fun deleteForUser(userId: UUID, organizationId: UUID) {
        requireOwner(organizationId, userId)
        if (organizationRepository.delete(organizationId) == 0) {
            throw ResponseStatusException(HttpStatus.NOT_FOUND, "Organization not found.")
        }
    }

    /** Allows a member to leave an organization, but prevents owners from orphaning it. */
    @Transactional
    fun leaveForUser(userId: UUID, organizationId: UUID) {
        val role = organizationRepository.membershipRole(organizationId, userId)
            ?: throw ResponseStatusException(HttpStatus.NOT_FOUND, "Organization membership not found.")
        if (role == "OWNER") {
            throw ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Owners must delete the organization instead of leaving it."
            )
        }
        organizationRepository.removeMembership(organizationId, userId)
    }

    private fun requireOwner(organizationId: UUID, userId: UUID) {
        val role = organizationRepository.membershipRole(organizationId, userId)
            ?: throw ResponseStatusException(HttpStatus.NOT_FOUND, "Organization membership not found.")
        if (role != "OWNER") {
            throw ResponseStatusException(HttpStatus.FORBIDDEN, "Only the organization owner can do that.")
        }
    }

    private fun validate(rawName: String, rawDescription: String): Pair<String, String> {
        val name = rawName.trim()
        val description = rawDescription.trim()
        if (name.isEmpty()) {
            throw ResponseStatusException(HttpStatus.BAD_REQUEST, "Organization name is required.")
        }
        if (name.length > MAX_NAME_LENGTH) {
            throw ResponseStatusException(HttpStatus.BAD_REQUEST, "Organization name must be 120 characters or fewer.")
        }
        if (description.length > MAX_DESCRIPTION_LENGTH) {
            throw ResponseStatusException(HttpStatus.BAD_REQUEST, "Description must be 1000 characters or fewer.")
        }
        return name to description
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
