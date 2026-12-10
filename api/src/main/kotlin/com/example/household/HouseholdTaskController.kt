package com.example.household

import com.example.household.dto.CreateHouseholdTaskRequest
import com.example.household.dto.HouseholdTaskResponse
import com.example.household.dto.UpdateTaskCompletionRequest
import com.example.household.service.HouseholdTaskService
import org.springframework.http.HttpStatus
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.server.ResponseStatusException
import java.util.UUID

/** HTTP endpoints for tasks under household and household route names. */
@RestController
@RequestMapping("/households")
class HouseholdTaskController(private val taskService: HouseholdTaskService) {

    /** Lists the signed-in member's tasks across all households. */
    @GetMapping("/tasks")
    fun listMyTasks(@AuthenticationPrincipal jwt: Jwt): List<HouseholdTaskResponse> =
        taskService.listForUser(jwt.userId())

    /** Lists tasks for a specific household. */
    @GetMapping("/{householdId}/tasks")
    fun list(
        @AuthenticationPrincipal jwt: Jwt,
        @PathVariable householdId: UUID
    ): List<HouseholdTaskResponse> = taskService.listForHousehold(householdId, jwt.userId())

    /** Creates a household task for its owner. */
    @PostMapping("/{householdId}/tasks")
    fun create(
        @AuthenticationPrincipal jwt: Jwt,
        @PathVariable householdId: UUID,
        @RequestBody request: CreateHouseholdTaskRequest
    ): HouseholdTaskResponse = taskService.create(householdId, jwt.userId(), request)

    /** Deletes a household task for its owner. */
    @DeleteMapping("/{householdId}/tasks/{taskId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun delete(
        @AuthenticationPrincipal jwt: Jwt,
        @PathVariable householdId: UUID,
        @PathVariable taskId: UUID
    ) = taskService.delete(householdId, taskId, jwt.userId())

    /** Updates the signed-in member's task completion state. */
    @PutMapping("/tasks/{taskId}/completion")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun setCompletion(
        @AuthenticationPrincipal jwt: Jwt,
        @PathVariable taskId: UUID,
        @RequestBody request: UpdateTaskCompletionRequest
    ) = taskService.setCompletion(taskId, jwt.userId(), request.completed)

    private fun Jwt.userId(): UUID = try {
        UUID.fromString(subject)
    } catch (_: IllegalArgumentException) {
        throw ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid account token.")
    }
}
