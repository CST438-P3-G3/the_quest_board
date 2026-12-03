package com.example

import com.example.organization.dto.CreateOrganizationRequest
import com.example.organization.dto.OrganizationResponse
import com.example.organization.dto.UpdateOrganizationRequest
import com.example.organization.service.OrganizationService
import org.springframework.http.HttpStatus
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.server.ResponseStatusException
import java.util.UUID

/** HTTP endpoints for groups, exposed under organization and household route names. */
@RestController
@RequestMapping(path = ["/organizations", "/households"])
class OrganizationController(private val organizationService: OrganizationService) {

    /** Lists groups associated with the authenticated account. */
    @GetMapping
    fun list(@AuthenticationPrincipal jwt: Jwt): List<OrganizationResponse> =
        organizationService.listForUser(jwt.userId())

    /** Creates a group and assigns its creator the owner role. */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    fun create(
        @AuthenticationPrincipal jwt: Jwt,
        @RequestBody request: CreateOrganizationRequest
    ): OrganizationResponse = organizationService.createForUser(jwt.userId(), request)

    /** Updates an organization owned by the authenticated account. */
    @PutMapping("/{organizationId}")
    fun update(
        @AuthenticationPrincipal jwt: Jwt,
        @PathVariable organizationId: UUID,
        @RequestBody request: UpdateOrganizationRequest
    ): OrganizationResponse = organizationService.updateForUser(jwt.userId(), organizationId, request)

    /** Deletes an organization owned by the authenticated account. */
    @DeleteMapping("/{organizationId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun delete(
        @AuthenticationPrincipal jwt: Jwt,
        @PathVariable organizationId: UUID
    ) = organizationService.deleteForUser(jwt.userId(), organizationId)

    /** Leaves an organization as a non-owner member. */
    @DeleteMapping("/{organizationId}/membership/me")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun leave(
        @AuthenticationPrincipal jwt: Jwt,
        @PathVariable organizationId: UUID
    ) = organizationService.leaveForUser(jwt.userId(), organizationId)

    private fun Jwt.userId(): UUID = try {
        UUID.fromString(subject)
    } catch (_: IllegalArgumentException) {
        throw ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid account token.")
    }
}