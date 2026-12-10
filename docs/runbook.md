# The Quest Board Operations Runbook

## Overview

The Quest Board consists of:

- Expo web client hosted on Render.
- Expo Android development build.
- Spring Boot API hosted on Render.
- PostgreSQL database hosted on Neon.
- GitHub and Google OAuth providers.

## Production services

### Web client

```text
https://quest-board-web-3fd4.onrender.com
```

### API

```text
https://quest-board-api-dyln.onrender.com
```

### API health check

```text
https://quest-board-api-dyln.onrender.com/health
```

A healthy response should contain:

```json
{
  "status": "ok"
}
```

## Deploying the web client

The Render Static Site is connected to the `main` branch and deploys automatically when changes are merged.

Render settings:

```text
Service: quest-board-web
Branch: main
Build command: npm ci && npx expo export --platform web
Publish directory: dist
```

To deploy manually:

1. Open the `quest-board-web` service in Render.
2. Open the deployment page.
3. Select **Manual Deploy**.
4. Select **Deploy latest commit**.
5. Wait for the deployment to finish.
6. Open the live site URL.
7. Confirm that the sign in screen loads.

## Deploying the API

The API is deployed from the `api/` Dockerfile.

To deploy manually:

1. Open the `quest-board-api` service in Render.
2. Open the deployment page.
3. Select **Manual Deploy**.
4. Select **Deploy latest commit**.
5. Wait for the Docker build and deployment to finish.
6. Open the health endpoint.
7. Confirm that the response contains `"status": "ok"`.

## Local development

### Start the local stack

Create a root `.env` file with the required local values, then run:

```powershell
docker compose up --build
```

The local API is available at:

```text
http://localhost:8080
```

Test the local API:

```powershell
Invoke-RestMethod http://localhost:8080/health
```

### Stop the local stack

```powershell
docker compose down
```

The PostgreSQL data remains in the Docker volume for the next local run.

## Testing before deployment

Run the frontend checks from the project root:

```powershell
npm.cmd ci
npx.cmd expo lint
npx.cmd tsc --noEmit
```

Run the backend tests:

```powershell
Set-Location api
.\gradlew.bat test --no-daemon
Set-Location ..
```

Build the API Docker image locally:

```powershell
docker build --tag quest-board-api:local .\api
```

A pull request should not be merged until the required CI checks pass.

## Rollback procedure

### Web client rollback

1. Open the `quest-board-web` service in Render.
2. Open the deployment history.
3. Find the last deployment that was known to work.
4. Open its options menu.
5. Select the rollback or redeploy option.
6. Confirm the rollback.
7. Open the hosted web client.
8. Confirm that the application loads.
9. Test the sign in screen and one primary application route.

### API rollback

1. Open the `quest-board-api` service in Render.
2. Open the deployment history.
3. Find the last known good deployment or release.
4. Select the rollback or redeploy option.
5. Confirm the rollback.
6. Open the API health endpoint.
7. Confirm that the response contains `"status": "ok"`.
8. Test one protected API request.
9. Record the rollback in the deployment notes or team channel.

After the incident is understood, create a fix on a branch and merge it through the normal pull-request process.

## Environment variables and secret rotation

Never commit `.env` files, OAuth client secrets, database passwords, or JWT signing secrets.

Public web variables include:

```text
EXPO_PUBLIC_WEB_API_URL
EXPO_PUBLIC_GITHUB_CLIENT_ID
EXPO_PUBLIC_GOOGLE_WEB_CLIENT_ID
```

API only variables include:

```text
GITHUB_CLIENT_ID
GITHUB_CLIENT_SECRET
GOOGLE_CLIENT_ID
GOOGLE_CLIENT_SECRET
GOOGLE_ANDROID_CLIENT_ID
JWT_SECRET_BASE64
SPRING_DATASOURCE_URL
SPRING_DATASOURCE_USERNAME
SPRING_DATASOURCE_PASSWORD
```

### Rotate an API secret

1. Generate a replacement secret in the provider's dashboard.
2. Open the corresponding Render API service.
3. Open **Environment**.
4. Replace the old value with the new value.
5. Save the environment changes.
6. Redeploy the API.
7. Check the API health endpoint.
8. Test the affected sign in or database operation.
9. Revoke the old provider secret after confirming the new secret works.
10. Record the rotation date without recording the secret value.

If the JWT signing secret is rotated, all existing application tokens may become invalid. Users may need to sign in again.

## Viewing logs

### Render API logs

1. Open the `quest-board-api` service in Render.
2. Open the **Logs** page.
3. Search for the approximate deployment time or request time.
4. Review errors around the failed request.
5. Record the timestamp, endpoint, status code, and request ID if available.
6. Do not copy secrets or tokens into issues or team messages.

### Render web logs

1. Open the `quest-board-web` service in Render.
2. Open the deployment page.
3. Review the build output.
4. Look for dependency installation, Expo export, or publish directory errors.

## Database failure procedure

If the API cannot connect to Neon/PostgreSQL:

1. Check the API health endpoint.
2. Open the Render API logs.
3. Confirm whether the failure is a connection, authentication, migration, or timeout error.
4. Check the Neon project status.
5. Confirm that the database has not been suspended or exceeded its limits.
6. Verify the API datasource environment variables in Render.
7. Do not print database credentials in logs or messages.
8. If the database provider is temporarily unavailable, report the incident to the team.
9. After the database becomes available, redeploy or restart the API if necessary.
10. Confirm the health endpoint and a protected API request.

## OAuth failure procedure

If GitHub or Google sign in fails:

1. Confirm that the API is healthy.
2. Check the API logs for the provider specific error.
3. Confirm that the provider client ID is correct.
4. Confirm that the provider client secret exists only in the API environment.
5. Confirm that the web redirect URI is configured in the provider dashboard:

```text
https://quest-board-web-3fd4.onrender.com/auth/callback
```

6. Confirm that the Android redirect URI is configured for the development build:

```text
project3://auth/callback
```

7. Redeploy the affected service after changing environment variables.
8. Test sign-in again from the affected platform.

## Incident notes

For every production incident, record:

- Date and time.
- Affected service.
- User-visible symptom.
- API endpoint or deployment involved.
- Relevant request ID or deployment ID.
- Cause, if known.
- Action taken.
- Whether a rollback was required.
- Follow-up issue or prevention plan.

Do not record passwords, OAuth secrets, JWT signing secrets, database passwords, or access tokens.