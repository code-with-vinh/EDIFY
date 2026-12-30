import { expect, test } from "@playwright/test";

/**
 * Core auth smoke flows (P0-03).
 * Requires the full stack running (see playwright.config.ts header).
 */

test.describe("unauthenticated access", () => {
  test("login page renders the sign-in form", async ({ page }) => {
    await page.goto("/login");
    await expect(page.getByRole("button", { name: /log ?in|sign in/i })).toBeVisible();
  });

  test("register page renders the sign-up form", async ({ page }) => {
    await page.goto("/register");
    await expect(page.getByRole("button", { name: /register|sign up|create/i })).toBeVisible();
  });

  test("protected dashboard redirects guests to login", async ({ page }) => {
    await page.goto("/dashboard");
    await expect(page).toHaveURL(/\/login/);
  });
});

test.describe("login flow", () => {
  // Provide seeded credentials via env to enable this test in CI/local.
  const email = process.env.E2E_STUDENT_EMAIL;
  const password = process.env.E2E_STUDENT_PASSWORD;

  test.skip(!email || !password, "Set E2E_STUDENT_EMAIL/E2E_STUDENT_PASSWORD to run the login flow.");

  test("a student can log in and reach the dashboard", async ({ page }) => {
    await page.goto("/login");
    await page.getByLabel(/email|username/i).first().fill(email!);
    await page.getByLabel(/password/i).first().fill(password!);
    await page.getByRole("button", { name: /log ?in|sign in/i }).click();
    await expect(page).toHaveURL(/\/dashboard/);
  });
});

test.describe("registration flow", () => {
  test.skip(
    process.env.E2E_REGISTER_STUDENT !== "true",
    "Set E2E_REGISTER_STUDENT=true against a disposable stack to run registration."
  );

  test("a new student can register and reach onboarding", async ({ page }) => {
    const suffix = Date.now();

    await page.goto("/register");
    await page.getByLabel(/email/i).fill(`e2e.student.${suffix}@example.com`);
    await page.getByLabel(/username/i).fill(`e2estudent${suffix}`);
    await page.getByLabel(/password/i).fill("password123");
    await page.getByRole("button", { name: /register|sign up|create/i }).click();

    await expect(page).toHaveURL(/\/onboarding/);
  });
});
