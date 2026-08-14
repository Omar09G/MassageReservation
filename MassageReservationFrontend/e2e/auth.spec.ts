import { expect, test } from '@playwright/test'

const uniqueEmail = (prefix: string) => `${prefix}${Date.now()}@e2e.massage.local`

test.describe('Flujo principal E2E', () => {
  test('registro, login y acceso a crear reservación', async ({ page }) => {
    const email = uniqueEmail('cliente')
    const password = 'E2ePassword123!'

    await page.goto('/register')
    await page.getByLabel('Nombre').fill('Cliente E2E')
    await page.getByLabel('Apellidos').fill('Prueba')
    await page.getByLabel('Correo electrónico').fill(email)
    await page.getByLabel('Contraseña', { exact: true }).fill(password)
    await page.getByLabel('Confirmar contraseña').fill(password)
    await page.getByRole('button', { name: 'Crear cuenta' }).click()

    await expect(page).toHaveURL(/\/dashboard/, { timeout: 15_000 })

    await page.goto('/login')
    await page.getByLabel('Correo electrónico').fill(email)
    await page.getByLabel('Contraseña', { exact: true }).fill(password)
    await page.getByRole('button', { name: 'Iniciar sesión' }).click()

    await expect(page).toHaveURL(/\/dashboard/, { timeout: 15_000 })

    await page.goto('/reservations/new')
    await expect(page.getByText('Nueva Reservación')).toBeVisible()

    await page.getByRole('button', { name: 'Crear reservación' }).click()
    await expect(page.getByText('Selecciona un masajista', { exact: true })).toBeVisible()
  })

  test('login inválido muestra error', async ({ page }) => {
    await page.goto('/login')
    await page.getByLabel('Correo electrónico').fill('noexiste@massage.local')
    await page.getByLabel('Contraseña', { exact: true }).fill('password-incorrecta')
    await page.getByRole('button', { name: 'Iniciar sesión' }).click()

    await expect(page.locator('[role="alert"]')).toBeVisible({ timeout: 15_000 })
  })
})
