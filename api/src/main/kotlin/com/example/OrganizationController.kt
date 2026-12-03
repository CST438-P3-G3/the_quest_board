package com.example

import org.springframework.http.HttpStatus
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.server.ResponseStatusException
import org.springframework.transaction.annotation.Transactional
import java.sql.ResultSet
import java.time.Instant
import java.util.UUID

data class CreateOrganizationRequest(
    val name: String,
    val description: String = ""
)

data class UpdateOrganizationRequest(
    val name: String,
    val description: String = ""
)

data class OrganizationResponse(
    val id: UUID,
    val name: String,
    val description: String,
    val role: String,
    val createdAt: Instant
)

data class CreateOrganizationTaskRequest(val title: String)
data class UpdateTaskCompletionRequest(val completed: Boolean)

data class OrganizationTaskResponse(
    val id: UUID,
    val organizationId: UUID,
    val organizationName: String,
    val title: String,
    val createdAt: Instant,
    val completed: Boolean
)

@RestController
@RequestMapping("/organizations")
class OrganizationController(private val jdbc: JdbcTemplate) {

    @GetMapping
    fun list(@AuthenticationPrincipal jwt: Jwt): List<OrganizationResponse> {
        val userId = authenticatedUserId(jwt)
        return jdbc.query(
            """SELECT o.id, o.name, o.description, m.role, o.created_at
               FROM organizations o
               JOIN organization_membership m ON m.organization_id = o.id
               WHERE m.user_id = ?
               ORDER BY o.created_at DESC""",
            { rs, _ -> rs.toOrganizationResponse() },
            userId
        )
    }

    @PostMapping
    @Transactional
    fun create(
        @AuthenticationPrincipal jwt: Jwt,
        @RequestBody request: CreateOrganizationRequest
    ): OrganizationResponse {
        val name = request.name.trim()
        val description = request.description.trim()
        if (name.isEmpty()) throw ResponseStatusException(HttpStatus.BAD_REQUEST, "Organization name is required.")
        if (name.length > 120) throw ResponseStatusException(HttpStatus.BAD_REQUEST, "Organization name must be 120 characters or fewer.")
        if (description.length > 1000) throw ResponseStatusException(HttpStatus.BAD_REQUEST, "Description must be 1000 characters or fewer.")

        val userId = authenticatedUserId(jwt)
        val organizationId = UUID.randomUUID()
        jdbc.update(
            "INSERT INTO organizations (id, name, description, created_by) VALUES (?, ?, ?, ?)",
            organizationId, name, description, userId
        )
        jdbc.update(
            "INSERT INTO organization_membership (organization_id, user_id, role) VALUES (?, ?, 'OWNER')",
            organizationId, userId
        )

        return jdbc.queryForObject(
            """SELECT o.id, o.name, o.description, m.role, o.created_at
               FROM organizations o JOIN organization_membership m ON m.organization_id = o.id
               WHERE o.id = ? AND m.user_id = ?""",
            { rs, _ -> rs.toOrganizationResponse() },
            organizationId, userId
        )!!
    }

    @PutMapping("/{organizationId}")
    @Transactional
    fun updateOrganization(
        @AuthenticationPrincipal jwt: Jwt,
        @PathVariable organizationId: UUID,
        @RequestBody request: UpdateOrganizationRequest
    ): OrganizationResponse {
        val userId = authenticatedUserId(jwt)
        requireOwner(organizationId, userId)
        val name = request.name.trim()
        val description = request.description.trim()
        if (name.isEmpty()) throw ResponseStatusException(HttpStatus.BAD_REQUEST, "Organization name is required.")
        if (name.length > 120) throw ResponseStatusException(HttpStatus.BAD_REQUEST, "Organization name must be 120 characters or fewer.")
        if (description.length > 1000) throw ResponseStatusException(HttpStatus.BAD_REQUEST, "Description must be 1000 characters or fewer.")
        jdbc.update("UPDATE organizations SET name = ?, description = ? WHERE id = ?", name, description, organizationId)
        return jdbc.queryForObject(
            """SELECT o.id, o.name, o.description, m.role, o.created_at FROM organizations o
               JOIN organization_membership m ON m.organization_id = o.id
               WHERE o.id = ? AND m.user_id = ?""",
            { rs, _ -> rs.toOrganizationResponse() }, organizationId, userId
        )!!
    }

    @GetMapping("/{organizationId}/tasks")
    fun listTasks(
        @AuthenticationPrincipal jwt: Jwt,
        @PathVariable organizationId: UUID
    ): List<OrganizationTaskResponse> {
        val userId = authenticatedUserId(jwt)
        requireMembership(organizationId, userId)
        return jdbc.query(
            """SELECT t.id, t.organization_id, o.name AS organization_name, t.title, t.created_at,
                      EXISTS (SELECT 1 FROM organization_task_completion c WHERE c.task_id = t.id AND c.user_id = ?) AS completed
               FROM organization_task t JOIN organizations o ON o.id = t.organization_id
               WHERE t.organization_id = ? ORDER BY t.created_at DESC""",
            { rs, _ -> rs.toOrganizationTaskResponse() }, userId, organizationId
        )
    }

    @PostMapping("/{organizationId}/tasks")
    @Transactional
    fun createTask(
        @AuthenticationPrincipal jwt: Jwt,
        @PathVariable organizationId: UUID,
        @RequestBody request: CreateOrganizationTaskRequest
    ): OrganizationTaskResponse {
        val userId = authenticatedUserId(jwt)
        requireOwner(organizationId, userId)
        val title = request.title.trim()
        if (title.isEmpty()) throw ResponseStatusException(HttpStatus.BAD_REQUEST, "Task name is required.")
        if (title.length > 200) throw ResponseStatusException(HttpStatus.BAD_REQUEST, "Task name must be 200 characters or fewer.")
        val taskId = UUID.randomUUID()
        jdbc.update("INSERT INTO organization_task (id, organization_id, created_by, title) VALUES (?, ?, ?, ?)", taskId, organizationId, userId, title)
        return jdbc.queryForObject(
            """SELECT t.id, t.organization_id, o.name AS organization_name, t.title, t.created_at, FALSE AS completed
               FROM organization_task t JOIN organizations o ON o.id = t.organization_id WHERE t.id = ?""",
            { rs, _ -> rs.toOrganizationTaskResponse() }, taskId
        )!!
    }

    @DeleteMapping("/{organizationId}/tasks/{taskId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Transactional
    fun deleteTask(
        @AuthenticationPrincipal jwt: Jwt,
        @PathVariable organizationId: UUID,
        @PathVariable taskId: UUID
    ) {
        requireOwner(organizationId, authenticatedUserId(jwt))
        val deleted = jdbc.update("DELETE FROM organization_task WHERE id = ? AND organization_id = ?", taskId, organizationId)
        if (deleted == 0) throw ResponseStatusException(HttpStatus.NOT_FOUND, "Task not found.")
    }

    @DeleteMapping("/{organizationId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Transactional
    fun deleteOrganization(
        @AuthenticationPrincipal jwt: Jwt,
        @PathVariable organizationId: UUID
    ) {
        requireOwner(organizationId, authenticatedUserId(jwt))
        jdbc.update("DELETE FROM organizations WHERE id = ?", organizationId)
    }

    @DeleteMapping("/{organizationId}/membership/me")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Transactional
    fun leaveOrganization(
        @AuthenticationPrincipal jwt: Jwt,
        @PathVariable organizationId: UUID
    ) {
        val userId = authenticatedUserId(jwt)
        val role = membershipRole(organizationId, userId)
        if (role == "OWNER") throw ResponseStatusException(HttpStatus.FORBIDDEN, "Owners must delete the organization instead of leaving it.")
        jdbc.update("DELETE FROM organization_membership WHERE organization_id = ? AND user_id = ?", organizationId, userId)
    }

    @GetMapping("/tasks")
    fun listMyTasks(@AuthenticationPrincipal jwt: Jwt): List<OrganizationTaskResponse> {
        val userId = authenticatedUserId(jwt)
        return jdbc.query(
            """SELECT t.id, t.organization_id, o.name AS organization_name, t.title, t.created_at,
                      EXISTS (SELECT 1 FROM organization_task_completion c WHERE c.task_id = t.id AND c.user_id = ?) AS completed
               FROM organization_task t JOIN organizations o ON o.id = t.organization_id
               JOIN organization_membership m ON m.organization_id = o.id
               WHERE m.user_id = ? ORDER BY t.created_at DESC""",
            { rs, _ -> rs.toOrganizationTaskResponse() }, userId, userId
        )
    }

    @PutMapping("/tasks/{taskId}/completion")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Transactional
    fun setTaskCompletion(
        @AuthenticationPrincipal jwt: Jwt,
        @PathVariable taskId: UUID,
        @RequestBody request: UpdateTaskCompletionRequest
    ) {
        val userId = authenticatedUserId(jwt)
        val isMember = jdbc.queryForObject(
            """SELECT COUNT(*) > 0 FROM organization_task t
               JOIN organization_membership m ON m.organization_id = t.organization_id
               WHERE t.id = ? AND m.user_id = ?""",
            Boolean::class.java, taskId, userId
        ) ?: false
        if (!isMember) throw ResponseStatusException(HttpStatus.NOT_FOUND, "Task not found.")
        if (request.completed) {
            jdbc.update("INSERT INTO organization_task_completion (task_id, user_id) VALUES (?, ?) ON CONFLICT DO NOTHING", taskId, userId)
        } else {
            jdbc.update("DELETE FROM organization_task_completion WHERE task_id = ? AND user_id = ?", taskId, userId)
        }
    }

    private fun requireMembership(organizationId: UUID, userId: UUID) {
        membershipRole(organizationId, userId)
    }

    private fun requireOwner(organizationId: UUID, userId: UUID) {
        if (membershipRole(organizationId, userId) != "OWNER") {
            throw ResponseStatusException(HttpStatus.FORBIDDEN, "Only the organization owner can do that.")
        }
    }

    private fun membershipRole(organizationId: UUID, userId: UUID): String =
        jdbc.query("SELECT role FROM organization_membership WHERE organization_id = ? AND user_id = ?", { rs, _ -> rs.getString("role") }, organizationId, userId)
            .firstOrNull() ?: throw ResponseStatusException(HttpStatus.NOT_FOUND, "Organization membership not found.")

    private fun authenticatedUserId(jwt: Jwt): UUID = try {
        UUID.fromString(jwt.subject)
    } catch (_: IllegalArgumentException) {
        throw ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid account token.")
    }

    private fun ResultSet.toOrganizationResponse() = OrganizationResponse(
        id = getObject("id", UUID::class.java),
        name = getString("name"),
        description = getString("description"),
        role = getString("role"),
        createdAt = getTimestamp("created_at").toInstant()
    )

    private fun ResultSet.toOrganizationTaskResponse() = OrganizationTaskResponse(
        id = getObject("id", UUID::class.java),
        organizationId = getObject("organization_id", UUID::class.java),
        organizationName = getString("organization_name"),
        title = getString("title"),
        createdAt = getTimestamp("created_at").toInstant(),
        completed = getBoolean("completed")
    )
}
