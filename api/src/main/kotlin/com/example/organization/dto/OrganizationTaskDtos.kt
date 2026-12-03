package com.example.organization.dto

import java.time.Instant
import java.util.UUID

/** Request body for creating an organization task. */
data class CreateOrganizationTaskRequest(
    /** Task title entered by the organization owner. */
    val title: String
)

/** Request body for changing a member's task completion state. */
data class UpdateTaskCompletionRequest(
    /** True when the signed-in member completed the task. */
    val completed: Boolean
)

/** Organization task and the signed-in member's completion state. */
data class OrganizationTaskResponse(
    /** Unique task identifier. */
    val id: UUID,
    /** Organization containing the task. */
    val organizationId: UUID,
    /** Display name of the organization. */
    val organizationName: String,
    /** Task title. */
    val title: String,
    /** Time when the task was created. */
    val createdAt: Instant,
    /** Whether the signed-in member completed the task. */
    val completed: Boolean
)