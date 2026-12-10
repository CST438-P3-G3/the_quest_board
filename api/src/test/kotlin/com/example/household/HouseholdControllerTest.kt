package com.example.household

import com.example.HouseholdApiController
import com.example.household.dto.AvailableHouseholdResponse
import com.example.household.dto.CreateHouseholdRequest
import com.example.household.dto.HouseholdResponse
import com.example.household.service.HouseholdService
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

/** HTTP contract tests for authenticated household listing, discovery, joining, and creation. */
@WebMvcTest(HouseholdApiController::class)
@AutoConfigureMockMvc
@Import(HouseholdProblemHandler::class, HouseholdControllerTest.TestSecurityConfig::class)
class HouseholdControllerTest {
    @Autowired
    private lateinit var mockMvc: MockMvc

    @MockitoBean
    private lateinit var householdService: HouseholdService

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
    fun `household listing requires authentication`() {
        mockMvc.perform(get("/households"))
            .andExpect(status().isUnauthorized)
    }

    @Test
    fun `authenticated household listing returns an empty array when the user has no households`() {
        val userId = UUID.randomUUID()
        `when`(householdService.listForUser(userId)).thenReturn(emptyList())

        mockMvc.perform(get("/households").with(jwtAuthentication(userId)))
            .andExpect(status().isOk)
            .andExpect(content().json("[]"))
    }

    @Test
    fun `authenticated household listing returns the user's households`() {
        val userId = UUID.randomUUID()
        `when`(householdService.listForUser(userId)).thenReturn(listOf(household(userId)))

        mockMvc.perform(get("/households").with(jwtAuthentication(userId)))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$[0].name").value("Quest Group"))
            .andExpect(jsonPath("$[0].role").value("OWNER"))
    }

    @Test
    fun `available household listing requires authentication`() {
        mockMvc.perform(get("/households/available"))
            .andExpect(status().isUnauthorized)
    }

    @Test
    fun `authenticated available household listing returns join options`() {
        val userId = UUID.randomUUID()
        val households = listOf(
            AvailableHouseholdResponse(
                id = UUID.randomUUID(),
                name = "Quest Group",
                description = "A group",
                memberCount = 3,
                createdAt = Instant.parse("2026-01-01T00:00:00Z")
            )
        )
        `when`(householdService.listAvailableToJoin(userId)).thenReturn(households)

        mockMvc.perform(get("/households/available").with(jwtAuthentication(userId)))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$[0].name").value("Quest Group"))
            .andExpect(jsonPath("$[0].description").value("A group"))
            .andExpect(jsonPath("$[0].memberCount").value(3))
    }

    @Test
    fun `authenticated user can join an existing household`() {
        val userId = UUID.randomUUID()
        val household = household(userId).copy(role = "MEMBER")
        `when`(householdService.joinForUser(userId, household.id)).thenReturn(household)

        mockMvc.perform(
            post("/households/${household.id}/membership/me")
                .with(jwtAuthentication(userId))
        )
            .andExpect(status().isCreated)
            .andExpect(jsonPath("$.id").value(household.id.toString()))
            .andExpect(jsonPath("$.role").value("MEMBER"))
    }

    @Test
    fun `joining a household requires authentication`() {
        mockMvc.perform(post("/households/${UUID.randomUUID()}/membership/me"))
            .andExpect(status().isUnauthorized)
    }

    @Test
    fun `joining a household returns Problem Details when the user already belongs to one`() {
        val userId = UUID.randomUUID()
        val householdId = UUID.randomUUID()
        `when`(householdService.joinForUser(userId, householdId)).thenThrow(
            ResponseStatusException(HttpStatus.CONFLICT, "You already belong to a household.")
        )

        mockMvc.perform(
            post("/households/$householdId/membership/me")
                .with(jwtAuthentication(userId))
        )
            .andExpect(status().isConflict)
            .andExpect(content().contentType("application/problem+json"))
            .andExpect(jsonPath("$.status").value(409))
            .andExpect(jsonPath("$.detail").value("You already belong to a household."))
    }

    @Test
    fun `authenticated household creation returns 201 and the created household`() {
        val userId = UUID.randomUUID()
        val request = CreateHouseholdRequest("Quest Group", "A group")
        `when`(householdService.createForUser(userId, request)).thenReturn(household(userId))

        mockMvc.perform(
            post("/households")
                .with(jwtAuthentication(userId))
                .contentType("application/json")
                .content("""{"name":"Quest Group","description":"A group"}""")
        )
            .andExpect(status().isCreated)
            .andExpect(jsonPath("$.name").value("Quest Group"))
            .andExpect(jsonPath("$.role").value("OWNER"))
    }

    @Test
    fun `invalid household input returns Problem Details`() {
        val userId = UUID.randomUUID()
        `when`(householdService.createForUser(userId, CreateHouseholdRequest("   ", ""))).thenThrow(
            ResponseStatusException(HttpStatus.BAD_REQUEST, "Household name is required.")
        )

        mockMvc.perform(
            post("/households")
                .with(jwtAuthentication(userId))
                .contentType("application/json")
                .content("""{"name":"   ","description":""}""")
        )
            .andExpect(status().isBadRequest)
            .andExpect(content().contentType("application/problem+json"))
            .andExpect(jsonPath("$.status").value(400))
            .andExpect(jsonPath("$.detail").value("Household name is required."))
    }

    @Test
    fun `unexpected household API failures return sanitized Problem Details`() {
        val userId = UUID.randomUUID()
        `when`(householdService.listForUser(userId)).thenThrow(IllegalStateException("database secret"))

        val result = mockMvc.perform(get("/households").with(jwtAuthentication(userId)))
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

    private fun household(@Suppress("UNUSED_PARAMETER") userId: UUID): HouseholdResponse = HouseholdResponse(
        id = UUID.randomUUID(),
        name = "Quest Group",
        description = "A group",
        role = "OWNER",
        createdAt = Instant.parse("2026-01-01T00:00:00Z")
    )
}
