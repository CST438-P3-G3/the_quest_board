package com.example.auth

import com.example.auth.repository.AppUserRepository
import com.example.model.AppUser
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.test.context.ActiveProfiles
import org.springframework.transaction.annotation.Transactional
import java.util.UUID

@SpringBootTest
@ActiveProfiles("e2e")
@Transactional
class TestAuthControllerIntegrationTest {

    @Autowired
    private lateinit var userRepository: AppUserRepository

    @Autowired
    private lateinit var jwtTokenService: JwtTokenService

    @Test
    fun `tokenFor returns authentication response`() {
        // Arrange
        val user = userRepository.save(
            AppUser(
                email = "token-test-${UUID.randomUUID()}@example.com",
                emailVerified = true,
                displayName = "Test User"
            )
        )

        val controller = TestAuthController(
            userRepository,
            jwtTokenService
        )

        // Act
        val response = controller.tokenFor(user.email)

        // Assert
        assertThat(response.accessToken).isNotBlank()
        assertThat(response.expiresIn).isPositive()
        assertThat(response.user.id).isEqualTo(user.id)
        assertThat(response.user.email).isEqualTo(user.email)
        assertThat(response.user.displayName).isEqualTo(user.displayName)
    }
}