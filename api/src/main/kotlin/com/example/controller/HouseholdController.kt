package com.example.controller

import com.example.organization.dto.OrganizationResponse
import com.example.organization.service.OrganizationService
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.server.ResponseStatusException
import org.springframework.http.HttpStatus
import java.util.UUID

/** Provides the household-list route as an alias for the shared organization group data. */
@RestController
@RequestMapping("/households")
class HouseholdController(private val organizationService: OrganizationService) {

    /** Lists groups available to the authenticated user for household-based screens. */
    @GetMapping("/my-households")
    fun getHouseholds(@AuthenticationPrincipal jwt: Jwt): List<OrganizationResponse> =
        organizationService.listForUser(jwt.userId())

    private fun Jwt.userId(): UUID = try {
        UUID.fromString(subject)
    } catch (_: IllegalArgumentException) {
        throw ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid account token.")
    }
}