import { test, expect } from '@playwright/test'

const user = { id: 7, nome: 'Francesco', cognome: 'Rossi', ragioneSociale: 'Tabaccheria Palasciano', email: 'rivendita@example.test' }
const dashboard = { soldGv: 0, winningsPaid: 0, purchased: 0, partialProfit: 0, chartPoints: [], recentOperations: [] }

// `state.fail(path)`: 'network' interrompe la chiamata, un numero risponde con quello stato HTTP
async function openGv(page, state, { outbox } = {}) {
  state.posts = []
  await page.addInitScript(({ profile, items }) => {
    localStorage.setItem('gv_token', 'ui-test-session')
    localStorage.setItem('gv_user', JSON.stringify(profile))
    if (items && !sessionStorage.getItem('seeded')) {
      sessionStorage.setItem('seeded', '1')
      localStorage.setItem('gv_outbox', JSON.stringify(items))
    }
  }, { profile: user, items: outbox })
  await page.route('**/api/v1/**', async (route) => {
    const request = route.request()
    const path = new URL(request.url()).pathname.replace('/api/v1', '')
    if (request.method() === 'POST') {
      state.posts.push({ path, key: request.headers()['idempotency-key'], body: request.postDataJSON() })
    }
    const failure = state.fail?.(path)
    if (failure === 'network') return route.abort('internetdisconnected')
    if (failure) return route.fulfill({ status: failure, json: { status: failure, message: 'Errore interno' } })
    if (request.method() === 'POST') return route.fulfill({ json: { status: 'updated' } })
    const data = {
      '/health': { status: 'UP' },
      '/tabacchini/me': user,
      '/dashboard/stats': dashboard,
      '/gv/price-tiers': [{ id: 1, price: 5 }],
    }[path]
    await route.fulfill({ json: data ?? [] })
  })
  await page.goto('/')
  await page.getByRole('navigation').getByRole('button', { name: 'Gratta e Vinci', exact: true }).click()
  await expect(page.locator('.gv-price-card').first()).toBeVisible()
}

const outboxSize = (page) => page.evaluate(() => JSON.parse(localStorage.getItem('gv_outbox') || '[]').length)

test('a sale tapped right before leaving the view is still saved', async ({ page }) => {
  const state = {}
  await openGv(page, state)
  // Tocco e cambio vista nello stesso istante, prima che scadano i 300 ms di raggruppamento
  await page.evaluate(() => {
    document.querySelector('.gv-ctrl-plus-1').click()
    const button = [...document.querySelectorAll('nav button')].find((b) => b.textContent.trim() === 'Dashboard')
    button.click()
  })
  await expect(page.locator('.gv-price-card')).toHaveCount(0)
  await expect.poll(() => state.posts.length).toBe(1)
  expect(state.posts[0].body).toMatchObject({ price: 5, delta: 1 })
})

test('a sale lost to a network failure is resent once with the same key', async ({ page }) => {
  let down = false
  const state = { fail: () => (down ? 'network' : null) }
  await openGv(page, state)
  down = true
  await page.locator('.gv-ctrl-plus-5').first().click()
  const lock = page.getByRole('alertdialog', { name: 'Connessione persa' })
  await expect(lock).toBeVisible()
  await expect(lock).toContainText('1 operazione in attesa')

  down = false
  await lock.getByRole('button', { name: 'Riprova ora' }).click()
  await expect(lock).toBeHidden()
  expect(state.posts).toHaveLength(2)
  expect(state.posts[1]).toEqual(state.posts[0])
  expect(state.posts[0].key).toBeTruthy()
  expect(await outboxSize(page)).toBe(0)
})

test('while the server restarts (502) the operation stays queued and leaves on its own', async ({ page }) => {
  let failures = 1
  const state = { fail: (path) => (path === '/gv/sales/transaction' && failures-- > 0 ? 502 : null) }
  await openGv(page, state)
  await page.locator('.gv-ctrl-plus-1').first().click()
  await expect.poll(() => state.posts.length).toBe(2)
  expect(state.posts[1].key).toBe(state.posts[0].key)
  await expect.poll(() => outboxSize(page)).toBe(0)
  await expect(page.locator('.gv-floating-toast')).toHaveCount(0)
})

test('a winning refused by the server keeps the form open with the typed amount', async ({ page }) => {
  const state = { fail: (path) => (path === '/gv/winnings/transaction' ? 500 : null) }
  await openGv(page, state)
  await page.getByRole('button', { name: /vincita/i }).first().click()
  await page.locator('#win-amount-input').fill('20')
  await page.getByRole('button', { name: 'Conferma Singola Vincita' }).click()
  await expect(page.locator('.gv-form-error')).toContainText('Vincita non salvata')
  await expect(page.locator('#win-amount-input')).toHaveValue('20')
  // Il server ha risposto: non si reinvia di nascosto, decide l'utente
  expect(await outboxSize(page)).toBe(0)
})

test('operations left from another day or another account are never sent', async ({ page }) => {
  const item = (owner, key, createdAt) => ({ key, owner, endpoint: '/gv/sales/transaction', body: { price: 5, delta: 1 }, label: `Vendita ${key}`, createdAt })
  const state = {}
  await openGv(page, state, { outbox: [item('7', 'di-ieri-1', Date.now() - 26 * 3600 * 1000), item('8', 'altro-utente', Date.now())] })
  await expect(page.getByRole('alert')).toContainText('Vendita di-ieri-1')
  await expect(page.getByRole('alert')).not.toContainText('altro-utente')
  await page.getByRole('button', { name: 'Ho controllato' }).click()
  await expect(page.getByRole('alert')).toHaveCount(0)
  expect(state.posts).toHaveLength(0)
})
