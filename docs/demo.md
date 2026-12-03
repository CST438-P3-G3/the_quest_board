# The Quest Board Demo Script

## Demo goal

Demonstrate the complete vertical slice for The Quest Board:

1. Create or sign in to an account.
2. Join or select a household.
3. View an available household task.
4. Complete the task.
5. Confirm that the correct points were awarded.
6. View the updated household leaderboard.

The demo should be run against the production API and hosted web client. The same flow should also be shown on Android.

## Before the demo

Confirm that:

- The production API is running.
- The production database is reachable.
- The hosted web client is available.
- The Android development build is installed.
- GitHub and Google sign in are configured.
- The demo account or fresh account can sign in.
- At least one household exists.
- At least one task is available.
- The previous release tag is available for rollback if required by the scenario card.

Production API:

```text
https://quest-board-api-dyln.onrender.com
```

Hosted web client:

```text
https://quest-board-web-3fd4.onrender.com
```

## Web demonstration

### 1. Sign in

1. Open the hosted web client.
2. Select GitHub or Google sign in.
3. Complete the provider sign in flow.
4. Confirm that the application returns to The Quest Board.
5. Confirm that the signed in user can access the application.

### 2. Select a household

1. Open the household or leaderboard section.
2. Confirm that the user's household appears.
3. Select the household.
4. Confirm that the household leaderboard loads.

### 3. View an available task

1. Open the task screen.
2. Confirm that the available task is displayed.
3. Confirm that the task shows its name, description, and point value.
4. Confirm any available due date, location, or assignee information.

### 4. Complete the task

1. Select an unassigned task or a task assigned to the signed-in user.
2. Mark the task as complete.
3. Confirm that the task displays its completed state.
4. Confirm that the completion request succeeds.
5. Attempt to complete the same task again.
6. Confirm that the points are not awarded twice.

### 5. Verify the leaderboard

1. Open the household leaderboard.
2. Confirm that the signed in user appears.
3. Confirm that the user's score includes the task's point value.
4. Confirm that leaderboard members are sorted by total points.
5. Refresh the leaderboard.
6. Confirm that the score remains correct.

## Android demonstration

Repeat the same vertical slice in the Android development build:

1. Open the Android application.
2. Sign in with GitHub or Google.
3. Confirm that the OAuth callback returns to the application.
4. Select the household.
5. View the available task.
6. Complete the task.
7. Open the leaderboard.
8. Confirm that the updated score is visible.

The Android client and web client must use the same API and produce the same product result.

## Error state demonstration

Demonstrate at least one error state:

- A signed out user cannot access protected household data.
- A user outside a household cannot view that household's leaderboard.
- An invalid household ID returns a not found response.
- The user cannot complete a task assigned to another household member.
- A failed API request displays a useful message instead of leaving the screen stuck.

## Operations checks

During the final presentation, be prepared to show:

- The API health endpoint.
- The request log line for a recent request.
- The current production release tag.
- The rollback procedure from `docs/runbook.md`.
- The location of production logs.
- The secret rotation procedure.
- The response shown when the database is unreachable.

Health endpoint:

```text
https://quest-board-api-dyln.onrender.com/actuator/health
```

## Planned versus shipped

| PRD requirement | Status | Evidence |
|---|---|---|
| GitHub sign in | [ ] | Add issue, PR, and test links |
| Google sign in | [ ] | Add issue, PR, and test links |
| Profile update | [ ] | Add issue, PR, and test links |
| Account deletion removes user data | [ ] | Add issue, PR, and test links |
| Create or join a household | [ ] | Add issue, PR, and test links |
| Create and manage tasks | [ ] | Add issue, PR, and test links |
| Complete an available task | [ ] | Add issue, PR, and test links |
| Award points once | [ ] | Add issue, PR, and test links |
| Display the household leaderboard | [ ] | Add issue, PR, and test links |

Replace `[ ]` with `[x]` only after the requirement is implemented, tested, and demonstrated.