package com.example.auth

import com.example.auth.dto.GoogleSignInRequest
import org.springframework.beans.factory.annotation.Value
import org.springframework.http.MediaType
import org.springframework.stereotype.Component
import org.springframework.util.LinkedMultiValueMap
import org.springframework.web.client.RestClient

// Exchanges Google authorization values for a Google access token
@Component
class GoogleOAuthClient(

    // Reads the web client ID from the server environment
    @Value("\${GOOGLE_CLIENT_ID:}")
    private val webClientId: String,

    // Reads the web client secret from the server environment
    @Value("\${GOOGLE_CLIENT_SECRET:}")
    private val webClientSecret: String
) {
    // Creates the HTTP client used to contact Google
    private val restClient = RestClient.create()

    // Exchanges either a browser code or a native server code
    fun exchangeAuthorizationCode(request: GoogleSignInRequest): String {
        return if (!request.serverAuthCode.isNullOrBlank()) {
            exchangeNativeCode(request)
        } else {
            exchangeBrowserCode(request)
        }
    }

    // Exchanges the server code returned by native Android sign in
    private fun exchangeNativeCode(request: GoogleSignInRequest): String {
        checkClient(request.clientId)

        val form = LinkedMultiValueMap<String, String>().apply {
            add("client_id", webClientId)
            add("client_secret", webClientSecret)
            add("code", request.serverAuthCode)
            add("grant_type", "authorization_code")
        }

        return requestGoogleToken(form)
    }

    // Exchanges the code returned by the browser sign in flow
    private fun exchangeBrowserCode(request: GoogleSignInRequest): String {
        checkClient(request.clientId)

        val code = request.code
            ?: throw GoogleSignInRejectedException(
                "Google did not return an authorization code."
            )

        val codeVerifier = request.codeVerifier
            ?: throw GoogleSignInRejectedException(
                "Google did not return a code verifier."
            )

        val redirectUri = request.redirectUri
            ?: throw GoogleSignInRejectedException(
                "Google did not return a redirect URI."
            )

        val form = LinkedMultiValueMap<String, String>().apply {
            add("client_id", webClientId)
            add("client_secret", webClientSecret)
            add("code", code)
            add("code_verifier", codeVerifier)
            add("redirect_uri", redirectUri)
            add("grant_type", "authorization_code")
        }

        return requestGoogleToken(form)
    }

    // Confirms that the request uses the configured web client
    private fun checkClient(requestClientId: String) {
        check(webClientId.isNotBlank() && webClientSecret.isNotBlank()) {
            "Google OAuth credentials are not configured."
        }

        if (requestClientId != webClientId) {
            throw GoogleSignInRejectedException(
                "Google client is not configured."
            )
        }
    }

    // Sends the token request to Google
    private fun requestGoogleToken(
        form: LinkedMultiValueMap<String, String>
    ): String {
        val tokenResponse = restClient.post()
            .uri("https://oauth2.googleapis.com/token")
            .contentType(MediaType.APPLICATION_FORM_URLENCODED)
            .accept(MediaType.APPLICATION_JSON)
            .body(form)
            .retrieve()
            .body(GoogleTokenResponse::class.java)

        return tokenResponse?.access_token
            ?: throw GoogleSignInRejectedException(
                "Google did not return an access token."
            )
    }

    // Represents the token response returned by Google
    private data class GoogleTokenResponse(
        val access_token: String? = null
    )
}

// Represents a rejected Google sign in request
class GoogleSignInRejectedException(message: String) : RuntimeException(message)