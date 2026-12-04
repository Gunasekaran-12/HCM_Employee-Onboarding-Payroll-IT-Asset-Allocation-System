import { test, expect, Page } from '@playwright/test';

async function signIn(page: Page, email: string, password = 'Password@123') {
  await page.goto('/login');
  await page.getByLabel(/Work Email Address/i).fill(email);
  await page.getByLabel(/^Password/i, { selector: 'input' }).fill(password);
  await page.getByRole('button', { name: /Sign In to Account/i }).click();
  await expect(page).toHaveURL(/\/dashboard/, { timeout: 15_000 });
}

test.describe('Enterprise HCM End-to-End Platform Workflows', () => {
  test('unauthenticated guard & invalid credentials error banner', async ({ page }) => {
    await page.goto('/employees');
    await expect(page).toHaveURL(/\/login/);

    await page.getByLabel(/Work Email Address/i).fill('superadmin@company.com');
    await page.getByLabel(/^Password/i, { selector: 'input' }).fill('WrongPassword999');
    await page.getByRole('button', { name: /Sign In to Account/i }).click();

    await expect(page.getByText('Authentication Failed')).toBeVisible();
  });

  test('login hits port 8080 backend, persists session across reload via HttpOnly refresh cookie, and logs out cleanly', async ({ page }) => {
    const loginRequestPromise = page.waitForRequest(
      (req) => req.url().includes('/api/v1/auth/login') && req.method() === 'POST'
    );
    await signIn(page, 'superadmin@company.com');
    const loginReq = await loginRequestPromise;
    expect(loginReq.url()).toBe('http://localhost:8080/api/v1/auth/login');

    // Reload page -> silent HttpOnly cookie /api/v1/auth/refresh restores authenticated session
    const refreshPromise = page.waitForResponse(
      (res) => res.url().includes('/api/v1/auth/refresh') && res.request().method() === 'POST'
    );
    await page.reload();
    const refreshRes = await refreshPromise;
    expect(refreshRes.status()).toBe(200);
    await expect(page).toHaveURL(/\/dashboard/);

    // Sign out triggers /api/v1/auth/logout and redirects to /login
    const logoutPromise = page.waitForResponse(
      (res) => res.url().includes('/api/v1/auth/logout') && res.request().method() === 'POST'
    );
    await page.getByRole('button', { name: /Arun Kumar/i }).click();
    await page.getByRole('button', { name: /Sign Out/i }).click();
    const logoutRes = await logoutPromise;
    expect(logoutRes.status()).toBe(200);
    await expect(page).toHaveURL(/\/login/);
  });

  test('SUPER_ADMIN logs in, inspects executive dashboard, and provisions user', async ({ page }) => {
    await signIn(page, 'superadmin@company.com');

    await expect(page.getByText(/Executive Workforce|Total Employees|Welcome back/i).first()).toBeVisible();
    await expect(page.getByRole('link', { name: 'Users & Roles' })).toBeVisible();

    await page.getByRole('link', { name: 'Users & Roles' }).click();
    await expect(page).toHaveURL(/\/admin\/users/);
    await expect(page.getByText('Users, Roles & Access Governance')).toBeVisible();

    const uniqueEmail = `e2e.user.${Date.now()}@company.com`;
    await page.getByRole('button', { name: /Provision User/i }).click();
    await page.getByLabel(/First Name/i).fill('E2E');
    await page.getByLabel(/Last Name/i).fill('Auditor');
    await page.getByLabel(/Work Email/i).fill(uniqueEmail);
    await page.getByLabel(/Initial Password/i).fill('Password@123');
    await page.getByRole('button', { name: /Create User/i }).click();

    await expect(page.locator('tbody tr').filter({ hasText: uniqueEmail })).toBeVisible({ timeout: 10_000 });
  });

  test('HR_ADMIN onboarding initiation, task completion, and approval workflow', async ({ page }) => {
    await signIn(page, 'hr.admin@company.com');

    // RBAC navigation boundaries for HR_ADMIN
    await expect(page.getByRole('link', { name: 'Onboarding' })).toBeVisible();
    await expect(page.getByRole('link', { name: 'Users & Roles' })).toHaveCount(0);

    await page.getByRole('link', { name: 'Onboarding' }).click();
    await expect(page).toHaveURL(/\/onboarding/);

    const candidateName = `E2ECandidate ${Date.now()}`;
    const candidateEmail = `cand.${Date.now()}@company.com`;

    await page.getByRole('button', { name: /Initiate Onboarding/i }).click();
    await page.getByLabel(/Candidate Full Name/i).fill(candidateName);
    await page.getByLabel(/Personal Email/i).fill(candidateEmail);
    await page.getByLabel(/Contact Phone/i).fill('+91 9911223344');
    await page.getByLabel(/Job Designation/i).fill('Software Engineer');
    await page.getByRole('button', { name: /Start Onboarding Pipeline/i }).click();

    await expect(page.locator('tbody tr').filter({ hasText: candidateName })).toBeVisible({ timeout: 10_000 });
    await page.locator('tbody tr').filter({ hasText: candidateName }).click();
    await expect(page).toHaveURL(/\/onboarding\/.+/);

    await page.getByRole('button', { name: /Sign Off & Approve Onboarding/i }).click();
    await page.getByRole('button', { name: /Confirm & Approve/i }).click();

    await expect(page.getByText('COMPLETED').first()).toBeVisible({ timeout: 10_000 });
  });

  test('FINANCE_ADMIN payroll cycle initialization workflow', async ({ page }) => {
    await signIn(page, 'finance.admin@company.com');

    await page.getByRole('link', { name: 'Payroll', exact: true }).click();
    await expect(page).toHaveURL(/\/payroll/);

    const uniqueYear = 2031 + (Math.floor(Date.now() / 1000) % 8);
    const uniquePeriod = `${uniqueYear}-07`;
    await page.getByRole('button', { name: /New Payroll Cycle/i }).click();
    await page.getByLabel(/Payroll Period/i).fill(uniquePeriod);
    await page.getByRole('button', { name: /Create Draft Run/i }).click();

    await expect(page.locator('tbody tr').filter({ hasText: `July ${uniqueYear}` }).first()).toBeVisible({ timeout: 10_000 });
  });

  test('IT_ADMIN asset registration workflow', async ({ page }) => {
    await signIn(page, 'it.admin@company.com');

    await page.getByRole('link', { name: 'IT Assets' }).click();
    await expect(page).toHaveURL(/\/assets/);

    const uniqueSuffix = String(Date.now()).slice(-6);
    const assetName = `E2E ThinkPad X1 ${uniqueSuffix}`;

    await page.getByRole('button', { name: /Register IT Asset/i }).click();
    await page.getByLabel(/Asset Tag/i).fill(`AST-E2E-${uniqueSuffix}`);
    await page.getByLabel(/Hardware Serial Number/i).fill(`SN-E2E-${uniqueSuffix}`);
    await page.getByLabel(/Asset Name/i).fill(assetName);
    await page.getByLabel(/Manufacturer & Model/i).fill('Lenovo ThinkPad X1 Carbon');
    await page.getByLabel(/Technical Specifications/i).fill('32GB RAM, 1TB NVMe SSD');
    await page.getByRole('button', { name: /^Register Asset$/i }).click();

    await expect(page.locator('tbody tr').filter({ hasText: assetName })).toBeVisible({ timeout: 10_000 });
  });

  test('EMPLOYEE enforces strict RBAC route blocking and self-service access', async ({ page }) => {
    await signIn(page, 'employee@company.com');

    await expect(page.getByRole('link', { name: 'Users & Roles' })).toHaveCount(0);
    await expect(page.getByRole('link', { name: 'Employees' })).toHaveCount(0);

    // Direct navigation to restricted route must block with 403
    await page.goto('/admin/users');
    await expect(page).toHaveURL(/\/403/);

    await page.goto('/compliance');
    await expect(page).toHaveURL(/\/403/);
  });

  test('Enterprise Intelligence Modules: Control Tower, Payroll Simulation, Asset Health, Skills, and Compliance SHA-256 Chain', async ({ page }) => {
    await signIn(page, 'superadmin@company.com');

    // Control Tower
    await page.getByRole('link', { name: 'Control Tower' }).click();
    await expect(page).toHaveURL(/\/lifecycle-control-tower/);
    await expect(page.getByText('Employee Lifecycle Control Tower')).toBeVisible();
    await expect(page.getByText('Blocking Departments')).toBeVisible();

    // Payroll Intelligence & What-If Simulation
    await page.getByRole('link', { name: 'Payroll Insights' }).click();
    await expect(page).toHaveURL(/\/payroll-intelligence/);
    await expect(page.getByText('What-If Compensation Simulator')).toBeVisible();
    await page.getByRole('button', { name: /Run Before\/After Simulation/i }).click();
    await expect(page.getByText(/Compensation adjustment|variance threshold/i).first()).toBeVisible({ timeout: 10_000 });

    // Asset Health
    await page.getByRole('link', { name: 'Asset Health' }).click();
    await expect(page).toHaveURL(/\/asset-intelligence/);
    await expect(page.getByText('Asset Depreciation & Total Cost of Ownership Ledger')).toBeVisible();

    // Skills & Mobility
    await page.getByRole('link', { name: 'Skills & Mobility' }).click();
    await expect(page).toHaveURL(/\/workforce-intelligence/);
    await expect(page.getByText('Explainable Internal Opportunity & Learning Recommendations')).toBeVisible();

    // Compliance Center
    await page.getByRole('link', { name: 'Compliance' }).click();
    await expect(page).toHaveURL(/\/compliance/);
    await expect(page.getByText('VERIFIED INTACT')).toBeVisible();
    await expect(page.getByText('Tamper-Evident Audit Evidence Ledger')).toBeVisible();
  });
});
