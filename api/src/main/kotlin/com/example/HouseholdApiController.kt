package com.example

import com.example.household.dto.AvailableHouseholdResponse
import com.example.household.dto.CreateHouseholdRequest
import com.example.household.dto.HouseholdResponse
import com.example.household.dto.UpdateHouseholdRequest
import com.example.household.service.HouseholdService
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

/** HTTP endpoints for groups, exposed under household and household route names. */
@RestController
@RequestMapping("/households")
class HouseholdApiController(private val householdService: HouseholdService) {

    /** Lists groups associated with the authenticated account. */
    @GetMapping
    fun list(@AuthenticationPrincipal jwt: Jwt): List<HouseholdResponse> =
        householdService.listForUser(jwt.userId())

    /** Lists existing households available to join. */
    @GetMapping("/available")
    fun listAvailable(@AuthenticationPrincipal jwt: Jwt): List<AvailableHouseholdResponse> =
        householdService.listAvailableToJoin(jwt.userId())

    /** Joins an existing household as a member. */
    @PostMapping("/{householdId}/membership/me")
    @ResponseStatus(HttpStatus.CREATED)
    fun join(
        @AuthenticationPrincipal jwt: Jwt,
        @PathVariable householdId: UUID
    ): HouseholdResponse = householdService.joinForUser(jwt.userId(), householdId)

    /** Creates a group and assigns its creator the owner role. */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    fun create(
        @AuthenticationPrincipal jwt: Jwt,
        @RequestBody request: CreateHouseholdRequest
    ): HouseholdResponse = householdService.createForUser(jwt.userId(), request)

    /** Updates a household owned by the authenticated account. */
    @PutMapping("/{householdId}")
    fun update(
        @AuthenticationPrincipal jwt: Jwt,
        @PathVariable householdId: UUID,
        @RequestBody request: UpdateHouseholdRequest
    ): HouseholdResponse = householdService.updateForUser(jwt.userId(), householdId, request)

    /** Deletes a household owned by the authenticated account. */
    @DeleteMapping("/{householdId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun delete(
        @AuthenticationPrincipal jwt: Jwt,
        @PathVariable householdId: UUID
    ) = householdService.deleteForUser(jwt.userId(), householdId)

    /** Leaves a household as a non-owner member. */
    @DeleteMapping("/{householdId}/membership/me")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun leave(
        @AuthenticationPrincipal jwt: Jwt,
        @PathVariable householdId: UUID
    ) = householdService.leaveForUser(jwt.userId(), householdId)

    private fun Jwt.userId(): UUID = try {
        UUID.fromString(subject)
    } catch (_: IllegalArgumentException) {
        throw ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid account token.")
    }
}
