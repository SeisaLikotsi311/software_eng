/**
 * Uses the page the way a person would, with a stand-in for the Java API.
 * No server or database is needed.
 */
import { cleanup, render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { afterEach, beforeEach, expect, test, vi } from 'vitest'
import App from './App.tsx'

const AMINA = { id: 'sp-amina', name: 'Amina Dlamini', planCode: 'TIERED', monthlyQuota: 50000 }

const STATEMENT = {
  salespersonId: 'sp-amina',
  salespersonName: 'Amina Dlamini',
  planCode: 'TIERED',
  month: '2026-12',
  dealCount: 4,
  revenue: 62000,
  baseCommission: 4840,
  bonuses: 1500,
  totalPayout: 6340,
}

const fetchMock = vi.fn<typeof fetch>()
/** Answers by URL. A test replaces an entry to change what the API returns. */
let answers: Record<string, () => Response | Promise<Response>>

beforeEach(() => {
  answers = {
    '/api/salespeople': () => Response.json([AMINA]),
    '/api/plans': () => Response.json(['FLAT', 'TIERED', 'QUOTA']),
    '/api/bonuses': () => Response.json(['NEW_LOGO', 'TARGET']),
    '/api/statements': () => Response.json(STATEMENT, { status: 201 }),
  }
  fetchMock.mockReset()
  fetchMock.mockImplementation(async (url) => answers[String(url)]())
  vi.stubGlobal('fetch', fetchMock)
})

afterEach(() => {
  cleanup()
  vi.unstubAllGlobals()
})

/** Returns the JSON body of every calculation sent to the API. */
function sentRequests() {
  return fetchMock.mock.calls
    .filter(([url]) => url === '/api/statements')
    .map(([, init]) => JSON.parse(String(init?.body)))
}

/** Waits for the form, then presses its button. */
async function calculate() {
  await userEvent.click(await screen.findByRole('button', { name: 'Calculate and save' }))
}

test('sends the own plan and no bonuses by default', async () => {
  render(<App />)
  await calculate()

  expect(sentRequests()).toEqual([
    { salespersonId: 'sp-amina', month: '2026-12', planCode: null, bonuses: [] },
  ])
})

test('sends the chosen plan and bonuses, and shows the statement', async () => {
  render(<App />)
  await userEvent.selectOptions(await screen.findByLabelText('Commission plan'), 'QUOTA')
  await userEvent.click(screen.getByLabelText('New logo'))
  await userEvent.click(screen.getByLabelText('Target'))
  await userEvent.click(screen.getByLabelText('New logo'))
  await calculate()

  expect(await screen.findByText('6,340.00')).toBeTruthy()
  expect(screen.getByText('December 2026')).toBeTruthy()
  expect(sentRequests()).toEqual([
    { salespersonId: 'sp-amina', month: '2026-12', planCode: 'QUOTA', bonuses: ['TARGET'] },
  ])
})

/** Every calculation saves a row, so a second click must not send another request. */
test('cannot be submitted twice while calculating', async () => {
  let finish: (response: Response) => void = () => {}
  answers['/api/statements'] = () => new Promise((resolve) => (finish = resolve))
  render(<App />)
  await calculate()

  await userEvent.click(screen.getByRole('button', { name: 'Calculating…' }))
  expect(sentRequests()).toHaveLength(1)

  finish(Response.json(STATEMENT, { status: 201 }))
  expect(await screen.findByText('6,340.00')).toBeTruthy()
})

test('replaces the old statement with the error when a calculation fails', async () => {
  render(<App />)
  await calculate()
  await screen.findByText('6,340.00')

  answers['/api/statements'] = () =>
    Response.json({ detail: 'Could not save the statement' }, { status: 503 })
  await calculate()

  expect((await screen.findByRole('alert')).textContent).toContain('Could not save the statement')
  expect(screen.queryByText('6,340.00')).toBeNull()
})

test('can retry when the API was not running', async () => {
  const plans = answers['/api/plans']
  answers['/api/plans'] = () => new Response('', { status: 500 })
  render(<App />)
  expect((await screen.findByRole('alert')).textContent).toContain('Could not reach the API')

  answers['/api/plans'] = plans
  await userEvent.click(screen.getByRole('button', { name: 'Try again' }))

  expect(await screen.findByLabelText('Salesperson')).toBeTruthy()
  expect(screen.queryByRole('alert')).toBeNull()
})

test('explains an empty database', async () => {
  answers['/api/salespeople'] = () => Response.json([])
  render(<App />)

  expect(await screen.findByText(/There are no salespeople yet/)).toBeTruthy()
})
