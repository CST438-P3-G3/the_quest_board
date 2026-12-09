package com.example.household

import com.example.household.dto.CreateHouseholdTaskRequest
import com.example.household.dto.HouseholdTaskResponse
import com.example.household.repository.HouseholdTaskRepository
import com.example.household.service.HouseholdTaskService
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test
import org.mockito.Mockito.mock
import org.mockito.Mockito.verify
import org.mockito.Mockito.`when`
import org.springframework.http.HttpStatus
import org.springframework.web.server.ResponseStatusException
import java.time.Instant
import java.util.UUID

/** Unit tests for household task authorization, creation, and completion behavior. */
class HouseholdTaskServiceTest {
    private val repository = mock(HouseholdTaskRepository::class.java)
    private val service = HouseholdTaskService(repository)

    @Test
    fun `owner can create a trimmed task`() {
        val householdId = UUID.randomUUID()
        val ownerId = UUID.randomUUID()
        val task = task(householdId, "Sweep")
        `when`(repository.membershipRole(householdId, ownerId)).thenReturn("OWNER")
        `when`(repository.create(householdId, ownerId, "Sweep")).thenReturn(task)

        assertEquals(task, service.create(householdId, ownerId, CreateHouseholdTaskRequest(" Sweep ")))
    }

    @Test
    fun `blank and oversized task titles are rejected`() {
        val householdId = UUID.randomUUID()
        val ownerId = UUID.randomUUID()
        `when`(repository.membershipRole(householdId, ownerId)).thenReturn("OWNER")

        listOf("   ", "x".repeat(201)).forEach { title ->
            assertEquals(HttpStatus.BAD_REQUEST, assertThrows(ResponseStatusException::class.java) {
                service.create(householdId, ownerId, CreateHouseholdTaskRequest(title))
            }.statusCode)
        }
    }

    @Test
    fun `only owner can create or delete tasks`() {
        val householdId = UUID.randomUUID()
        val memberId = UUID.randomUUID()
        `when`(repository.membershipRole(householdId, memberId)).thenReturn("MEMBER")

        assertEquals(HttpStatus.FORBIDDEN, assertThrows(ResponseStatusException::class.java) {
            service.create(householdId, memberId, CreateHouseholdTaskRequest("Sweep"))
        }.statusCode)
        assertEquals(HttpStatus.FORBIDDEN, assertThrows(ResponseStatusException::class.java) {
            service.delete(householdId, UUID.randomUUID(), memberId)
        }.statusCode)
    }

    @Test
    fun `non members cannot list household tasks`() {
        val householdId = UUID.randomUUID()
        val userId = UUID.randomUUID()
        `when`(repository.membershipRole(householdId, userId)).thenReturn(null)
        val exception = assertThrows(ResponseStatusException::class.java) {
            service.listForHousehold(householdId, userId)
        }
        assertEquals(HttpStatus.NOT_FOUND, exception.statusCode)
    }

    @Test
    fun `members can update and clear their own completion state`() {
        val taskId = UUID.randomUUID()
        val memberId = UUID.randomUUID()
        `when`(repository.isTaskMember(taskId, memberId)).thenReturn(true)

        service.setCompletion(taskId, memberId, true)
        service.setCompletion(taskId, memberId, false)

        verify(repository).setCompletion(taskId, memberId, true)
        verify(repository).setCompletion(taskId, memberId, false)
    }

    @Test
    fun `non members cannot update task completion`() {
        val taskId = UUID.randomUUID()
        val exception = assertThrows(ResponseStatusException::class.java) {
            service.setCompletion(taskId, UUID.randomUUID(), true)
        }
        assertEquals(HttpStatus.NOT_FOUND, exception.statusCode)
    }

    private fun task(householdId: UUID, title: String) = HouseholdTaskResponse(
        id = UUID.randomUUID(), householdId = householdId, householdName = "Home", title = title,
        createdAt = Instant.parse("2026-01-01T00:00:00Z"), completed = false
    )
}
