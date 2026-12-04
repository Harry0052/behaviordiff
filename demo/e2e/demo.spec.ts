import { expect, test } from '@playwright/test';

test('loads cleanly, self-contained, with a build stamp and provenance', async ({ page, baseURL }) => {
  const errors: string[] = [];
  const foreign: string[] = [];
  const origin = new URL(baseURL ?? '').origin;
  page.on('console', (message) => {
    if (message.type() === 'error') errors.push(message.text());
  });
  page.on('pageerror', (error) => errors.push(String(error)));
  page.on('requestfailed', (request) => errors.push(`request failed: ${request.url()}`));
  page.on('request', (request) => {
    const url = new URL(request.url());
    if (url.protocol.startsWith('http') && url.origin !== origin) foreign.push(request.url());
  });

  await page.goto('./');
  await expect(page.locator('h1')).toBeVisible();
  await expect(page.locator('footer')).toContainText(/commit [0-9a-f]{7}/);
  await expect(page.locator('footer')).toContainText('License');

  const version = await (await page.request.get('./version.json')).json();
  expect(version.commit).toMatch(/^[0-9a-f]{40}$/);

  await expect(page.locator('body')).not.toContainText('TODO');
  expect(errors, 'console errors and failed requests').toEqual([]);
  expect(foreign, 'requests to other origins').toEqual([]);
});

test('core feature works on the real data', async ({ page }) => {
  await page.goto('./');
  await expect(page.locator('#stat-orders')).toHaveText('40');
  await expect(page.locator('#stat-detected')).toHaveText('240 / 240');
  await expect(page.locator('#stat-control')).toHaveText('0 / 40');

  // Real invoice 536366 (United Kingdom, GBP 22.20): the duplicate-cancel build ships twice.
  await page.selectOption('#order', '536366');
  await page.selectOption('#case', 'duplicate-cancel');
  await expect(page.locator('#earliest')).toHaveText('cancel-order');
  await expect(page.locator('#resp')).toHaveText('no');
  const effects = page.locator('#effects tbody tr');
  await expect(effects).toHaveCount(1);
  await expect(effects.first()).toContainText('ship-cancel:536366');
  await expect(effects.first()).toContainText('duplicate-idempotency-key');
  await expect(page.locator('#rows tbody tr').first()).toContainText('reservations');

  // The volatile request id is ignored, the changed destination is kept.
  await page.selectOption('#case', 'volatile-destination');
  await expect(page.locator('#rows')).toContainText('dock-b');
  await expect(page.locator('#rows')).not.toContainText('req-');

  // The identical control produces no differences.
  await page.selectOption('#case', 'identical-control');
  await expect(page.locator('#result')).toContainText('identical');
  await expect(page.locator('#result')).toContainText('No row differences.');

  // The index changes the plan from a full scan to a covering-index search.
  await expect(page.locator('main')).toContainText('SCAN r');
  await expect(page.locator('main')).toContainText('SEARCH r USING COVERING INDEX idx_reservations_order_id');
  await page.selectOption('#dest', 'EIRE');
  await expect(page.locator('#ranking tbody tr').first()).toContainText('536890');
});

test('usable at phone width', async ({ page }) => {
  await page.setViewportSize({ width: 390, height: 844 });
  await page.goto('./');
  await expect(page.locator('#ranking')).toBeVisible();
  const overflow = await page.evaluate(
    () => document.documentElement.scrollWidth - document.documentElement.clientWidth,
  );
  expect(overflow, 'horizontal overflow in px').toBeLessThanOrEqual(1);
});

test('still renders when the browser blocks storage', async ({ page }) => {
  await page.addInitScript(() => {
    Object.defineProperty(window, 'localStorage', {
      get() {
        throw new DOMException('Access is denied for this document.', 'SecurityError');
      },
    });
  });
  await page.goto('./');
  await expect(page.locator('h1')).toBeVisible();
  await page.getByRole('button', { name: /theme/i }).click();
  await expect(page.locator('html')).toHaveAttribute('data-theme', /^(light|dark)$/);
});
