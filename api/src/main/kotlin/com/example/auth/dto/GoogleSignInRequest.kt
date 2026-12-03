package com.example.auth.dto

// Represents the JSON body sent to the Google sign in endpoint
data class GoogleSignInRequest(

    // Authorization code returned by the browser flow
    val code: String? = null,

    // PKCE verifier created by the browser flow
    val codeVerifier: String? = null,

    // Redirect URI used by the browser flow
    val redirectUri: String? = null,

    // Client ID used by the sign in request
    val clientId: String,

    // Server authorization code returned by native Android sign in
    val serverAuthCode: String? = null
)