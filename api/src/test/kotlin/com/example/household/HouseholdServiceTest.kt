package com.example.household

import com.example.household.dto.CreateHouseholdRequest
import com.example.household.dto.HouseholdResponse
import com.example.model.HouseholdRecord
import com.example.household.repository.HouseholdJdbcRepository
import com.example.household.service.HouseholdService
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

/** Unit tests for household input validation and service behavior. */
class HouseholdServiceTest {
    private val householdRepository = mock(HouseholdJdbcRepository::class.java)
    private val service = HouseholdService(householdRepository)

    @Test
    fun `listing returns an empty list when the repository has no households`() {
        val userId = UUID.randomUUID()
        `when`(householdRepository.findAllForUser(userId)).thenReturn(emptyList())

        assertEquals(emptyList<HouseholdResponse>(), service.listForUser(userId))
    }

    @Test
    fun `blank household names are rejected before persistence`() {
        val exception = assertThrows(ResponseStatusException::class.java) {
            service.createForUser(UUID.randomUUID(), CreateHouseholdRequest("   "))
        }

        assertEquals(HttpStatus.BAD_REQUEST, exception.statusCode)
        verifyNoInteractions(householdRepository)
    }

    @Test
    fun `household names longer than the database limit are rejected`() {
        val exception = assertThrows(ResponseStatusException::class.java) {
            service.createForUser(UUID.randomUUID(), CreateHouseholdRequest("x".repeat(121)))
        }

        assertEquals(HttpStatus.BAD_REQUEST, exception.statusCode)
        verifyNoInteractions(householdRepository)
    }

    @Test
    fun `descriptions longer than the database limit are rejected`() {
        val exception = assertThrows(ResponseStatusException::class.java) {
            service.createForUser(UUID.randomUUID(), CreateHouseholdRequest("Quest Group", "x".repeat(1001)))
        }

        assertEquals(HttpStatus.BAD_REQUEST, exception.statusCode)
        verifyNoInteractions(householdRepository)
    }

    @Test
    fun `creation trims values and returns the owner household`() {
        val userId = UUID.randomUUID()
        val persisted = HouseholdRecord(
            id = UUID.randomUUID(),
            name = "Quest Group",
            description = "A group",
            role = "OWNER",
            createdAt = Instant.parse("2026-01-01T00:00:00Z"),
            createdBy = userId
        )
        `when`(householdRepository.create(userId, "Quest Group", "A group")).thenReturn(persisted)

        val result = service.createForUser(userId, CreateHouseholdRequest(" Quest Group ", " A group "))

        assertEquals(persisted.id, result.id)
        assertEquals("OWNER", result.role)
    }
}
