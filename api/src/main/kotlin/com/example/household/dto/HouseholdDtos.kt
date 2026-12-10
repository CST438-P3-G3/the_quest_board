package com.example.household.dto

import java.time.Instant
import java.util.UUID

/** Request body for creating a household owned by the authenticated user. */
data class CreateHouseholdRequest(
    /** User-facing household name; surrounding whitespace is removed. */
    val name: String,
    /** Optional household description. */
    val description: String = ""
)

/** Request body for updating a household owned by the authenticated user. */
data class UpdateHouseholdRequest(
    /** Replacement household name. */
    val name: String,
    /** Replacement household description. */
    val description: String = ""
)

/** Public household details returned by the household API. */
data class HouseholdResponse(
    /** Unique household identifier. */
    val id: UUID,
    /** Display name of the household. */
    val name: String,
    /** User-provided description. */
    val description: String,
    /** Authenticated user's membership role. */
    val role: String,
    /** Household creation timestamp. */
    val createdAt: Instant
)

/** Household details shown in the joinable-household list. */
data class AvailableHouseholdResponse(
    /** Unique household identifier. */
    val id: UUID,
    /** Display name of the household. */
    val name: String,
    /** Description shown to prospective members. */
    val description: String,
    /** Number of current household members. */
    val memberCount: Int,
    /** Time when the household was created. */
    val createdAt: Instant
)
