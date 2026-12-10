package com.example.household.dto

import java.time.Instant
import java.util.UUID

/** Request body for creating a household task. */
data class CreateHouseholdTaskRequest(
    /** Task title entered by the household owner. */
    val title: String
)

/** Request body for changing a member's task completion state. */
data class UpdateTaskCompletionRequest(
    /** True when the signed-in member completed the task. */
    val completed: Boolean
)

/** Household task and the signed-in member's completion state. */
data class HouseholdTaskResponse(
    /** Unique task identifier. */
    val id: UUID,
    /** Household containing the task. */
    val householdId: UUID,
    /** Display name of the household. */
    val householdName: String,
    /** Task title. */
    val title: String,
    /** Time when the task was created. */
    val createdAt: Instant,
    /** Whether the signed-in member completed the task. */
    val completed: Boolean
)