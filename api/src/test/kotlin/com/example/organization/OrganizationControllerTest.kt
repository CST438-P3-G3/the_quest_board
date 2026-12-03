package com.example.organization

import com.example.OrganizationController
import com.example.organization.dto.CreateOrganizationRequest
import com.example.organization.dto.OrganizationResponse
import com.example.organization.service.OrganizationService
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.mockito.Mockito.`when`
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.TestConfiguration
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Import
import org.springframework.http.HttpStatus
import org.springframework.security.config.annotation.web.builders.HttpSecurity
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken
import org.springframework.security.web.SecurityFilterChain
import org.springframework.security.web.authentication.HttpStatusEntryPoint
import org.springframework.test.context.bean.override.mockito.MockitoBean
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post
import org.springframework.test.web.servlet.request.RequestPostProcessor
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.content
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status
import org.springframework.web.server.ResponseStatusException
import java.time.Instant
import java.util.UUID

/** HTTP contract tests for authenticated organization listing and creation. */
@WebMvcTest(OrganizationController::class)
@AutoConfigureMockMvc
@Import(OrganizationProblemHandler::class, OrganizationControllerTest.TestSecurityConfig::class)
class OrganizationControllerTest {
    @Autowired
    private lateinit var mockMvc: MockMvc

    @MockitoBean
    private lateinit var organizationService: OrganizationService

    @TestConfiguration
    @EnableWebSecurity
    class TestSecurityConfig {
        @Bean
        fun securityFilterChain(http: HttpSecurity): SecurityFilterChain {
            http.csrf { it.disable() }
                .authorizeHttpRequests { it.anyRequest().authenticated() }
                .exceptionHandling {
                    it.authenticationEntryPoint(HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED))
                }
            return http.build()
        }
    }

    @Test
    fun `organization listing requires authentication`() {
        mockMvc.perform(get("/organizations"))
            .andExpect(status().isUnauthorized)
    }

    @Test
    fun `authenticated organization listing returns an empty array when the user has no organizations`() {
        val userId = UUID.randomUUID()
        `when`(organizationService.listForUser(userId)).thenReturn(emptyList())

        mockMvc.perform(get("/organizations").with(jwtAuthentication(userId)))
            .andExpect(status().isOk)
            .andExpect(content().json("[]"))
    }

    @Test
    fun `authenticated organization listing returns the user's organizations`() {
        val userId = UUID.randomUUID()
        `when`(organizationService.listForUser(userId)).thenReturn(listOf(organization(userId)))

        mockMvc.perform(get("/organizations").with(jwtAuthentication(userId)))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$[0].name").value("Quest Group"))
            .andExpect(jsonPath("$[0].role").value("OWNER"))
    }

    @Test
    fun `authenticated organization creation returns 201 and the created organization`() {
        val userId = UUID.randomUUID()
        val request = CreateOrganizationRequest("Quest Group", "A group")
        `when`(organizationService.createForUser(userId, request)).thenReturn(organization(userId))

        mockMvc.perform(
            post("/organizations")
                .with(jwtAuthentication(userId))
                .contentType("application/json")
                .content("""{"name":"Quest Group","description":"A group"}""")
        )
            .andExpect(status().isCreated)
            .andExpect(jsonPath("$.name").value("Quest Group"))
            .andExpect(jsonPath("$.role").value("OWNER"))
    }

    @Test
    fun `invalid organization input returns Problem Details`() {
        val userId = UUID.randomUUID()
        `when`(organizationService.createForUser(userId, CreateOrganizationRequest("   ", ""))).thenThrow(
            ResponseStatusException(HttpStatus.BAD_REQUEST, "Organization name is required.")
        )

        mockMvc.perform(
            post("/organizations")
                .with(jwtAuthentication(userId))
                .contentType("application/json")
                .content("""{"name":"   ","description":""}""")
        )
            .andExpect(status().isBadRequest)
            .andExpect(content().contentType("application/problem+json"))
            .andExpect(jsonPath("$.status").value(400))
            .andExpect(jsonPath("$.detail").value("Organization name is required."))
    }

    @Test
    fun `unexpected organization API failures return sanitized Problem Details`() {
        val userId = UUID.randomUUID()
        `when`(organizationService.listForUser(userId)).thenThrow(IllegalStateException("database secret"))

        val result = mockMvc.perform(get("/organizations").with(jwtAuthentication(userId)))
            .andExpect(status().isInternalServerError)
            .andExpect(content().contentType("application/problem+json"))
            .andExpect(jsonPath("$.status").value(500))
            .andExpect(jsonPath("$.detail").value("An unexpected error occurred."))
            .andReturn()

        assertTrue(!result.response.contentAsString.contains("database secret"))
    }

    private fun jwtAuthentication(userId: UUID): RequestPostProcessor {
        val jwt = Jwt.withTokenValue("test-token")
            .header("alg", "none")
            .subject(userId.toString())
            .build()
        return authentication(JwtAuthenticationToken(jwt, emptyList()))
    }

    private fun organization(@Suppress("UNUSED_PARAMETER") userId: UUID): OrganizationResponse = OrganizationResponse(
        id = UUID.randomUUID(),
        name = "Quest Group",
        description = "A group",
        role = "OWNER",
        createdAt = Instant.parse("2026-01-01T00:00:00Z")
    )
}
