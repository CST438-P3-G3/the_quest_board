package com.example.organization.repository

import com.example.organization.dto.OrganizationTaskResponse
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.stereotype.Repository
import java.sql.ResultSet
import java.util.UUID

/** Reads and writes organization tasks and completion records. */
@Repository
class OrganizationTaskRepository(private val jdbc: JdbcTemplate) {

    /** Lists tasks in [organizationId] with the signed-in member's completion state. */
    fun findForOrganization(organizationId: UUID, userId: UUID): List<OrganizationTaskResponse> =
        jdbc.query(
            taskSelect + " WHERE t.organization_id = ? ORDER BY t.created_at DESC",
            { rs, _ -> rs.toTaskResponse() },
            userId,
            organizationId
        )

    /** Lists tasks across all organizations joined by [userId]. */
    fun findForUser(userId: UUID): List<OrganizationTaskResponse> =
        jdbc.query(
            taskSelect + "\n" + """
                JOIN organization_membership m ON m.organization_id = o.id
                WHERE m.user_id = ? ORDER BY t.created_at DESC
            """.trimIndent(),
            { rs, _ -> rs.toTaskResponse() },
            userId,
            userId
        )

    /** Creates a task and returns its response for [userId]. */
    fun create(organizationId: UUID, userId: UUID, title: String): OrganizationTaskResponse {
        val taskId = UUID.randomUUID()
        jdbc.update(
            "INSERT INTO organization_task (id, organization_id, created_by, title) VALUES (?, ?, ?, ?)",
            taskId, organizationId, userId, title
        )
        return jdbc.queryForObject(
            """SELECT t.id, t.organization_id, o.name AS organization_name, t.title,
                      t.created_at, FALSE AS completed
               FROM organization_task t
               JOIN organizations o ON o.id = t.organization_id
               WHERE t.id = ?""",
            { rs, _ -> rs.toTaskResponse() },
            taskId
        )!!
    }

    /** Deletes a task from [organizationId], returning the number of deleted rows. */
    fun delete(organizationId: UUID, taskId: UUID): Int =
        jdbc.update(
            "DELETE FROM organization_task WHERE id = ? AND organization_id = ?",
            taskId, organizationId
        )

    /** Counts completed organization tasks by member for leaderboard scoring. */
    fun completionCountsForOrganization(organizationId: UUID): Map<UUID, Int> = jdbc.query(
        """SELECT c.user_id, COUNT(*) AS total
           FROM organization_task_completion c
           JOIN organization_task t ON t.id = c.task_id
           WHERE t.organization_id = ?
           GROUP BY c.user_id""",
        { rs, _ -> rs.getObject("user_id", UUID::class.java) to rs.getInt("total") },
        organizationId
    ).toMap()
    /** Finds the user's role in an organization, or null if they are not a member. */
    fun membershipRole(organizationId: UUID, userId: UUID): String? =
        jdbc.query(
            "SELECT role FROM organization_membership WHERE organization_id = ? AND user_id = ?",
            { rs, _ -> rs.getString("role") },
            organizationId, userId
        ).firstOrNull()

    /** Returns whether [userId] belongs to the organization containing [taskId]. */
    fun isTaskMember(taskId: UUID, userId: UUID): Boolean =
        jdbc.queryForObject(
            """SELECT EXISTS (
                 SELECT 1 FROM organization_task t
                 JOIN organization_membership m ON m.organization_id = t.organization_id
                 WHERE t.id = ? AND m.user_id = ?
               )""",
            Boolean::class.javaObjectType,
            taskId, userId
        ) ?: false

    /** Sets or clears the completion record for [userId]. */
    fun setCompletion(taskId: UUID, userId: UUID, completed: Boolean) {
        if (completed) {
            jdbc.update(
                "INSERT INTO organization_task_completion (task_id, user_id) VALUES (?, ?) ON CONFLICT DO NOTHING",
                taskId, userId
            )
        } else {
            jdbc.update(
                "DELETE FROM organization_task_completion WHERE task_id = ? AND user_id = ?",
                taskId, userId
            )
        }
    }

    private fun ResultSet.toTaskResponse() = OrganizationTaskResponse(
        id = getObject("id", UUID::class.java),
        organizationId = getObject("organization_id", UUID::class.java),
        organizationName = getString("organization_name"),
        title = getString("title"),
        createdAt = getTimestamp("created_at").toInstant(),
        completed = getBoolean("completed")
    )

    private val taskSelect = """
        SELECT t.id, t.organization_id, o.name AS organization_name, t.title, t.created_at,
               EXISTS (
                 SELECT 1 FROM organization_task_completion c
                 WHERE c.task_id = t.id AND c.user_id = ?
               ) AS completed
        FROM organization_task t
        JOIN organizations o ON o.id = t.organization_id
    """.trimIndent()
}