package com.example.household.repository

import com.example.household.dto.AvailableHouseholdResponse
import com.example.model.HouseholdRecord
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.stereotype.Repository
import java.util.UUID

/** Reads and writes household records using JDBC. */
@Repository
class HouseholdJdbcRepository(private val jdbc: JdbcTemplate) {

    /** Serializes membership changes for [userId] within the current transaction. */
    fun lockUser(userId: UUID) {
        jdbc.queryForObject(
            "SELECT id FROM app_user WHERE id = ? FOR UPDATE",
            UUID::class.java,
            userId
        )
    }

    /** Returns the households available for a user to join, newest first. */
    fun findAllAvailable(): List<AvailableHouseholdResponse> = jdbc.query(
        """SELECT h.id, h.name, h.description, h.created_at, COUNT(m.user_id) AS member_count
           FROM household h
           LEFT JOIN household_member m ON m.household_id = h.id
           GROUP BY h.id, h.name, h.description, h.created_at
           ORDER BY h.created_at DESC, h.name ASC""",
        { rs, _ ->
            AvailableHouseholdResponse(
                id = rs.getObject("id", UUID::class.java),
                name = rs.getString("name"),
                description = rs.getString("description"),
                memberCount = rs.getInt("member_count"),
                createdAt = rs.getTimestamp("created_at").toInstant()
            )
        }
    )

    /** Adds a member unless the account already belongs to a household. */
    fun addMembership(householdId: UUID, userId: UUID): Boolean = jdbc.update(
        """INSERT INTO household_member (id, household_id, user_id, role)
           VALUES (?, ?, ?, 'MEMBER')
           ON CONFLICT DO NOTHING""",
        UUID.randomUUID(), householdId, userId
    ) == 1

    /** Checks the ERD rule that an account can belong to at most one household. */
    fun isMemberOfAnyHousehold(userId: UUID): Boolean =
        jdbc.queryForObject(
            "SELECT EXISTS (SELECT 1 FROM household_member WHERE user_id = ?)",
            Boolean::class.javaObjectType,
            userId
        ) ?: false

    /** Returns households for [userId], newest first, with that user's membership role. */
    fun findAllForUser(userId: UUID): List<HouseholdRecord> = jdbc.query(
        """SELECT o.id, o.name, o.description, o.created_by_user_id, m.role, o.created_at
           FROM household o
           JOIN household_member m ON m.household_id = o.id
           WHERE m.user_id = ?
           ORDER BY o.created_at DESC""",
        { rs, _ ->
            HouseholdRecord(
                id = rs.getObject("id", UUID::class.java),
                name = rs.getString("name"),
                description = rs.getString("description"),
                role = rs.getString("role"),
                createdAt = rs.getTimestamp("created_at").toInstant(),
                createdBy = rs.getObject("created_by_user_id", UUID::class.java)
            )
        },
        userId
    )

    /** Creates a household and its owner membership for [userId]. */
    fun create(userId: UUID, name: String, description: String): HouseholdRecord {
        val householdId = UUID.randomUUID()
        jdbc.update(
            "INSERT INTO household (id, name, description, created_by_user_id) VALUES (?, ?, ?, ?)",
            householdId, name, description, userId
        )
        jdbc.update(
            "INSERT INTO household_member (id, household_id, user_id, role) VALUES (?, ?, ?, 'OWNER')",
            UUID.randomUUID(), householdId, userId
        )
        return findByIdForUser(householdId, userId)
            ?: error("The newly created household could not be loaded.")
    }

    /** Checks whether a household with [householdId] exists. */
    fun existsById(householdId: UUID): Boolean =
        jdbc.queryForObject("SELECT EXISTS (SELECT 1 FROM household WHERE id = ?)", Boolean::class.javaObjectType, householdId)
            ?: false

    /** Returns the member account IDs for [householdId]. */
    fun findMemberIds(householdId: UUID): List<UUID> = jdbc.query(
        "SELECT user_id FROM household_member WHERE household_id = ?",
        { rs, _ -> rs.getObject("user_id", UUID::class.java) },
        householdId
    )
    /** Returns the membership role for a user, or null when they are not a member. */
    fun membershipRole(householdId: UUID, userId: UUID): String? = jdbc.query(
        "SELECT role FROM household_member WHERE household_id = ? AND user_id = ?",
        { rs, _ -> rs.getString("role") },
        householdId,
        userId
    ).firstOrNull()

    /** Updates household details and returns the updated membership view. */
    fun updateForUser(userId: UUID, householdId: UUID, name: String, description: String): HouseholdRecord? {
        jdbc.update(
            "UPDATE household SET name = ?, description = ? WHERE id = ?",
            name, description, householdId
        )
        return findByIdForUser(householdId, userId)
    }

    /** Deletes a household and cascades its memberships and tasks. */
    fun delete(householdId: UUID): Int =
        jdbc.update("DELETE FROM household WHERE id = ?", householdId)

    /** Removes a user's membership from a household. */
    fun removeMembership(householdId: UUID, userId: UUID): Int =
        jdbc.update(
            "DELETE FROM household_member WHERE household_id = ? AND user_id = ?",
            householdId, userId
        )
    private fun findByIdForUser(householdId: UUID, userId: UUID): HouseholdRecord? = jdbc.query(
        """SELECT o.id, o.name, o.description, o.created_by_user_id, m.role, o.created_at
           FROM household o
           JOIN household_member m ON m.household_id = o.id
           WHERE o.id = ? AND m.user_id = ?""",
        { rs, _ ->
            HouseholdRecord(
                id = rs.getObject("id", UUID::class.java),
                name = rs.getString("name"),
                description = rs.getString("description"),
                role = rs.getString("role"),
                createdAt = rs.getTimestamp("created_at").toInstant(),
                createdBy = rs.getObject("created_by_user_id", UUID::class.java)
            )
        },
        householdId,
        userId
    ).firstOrNull()
}
