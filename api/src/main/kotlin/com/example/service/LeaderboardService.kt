package com.example.service

import com.example.auth.repository.AppUserRepository
import com.example.model.Leaderboard
import com.example.model.LeaderboardEntry
import com.example.organization.repository.OrganizationRepository
import com.example.organization.repository.OrganizationTaskRepository
import org.springframework.http.HttpStatus
import org.springframework.security.access.AccessDeniedException
import org.springframework.stereotype.Service
import org.springframework.web.server.ResponseStatusException
import java.util.UUID

/** Builds group leaderboards from shared organization memberships and task completions. */
@Service
class LeaderboardService(
    private val organizationRepository: OrganizationRepository,
    private val organizationTaskRepository: OrganizationTaskRepository,
    private val userRepository: AppUserRepository
) {
    /** Returns completed-task scores for members of an organization. */
    fun getLeaderboard(organizationId: UUID, currentUser: UUID): Leaderboard {
        if (!organizationRepository.existsById(organizationId)) {
            throw ResponseStatusException(HttpStatus.NOT_FOUND, "Household not found")
        }

        val memberIds = organizationRepository.findMemberIds(organizationId)
        val user = userRepository.findById(currentUser)
            .orElseThrow { ResponseStatusException(HttpStatus.NOT_FOUND, "User not found.") }
        if (currentUser !in memberIds && user.systemRole != "ADMIN") {
            throw AccessDeniedException("Not authorized to view this leaderboard.")
        }

        val scores = organizationTaskRepository.completionCountsForOrganization(organizationId)
        val users = userRepository.findAllById(memberIds).associateBy { it.id }
        val entries = memberIds.map { memberId ->
            val member = requireNotNull(users[memberId]) { "User $memberId was not found." }
            LeaderboardEntry(
                userId = memberId,
                username = member.displayName,
                totalScore = scores[memberId] ?: 0
            )
        }.sortedByDescending { it.totalScore }

        return Leaderboard(householdId = organizationId, leaderboard = entries)
    }
}