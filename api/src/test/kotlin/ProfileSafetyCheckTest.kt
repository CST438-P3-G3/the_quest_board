package com.example

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.springframework.boot.ApplicationArguments
import org.springframework.core.env.StandardEnvironment

class ProfileSafetyCheckTest {

    private val safetyCheck = ProfileSafetyCheck()

    // Empty application arguments to test the ApplicationRunner
    private val args = object : ApplicationArguments {
        override fun getSourceArgs() = emptyArray<String>()
        override fun getOptionNames() = emptySet<String>()
        override fun containsOption(name: String) = false
        override fun getOptionValues(name: String) = null
        override fun getNonOptionArgs() = emptyList<String>()
    }

    @Test
    fun `application rejects simultaneous e2e and prod profiles`() {
        val environment = StandardEnvironment()
        //Set both profiles active
        environment.setActiveProfiles("e2e", "prod")

        val runner = safetyCheck.preventE2eInProduction(environment)

        val exception = assertThrows<IllegalArgumentException> {
            runner.run(args)
        }

        assertThat(exception.message)
            .isEqualTo("The e2e profile cannot be active in production")
    }

    @Test
    fun `application allows e2e profile alone`() {
        val environment = StandardEnvironment()
        environment.setActiveProfiles("e2e")

        val runner = safetyCheck.preventE2eInProduction(environment)

        runner.run(args)
    }

    @Test
    fun `application allows prod profile alone`() {
        val environment = StandardEnvironment()
        environment.setActiveProfiles("prod")

        val runner = safetyCheck.preventE2eInProduction(environment)

        runner.run(args)
    }
}