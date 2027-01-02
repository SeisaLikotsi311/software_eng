/**
 * Uses the page the way a person would, with a stand-in for the Java API.
 * No server or database is needed.
 */
import { cleanup, render, screen, within } from '@testing-library/react'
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
/** Statements the stand-in API has saved, newest first. */
let saved: { id: number; createdAt: string; statement: typeof STATEMENT }[]
/** Answers by method and URL. A test replaces an entry to change what the API returns. */
let answers: Record<string, () => Response | Promise<Response>>

beforeEach(() => {
  saved = []
  answers = {
    'GET /api/salespeople': () => Response.json([AMINA]),
    'GET /api/plans': () => Response.json(['FLAT', 'TIERED', 'QUOTA']),
    'GET /api/bonuses': () => Response.json(['NEW_LOGO', 'TARGET']),
    'GET /api/statements': () => Response.json(saved),
    'POST /api/statements': () => {
      saved = [
        { id: saved.length + 1, createdAt: '2027-01-02T10:15:00Z', statement: STATEMENT },
        ...saved,
      ]
      return Response.json(STATEMENT, { status: 201 })
    },
  }
  fetchMock.mockReset()
  fetchMock.mockImplementation(async (url, init) => answers[`${init?.method ?? 'GET'} ${url}`]())
  vi.stubGlobal('fetch', fetchMock)
})

afterEach(() => {
  cleanup()
  vi.unstubAllGlobals()
})

/** Returns the JSON body of every calculation sent to the API. */
function sentRequests() {
  return fetchMock.mock.calls
    .filter(([, init]) => init?.method === 'POST')
    .map(([, init]) => JSON.parse(String(init?.body)))
}

/** Searches only the statement beside the form, because history shows the same amounts. */
function statementPanel() {
  return within(screen.getByRole('region', { name: 'Statement' }))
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

  expect(await statementPanel().findByText('6,340.00')).toBeTruthy()
  expect(statementPanel().getByText('December 2026')).toBeTruthy()
  expect(sentRequests()).toEqual([
    { salespersonId: 'sp-amina', month: '2026-12', planCode: 'QUOTA', bonuses: ['TARGET'] },
  ])
})

/** Every calculation saves a row, so a second click must not send another request. */
test('cannot be submitted twice while calculating', async () => {
  let finish: (response: Response) => void = () => {}
  answers['POST /api/statements'] = () => new Promise((resolve) => (finish = resolve))
  render(<App />)
  await calculate()

  await userEvent.click(screen.getByRole('button', { name: 'Calculating…' }))
  expect(sentRequests()).toHaveLength(1)

  finish(Response.json(STATEMENT, { status: 201 }))
  expect(await statementPanel().findByText('6,340.00')).toBeTruthy()
})

test('replaces the old statement with the error when a calculation fails', async () => {
  render(<App />)
  await calculate()
  await statementPanel().findByText('6,340.00')

  answers['POST /api/statements'] = () =>
    Response.json({ detail: 'Could not save the statement' }, { status: 503 })
  await calculate()

  expect((await screen.findByRole('alert')).textContent).toContain('Could not save the statement')
  expect(statementPanel().queryByText('6,340.00')).toBeNull()
})

test('can retry when the API was not running', async () => {
  const plans = answers['GET /api/plans']
  answers['GET /api/plans'] = () => new Response('', { status: 500 })
  render(<App />)
  expect((await screen.findByRole('alert')).textContent).toContain('Could not reach the API')

  answers['GET /api/plans'] = plans
  await userEvent.click(screen.getByRole('button', { name: 'Try again' }))

  expect(await screen.findByLabelText('Salesperson')).toBeTruthy()
  expect(screen.queryByRole('alert')).toBeNull()
})

test('explains an empty database', async () => {
  answers['GET /api/salespeople'] = () => Response.json([])
  render(<App />)

  expect(await screen.findByText(/There are no salespeople yet/)).toBeTruthy()
})

test('adds each calculation to the saved statements', async () => {
  render(<App />)
  expect(await screen.findByText('No statements have been saved yet.')).toBeTruthy()

  await calculate()

  const row = (await screen.findAllByRole('row'))[1]
  expect(within(row).getByText('Amina Dlamini')).toBeTruthy()
  expect(within(row).getByText('6,340.00')).toBeTruthy()
})

test('keeps the form usable when the history cannot be loaded', async () => {
  const history = answers['GET /api/statements']
  answers['GET /api/statements'] = () =>
    Response.json({ detail: 'Could not load saved statements' }, { status: 503 })
  render(<App />)
  expect((await screen.findByRole('alert')).textContent).toContain('Could not load saved statements')
  expect(screen.getByRole('button', { name: 'Calculate and save' })).toBeTruthy()

  answers['GET /api/statements'] = history
  await userEvent.click(screen.getByRole('button', { name: 'Try again' }))

  expect(await screen.findByText('No statements have been saved yet.')).toBeTruthy()
  expect(screen.queryByRole('alert')).toBeNull()
})
