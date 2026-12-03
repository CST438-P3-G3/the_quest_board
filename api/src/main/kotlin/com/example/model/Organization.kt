package com.example.model

import java.time.Instant
import java.util.UUID

/** Organization data loaded from the organizations and membership tables. */
data class Organization(
    /** Unique organization identifier. */
    val id: UUID,
    /** Organization display name. */
    val name: String,
    /** Organization description. */
    val description: String,
    /** Role held by the requested member. */
    val role: String,
    /** Time at which the organization was created. */
    val createdAt: Instant,
    /** Account that created the organization. */
    val createdBy: UUID
)
