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

  // The setup is a guided flow: only the design step is visible at first, periods come last.
  await expect(page.getByRole('button', { name: /generate periods|generar períodos/i })).toHaveCount(0)

  await page.getByRole('button', { name: /add indicator|añadir indicador/i }).click()
  await page.getByPlaceholder(/^(code|código)$/i).first().fill('R1')
  await page.getByPlaceholder(/^(name|nombre)$/i).first().fill('Row one')
  // the unit comes from the default UNITS nomenclator
  await page.getByLabel(/^(unit|unidad)$/i).first().selectOption('L')
  await expect(page.getByLabel(/^(unit|unidad)$/i).first()).toHaveValue('L')
  await page.getByRole('button', { name: /add category|añadir categoría/i }).click()
  await page.getByPlaceholder(/^(code|código)$/i).last().fill('PLAN')
  await page.getByPlaceholder(/^(name|nombre)$/i).last().fill('Plan')
  // a second indicator is attached to the first one through a select, never by typing its code
  await page.getByRole('button', { name: /add indicator|añadir indicador/i }).click()
  await page.getByPlaceholder(/^(code|código)$/i).nth(1).fill('R1')
  await page.getByPlaceholder(/^(name|nombre)$/i).nth(1).fill('Row two')
  await page.getByRole('button', { name: /^(save|guardar)$/i }).click()
  await expect(page.getByText(/repeated|repetido/i)).toBeVisible()
  await page.getByPlaceholder(/^(code|código)$/i).nth(1).fill('R2')
  await page.getByLabel(/parent row|fila padre/i).nth(1).selectOption('R1')
  // a computed column is built by picking column references
  await page.getByRole('button', { name: /add category|añadir categoría/i }).click()
  await page.getByPlaceholder(/^(code|código)$/i).last().fill('DOUBLE')
  await page.getByPlaceholder(/^(name|nombre)$/i).last().fill('Double')
  await page.getByLabel(/insert a column reference|insertar referencia/i).last().selectOption('PLAN')
  await expect(page.getByPlaceholder(/formula|fórmula/i).last()).toHaveValue('[PLAN]')
  await page.getByRole('button', { name: /^(save|guardar)$/i }).click()
  await expect(page.locator('[data-toast=success]').first()).toBeVisible()   // every write confirms itself with a toast
  await page.getByRole('button', { name: /save and continue|guardar y continuar/i }).click()
  await page.getByRole('button', { name: /^(publish version|publicar versión)$/i }).click()
  await expect(page.getByRole('heading', { name: /assignments|asignaciones/i })).toBeVisible()
  await page.getByRole('button', { name: /^(next|siguiente)$/i }).click()

  await page.getByLabel(/^(start|inicio)/i).last().fill('2027-01-01')
  await page.getByLabel(/^(end|fin)/i).last().fill('2027-03-31')
  await page.getByRole('button', { name: /generate periods|generar períodos/i }).click()
  await expect(page.getByText(/3 period|3 período/i)).toBeVisible()
  await expect(page.getByText('2027-03')).toBeVisible()
})
