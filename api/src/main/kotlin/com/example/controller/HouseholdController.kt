package com.example.controller

import com.example.household.dto.HouseholdResponse
import com.example.household.service.HouseholdService
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.server.ResponseStatusException
import org.springframework.http.HttpStatus
import java.util.UUID

/** Provides household routes for the signed-in user. */
@RestController
@RequestMapping("/households")
class HouseholdController(private val householdService: HouseholdService) {

    /** Lists households available to the authenticated user. */
    @GetMapping("/my-households")
    fun getHouseholds(@AuthenticationPrincipal jwt: Jwt): List<HouseholdResponse> =
        householdService.listForUser(jwt.userId())

    private fun Jwt.userId(): UUID = try {
        UUID.fromString(subject)
    } catch (_: IllegalArgumentException) {
        throw ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid account token.")
    }
}
