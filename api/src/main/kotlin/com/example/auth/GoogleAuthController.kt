package com.example.auth

import com.example.auth.dto.GoogleSignInRequest
import com.example.auth.dto.SignInResponse
import com.example.auth.dto.UserSummary
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

// Handles Google sign in requests from the application
@RestController
@RequestMapping("/auth")
class GoogleAuthController(
    private val googleOAuthClient: GoogleOAuthClient,
    private val googleProfileClient: GoogleProfileClient,
    private val googleAccountService: GoogleAccountService,
    private val jwtTokenService: JwtTokenService
) {

    // Exchanges the Google authorization code for an application token
    @PostMapping("/google")
    fun signIn(@RequestBody request: GoogleSignInRequest): SignInResponse {

        // Exchanges the code for a Google access token
        val googleAccessToken = googleOAuthClient.exchangeAuthorizationCode(request)

        // Loads the verified Google profile
        val identity = googleProfileClient.fetchVerifiedIdentity(googleAccessToken)

        // Finds or creates the connected Quest Board account
        val user = googleAccountService.findOrCreateAccount(identity)

        // Creates the token used by the application
        val jwt = jwtTokenService.issueFor(user)

        // Returns the token and public account details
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