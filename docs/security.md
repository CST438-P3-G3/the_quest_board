# Security Threat Model

This document records the security protections currently present in The Quest Board.

## 1. Cross user access and IDOR

**Threat:** A signed in user could access another user's data by changing an ID in a request.

**Current protections:**

* Protected API routes require authentication.
* The current user ID comes from the validated JWT.
* Organization data is queried for the authenticated user.
* Leaderboard access checks household membership or the `ADMIN` role.
* Organization membership uses database constraints.

**Evidence:**

* [`SecurityConfig.kt`](https://github.com/CST438-P3-G3/the_quest_board/blob/main/api/src/main/kotlin/com/example/SecurityConfig.kt)
* [`OrganizationController.kt`](https://github.com/CST438-P3-G3/the_quest_board/blob/main/api/src/main/kotlin/com/example/OrganizationController.kt)
* [`OrganizationRepository.kt`](https://github.com/CST438-P3-G3/the_quest_board/blob/main/api/src/main/kotlin/com/example/organization/repository/OrganizationRepository.kt)
* [`LeaderboardService.kt`](https://github.com/CST438-P3-G3/the_quest_board/blob/main/api/src/main/kotlin/com/example/service/LeaderboardService.kt)
* [`OrganizationControllerTest.kt`](https://github.com/CST438-P3-G3/the_quest_board/blob/main/api/src/test/kotlin/com/example/organization/OrganizationControllerTest.kt)
* [`LeaderboardServiceTest.kt`](https://github.com/CST438-P3-G3/the_quest_board/blob/main/api/src/test/kotlin/LeaderboardServiceTest.kt)

**Remaining limitation:** Complete ownership tests for every resource are not yet evidenced.

## 2. Token theft or replay

**Threat:** A stolen token could be reused to access protected API routes.

**Current protections:**

* The API uses bearer JWT authentication.
* JWTs are signed with a server side secret.
* Spring Security validates JWT signatures and time claims.
* Native tokens are stored with Expo SecureStore.
* Provider secrets and JWT secrets are loaded from environment variables.

**Evidence:**

* [`JwtTokenService.kt`](https://github.com/CST438-P3-G3/the_quest_board/blob/main/api/src/main/kotlin/com/example/auth/JwtTokenService.kt)
* [`JwtConfiguration.kt`](https://github.com/CST438-P3-G3/the_quest_board/blob/main/api/src/main/kotlin/com/example/auth/JwtConfiguration.kt)
* [`SecurityConfig.kt`](https://github.com/CST438-P3-G3/the_quest_board/blob/main/api/src/main/kotlin/com/example/SecurityConfig.kt)
* [`auth context`](https://github.com/CST438-P3-G3/the_quest_board/blob/main/src/context/auth-context.tsx)
* [`api.ts`](https://github.com/CST438-P3-G3/the_quest_board/blob/main/src/api.ts)

**Remaining limitation:** Expired, malformed, and replayed token tests are not yet evidenced.

## 3. Secret leakage

**Threat:** OAuth secrets, database credentials, or JWT signing secrets could be committed or included in the client.

**Current protections:**

* Server secrets are loaded through environment variables.
* `.env.example` contains placeholders instead of real credentials.
* Compose passes secrets into the API container through environment variables.
* Gitleaks scans pull requests for leaked secrets.
* GitHub Actions uses the encrypted `GITLEAKS_LICENSE` secret.
* The runbook documents secret handling and rotation.

**Evidence:**

* [`.env.example`](https://github.com/CST438-P3-G3/the_quest_board/blob/main/.env.example)
* [`compose.yml`](https://github.com/CST438-P3-G3/the_quest_board/blob/main/compose.yml)
* [`gitleaks workflow`](https://github.com/CST438-P3-G3/the_quest_board/blob/main/.github/workflows/gitleaks.yml)
* [`docs/runbook.md`](https://github.com/CST438-P3-G3/the_quest_board/blob/main/docs/runbook.md)

## 4. Vulnerable dependencies

**Threat:** A vulnerable npm, Expo, Gradle, Spring Boot, or Kotlin dependency could expose the application.

**Current protections:**

* Dependabot checks npm dependencies in the project root.
* Dependabot checks Gradle dependencies in the `api` directory.
* Dependabot is limited to five open pull requests.
* CI installs dependencies, runs frontend checks, runs backend tests, and builds the API image.

**Evidence:**

* [`dependabot.yml`](https://github.com/CST438-P3-G3/the_quest_board/blob/main/.github/dependabot.yml)
* [`ci.yml`](https://github.com/CST438-P3-G3/the_quest_board/blob/main/.github/workflows/ci.yml)
* [`package.json`](https://github.com/CST438-P3-G3/the_quest_board/blob/main/package.json)
* [`build.gradle.kts`](https://github.com/CST438-P3-G3/the_quest_board/blob/main/api/build.gradle.kts)
* Reviewed and merged Dependabot update: [PR 55](https://github.com/CST438-P3-G3/the_quest_board/pull/55)

The reviewed update changed `expo-auth-session` from `58.0.17` to `58.0.20`. The pull request
passed its checks before it was merged.

## 5. Destructive account actions

**Threat:** An unauthorized user could delete an account or remove data.

**Current protections:**

* Account deletion requires an authenticated JWT.
* The client asks for confirmation before deletion.
* Linked OAuth identities are deleted before the application user.
* Database cascading is configured for OAuth identity records.
* The API stores a system role and checks the `ADMIN` role for leaderboard access.

**Evidence:**

* [`UserAccountController.kt`](https://github.com/CST438-P3-G3/the_quest_board/blob/main/api/src/main/kotlin/com/example/auth/UserAccountController.kt)
* [`UserAccountService.kt`](https://github.com/CST438-P3-G3/the_quest_board/blob/main/api/src/main/kotlin/com/example/auth/UserAccountService.kt)
* [`profile.tsx`](https://github.com/CST438-P3-G3/the_quest_board/blob/main/src/app/(tabs)/profile.tsx)
* [`V1 create auth tables`](https://github.com/CST438-P3-G3/the_quest_board/blob/main/api/src/main/resources/db/migration/V1__create_auth_tables.sql)
* [`UserAccountControllerTest.kt`](https://github.com/CST438-P3-G3/the_quest_board/blob/main/api/src/test/kotlin/com/example/auth/UserAccountControllerTest.kt)
* [`UserAccountServiceTest.kt`](https://github.com/CST438-P3-G3/the_quest_board/blob/main/api/src/test/kotlin/com/example/auth/UserAccountServiceTest.kt)
* [PR 35](https://github.com/CST438-P3-G3/the_quest_board/pull/35)

**Remaining limitations:**

* Complete cleanup of organizations, memberships, tasks, and completions during account deletion is not yet evidenced.
* Request ID logging is not yet evidenced.
* Complete admin authorization tests are not yet evidenced.

## Security checklist

* [x] Gitleaks runs on pull requests.
* [x] Dependabot is configured for npm and Gradle.
* [x] At least one Dependabot pull request has been reviewed and merged.
* [ ] Ownership tests exist for every owned resource.
* [ ] Expired and invalid JWT tests exist.
* [ ] GitHub secret scanning push protection is enabled.
* [ ] Admin authorization is fully tested.
* [ ] Request ID logging is implemented.
* [ ] The dry run demonstrates the required security scenarios.
