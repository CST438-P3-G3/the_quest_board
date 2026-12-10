import { test as setup, expect } from '@playwright/test';

setup('authenticate E2E user', async ({ request, page }) => {
  const email = process.env.E2E_TEST_USER_EMAIL || 'e2e-user@questboard.test';

  if (!email) {
    throw new Error('E2E_TEST_USER_EMAIL is not configured');
  }

  // Request an E2E JWT from Spring Boot
  const response = await request.post(
    `http://localhost:8080/test/token?email=${encodeURIComponent(email)}`
  );

  expect(response.ok()).toBeTruthy();

  const data = await response.json();

  const accessToken = data.accessToken;
  const user = data.user;

  expect(accessToken).toBeTruthy();
  expect(user).toBeTruthy();

  // Inject authentication before the application initializes
  await page.addInitScript(({ token, user }) => {
    localStorage.setItem('quest_board_access_token', token);
    localStorage.setItem('quest_board_user', JSON.stringify(user));
  }, {
    token: accessToken,
    user,
  });

  // Open application and allow AuthProvider to restore session
  await page.goto('/');

  // Save authenticated browser state
  await page.context().storageState({
    path: 'playwright/.auth/user.json',
  });
});