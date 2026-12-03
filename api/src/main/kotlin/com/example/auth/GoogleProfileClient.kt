package com.example.auth

import org.springframework.http.HttpHeaders
import org.springframework.stereotype.Component
import org.springframework.web.client.RestClient

// Loads the signed in user's Google profile
@Component
class GoogleProfileClient {

    // Creates the HTTP client used to contact Google
    private val restClient = RestClient.create()

    // Gets the verified Google identity for the signed in user
    fun fetchVerifiedIdentity(accessToken: String): VerifiedGoogleIdentity {

        // Requests the profile connected to the Google access token
        val profile = restClient.get()
            .uri("https://openidconnect.googleapis.com/v1/userinfo")
            .header(HttpHeaders.AUTHORIZATION, "Bearer $accessToken")
            .retrieve()
            .body(GoogleUserResponse::class.java)
            ?: throw GoogleSignInRejectedException(
                "Google did not return a user profile."
            )

        // Requires a stable Google subject value
        val subject = profile.sub
            ?: throw GoogleSignInRejectedException(
                "Google did not return a user identifier."
            )

        // Requires a verified email address
        if (profile.email.isNullOrBlank() || profile.email_verified != true) {
            throw GoogleSignInRejectedException(
                "Google did not return a verified email address."
            )
        }

        // Uses the email as a fallback display name
        val displayName = profile.name
            ?.takeIf { it.isNotBlank() }
            ?: profile.email

        // Returns the verified identity needed by the account service
        return VerifiedGoogleIdentity(
            providerSubject = subject,
            displayName = displayName,
            email = profile.email
        )
    }

    // Represents the profile response returned by Google
    private data class GoogleUserResponse(
        val sub: String? = null,
        val name: String? = null,
        val email: String? = null,
        val email_verified: Boolean? = null
    )
}

// Represents the verified Google identity used by the application
data class VerifiedGoogleIdentity(
    val providerSubject: String,
    val displayName: String,
    val email: String
)