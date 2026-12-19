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

test('a designer builds a model, publishes it and generates periods', async ({ page }) => {
  const code = `E2E${Date.now().toString().slice(-6)}`
  await login(page, 'designer')
  await page.goto('/models')
  await page.getByRole('button', { name: /^(add|añadir)$/i }).click()
  await page.getByLabel(/^(code|código)/i).fill(code)
  await page.getByLabel(/^(name|nombre)/i).fill(`Model ${code}`)
  await page.getByRole('button', { name: /^(save|guardar)$/i }).click()
  await page.getByRole('row', { name: new RegExp(code) }).getByRole('link').click()

  // Without a published version the page explains why periods cannot be generated yet.
  await expect(page.getByText(/publish the model|publica el modelo/i)).toBeVisible()

  await page.getByRole('button', { name: /add indicator|añadir indicador/i }).click()
  await page.getByPlaceholder(/^(code|código)$/i).first().fill('R1')
  await page.getByPlaceholder(/^(name|nombre)$/i).first().fill('Row one')
  await page.getByRole('button', { name: /add category|añadir categoría/i }).click()
  await page.getByPlaceholder(/^(code|código)$/i).last().fill('PLAN')
  await page.getByPlaceholder(/^(name|nombre)$/i).last().fill('Plan')
  await page.getByRole('button', { name: /^(save|guardar)$/i }).click()
  await page.getByRole('button', { name: /publish version|publicar versión/i }).click()
  await expect(page.getByText(/publish the model|publica el modelo/i)).toBeHidden()

  await page.getByLabel(/^(start|inicio)/i).last().fill('2027-01-01')
  await page.getByLabel(/^(end|fin)/i).last().fill('2027-03-31')
  await page.getByRole('button', { name: /generate periods|generar períodos/i }).click()
  await expect(page.getByText(/3 period|3 período/i)).toBeVisible()
  await expect(page.getByText('2027-03')).toBeVisible()
})
