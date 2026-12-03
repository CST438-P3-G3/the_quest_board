package com.example.auth

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.boot.test.context.runner.ApplicationContextRunner

class TestAuthControllerTest {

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