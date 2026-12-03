package com.example.auth

import com.example.auth.entity.OAuthIdentity
import com.example.auth.repository.AppUserRepository
import com.example.auth.repository.OAuthIdentityRepository
import com.example.model.AppUser
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.mockito.ArgumentCaptor
import org.mockito.Mockito.mock
import org.mockito.Mockito.verify
import org.mockito.Mockito.`when`
import java.util.UUID

class GoogleAccountServiceTest {

    private lateinit var appUserRepository: AppUserRepository
    private lateinit var oauthIdentityRepository: OAuthIdentityRepository
    private lateinit var service: GoogleAccountService

    @BeforeEach
    fun setUp() {
        appUserRepository = mock(AppUserRepository::class.java)
        oauthIdentityRepository = mock(OAuthIdentityRepository::class.java)
        service = GoogleAccountService(
            appUserRepository = appUserRepository,
            oauthIdentityRepository = oauthIdentityRepository
        )
    }

    @Test
    fun `findOrCreateAccount returns an existing Google account`() {
        val userId = UUID.randomUUID()
        val user = testUser(userId)
        val identity = OAuthIdentity(
            user = user,
            provider = "google",
            providerSubject = "google123"
        )
        val googleIdentity = VerifiedGoogleIdentity(
            providerSubject = "google123",
            displayName = "Google Member",
            email = "member@example.com"
        )

        `when`(
            oauthIdentityRepository.findByProviderAndProviderSubject(
                "google",
                "google123"
            )
        ).thenReturn(identity)

        val result = service.findOrCreateAccount(googleIdentity)

        assertEquals(user, result)
    }

    @Test
    fun `findOrCreateAccount creates an account and links Google identity`() {
        val userId = UUID.randomUUID()
        val savedUser = testUser(userId)
        val googleIdentity = VerifiedGoogleIdentity(
            providerSubject = "google456",
            displayName = "New Member",
            email = "  NEW@example.com  "
        )

        `when`(
            oauthIdentityRepository.findByProviderAndProviderSubject(
                "google",
                "google456"
            )
        ).thenReturn(null)
        `when`(appUserRepository.findByEmailIgnoreCase("new@example.com"))
            .thenReturn(null)
        `when`(appUserRepository.save(org.mockito.Mockito.any(AppUser::class.java)))
            .thenReturn(savedUser)

        val result = service.findOrCreateAccount(googleIdentity)

        assertEquals(savedUser, result)

        val identityCaptor = ArgumentCaptor.forClass(OAuthIdentity::class.java)
        verify(oauthIdentityRepository).save(identityCaptor.capture())
        assertEquals("google", identityCaptor.value.provider)
        assertEquals("google456", identityCaptor.value.providerSubject)
        assertEquals(savedUser, identityCaptor.value.user)
    }

    @Test
    fun `findOrCreateAccount rejects an email connected to another provider`() {
        val userId = UUID.randomUUID()
        val existingUser = testUser(userId)
        val googleIdentity = VerifiedGoogleIdentity(
            providerSubject = "google789",
            displayName = "Existing Member",
            email = "member@example.com"
        )
        val existingIdentity = OAuthIdentity(
            user = existingUser,
            provider = "github",
            providerSubject = "github123"
        )

        `when`(
            oauthIdentityRepository.findByProviderAndProviderSubject(
                "google",
                "google789"
            )
        ).thenReturn(null)
        `when`(appUserRepository.findByEmailIgnoreCase("member@example.com"))
            .thenReturn(existingUser)
        `when`(oauthIdentityRepository.findByUser_Id(userId))
            .thenReturn(listOf(existingIdentity))

        val exception = assertThrows<EmailAlreadyRegisteredException> {
            service.findOrCreateAccount(googleIdentity)
        }

        assertEquals("github", exception.existingProvider)
    }

    private fun testUser(userId: UUID): AppUser {
        return AppUser(
            id = userId,
            email = "member@example.com",
            emailVerified = true,
            displayName = "Member"
        )
    }
}
