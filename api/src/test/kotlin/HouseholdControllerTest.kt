package com.example

import com.example.controller.HouseholdController
import com.example.organization.dto.OrganizationResponse
import com.example.organization.service.OrganizationService
import org.junit.jupiter.api.Test
import org.mockito.Mockito
import org.mockito.Mockito.`when`
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest
import org.springframework.context.annotation.Import
import org.springframework.test.context.bean.override.mockito.MockitoBean
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.content
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status
import java.time.Instant
import java.util.UUID

/** Tests the household list alias against the shared organization group service. */
@WebMvcTest(HouseholdController::class)
@AutoConfigureMockMvc
@Import(LeaderboardServiceTest.TestSecurityConfig::class)
class HouseholdControllerTest {
    @Autowired
    private lateinit var mockMvc: MockMvc

    @MockitoBean
    private lateinit var organizationService: OrganizationService

    @Test
    fun householdListRequiresAuthentication() {
        mockMvc.perform(get("/households/my-households"))
            .andExpect(status().isUnauthorized)
    }

    @Test
    fun householdListReturnsGroupsFromOrganizationService() {
        val userId = UUID.randomUUID()
        Mockito.`when`(organizationService.listForUser(userId)).thenReturn(
            listOf(
                OrganizationResponse(
                    id = UUID.randomUUID(),
                    name = "Quest Group",
                    description = "A group",
                    role = "OWNER",
                    createdAt = Instant.parse("2026-01-01T00:00:00Z")
                )
            )
        )

        mockMvc.perform(get("/households/my-households").with(jwt().jwt { it.subject(userId.toString()) }))
            .andExpect(status().isOk)
            .andExpect(content().contentType("application/json"))
            .andExpect(jsonPath("$[0].name").value("Quest Group"))
            .andExpect(jsonPath("$[0].role").value("OWNER"))
    }
}