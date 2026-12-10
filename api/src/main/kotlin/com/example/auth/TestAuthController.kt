package com.example.auth

import com.example.auth.dto.SignInResponse
import com.example.auth.dto.UserSummary
import com.example.auth.repository.AppUserRepository
import org.springframework.context.annotation.Profile
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController

/**
 * Provides authentication tokens for Playwright E2E tests.
 * Only available when the e2e profile is active.
 */
@RestController
@Profile("e2e")
@RequestMapping("/test")
class TestAuthController(
    private val userRepository: AppUserRepository,
    private val jwtTokenService: JwtTokenService
) {

    @PostMapping("/token")
    fun tokenFor(
        @RequestParam email: String
    ): SignInResponse {

        val user = userRepository.findByEmailIgnoreCase(email)
            ?: throw IllegalArgumentException("E2E test user not found")

        val jwt = jwtTokenService.issueFor(user)

        return SignInResponse(
            accessToken = jwt.accessToken,
            expiresIn = jwt.expiresIn,
            user = UserSummary(
                id = requireNotNull(user.id),
                displayName = user.displayName,
                email = user.email
            )
        )
    }
}