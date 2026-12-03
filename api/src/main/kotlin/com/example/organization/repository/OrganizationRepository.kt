package com.example.organization.repository

import com.example.model.Organization
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.stereotype.Repository
import java.util.UUID

/** Reads and writes organization records using JDBC. */
@Repository
class OrganizationRepository(private val jdbc: JdbcTemplate) {

    /** Returns organizations for [userId], newest first, with that user's membership role. */
    fun findAllForUser(userId: UUID): List<Organization> = jdbc.query(
        """SELECT o.id, o.name, o.description, o.created_by, m.role, o.created_at
           FROM organizations o
           JOIN organization_membership m ON m.organization_id = o.id
           WHERE m.user_id = ?
           ORDER BY o.created_at DESC""",
        { rs, _ ->
            Organization(
                id = rs.getObject("id", UUID::class.java),
                name = rs.getString("name"),
                description = rs.getString("description"),
                role = rs.getString("role"),
                createdAt = rs.getTimestamp("created_at").toInstant(),
                createdBy = rs.getObject("created_by", UUID::class.java)
            )
        },
        userId
    )

    /** Creates an organization and its owner membership for [userId]. */
    fun create(userId: UUID, name: String, description: String): Organization {
        val organizationId = UUID.randomUUID()
        jdbc.update(
            "INSERT INTO organizations (id, name, description, created_by) VALUES (?, ?, ?, ?)",
            organizationId, name, description, userId
        )
        jdbc.update(
            "INSERT INTO organization_membership (organization_id, user_id, role) VALUES (?, ?, 'OWNER')",
            organizationId, userId
        )
        return findByIdForUser(organizationId, userId)
            ?: error("The newly created organization could not be loaded.")
    }

    /** Checks whether an organization with [organizationId] exists. */
    fun existsById(organizationId: UUID): Boolean =
        jdbc.queryForObject("SELECT EXISTS (SELECT 1 FROM organizations WHERE id = ?)", Boolean::class.javaObjectType, organizationId)
            ?: false

    /** Returns the member account IDs for [organizationId]. */
    fun findMemberIds(organizationId: UUID): List<UUID> = jdbc.query(
        "SELECT user_id FROM organization_membership WHERE organization_id = ?",
        { rs, _ -> rs.getObject("user_id", UUID::class.java) },
        organizationId
    )
    /** Returns the membership role for a user, or null when they are not a member. */
    fun membershipRole(organizationId: UUID, userId: UUID): String? = jdbc.query(
        "SELECT role FROM organization_membership WHERE organization_id = ? AND user_id = ?",
        { rs, _ -> rs.getString("role") },
        organizationId,
        userId
    ).firstOrNull()

    /** Updates organization details and returns the updated membership view. */
    fun updateForUser(userId: UUID, organizationId: UUID, name: String, description: String): Organization? {
        jdbc.update(
            "UPDATE organizations SET name = ?, description = ? WHERE id = ?",
            name, description, organizationId
        )
        return findByIdForUser(organizationId, userId)
    }

    /** Deletes an organization and cascades its memberships and tasks. */
    fun delete(organizationId: UUID): Int =
        jdbc.update("DELETE FROM organizations WHERE id = ?", organizationId)

    /** Removes a user's membership from an organization. */
    fun removeMembership(organizationId: UUID, userId: UUID): Int =
        jdbc.update(
            "DELETE FROM organization_membership WHERE organization_id = ? AND user_id = ?",
            organizationId, userId
        )
    private fun findByIdForUser(organizationId: UUID, userId: UUID): Organization? = jdbc.query(
        """SELECT o.id, o.name, o.description, o.created_by, m.role, o.created_at
           FROM organizations o
           JOIN organization_membership m ON m.organization_id = o.id
           WHERE o.id = ? AND m.user_id = ?""",
        { rs, _ ->
            Organization(
                id = rs.getObject("id", UUID::class.java),
                name = rs.getString("name"),
                description = rs.getString("description"),
                role = rs.getString("role"),
                createdAt = rs.getTimestamp("created_at").toInstant(),
                createdBy = rs.getObject("created_by", UUID::class.java)
            )
        },
        organizationId,
        userId
    ).firstOrNull()
}
