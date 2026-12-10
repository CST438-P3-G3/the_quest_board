package com.example.household.service

import com.example.household.dto.CreateHouseholdTaskRequest
import com.example.household.dto.HouseholdTaskResponse
import com.example.household.repository.HouseholdTaskRepository
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.server.ResponseStatusException
import java.util.UUID

/** Applies membership and ownership rules to household task operations. */
@Service
class HouseholdTaskService(private val taskRepository: HouseholdTaskRepository) {

    /** Lists tasks in a household for one of its members. */
    fun listForHousehold(householdId: UUID, userId: UUID): List<HouseholdTaskResponse> {
        requireMembership(householdId, userId)
        return taskRepository.findForHousehold(householdId, userId)
    }

    /** Lists tasks for all households that [userId] belongs to. */
    fun listForUser(userId: UUID): List<HouseholdTaskResponse> =
        taskRepository.findForUser(userId)

    /** Creates a task for a household owner. */
    @Transactional
    fun create(householdId: UUID, userId: UUID, request: CreateHouseholdTaskRequest): HouseholdTaskResponse {
        requireOwner(householdId, userId)
        val title = request.title.trim()
        if (title.isEmpty()) {
            throw ResponseStatusException(HttpStatus.BAD_REQUEST, "Task name is required.")
        }
        if (title.length > MAX_TITLE_LENGTH) {
            throw ResponseStatusException(HttpStatus.BAD_REQUEST, "Task name must be 200 characters or fewer.")
        }
        return taskRepository.create(householdId, userId, title)
    }

    /** Deletes a task for a household owner. */
    @Transactional
    fun delete(householdId: UUID, taskId: UUID, userId: UUID) {
        requireOwner(householdId, userId)
        if (taskRepository.delete(householdId, taskId) == 0) {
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

    private fun requireMembership(householdId: UUID, userId: UUID) {
        if (taskRepository.membershipRole(householdId, userId) == null) {
            throw ResponseStatusException(HttpStatus.NOT_FOUND, "Household membership not found.")
        }
    }

    private fun requireOwner(householdId: UUID, userId: UUID) {
        val role = taskRepository.membershipRole(householdId, userId)
            ?: throw ResponseStatusException(HttpStatus.NOT_FOUND, "Household membership not found.")
        if (role != "OWNER") {
            throw ResponseStatusException(HttpStatus.FORBIDDEN, "Only the household owner can do that.")
        }
    }

    private companion object {
        const val MAX_TITLE_LENGTH = 200
    }
}