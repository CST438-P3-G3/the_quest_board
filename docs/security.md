# Security Threat Model

This document records the security protections currently present in The Quest Board repository. Items marked “Not currently evidenced” are not claimed as complete.

## 1. Cross user access and IDOR

**Threat:** A signed in user could access another user's data by changing an ID in a request.

**Current protections:**

- Protected API routes require authentication.
- The current user ID is taken from the validated JWT.
- Organization data is queried for the authenticated user.
- Leaderboard access checks household membership or the `ADMIN` role.
- Organization membership is stored with database constraints.

**Evidence:**

- [`SecurityConfig.kt`](https://github.com/CST438-P3-G3/the_quest_board/blob/main/api/src/main/kotlin/com/example/SecurityConfig.kt)
- [`OrganizationController.kt`](https://github.com/CST438-P3-G3/the_quest_board/blob/main/api/src/main/kotlin/com/example/OrganizationController.kt)
- [`OrganizationRepository.kt`](https://github.com/CST438-P3-G3/the_quest_board/blob/main/api/src/main/kotlin/com/example/organization/repository/OrganizationRepository.kt)
- [`LeaderboardService.kt`](https://github.com/CST438-P3-G3/the_quest_board/blob/main/api/src/main/kotlin/com/example/service/LeaderboardService.kt)
- [`OrganizationControllerTest.kt`](https://github.com/CST438-P3-G3/the_quest_board/blob/main/api/src/test/kotlin/com/example/organization/OrganizationControllerTest.kt)
- [`LeaderboardServiceTest.kt`](https://github.com/CST438-P3-G3/the_quest_board/blob/main/api/src/test/kotlin/LeaderboardServiceTest.kt)

**Current limitation:** Complete ownership/IDOR coverage for every resource is not currently evidenced.

## 2. Token theft or replay

**Threat:** A stolen token could be reused to access protected API routes.

**Current protections:**

- The API uses bearer JWT authentication.
- JWTs are signed with a server side secret.
- JWT signature and time claims are validated by Spring Security.
- Native access tokens are stored with Expo SecureStore.
- Provider secrets and JWT secrets are read from environment variables.

**Evidence:**

- [`JwtTokenService.kt`](https://github.com/CST438-P3-G3/the_quest_board/blob/main/api/src/main/kotlin/com/example/auth/JwtTokenService.kt)
- [`JwtConfiguration.kt`](https://github.com/CST438-P3-G3/the_quest_board/blob/main/api/src/main/kotlin/com/example/auth/JwtConfiguration.kt)
- [`SecurityConfig.kt`](https://github.com/CST438-P3-G3/the_quest_board/blob/main/api/src/main/kotlin/com/example/SecurityConfig.kt)
- [`auth-context.tsx`](https://github.com/CST438-P3-G3/the_quest_board/blob/main/src/context/auth-context.tsx)
- [`api.ts`](https://github.com/CST438-P3-G3/the_quest_board/blob/main/src/api.ts)

**Current limitation:** Tests for expired, malformed, and replayed tokens are not currently evidenced.

## 3. Secret leakage

**Threat:** OAuth secrets, database credentials, or JWT signing secrets could be committed or included in the client.

**Current protections:**

- Server secrets are read from environment variables.
- `.env.example` contains placeholder values instead of real credentials.
- Compose passes secrets into the API container through environment variables.
- The runbook instructs developers not to commit secrets or record them in logs.
- Public Expo variables are separated from server only credentials.

**Evidence:**

- [`.env.example`](https://github.com/CST438-P3-G3/the_quest_board/blob/main/.env.example)
- [`compose.yml`](https://github.com/CST438-P3-G3/the_quest_board/blob/main/compose.yml)
- [`JwtConfiguration.kt`](https://github.com/CST438-P3-G3/the_quest_board/blob/main/api/src/main/kotlin/com/example/auth/JwtConfiguration.kt)
- [`docs/runbook.md`](https://github.com/CST438-P3-G3/the_quest_board/blob/main/docs/runbook.md)
- [`PR #28 – OAuth and deployment setup`](https://github.com/CST438-P3-G3/the_quest_board/pull/28)

**Current limitation:** No gitleaks workflow or automated secret scanning configuration was found in the repository.

## 4. Vulnerable dependencies

**Threat:** A vulnerable npm, Expo, Gradle, Spring Boot, or Kotlin dependency could expose the application.

**Current protections:**

- JavaScript dependencies are declared in `package.json`.
- Backend dependencies are declared in `api/build.gradle.kts`.
- Pull request CI installs the JavaScript dependencies, runs frontend checks, runs backend tests, and builds the Docker image.

**Evidence:**

- [`package.json`](https://github.com/CST438-P3-G3/the_quest_board/blob/main/package.json)
- [`api/build.gradle.kts`](https://github.com/CST438-P3-G3/the_quest_board/blob/main/api/build.gradle.kts)
- [`.github/workflows/ci.yml`](https://github.com/CST438-P3-G3/the_quest_board/blob/main/.github/workflows/ci.yml)
- [PR #45 – CI checks](https://github.com/CST438-P3-G3/the_quest_board/pull/45)

**Current limitation:** No Dependabot configuration or merged Dependabot pull request was found. The CI workflow does not currently show a dedicated dependency vulnerability audit.

## 5. Destructive account actions

**Threat:** An unauthorized user could delete an account or remove data.

**Current protections:**

- Account deletion requires an authenticated JWT.
- The client asks for confirmation before deleting an account.
- Linked OAuth identities are deleted before the application user.
- The API returns no account data after deletion.
- Database cascading is configured for OAuth identity records.

**Evidence:**

- [`UserAccountController.kt`](https://github.com/CST438-P3-G3/the_quest_board/blob/main/api/src/main/kotlin/com/example/auth/UserAccountController.kt)
- [`UserAccountService.kt`](https://github.com/CST438-P3-G3/the_quest_board/blob/main/api/src/main/kotlin/com/example/auth/UserAccountService.kt)
- [`profile.tsx`](https://github.com/CST438-P3-G3/the_quest_board/blob/main/src/app/(tabs)/profile.tsx)
- [`V1__create_auth_tables.sql`](https://github.com/CST438-P3-G3/the_quest_board/blob/main/api/src/main/resources/db/migration/V1__create_auth_tables.sql)
- [`UserAccountControllerTest.kt`](https://github.com/CST438-P3-G3/the_quest_board/blob/main/api/src/test/kotlin/com/example/auth/UserAccountControllerTest.kt)
- [`UserAccountServiceTest.kt`](https://github.com/CST438-P3-G3/the_quest_board/blob/main/api/src/test/kotlin/com/example/auth/UserAccountServiceTest.kt)
- [PR #35 – Profile editing and account deletion](https://github.com/CST438-P3-G3/the_quest_board/pull/35)

**Current limitations:**

- No general admin management endpoint was found.
- Complete cleanup of organizations, memberships, tasks, and completions during account deletion is not currently evidenced.
- Request ID logging was not found.
- Admin authorization tests beyond the leaderboard service test were not found.