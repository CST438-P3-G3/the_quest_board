# The Quest Board Architecture

## Overview

The Quest Board is a web and mobile household task application. Family members sign in with GitHub or Google, view their household information, manage household tasks, complete available tasks, and view leaderboard scores.

The system uses one Expo/React Native client for both web and Android. Both clients communicate with the same Spring Boot REST API. The API authenticates users, enforces authorization, manages application data, and communicates with PostgreSQL.

## C4 Level 1: System Context

```mermaid
flowchart TD
    FamilyMember["Family member"]

    QuestBoard["The Quest Board"]

    GitHub["GitHub OAuth"]
    Google["Google OAuth"]
    Database["PostgreSQL database"]

    FamilyMember -->|"Uses web or Android client"| QuestBoard
    QuestBoard -->|"OAuth authorization"| GitHub
    QuestBoard -->|"OAuth authorization"| Google
    QuestBoard -->|"Stores users, households, tasks, and completions"| Database
```

### External systems and users

- **Family member:** Uses the application to sign in, manage their account, view household tasks, complete tasks, and view leaderboard results.
- **GitHub OAuth:** Provides GitHub identity information during sign in.
- **Google OAuth:** Provides Google identity information during sign in.
- **PostgreSQL:** Stores application data, including users, OAuth identities, households, household memberships, tasks, and task completions.

## C4 Level 2: Container Diagram

```mermaid
flowchart TD
    User["Family member"]

    WebClient["Expo web client<br/>React Native Web"]
    AndroidClient["Expo Android client<br/>React Native"]

    API["Spring Boot REST API<br/>OAuth2 Resource Server"]
    Database["PostgreSQL<br/>Neon in production"]
    GitHub["GitHub OAuth"]
    Google["Google OAuth"]

    User --> WebClient
    User --> AndroidClient

    WebClient -->|"HTTPS REST requests with JWT"| API
    AndroidClient -->|"HTTPS REST requests with JWT"| API

    WebClient -->|"Authorization Code + PKCE"| GitHub
    WebClient -->|"Authorization Code + PKCE"| Google
    AndroidClient -->|"Authorization Code + PKCE"| GitHub
    AndroidClient -->|"Authorization Code + PKCE"| Google

    API -->|"Exchanges authorization codes and verifies identities"| GitHub
    API -->|"Exchanges authorization codes and verifies identities"| Google
    API -->|"Reads and writes application data"| Database
```

### Containers

#### Expo web client

The web client is the browser version of the Expo application. It provides the same product features as the Android client and calls the Spring Boot API over HTTPS.

Responsibilities include:

- Displaying screens and navigation.
- Starting GitHub and Google sign in.
- Sending authorization code results to the API.
- Storing the signed in session for the web platform.
- Displaying profile, household, task, and leaderboard information.
- Showing loading, success, and error states.

#### Expo Android client

The Android client is built from the same React Native and Expo codebase. It uses the native OAuth redirect scheme and communicates with the same API as the web client.

Responsibilities include:

- Displaying the mobile application screens.
- Starting GitHub and Google sign in.
- Returning from OAuth using the Android deep link scheme.
- Storing the signed in session using Expo SecureStore.
- Calling the same REST API contract as the web client.
- Displaying the same product features as the web client.

#### Spring Boot REST API

The API is a Kotlin Spring Boot application. It acts as an OAuth2 Resource Server and validates the application's JWT on protected requests.

Responsibilities include:

- Receiving GitHub and Google authorization code exchanges.
- Rejecting unverified OAuth email addresses.
- Creating and retrieving application user accounts.
- Issuing short lived application JWTs.
- Validating JWTs on protected requests.
- Enforcing household and resource ownership rules.
- Managing profiles, households, tasks, task completions, and leaderboard data.
- Returning RFC 9457 Problem Details for API errors.

#### PostgreSQL database

PostgreSQL stores the durable application state.

Expected data includes:

- Application users.
- Linked OAuth identities.
- Households.
- Household memberships.
- Tasks.
- Task completions.
- Points awarded for completed tasks.

Production data is hosted on Neon. Local development uses PostgreSQL through Docker Compose.

## Authentication flow

```mermaid
sequenceDiagram
    participant User as Family member
    participant Client as Expo client
    participant Provider as GitHub or Google
    participant API as Spring Boot API
    participant DB as PostgreSQL

    User->>Client: Selects GitHub or Google sign in
    Client->>Provider: Authorization Code + PKCE
    Provider-->>Client: Authorization code
    Client->>API: Sends authorization code and PKCE values
    API->>Provider: Exchanges code using server-side secret
    Provider-->>API: Verified identity
    API->>DB: Finds or creates application account
    API-->>Client: Short lived application JWT
    Client->>API: Sends JWT on protected requests
    API->>DB: Reads or updates authorized data
    API-->>Client: Returns application response
```

Client IDs are public and may be included in the Expo application. OAuth client secrets and the JWT signing secret remain in the API environment and are never included in the client.

## Deployment containers

Local development uses Docker Compose:

```text
docker compose up
```

The local stack contains:

- PostgreSQL container.
- Spring Boot API container.

Production uses:

- Render for the Spring Boot API.
- Neon for PostgreSQL.
- Expo web output deployed as the hosted web client.
- A local Android development build for Android testing.

## Main security boundaries

- OAuth provider secrets remain on the API server.
- The client receives only the application's JWT.
- Protected API endpoints require a valid bearer token.
- The API determines the signed in user from the JWT rather than trusting a client provided user ID.
- Household and resource access is checked by the API.
- PostgreSQL credentials are provided through environment variables.
- `.env` files are not committed to the repository.