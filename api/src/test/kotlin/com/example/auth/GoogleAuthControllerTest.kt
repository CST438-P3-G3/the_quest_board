package com.example.auth

import com.example.auth.dto.GoogleSignInRequest
import com.example.model.AppUser
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.mockito.Mockito.mock
import org.mockito.Mockito.verify
import org.mockito.Mockito.`when`
import java.util.UUID

class GoogleAuthControllerTest {

    private lateinit var googleOAuthClient: GoogleOAuthClient
    private lateinit var googleProfileClient: GoogleProfileClient
    private lateinit var googleAccountService: GoogleAccountService
    private lateinit var jwtTokenService: JwtTokenService
    private lateinit var controller: GoogleAuthController

    @BeforeEach
    fun setUp() {
        googleOAuthClient = mock(GoogleOAuthClient::class.java)
        googleProfileClient = mock(GoogleProfileClient::class.java)
        googleAccountService = mock(GoogleAccountService::class.java)
        jwtTokenService = mock(JwtTokenService::class.java)
        controller = GoogleAuthController(
            googleOAuthClient = googleOAuthClient,
            googleProfileClient = googleProfileClient,
            googleAccountService = googleAccountService,
            jwtTokenService = jwtTokenService
        )
    }

    @Test
    fun `signIn exchanges the code loads the profile and returns a token`() {
        val userId = UUID.randomUUID()
        val user = testUser(userId)
        val request = GoogleSignInRequest(
            code = "code123",
            codeVerifier = "verifier123",
            redirectUri = "http://localhost:8081/auth/callback",
            clientId = "webClient123"
        )
        val identity = VerifiedGoogleIdentity(
            providerSubject = "google123",
            displayName = "Google Member",
            email = "member@example.com"
        )
        val token = IssuedJwt(
            accessToken = "appToken123",
            expiresIn = 3600
        )

        `when`(googleOAuthClient.exchangeAuthorizationCode(request))
            .thenReturn("googleAccessToken")
        `when`(googleProfileClient.fetchVerifiedIdentity("googleAccessToken"))
            .thenReturn(identity)
        `when`(googleAccountService.findOrCreateAccount(identity))
            .thenReturn(user)
        `when`(jwtTokenService.issueFor(user)).thenReturn(token)

        val response = controller.signIn(request)

        assertEquals("appToken123", response.accessToken)
        assertEquals(3600, response.expiresIn)
        assertEquals(userId, response.user.id)
        assertEquals("Google Member", response.user.displayName)
        assertEquals("member@example.com", response.user.email)
        verify(googleOAuthClient).exchangeAuthorizationCode(request)
        verify(googleProfileClient).fetchVerifiedIdentity("googleAccessToken")
        verify(googleAccountService).findOrCreateAccount(identity)
        verify(jwtTokenService).issueFor(user)
    }

    private fun testUser(userId: UUID): AppUser {
        return AppUser(
            id = userId,
            email = "member@example.com",
            emailVerified = true,
            displayName = "Google Member"
        )
    }
}
