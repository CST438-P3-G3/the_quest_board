package com.example.organization

import com.example.organization.dto.CreateOrganizationRequest
import com.example.organization.dto.OrganizationResponse
import com.example.model.Organization
import com.example.organization.repository.OrganizationRepository
import com.example.organization.service.OrganizationService
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test
import org.mockito.Mockito.mock
import org.mockito.Mockito.verifyNoInteractions
import org.mockito.Mockito.`when`
import org.springframework.http.HttpStatus
import org.springframework.web.server.ResponseStatusException
import java.util.UUID
import java.time.Instant

/** Unit tests for organization input validation and service behavior. */
class OrganizationServiceTest {
    private val organizationRepository = mock(OrganizationRepository::class.java)
    private val service = OrganizationService(organizationRepository)

    @Test
    fun `listing returns an empty list when the repository has no organizations`() {
        val userId = UUID.randomUUID()
        `when`(organizationRepository.findAllForUser(userId)).thenReturn(emptyList())

        assertEquals(emptyList<OrganizationResponse>(), service.listForUser(userId))
    }

    @Test
    fun `blank organization names are rejected before persistence`() {
        val exception = assertThrows(ResponseStatusException::class.java) {
            service.createForUser(UUID.randomUUID(), CreateOrganizationRequest("   "))
        }

        assertEquals(HttpStatus.BAD_REQUEST, exception.statusCode)
        verifyNoInteractions(organizationRepository)
    }

    @Test
    fun `organization names longer than the database limit are rejected`() {
        val exception = assertThrows(ResponseStatusException::class.java) {
            service.createForUser(UUID.randomUUID(), CreateOrganizationRequest("x".repeat(121)))
        }

        assertEquals(HttpStatus.BAD_REQUEST, exception.statusCode)
        verifyNoInteractions(organizationRepository)
    }

    @Test
    fun `descriptions longer than the database limit are rejected`() {
        val exception = assertThrows(ResponseStatusException::class.java) {
            service.createForUser(UUID.randomUUID(), CreateOrganizationRequest("Quest Group", "x".repeat(1001)))
        }

        assertEquals(HttpStatus.BAD_REQUEST, exception.statusCode)
        verifyNoInteractions(organizationRepository)
    }

    @Test
    fun `creation trims values and returns the owner organization`() {
        val userId = UUID.randomUUID()
        val persisted = Organization(
            id = UUID.randomUUID(),
            name = "Quest Group",
            description = "A group",
            role = "OWNER",
            createdAt = Instant.parse("2026-01-01T00:00:00Z"),
            createdBy = userId
        )
        `when`(organizationRepository.create(userId, "Quest Group", "A group")).thenReturn(persisted)

        val result = service.createForUser(userId, CreateOrganizationRequest(" Quest Group ", " A group "))

        assertEquals(persisted.id, result.id)
        assertEquals("OWNER", result.role)
    }
}
