import AxeBuilder from '@axe-core/playwright';
import { Browser, expect, Page, test } from '@playwright/test';

const PASSWORD = 'Demo-pass-2026';

async function expectAccessible(page: Page): Promise<void> {
  // Wait for the fade-ins to finish, or colours are measured halfway through them.
  await page.evaluate(() => Promise.all(document.getAnimations().map((a) => a.finished.catch(() => 0))));
  const { violations } = await new AxeBuilder({ page })
    .withTags(['wcag2a', 'wcag2aa', 'wcag21a', 'wcag21aa', 'wcag22aa'])
    .analyze();
  expect(violations.map((v) => `${v.id}: ${v.nodes.map((n) => n.target).join(' ')}`)).toEqual([]);
}

async function signIn(browser: Browser, email: string): Promise<Page> {
  const page = await (await browser.newContext()).newPage();
  await page.goto('/sign-in');
  await page.getByLabel('Email').fill(email);
  await page.getByLabel('Password').fill(PASSWORD);
  await page.getByRole('button', { name: 'Sign in' }).click();
  await expect(page.getByRole('button', { name: 'Sign out' })).toBeVisible();
  return page;
}

test('a visitor sees free beds and is asked to sign in to reserve', async ({ page }) => {
  await page.goto('/');
  await expect(page.getByRole('heading', { level: 1 })).toContainText('Your room');
  await expectAccessible(page);

  await page.getByRole('link', { name: 'Les Oliviers' }).click();
  await expect(page.getByRole('heading', { name: 'Block A' })).toBeVisible();
  await expectAccessible(page);
  await page.getByRole('button', { name: /^Reserve/ }).first().click();
  await expect(page).toHaveURL(/sign-in\?back=/);
  await expectAccessible(page);
});

test('the sign-up form shows a picture to copy and refuses a wrong answer', async ({ page }) => {
  await page.goto('/register');
  const picture = page.getByRole('img', { name: 'Five letters and digits to copy' });
  await expect(picture).toHaveAttribute('src', /^data:image\/png;base64,/);
  const first = await picture.getAttribute('src');
  await expectAccessible(page);

  await page.getByLabel('First name').fill('Nour');
  await page.getByLabel('Last name').fill('Jebali');
  await page.getByLabel('Email').fill(`nour-${Date.now()}@example.com`);
  await page.getByLabel('Password').fill('long-enough-1');
  await page.getByLabel('Characters in the picture').fill('?????');
  await page.getByRole('button', { name: 'Create account' }).click();
  await expect(page.getByRole('alert')).toContainText('did not match');
  await expect(picture).not.toHaveAttribute('src', first!);
});

test('a student reserves a bed, staff confirm it, the student cancels', async ({ browser }) => {
  const student = await signIn(browser, 'student@residence.local');
  await student.getByRole('link', { name: 'My reservation' }).click();
  await expect(student.getByRole('heading', { name: 'My reservation' })).toBeVisible();
  // Start clean, so the test can run again.
  student.on('dialog', (dialog) => dialog.accept());
  const cancel = student.getByRole('button', { name: 'Cancel reservation' });
  await student.waitForLoadState('networkidle');
  if (await cancel.count()) {
    await cancel.first().click();
    await expect(cancel).toHaveCount(0);
  }

  await student.getByRole('link', { name: 'Residences' }).click();
  await student.getByRole('link', { name: 'Jasmine House' }).click();
  await student.getByRole('button', { name: /^Reserve room/ }).first().click();
  await student.getByRole('button', { name: 'Reserve my bed' }).click();
  await expect(student.getByText('Waiting for approval')).toBeVisible();
  await expectAccessible(student);

  const admin = await signIn(browser, 'admin@residence.local');
  await admin.getByRole('link', { name: 'Reservations' }).click();
  await expectAccessible(admin);
  await admin.getByRole('button', { name: 'Confirm Sami Trabelsi' }).click();
  await admin.getByRole('radio', { name: 'Confirmed' }).click();
  await expect(admin.getByRole('row').filter({ hasText: 'Sami Trabelsi' })).toContainText('Confirmed');

  await student.reload();
  await expect(student.getByText('Confirmed', { exact: true })).toBeVisible();
  await student.getByRole('button', { name: 'Cancel reservation' }).click();
  await expect(student.getByText('Cancelled').first()).toBeVisible();
});

test('staff build a residence and the capacity rules hold', async ({ browser }) => {
  const admin = await signIn(browser, 'admin@residence.local');
  admin.on('dialog', (dialog) => dialog.accept());
  const name = `Test House ${Date.now().toString(36)}`;
  await admin.getByRole('button', { name: 'Add residence' }).click();
  await admin.getByLabel('Name').fill(name);
  await admin.getByLabel('Capacity in beds').fill('4');
  await admin.getByRole('button', { name: 'Add', exact: true }).click();
  await admin.getByRole('link', { name }).click();

  await admin.getByRole('button', { name: 'Add block' }).click();
  await admin.getByLabel('Block name').fill('Block Z');
  await admin.getByLabel('Capacity in beds').fill('9');
  await admin.getByRole('button', { name: 'Save' }).click();
  await expect(admin.getByRole('alert')).toContainText('Only 4 beds are left');
  await admin.getByLabel('Capacity in beds').fill('4');
  await admin.getByRole('button', { name: 'Save' }).click();
  await expect(admin.getByRole('heading', { name: 'Block Z' })).toBeVisible();

  await admin.getByRole('button', { name: 'Add room to Block Z' }).click();
  await admin.getByLabel('Room number').fill('1');
  await admin.getByLabel('Type').click();
  await admin.getByRole('option', { name: 'Triple' }).click();
  await admin.getByRole('button', { name: 'Save' }).click();
  await expect(admin.getByRole('heading', { name: 'Room 1' })).toBeVisible();
  await expectAccessible(admin);

  await admin.getByRole('button', { name: 'Delete room 1' }).click();
  await admin.getByRole('button', { name: 'Delete Block Z' }).click();
  await admin.getByRole('button', { name: 'Delete', exact: true }).click();
  await expect(admin).toHaveURL(/\/$/);

  await admin.getByRole('link', { name: 'Cleaning' }).click();
  await expect(admin.getByRole('heading', { name: 'Cleaning' })).toBeVisible();
  await expectAccessible(admin);
});

test('a resident reports a problem and follows it until staff fix it', async ({ browser }) => {
  const what = `The window does not close ${Date.now()}`;
  const resident = await signIn(browser, 'lina@residence.local');
  await resident.getByRole('link', { name: 'My reservation' }).click();
  await resident.getByLabel('What is it about?').click();
  await resident.getByRole('option', { name: 'Furniture' }).click();
  await resident.getByLabel('What is wrong?').fill(what);
  await resident.getByRole('button', { name: 'Send request' }).click();
  const mine = resident.getByRole('listitem').filter({ hasText: what });
  await expect(mine).toContainText('Waiting for staff');
  await expectAccessible(resident);

  const staff = await signIn(browser, 'admin@residence.local');
  await staff.getByRole('link', { name: 'Repairs' }).click();
  const task = staff.getByRole('listitem').filter({ hasText: what });
  await task.getByLabel('Note to the resident (optional)').fill('Hinge tightened.');
  await expectAccessible(staff);
  await task.getByRole('button', { name: /^Mark done/ }).click();
  await expect(task).toHaveCount(0);

  await resident.reload();
  await expect(mine).toContainText('Fixed');
  await expect(mine).toContainText('Staff: Hinge tightened.');
});
