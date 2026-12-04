import { chromium } from '../../hcm-frontend/node_modules/playwright/index.mjs';
import fs from 'node:fs';
import path from 'node:path';

const OUT_DIR = path.resolve('d:/WEB PROJECTS/HCM/presentation/assets/screenshots');
fs.mkdirSync(OUT_DIR, { recursive: true });

async function main() {
  const browser = await chromium.launch({ channel: 'chrome', headless: true });
  const context = await browser.newContext({ viewport: { width: 1440, height: 900 }, deviceScaleFactor: 2 });
  const page = await context.newPage();

  // 1. Login page screenshot
  await page.goto('http://localhost:3000/login', { waitUntil: 'networkidle' });
  await page.waitForTimeout(500);
  await page.screenshot({ path: path.join(OUT_DIR, '01_login.png') });

  // Authenticate as superadmin@company.com
  await page.getByLabel(/Work Email Address/i).fill('superadmin@company.com');
  await page.getByLabel(/^Password/i, { selector: 'input' }).fill('Password@123');
  await page.getByRole('button', { name: /Sign In to Account/i }).click();
  await page.waitForURL(/\/dashboard/, { timeout: 15000 });
  await page.waitForLoadState('networkidle');
  await page.waitForTimeout(1200);
  await page.screenshot({ path: path.join(OUT_DIR, '02_dashboard.png') });

  const captureRoute = async (route, filename, waitSelector) => {
    await page.goto(`http://localhost:3000${route}`, { waitUntil: 'networkidle' });
    if (waitSelector) {
      await page.locator(waitSelector).first().waitFor({ state: 'visible', timeout: 10000 }).catch(() => {});
    }
    await page.waitForTimeout(900);
    await page.screenshot({ path: path.join(OUT_DIR, filename) });
    console.log('Captured', filename);
  };

  await captureRoute('/employees', '03_employees.png', 'tbody tr');

  // Click first employee to capture rich employee detail page
  const firstEmpRow = page.locator('tbody tr').first();
  if (await firstEmpRow.count()) {
    await firstEmpRow.click();
    await page.waitForURL(/\/employees\/.+/, { timeout: 10000 });
    await page.waitForLoadState('networkidle');
    await page.waitForTimeout(900);
    await page.screenshot({ path: path.join(OUT_DIR, '04_employee_detail.png') });
    console.log('Captured 04_employee_detail.png');
  }

  await captureRoute('/onboarding', '05_onboarding.png', 'tbody tr');
  const firstObRow = page.locator('tbody tr').first();
  if (await firstObRow.count()) {
    await firstObRow.click();
    await page.waitForURL(/\/onboarding\/.+/, { timeout: 10000 });
    await page.waitForLoadState('networkidle');
    await page.waitForTimeout(900);
    await page.screenshot({ path: path.join(OUT_DIR, '05b_onboarding_detail.png') });
    console.log('Captured 05b_onboarding_detail.png');
  }

  await captureRoute('/lifecycle-control-tower', '06_control_tower.png', 'h1');
  await captureRoute('/payroll', '07_payroll.png', 'h1');
  await captureRoute('/payroll-intelligence', '08_payroll_insights.png', 'h1');
  await captureRoute('/assets', '09_assets.png', 'h1');
  await captureRoute('/asset-intelligence', '10_asset_health.png', 'h1');
  await captureRoute('/approvals', '11_approvals.png', 'h1');
  await captureRoute('/compliance', '12_compliance.png', 'h1');
  await captureRoute('/workforce-intelligence', '13_skills.png', 'h1');

  await browser.close();
}

main().catch((err) => {
  console.error(err);
  process.exit(1);
});
