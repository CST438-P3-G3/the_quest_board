package com.example.household

import com.example.household.dto.AvailableHouseholdResponse
import com.example.household.dto.CreateHouseholdRequest
import com.example.household.dto.HouseholdResponse
import com.example.household.repository.HouseholdJdbcRepository
import com.example.household.service.HouseholdService
import com.example.model.HouseholdRecord
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test
import org.mockito.Mockito.never
import org.mockito.Mockito.mock
import org.mockito.Mockito.verify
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
    fun `available listing returns existing households from the repository`() {
        val userId = UUID.randomUUID()
        val available = listOf(
            AvailableHouseholdResponse(
                id = UUID.randomUUID(),
                name = "Quest Group",
                description = "A group",
                memberCount = 2,
                createdAt = Instant.parse("2026-01-01T00:00:00Z")
            )
        )
        `when`(householdRepository.isMemberOfAnyHousehold(userId)).thenReturn(false)
        `when`(householdRepository.findAllAvailable()).thenReturn(available)

        assertEquals(available, service.listAvailableToJoin(userId))
    }

    @Test
    fun `available listing is empty when the user already belongs to a household`() {
        val userId = UUID.randomUUID()
        `when`(householdRepository.isMemberOfAnyHousehold(userId)).thenReturn(true)

        assertEquals(emptyList<AvailableHouseholdResponse>(), service.listAvailableToJoin(userId))
        verify(householdRepository, never()).findAllAvailable()
    }

    @Test
    fun `user without a household can join an existing household`() {
        val userId = UUID.randomUUID()
        val householdId = UUID.randomUUID()
        val persisted = HouseholdRecord(
            id = householdId,
            name = "Quest Group",
            description = "A group",
            role = "MEMBER",
            createdAt = Instant.parse("2026-01-01T00:00:00Z"),
            createdBy = UUID.randomUUID()
        )
        `when`(householdRepository.isMemberOfAnyHousehold(userId)).thenReturn(false)
        `when`(householdRepository.existsById(householdId)).thenReturn(true)
        `when`(householdRepository.addMembership(householdId, userId)).thenReturn(true)
        `when`(householdRepository.findAllForUser(userId)).thenReturn(listOf(persisted))

        val result = service.joinForUser(userId, householdId)

        assertEquals(householdId, result.id)
        assertEquals("MEMBER", result.role)
        verify(householdRepository).lockUser(userId)
        verify(householdRepository).addMembership(householdId, userId)
    }

    @Test
    fun `joining is rejected when the user already belongs to a household`() {
        val userId = UUID.randomUUID()
        val householdId = UUID.randomUUID()
        `when`(householdRepository.isMemberOfAnyHousehold(userId)).thenReturn(true)

        val exception = assertThrows(ResponseStatusException::class.java) {
            service.joinForUser(userId, householdId)
        }

        assertEquals(HttpStatus.CONFLICT, exception.statusCode)
        verify(householdRepository, never()).existsById(householdId)
    }

    @Test
    fun `joining a household that does not exist returns not found`() {
        val userId = UUID.randomUUID()
        val householdId = UUID.randomUUID()
        `when`(householdRepository.isMemberOfAnyHousehold(userId)).thenReturn(false)
        `when`(householdRepository.existsById(householdId)).thenReturn(false)

        val exception = assertThrows(ResponseStatusException::class.java) {
            service.joinForUser(userId, householdId)
        }

        assertEquals(HttpStatus.NOT_FOUND, exception.statusCode)
        verify(householdRepository, never()).addMembership(householdId, userId)
    }

    @Test
    fun `joining is rejected when another membership wins the database race`() {
        val userId = UUID.randomUUID()
        val householdId = UUID.randomUUID()
        `when`(householdRepository.isMemberOfAnyHousehold(userId)).thenReturn(false)
        `when`(householdRepository.existsById(householdId)).thenReturn(true)
        `when`(householdRepository.addMembership(householdId, userId)).thenReturn(false)

        val exception = assertThrows(ResponseStatusException::class.java) {
            service.joinForUser(userId, householdId)
        }

        assertEquals(HttpStatus.CONFLICT, exception.statusCode)
        verify(householdRepository, never()).findAllForUser(userId)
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
        verify(householdRepository).lockUser(userId)
    }
}
