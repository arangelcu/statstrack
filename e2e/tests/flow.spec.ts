import { expect, test, type Page } from '@playwright/test'

const PASSWORD = process.env.E2E_PASSWORD ?? 'admin123'

async function login(page: Page, user: string) {
  await page.goto('/')
  await page.getByLabel(/organization|organización/i).fill('demo')
  await page.getByLabel(/username|usuario/i).fill(user)
  await page.getByLabel(/password|contraseña/i).fill(PASSWORD)
  await page.getByRole('button', { name: /sign in|entrar|iniciar/i }).click()
  await expect(page.getByRole('button', { name: /user menu|menú de usuario/i })).toBeVisible()
}

async function logout(page: Page) {
  await page.getByRole('button', { name: /user menu|menú de usuario/i }).click()
  await page.getByRole('menuitem', { name: /sign out|salir/i }).click()
}

test('a reporter fills and submits, the parent sees the consolidation', async ({ page }) => {
  await login(page, 'north')
  const milkRow = page.getByRole('row', { name: /MILK/ }).first()
  const modelName = (await milkRow.getByRole('cell').nth(0).innerText()).split('·')[1].trim()
  const period = (await milkRow.getByRole('cell').nth(1).innerText()).trim()
  await milkRow.getByRole('link', { name: /fill in|llenar/i }).click()
  const start = page.getByRole('button', { name: /start|comenzar/i })
  const cell = page.locator('input[inputmode=decimal]').first()
  await start.or(cell).first().waitFor()
  if (await start.isVisible()) await start.click()
  await cell.fill('321')
  await page.getByRole('button', { name: /^(submit|enviar)$/i }).click()
  await expect(page.getByText(/submitted|enviado/i).first()).toBeVisible()
  await logout(page)

  await login(page, 'corp')
  await page.goto('/summary')
  await page.getByLabel(/^(model|modelo)/i).selectOption({ label: modelName })
  await page.getByLabel(/^(period|período|periodo)/i).selectOption({ label: period })
  await page.getByLabel(/^(entity|entidad)/i).selectOption({ index: 1 })
  await expect(page.getByText('321').first()).toBeVisible()
})
