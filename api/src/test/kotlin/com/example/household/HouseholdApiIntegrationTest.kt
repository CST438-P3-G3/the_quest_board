package com.example.household

import com.example.auth.JwtTokenService
import com.example.auth.repository.AppUserRepository
import com.example.model.AppUser
import io.restassured.RestAssured
import io.restassured.RestAssured.given
import io.restassured.http.ContentType
import org.hamcrest.Matchers.equalTo
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.web.server.LocalServerPort
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.context.DynamicPropertyRegistry
import org.springframework.test.context.DynamicPropertySource
import org.testcontainers.containers.PostgreSQLContainer
import org.testcontainers.junit.jupiter.Container
import org.testcontainers.junit.jupiter.Testcontainers
import java.util.UUID

/**
 * Runs API integration tests against a real PostgreSQL database.
 *
 * Testcontainers starts PostgreSQL for the test class.
 * Spring Boot starts the API on a random port.
 * REST Assured sends requests through the real HTTP layer.
 *
 * These tests verify authentication, validation, household creation,
 * task creation, and protection against cross user access.
 */
@Testcontainers
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("e2e")
class HouseholdApiIntegrationTest {

    @LocalServerPort
    private var port: Int = 0

    @Autowired
    private lateinit var userRepository: AppUserRepository

    @Autowired
    private lateinit var jwtTokenService: JwtTokenService

    /**
     * Gives REST Assured the port used by the Spring Boot test server.
     */
    @BeforeEach
    fun configureRestAssured() {
        RestAssured.baseURI = "http://127.0.0.1"
        RestAssured.port = port
    }

    /**
     * Verifies that protected routes reject requests without a token.
     */
    @Test
    fun `protected route rejects unauthenticated requests`() {
        given()
            .get("/households")
            .then()
            .statusCode(401)
    }

    /**
     * Verifies that an authenticated owner can create a household and task.
     */
    @Test
    fun `owner can create household and task`() {
        val owner = createUser("owner")
        val token = tokenFor(owner.email)

        val householdResponse =
            given()
                .contentType(ContentType.JSON)
                .auth()
                .oauth2(token)
                .body(
                    """
                    {
                      "name": "Integration Household",
                      "description": "Created by an integration test"
                    }
                    """.trimIndent()
                )
                .post("/households")
                .then()
                .statusCode(201)
                .body("name", equalTo("Integration Household"))
                .extract()
                .response()

        val householdId = householdResponse.jsonPath().getString("id")

        given()
            .contentType(ContentType.JSON)
            .auth()
            .oauth2(token)
            .body("""{"title":"Integration Task"}""")
            .post("/households/$householdId/tasks")
            .then()
            .statusCode(200)
            .body("title", equalTo("Integration Task"))

        given()
            .auth()
            .oauth2(token)
            .get("/households")
            .then()
            .statusCode(200)
            .body("size()", equalTo(1))
    }

    /**
     * Verifies that invalid household input returns a bad request response.
     */
    @Test
    fun `blank household name returns bad request`() {
        val owner = createUser("blank-name")
        val token = tokenFor(owner.email)

        given()
            .contentType(ContentType.JSON)
            .auth()
            .oauth2(token)
            .body(
                """
                {
                  "name": "   ",
                  "description": "Invalid household"
                }
                """.trimIndent()
            )
            .post("/households")
            .then()
            .statusCode(400)
    }

    /**
     * Verifies that a different user cannot delete another users household.
     */
    @Test
    fun `different user cannot delete another users household`() {
        val owner = createUser("household-owner")
        val otherUser = createUser("different-user")

        val ownerToken = tokenFor(owner.email)
        val otherUserToken = tokenFor(otherUser.email)

        val householdResponse =
            given()
                .contentType(ContentType.JSON)
                .auth()
                .oauth2(ownerToken)
                .body(
                    """
                    {
                      "name": "Protected Household",
                      "description": "Ownership test"
                    }
                    """.trimIndent()
                )
                .post("/households")
                .then()
                .statusCode(201)
                .extract()
                .response()

        val householdId = householdResponse.jsonPath().getString("id")

        given()
            .auth()
            .oauth2(otherUserToken)
            .delete("/households/$householdId")
            .then()
            .statusCode(404)
    }

    // Creates a unique user for one integration test.
    private fun createUser(label: String): AppUser {
        return userRepository.saveAndFlush(
            AppUser(
                email = "$label-${UUID.randomUUID()}@example.com",
                emailVerified = true,
                displayName = "Integration $label"
            )
        )
    }

    // Creates a signed token for a saved test user.
    private fun tokenFor(email: String): String {
        return jwtTokenService.issueFor(
            userRepository.findByEmailIgnoreCase(email)
                ?: error("Test user was not saved")
        ).accessToken
    }

    companion object {

        /**
         * Provides the PostgreSQL database used by the integration tests.
         */
        @Container
        @JvmStatic
        private val postgres = PostgreSQLContainer<Nothing>("postgres:17").apply {
            withDatabaseName("quest_board_test")
            withUsername("postgres")
            withPassword("postgres")
        }

        /**
         * Connects Spring Boot to the temporary PostgreSQL database.
         */
        @JvmStatic
        @DynamicPropertySource
        fun databaseProperties(registry: DynamicPropertyRegistry) {
            registry.add("spring.datasource.url", postgres::getJdbcUrl)
            registry.add("spring.datasource.username", postgres::getUsername)
            registry.add("spring.datasource.password", postgres::getPassword)
        }
    }
}