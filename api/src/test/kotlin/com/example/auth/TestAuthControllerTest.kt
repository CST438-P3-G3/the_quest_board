package com.example.auth

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.context.ApplicationContext

@SpringBootTest
class TestAuthControllerTest @Autowired constructor(
    private val context: ApplicationContext
) {
    //Verifies the test auth controller is nonexistent if e2e profile is inactive.
    @Test
    fun `test auth controller does not exist without e2e profile`() {
        assertThat(context.environment.activeProfiles)
            .doesNotContain("e2e")

        assertThat(
            context.getBeansOfType(TestAuthController::class.java)
        ).isEmpty()
    }
}