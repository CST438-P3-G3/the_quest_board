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
