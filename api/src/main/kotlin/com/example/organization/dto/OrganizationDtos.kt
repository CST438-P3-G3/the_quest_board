package com.example.organization.dto

import java.time.Instant
import java.util.UUID

/** Request body for creating an organization owned by the authenticated user. */
data class CreateOrganizationRequest(
    /** User-facing organization name; surrounding whitespace is removed. */
    val name: String,
    /** Optional organization description. */
    val description: String = ""
)

/** Request body for updating an organization owned by the authenticated user. */
data class UpdateOrganizationRequest(
    /** Replacement organization name. */
    val name: String,
    /** Replacement organization description. */
    val description: String = ""
)

/** Public organization details returned by the organization API. */
data class OrganizationResponse(
    /** Unique organization identifier. */
    val id: UUID,
    /** Display name of the organization. */
    val name: String,
    /** User-provided description. */
    val description: String,
    /** Authenticated user's membership role. */
    val role: String,
    /** Organization creation timestamp. */
    val createdAt: Instant
)
