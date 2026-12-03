package com.example

import org.springframework.boot.ApplicationRunner
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.core.env.Environment

@Configuration
class ProfileSafetyCheck {

    @Bean
    fun preventE2eInProduction(
        environment: Environment
    ): ApplicationRunner {
        return ApplicationRunner {
            val profiles = environment.activeProfiles.toSet()

            require(!("e2e" in profiles && "prod" in profiles)) {
                "The e2e profile cannot be active in production"
            }
        }
    }
}