package com.example.organization

import com.example.organization.dto.CreateOrganizationTaskRequest
import com.example.organization.dto.OrganizationTaskResponse
import com.example.organization.dto.UpdateTaskCompletionRequest
import com.example.organization.service.OrganizationTaskService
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

/** HTTP endpoints for tasks under organization and household route names. */
@RestController
@RequestMapping(path = ["/organizations", "/households"])
class OrganizationTaskController(private val taskService: OrganizationTaskService) {

    /** Lists the signed-in member's tasks across all organizations. */
    @GetMapping("/tasks")
    fun listMyTasks(@AuthenticationPrincipal jwt: Jwt): List<OrganizationTaskResponse> =
        taskService.listForUser(jwt.userId())

    /** Lists tasks for a specific organization. */
    @GetMapping("/{organizationId}/tasks")
    fun list(
        @AuthenticationPrincipal jwt: Jwt,
        @PathVariable organizationId: UUID
    ): List<OrganizationTaskResponse> = taskService.listForOrganization(organizationId, jwt.userId())

    /** Creates an organization task for its owner. */
    @PostMapping("/{organizationId}/tasks")
    fun create(
        @AuthenticationPrincipal jwt: Jwt,
        @PathVariable organizationId: UUID,
        @RequestBody request: CreateOrganizationTaskRequest
    ): OrganizationTaskResponse = taskService.create(organizationId, jwt.userId(), request)

    /** Deletes an organization task for its owner. */
    @DeleteMapping("/{organizationId}/tasks/{taskId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun delete(
        @AuthenticationPrincipal jwt: Jwt,
        @PathVariable organizationId: UUID,
        @PathVariable taskId: UUID
    ) = taskService.delete(organizationId, taskId, jwt.userId())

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