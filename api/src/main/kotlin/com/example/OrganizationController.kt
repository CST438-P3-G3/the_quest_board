package com.example

import com.example.organization.dto.CreateOrganizationRequest
import com.example.organization.dto.OrganizationResponse
import com.example.organization.service.OrganizationService
import org.springframework.http.HttpStatus
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.server.ResponseStatusException
import java.util.UUID

/** HTTP endpoints for organizations belonging to the authenticated account. */
@RestController
@RequestMapping("/organizations")
class OrganizationController(private val organizationService: OrganizationService) {

    /** Returns the organizations that the authenticated account belongs to. */
    @GetMapping
    fun list(@AuthenticationPrincipal jwt: Jwt): List<OrganizationResponse> =
        organizationService.listForUser(jwt.userId())

    /** Creates an organization and assigns its creator the owner role. */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    fun create(
        @AuthenticationPrincipal jwt: Jwt,
        @RequestBody request: CreateOrganizationRequest
    ): OrganizationResponse = organizationService.createForUser(jwt.userId(), request)

    private fun Jwt.userId(): UUID = try {
        UUID.fromString(subject)
    } catch (_: IllegalArgumentException) {
        throw ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid account token.")
    }
}
