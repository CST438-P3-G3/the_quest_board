package com.example.auth

import com.example.auth.entity.OAuthIdentity
import com.example.auth.repository.AppUserRepository
import com.example.auth.repository.OAuthIdentityRepository
import com.example.model.AppUser
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

// Connects a Google identity to a Quest Board account
@Service
class GoogleAccountService(
    private val appUserRepository: AppUserRepository,
    private val oauthIdentityRepository: OAuthIdentityRepository
) {

    // Reuses an existing Google account or creates a new account
    @Transactional
    fun findOrCreateAccount(identity: VerifiedGoogleIdentity): AppUser {

        // Looks for an account already connected to this Google identity
        val existingGoogleIdentity =
            oauthIdentityRepository.findByProviderAndProviderSubject(
                provider = GOOGLE_PROVIDER,
                providerSubject = identity.providerSubject
            )

        // Returns the existing account when the Google identity is known
        if (existingGoogleIdentity != null) {
            return existingGoogleIdentity.user
        }

        // Normalizes the email to prevent duplicate accounts
        val normalizedEmail = identity.email.trim().lowercase()

        // Looks for an existing Quest Board account with this email
        val existingUser =
            appUserRepository.findByEmailIgnoreCase(normalizedEmail)

        // Prevents one email from being connected to different providers
        if (existingUser != null) {
            val existingProvider = existingUser.id
                ?.let { oauthIdentityRepository.findByUser_Id(it) }
                ?.firstOrNull()
                ?.provider
                ?: throw IllegalStateException(
                    "An existing app user has no linked OAuth identity."
                )

            throw EmailAlreadyRegisteredException(existingProvider)
        }

        // Creates the new Quest Board account
        val savedUser = appUserRepository.save(
            AppUser(
                email = normalizedEmail,
                emailVerified = true,
                displayName = identity.displayName,
                systemRole = "USER"
            )
        )

        // Links the Google identity to the new account
        oauthIdentityRepository.save(
            OAuthIdentity(
                user = savedUser,
                provider = GOOGLE_PROVIDER,
                providerSubject = identity.providerSubject
            )
        )

        // Returns the saved account
        return savedUser
    }

    // Identifies Google records in the OAuth identity table
    private companion object {
        const val GOOGLE_PROVIDER = "google"
    }
}