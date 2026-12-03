import { test, expect } from '@playwright/test';

//Both households in the mock data should show. Will later try to test against actual database data.
test('household selection screen loads', async ({ page }) => {
  await page.goto('/leaderboard');

  await expect(
    page.getByText('Select a Household')
  ).toBeVisible();

  await expect(
    page.getByText('Bunny Field')
  ).toBeVisible();

  await expect(
    page.getByText('A Burrow')
  ).toBeVisible();
});