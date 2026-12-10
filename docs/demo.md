# The Quest Board Demo Script

## Demo goal

Demonstrate the implemented vertical slice for The Quest Board against the production web client and API:

1. Sign in with GitHub or Google.
2. Create a household or join an available household.
3. View household tasks.
4. Create a task as the household owner.
5. Complete the task from the Home screen.
6. Open the household leaderboard and confirm the score changed.


## Production URLs

Hosted web client:

~~~text
https://quest-board-web-3fd4.onrender.com
~~~

Production API:

~~~text
https://quest-board-api-dyln.onrender.com
~~~

API health endpoint:

~~~text
https://quest-board-api-dyln.onrender.com/health
~~~

Expected health response:

~~~json
{
  "status": "ok"
}
~~~


## Web demonstration

### 1. Sign in

1. Open the hosted web client.
2. Select GitHub or Google.
3. Complete the provider sign in flow.
4. Confirm that the application returns to The Quest Board.
5. Confirm that the Home screen loads.
6. Open Profile and show the signed in display name and account information.

Current implementation:

- GitHub sign in is implemented and was verified during the live dry run.
- Google sign in is implemented but still needs a separate live verification if it is included in the final recording.
- The browser stores the web access token in local storage.

### 2. Create or join a household

1. Open Households.
2. If no household membership exists, choose one path:
   - Select + Create, enter a household name and optional description, then create it.
   - Select an available household and choose Join household.
3. Confirm the household appears with the signed in user's role.
4. Open the household details page.

Current implementation:

- A signed in account can belong to one household.
- Owners can create, edit, and delete their household.
- A user who is not already a member can join an available household.
- The live dry run verified household creation. Joining still needs a separate live demonstration.

### 3. Create and view a task

1. Open the household details page.
2. Select + Add task.
3. Enter a task title.
4. Select Add task.
5. Confirm the task appears under Household tasks.
6. Return to Home.
7. Confirm the task appears under the household.

Current implementation:

- The current client task form accepts a title.
- The current client does not display task description, location, due date, or assignee fields.
- The live dry run verified task creation and display.

### 4. Complete a task

1. On Home, find an incomplete task.
2. Select the task checkbox.
3. Confirm that the task shows its completed state.
4. Wait for the completion request to finish.
5. Refresh the page.
6. Confirm that the completed state remains.

Current implementation:

- Task completion is sent to the API for the signed in user.
- The live dry run verified the completion state.
- Repeat completion and point idempotency still need an explicit recorded test before claiming that scenario as demonstrated.

### 5. Verify the leaderboard

1. Open Leaderboard.
2. Select the household.
3. Confirm the leaderboard page loads.
4. Confirm the signed in user appears.
5. Confirm the score reflects the completed task.
6. Refresh the leaderboard.
7. Confirm the score remains consistent.

Current implementation:

- The live dry run verified leaderboard navigation and a points update after task completion.
- The Playwright test verifies household selection, leaderboard rendering, seeded users, and serious accessibility violations.
- The current task screen does not display a point value. Confirm the awarded score on the leaderboard.

## Android demonstration

Repeat the implemented flow in the Android development build:

1. Open the Android application.
2. Sign in with GitHub or Google.
3. Confirm that the OAuth callback returns to the application.
4. Open Households.
5. Create or join a household.
6. Open the household details page.
7. Create or view a task.
8. Return to Home and complete the task.
9. Open Leaderboard.
10. Confirm that the updated score appears.

The Android demonstration is still required even though the web flow has been tested. Record provider, callback, household, task, completion, and leaderboard results separately for Android.

## Error state demonstration

Demonstrate at least one of these live:

- A signed out user cannot access protected household data.
- A user outside a household cannot access that household's data.
- An invalid household or leaderboard identifier returns an error.
- Invalid household or task input is rejected.
- A failed API request displays a useful message.
- An owner receives a confirmation prompt before deleting a household.
- A signed in user can sign out and is returned to /log-in.

The repository contains backend tests for several authentication, validation, ownership, and leaderboard error cases. The final recording should show at least one user visible error state.

## Automated evidence

Run and record the relevant checks before the presentation.

Frontend type checking:

~~~powershell
npx tsc --noEmit
~~~

Frontend linting:

~~~powershell
npx expo lint
~~~

Backend integration test:

~~~powershell
Set-Location api
.\gradlew.bat test --tests "*HouseholdApiIntegrationTest"
Set-Location ..
~~~

Playwright leaderboard and accessibility test:

~~~powershell
npx playwright test e2e/leaderboard.spec.ts
~~~

The Playwright test currently verifies:

- Household selection
- Leaderboard navigation
- Seeded leaderboard users
- No serious or critical axe violations on the tested pages

The backend integration test currently verifies:

- Unauthenticated access
- Household creation
- Task creation
- Invalid household input
- Cross user household deletion protection