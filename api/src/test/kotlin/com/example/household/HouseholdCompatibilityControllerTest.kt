package com.example.household

import com.example.controller.HouseholdController
import com.example.household.service.HouseholdService
import org.junit.jupiter.api.Test
import org.mockito.Mockito.`when`
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.TestConfiguration
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Import
import org.springframework.http.HttpStatus
import org.springframework.security.config.annotation.web.builders.HttpSecurity
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication
import org.springframework.security.web.SecurityFilterChain
import org.springframework.security.web.authentication.HttpStatusEntryPoint
import org.springframework.test.context.bean.override.mockito.MockitoBean
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.content
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status
import org.springframework.web.server.ResponseStatusException
import java.util.UUID

/** HTTP contract test for the legacy household listing route's Problem Details response. */
@WebMvcTest(HouseholdController::class)
@Import(HouseholdProblemHandler::class, HouseholdCompatibilityControllerTest.TestSecurityConfig::class)
class HouseholdCompatibilityControllerTest {
    @Autowired private lateinit var mockMvc: MockMvc

    @MockitoBean private lateinit var householdService: HouseholdService

    @TestConfiguration
    @EnableWebSecurity
    class TestSecurityConfig {
        @Bean
        fun securityFilterChain(http: HttpSecurity): SecurityFilterChain {
            http.csrf { it.disable() }
                .authorizeHttpRequests { it.anyRequest().authenticated() }
                .exceptionHandling { it.authenticationEntryPoint(HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)) }
            return http.build()
        }
    }

    @Test
    fun `compatibility listing converts service errors to Problem Details`() {
        val userId = UUID.randomUUID()
        `when`(householdService.listForUser(userId)).thenThrow(
            ResponseStatusException(HttpStatus.NOT_FOUND, "Household membership not found.")
        )
        val jwt = Jwt.withTokenValue("test-token").header("alg", "none").subject(userId.toString()).build()

        mockMvc.perform(get("/households/my-households").with(authentication(JwtAuthenticationToken(jwt, emptyList()))))
            .andExpect(status().isNotFound)
            .andExpect(content().contentType("application/problem+json"))
            .andExpect(jsonPath("$.status").value(404))
            .andExpect(jsonPath("$.detail").value("Household membership not found."))
    }
}
