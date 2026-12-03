package com.example.organization.service

import com.example.organization.dto.CreateOrganizationTaskRequest
import com.example.organization.dto.OrganizationTaskResponse
import com.example.organization.repository.OrganizationTaskRepository
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.server.ResponseStatusException
import java.util.UUID

/** Applies membership and ownership rules to organization task operations. */
@Service
class OrganizationTaskService(private val taskRepository: OrganizationTaskRepository) {

    /** Lists tasks in an organization for one of its members. */
    fun listForOrganization(organizationId: UUID, userId: UUID): List<OrganizationTaskResponse> {
        requireMembership(organizationId, userId)
        return taskRepository.findForOrganization(organizationId, userId)
    }

    /** Lists tasks for all organizations that [userId] belongs to. */
    fun listForUser(userId: UUID): List<OrganizationTaskResponse> =
        taskRepository.findForUser(userId)

    /** Creates a task for an organization owner. */
    @Transactional
    fun create(organizationId: UUID, userId: UUID, request: CreateOrganizationTaskRequest): OrganizationTaskResponse {
        requireOwner(organizationId, userId)
        val title = request.title.trim()
        if (title.isEmpty()) {
            throw ResponseStatusException(HttpStatus.BAD_REQUEST, "Task name is required.")
        }
        if (title.length > MAX_TITLE_LENGTH) {
            throw ResponseStatusException(HttpStatus.BAD_REQUEST, "Task name must be 200 characters or fewer.")
        }
        return taskRepository.create(organizationId, userId, title)
    }

    /** Deletes a task for an organization owner. */
    @Transactional
    fun delete(organizationId: UUID, taskId: UUID, userId: UUID) {
        requireOwner(organizationId, userId)
        if (taskRepository.delete(organizationId, taskId) == 0) {
            throw ResponseStatusException(HttpStatus.NOT_FOUND, "Task not found.")
        }
    }

    /** Updates the signed-in member's completion state for a task. */
    @Transactional
    fun setCompletion(taskId: UUID, userId: UUID, completed: Boolean) {
        if (!taskRepository.isTaskMember(taskId, userId)) {
            throw ResponseStatusException(HttpStatus.NOT_FOUND, "Task not found.")
        }
        taskRepository.setCompletion(taskId, userId, completed)
    }

    private fun requireMembership(organizationId: UUID, userId: UUID) {
        if (taskRepository.membershipRole(organizationId, userId) == null) {
            throw ResponseStatusException(HttpStatus.NOT_FOUND, "Organization membership not found.")
        }
    }

    private fun requireOwner(organizationId: UUID, userId: UUID) {
        val role = taskRepository.membershipRole(organizationId, userId)
            ?: throw ResponseStatusException(HttpStatus.NOT_FOUND, "Organization membership not found.")
        if (role != "OWNER") {
            throw ResponseStatusException(HttpStatus.FORBIDDEN, "Only the organization owner can do that.")
        }
    }

    private companion object {
        const val MAX_TITLE_LENGTH = 200
    }
}