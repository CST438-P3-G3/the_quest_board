package com.example.household.repository

import com.example.household.dto.HouseholdTaskResponse
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.stereotype.Repository
import java.sql.ResultSet
import java.util.UUID

/** Reads and writes household tasks and completion records. */
@Repository
class HouseholdTaskRepository(private val jdbc: JdbcTemplate) {

    /** Lists tasks in [householdId] with the signed-in member's completion state. */
    fun findForHousehold(householdId: UUID, userId: UUID): List<HouseholdTaskResponse> =
        jdbc.query(
            taskSelect + " WHERE t.household_id = ? ORDER BY t.created_at DESC",
            { rs, _ -> rs.toTaskResponse() },
            userId,
            householdId
        )

    /** Lists tasks across all households joined by [userId]. */
    fun findForUser(userId: UUID): List<HouseholdTaskResponse> =
        jdbc.query(
            taskSelect + "\n" + """
                JOIN household_member m ON m.household_id = o.id
                WHERE m.user_id = ? ORDER BY t.created_at DESC
            """.trimIndent(),
            { rs, _ -> rs.toTaskResponse() },
            userId,
            userId
        )

    /** Creates a task and returns its response for [userId]. */
    fun create(householdId: UUID, userId: UUID, title: String): HouseholdTaskResponse {
        val taskId = UUID.randomUUID()
        jdbc.update(
            "INSERT INTO task (id, household_id, created_by_user_id, name, description, point_value) VALUES (?, ?, ?, ?, '', 0)",
            taskId, householdId, userId, title
        )
        return jdbc.queryForObject(
            """SELECT t.id, t.household_id, o.name AS household_name, t.name AS title,
                      t.created_at, FALSE AS completed
               FROM task t
               JOIN household o ON o.id = t.household_id
               WHERE t.id = ?""",
            { rs, _ -> rs.toTaskResponse() },
            taskId
        )!!
    }

    /** Deletes a task from [householdId], returning the number of deleted rows. */
    fun delete(householdId: UUID, taskId: UUID): Int =
        jdbc.update(
            "DELETE FROM task WHERE id = ? AND household_id = ?",
            taskId, householdId
        )

    /** Counts completed household tasks by member for leaderboard scoring. */
    fun completionCountsForHousehold(householdId: UUID): Map<UUID, Int> = jdbc.query(
        """SELECT c.completed_by_user_id, COUNT(*) AS total
           FROM task_completion c
           JOIN task t ON t.id = c.task_id
           WHERE t.household_id = ?
           GROUP BY c.completed_by_user_id""",
        { rs, _ -> rs.getObject("completed_by_user_id", UUID::class.java) to rs.getInt("total") },
        householdId
    ).toMap()
    /** Finds the user's role in a household, or null if they are not a member. */
    fun membershipRole(householdId: UUID, userId: UUID): String? =
        jdbc.query(
            "SELECT role FROM household_member WHERE household_id = ? AND user_id = ?",
            { rs, _ -> rs.getString("role") },
            householdId, userId
        ).firstOrNull()

    /** Returns whether [userId] belongs to the household containing [taskId]. */
    fun isTaskMember(taskId: UUID, userId: UUID): Boolean =
        jdbc.queryForObject(
            """SELECT EXISTS (
                 SELECT 1 FROM task t
                 JOIN household_member m ON m.household_id = t.household_id
                 WHERE t.id = ? AND m.user_id = ?
               )""",
            Boolean::class.javaObjectType,
            taskId, userId
        ) ?: false

    /** Sets or clears the completion record for [userId]. */
    fun setCompletion(taskId: UUID, userId: UUID, completed: Boolean) {
        if (completed) {
            jdbc.update(
                "INSERT INTO task_completion (id, task_id, completed_by_user_id, points_awarded) VALUES (?, ?, ?, 0) ON CONFLICT DO NOTHING",
                UUID.randomUUID(), taskId, userId
            )
        } else {
            jdbc.update(
                "DELETE FROM task_completion WHERE task_id = ? AND completed_by_user_id = ?",
                taskId, userId
            )
        }
    }

    private fun ResultSet.toTaskResponse() = HouseholdTaskResponse(
        id = getObject("id", UUID::class.java),
        householdId = getObject("household_id", UUID::class.java),
        householdName = getString("household_name"),
        title = getString("title"),
        createdAt = getTimestamp("created_at").toInstant(),
        completed = getBoolean("completed")
    )

    private val taskSelect = """
        SELECT t.id, t.household_id, o.name AS household_name, t.name AS title, t.created_at,
               EXISTS (
                 SELECT 1 FROM task_completion c
                 WHERE c.task_id = t.id AND c.completed_by_user_id = ?
               ) AS completed
        FROM task t
        JOIN household o ON o.id = t.household_id
    """.trimIndent()
}
