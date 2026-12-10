package com.example.household.service

import com.example.household.dto.AvailableHouseholdResponse
import com.example.household.dto.CreateHouseholdRequest
import com.example.household.dto.HouseholdResponse
import com.example.household.dto.UpdateHouseholdRequest
import com.example.household.repository.HouseholdJdbcRepository
import com.example.model.HouseholdRecord
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.server.ResponseStatusException
import java.util.UUID

/** Applies household rules and coordinates household persistence. */
@Service
class HouseholdService(private val householdRepository: HouseholdJdbcRepository) {

    /** Lists households that [userId] belongs to, newest first. */
    fun listForUser(userId: UUID): List<HouseholdResponse> =
        householdRepository.findAllForUser(userId).map { it.toResponse() }

    /** Lists existing households when [userId] does not already belong to one. */
    fun listAvailableToJoin(userId: UUID): List<AvailableHouseholdResponse> =
        if (householdRepository.isMemberOfAnyHousehold(userId)) emptyList()
        else householdRepository.findAllAvailable()

    /** Joins an existing household when the account is not already a member elsewhere. */
    @Transactional
    fun joinForUser(userId: UUID, householdId: UUID): HouseholdResponse {
        householdRepository.lockUser(userId)
        if (householdRepository.isMemberOfAnyHousehold(userId)) {
            throw ResponseStatusException(HttpStatus.CONFLICT, "You already belong to a household.")
        }
        if (!householdRepository.existsById(householdId)) {
            throw ResponseStatusException(HttpStatus.NOT_FOUND, "Household not found.")
        }
        if (!householdRepository.addMembership(householdId, userId)) {
            throw ResponseStatusException(HttpStatus.CONFLICT, "You already belong to a household.")
        }
        return householdRepository.findAllForUser(userId).firstOrNull { it.id == householdId }?.toResponse()
            ?: throw ResponseStatusException(HttpStatus.NOT_FOUND, "Household not found.")
    }

    /** Validates and creates a household owned by [userId]. */
    @Transactional
    fun createForUser(userId: UUID, request: CreateHouseholdRequest): HouseholdResponse {
        val (name, description) = validate(request.name, request.description)
        householdRepository.lockUser(userId)
        if (householdRepository.isMemberOfAnyHousehold(userId)) {
            throw ResponseStatusException(HttpStatus.CONFLICT, "You already belong to a household.")
        }
        return householdRepository.create(userId, name, description).toResponse()
    }

    /** Validates and updates a household owned by [userId]. */
    @Transactional
    fun updateForUser(userId: UUID, householdId: UUID, request: UpdateHouseholdRequest): HouseholdResponse {
        requireOwner(householdId, userId)
        val (name, description) = validate(request.name, request.description)
        return householdRepository.updateForUser(userId, householdId, name, description)?.toResponse()
            ?: throw ResponseStatusException(HttpStatus.NOT_FOUND, "Household not found.")
    }

    /** Deletes a household owned by [userId]. */
    @Transactional
    fun deleteForUser(userId: UUID, householdId: UUID) {
        requireOwner(householdId, userId)
        if (householdRepository.delete(householdId) == 0) {
            throw ResponseStatusException(HttpStatus.NOT_FOUND, "Household not found.")
        }
    }

    /** Allows a member to leave a household, but prevents owners from orphaning it. */
    @Transactional
    fun leaveForUser(userId: UUID, householdId: UUID) {
        val role = householdRepository.membershipRole(householdId, userId)
            ?: throw ResponseStatusException(HttpStatus.NOT_FOUND, "Household membership not found.")
        if (role == "OWNER") {
            throw ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Owners must delete the household instead of leaving it."
            )
        }
        householdRepository.removeMembership(householdId, userId)
    }

    private fun requireOwner(householdId: UUID, userId: UUID) {
        val role = householdRepository.membershipRole(householdId, userId)
            ?: throw ResponseStatusException(HttpStatus.NOT_FOUND, "Household membership not found.")
        if (role != "OWNER") {
            throw ResponseStatusException(HttpStatus.FORBIDDEN, "Only the household owner can do that.")
        }
    }

    private fun validate(rawName: String, rawDescription: String): Pair<String, String> {
        val name = rawName.trim()
        val description = rawDescription.trim()
        if (name.isEmpty()) {
            throw ResponseStatusException(HttpStatus.BAD_REQUEST, "Household name is required.")
        }
        if (name.length > MAX_NAME_LENGTH) {
            throw ResponseStatusException(HttpStatus.BAD_REQUEST, "Household name must be 120 characters or fewer.")
        }
        if (description.length > MAX_DESCRIPTION_LENGTH) {
            throw ResponseStatusException(HttpStatus.BAD_REQUEST, "Description must be 1000 characters or fewer.")
        }
        return name to description
    }
    private fun HouseholdRecord.toResponse() = HouseholdResponse(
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
