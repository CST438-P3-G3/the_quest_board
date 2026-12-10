package com.example.auth

import com.example.auth.repository.AppUserRepository
import com.example.model.AppUser
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.runner.ApplicationContextRunner
import java.util.UUID

class TestAuthControllerTest {

    @Autowired
    private lateinit var userRepository: AppUserRepository

    @Autowired
    private lateinit var jwtTokenService: JwtTokenService
    private val contextRunner = ApplicationContextRunner()
        .withUserConfiguration(TestAuthController::class.java)

    // Verifies that TestAuthController is not registered when the "e2e" profile is inactive.
    // Uses a lightweight application context
    @Test
    fun `test auth controller does not exist without e2e profile`() {
        contextRunner.run { context ->
            assertThat(context.environment.activeProfiles)
                .doesNotContain("e2e")

            assertThat(
                context.getBeansOfType(TestAuthController::class.java)
            ).isEmpty()
        }
    }
}