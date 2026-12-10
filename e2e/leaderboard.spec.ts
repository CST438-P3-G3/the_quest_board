import { test, expect } from '@playwright/test'
import AxeBuilder from '@axe-core/playwright'

test.describe('Leaderboard Flow', () => {
  test('allows an authenticated user to select a household and view its leaderboard', async ({ page }) => {
    // Navigate to the leaderboard selection page
    await page.goto('/leaderboard')

    // Verify Household Selection Screen heading
    await expect(page.getByText('Select a Household')).toBeVisible()
    await expect(page.getByText('Choose a household to view its leaderboard.')).toBeVisible()

    // Scan the household selection page for serious accessibility problems
    const selectionScan = await new AxeBuilder({ page }).analyze()

    // Keep only serious and critical accessibility problems
    const selectionViolations = selectionScan.violations.filter(
      violation =>
        violation.impact === 'serious' ||
        violation.impact === 'critical'
    )

    // Require the selection page to have no serious accessibility problems
    expect(selectionViolations).toEqual([])

    // Verify seeded household is listed
    const householdCard = page.getByText('E2E Test Bunny Burrow')
    await expect(householdCard).toBeVisible()

    // Click on the household card to view its leaderboard
    await householdCard.click()

    // Verify URL navigation to the specific household leaderboard route
    await expect(page).toHaveURL(/\/leaderboard\/11111111-1111-1111-1111-111111111111/)

    // Verify Leaderboard detail screen components
    await expect(page.getByText('Leaderboard', { exact: true })).toBeVisible()
    await expect(page.getByText('See how your household is doing!')).toBeVisible()

    // Verify seeded podium users appear on the leaderboard
    await expect(page.getByText('Buny')).toBeVisible()
    await expect(page.getByText('E2E Test User')).toBeVisible()

    // Scan the leaderboard page for serious accessibility problems
    const leaderboardScan = await new AxeBuilder({ page }).analyze()

    // Keep only serious and critical accessibility problems
    const leaderboardViolations = leaderboardScan.violations.filter(
      violation =>
        violation.impact === 'serious' ||
        violation.impact === 'critical'
    )

    // Require the leaderboard page to have no serious accessibility problems
    expect(leaderboardViolations).toEqual([])
  })
})