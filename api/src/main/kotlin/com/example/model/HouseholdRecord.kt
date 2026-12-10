package com.example.model

import java.time.Instant
import java.util.UUID

/** Household data loaded from the households and membership tables. */
data class HouseholdRecord(
    /** Unique household identifier. */
    val id: UUID,
    /** Household display name. */
    val name: String,
    /** Household description. */
    val description: String,
    /** Role held by the requested member. */
    val role: String,
    /** Time at which the household was created. */
    val createdAt: Instant,
    /** Account that created the household. */
    val createdBy: UUID
)
