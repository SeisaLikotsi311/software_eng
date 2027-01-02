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
    'POST /api/statements/preview': () => Response.json(STATEMENT),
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

/** Returns the JSON body of every POST to a URL; previews unless told otherwise. */
function sentRequests(url = '/api/statements/preview') {
  return fetchMock.mock.calls
    .filter(([target, init]) => target === url && init?.method === 'POST')
    .map(([, init]) => JSON.parse(String(init?.body)))
}

/** Searches only the statement beside the form, because history shows the same amounts. */
function statementPanel() {
  return within(screen.getByRole('region', { name: 'Statement' }))
}

/** Waits for the form, then presses its button. */
async function preview() {
  await userEvent.click(await screen.findByRole('button', { name: 'Preview statement' }))
}

/** Waits for a preview, then closes its month. */
async function close() {
  await userEvent.click(await screen.findByRole('button', { name: 'Close month' }))
}

test('sends the own plan and no bonuses by default', async () => {
  render(<App />)
  await preview()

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
  await preview()

  expect(await statementPanel().findByText('6,340.00')).toBeTruthy()
  expect(statementPanel().getByText('December 2026')).toBeTruthy()
  expect(sentRequests()).toEqual([
    { salespersonId: 'sp-amina', month: '2026-12', planCode: 'QUOTA', bonuses: ['TARGET'] },
  ])
})

test('cannot be closed twice by a double click', async () => {
  let finish: (response: Response) => void = () => {}
  answers['POST /api/statements'] = () => new Promise((resolve) => (finish = resolve))
  render(<App />)
  await preview()
  await close()

  for (const button of screen.getAllByRole('button', { name: 'Working…' })) {
    await userEvent.click(button)
  }
  expect(sentRequests('/api/statements')).toHaveLength(1)
  expect(sentRequests()).toHaveLength(1)

  finish(Response.json(STATEMENT, { status: 201 }))
  expect(await screen.findByText('Month closed. Payroll has been told.')).toBeTruthy()
})

test('replaces the old statement with the error when a preview fails', async () => {
  render(<App />)
  await preview()
  await statementPanel().findByText('6,340.00')

  answers['POST /api/statements/preview'] = () =>
    Response.json({ detail: 'Could not load deals' }, { status: 503 })
  await preview()

  expect((await screen.findByRole('alert')).textContent).toContain('Could not load deals')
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
  expect(screen.queryByText('Add a deal')).toBeNull()
  expect(screen.getByText('Add a salesperson')).toBeTruthy()
})

test('previews save nothing, and closing adds the statement to the history', async () => {
  render(<App />)
  expect(await screen.findByText('No statements have been saved yet.')).toBeTruthy()

  await preview()
  expect(await screen.findByText('Preview, not saved')).toBeTruthy()
  expect(sentRequests('/api/statements')).toEqual([])

  await close()

  const row = (await screen.findAllByRole('row'))[1]
  expect(within(row).getByText('Amina Dlamini')).toBeTruthy()
  expect(within(row).getByText('6,340.00')).toBeTruthy()
  expect(screen.queryByRole('button', { name: 'Close month' })).toBeNull()
})

test('keeps the form usable when the history cannot be loaded', async () => {
  const history = answers['GET /api/statements']
  answers['GET /api/statements'] = () =>
    Response.json({ detail: 'Could not load saved statements' }, { status: 503 })
  render(<App />)
  expect((await screen.findByRole('alert')).textContent).toContain('Could not load saved statements')
  expect(screen.getByRole('button', { name: 'Preview statement' })).toBeTruthy()

  answers['GET /api/statements'] = history
  await userEvent.click(screen.getByRole('button', { name: 'Try again' }))

  expect(await screen.findByText('No statements have been saved yet.')).toBeTruthy()
  expect(screen.queryByRole('alert')).toBeNull()
})

test('adds a salesperson and selects them for the next calculation', async () => {
  answers['POST /api/salespeople'] = () =>
    Response.json(
      { id: 'sp-2', name: 'Ben Nkosi', planCode: 'FLAT', monthlyQuota: 10000 },
      { status: 201 },
    )
  render(<App />)
  await userEvent.click(await screen.findByText('Add a salesperson'))
  await userEvent.type(screen.getByLabelText('Name'), 'Ben Nkosi')
  await userEvent.type(screen.getByLabelText('Monthly quota'), '10000')
  await userEvent.click(screen.getByRole('button', { name: 'Add salesperson' }))

  expect(await screen.findByText('Added Ben Nkosi.')).toBeTruthy()
  expect(sentRequests('/api/salespeople')).toEqual([
    { name: 'Ben Nkosi', planCode: 'FLAT', monthlyQuota: 10000 },
  ])
  await preview()
  expect(sentRequests()[0].salespersonId).toBe('sp-2')
})

test('adds a deal, and keeps the entries when it is rejected', async () => {
  answers['POST /api/deals'] = () =>
    Response.json({ detail: 'Close date must not be in the future' }, { status: 400 })
  render(<App />)
  await userEvent.click(await screen.findByText('Add a deal'))
  await userEvent.type(screen.getByLabelText('Product'), 'CRM')
  await userEvent.type(screen.getByLabelText('Amount'), '2500.50')
  await userEvent.type(screen.getByLabelText('Close date'), '2026-12-31')
  await userEvent.click(screen.getByLabelText('New customer'))
  await userEvent.click(screen.getByRole('button', { name: 'Add deal' }))

  expect(await screen.findByText('Close date must not be in the future')).toBeTruthy()
  expect((screen.getByLabelText('Product') as HTMLInputElement).value).toBe('CRM')

  const deal = {
    salespersonId: 'sp-amina',
    product: 'CRM',
    amount: 2500.5,
    closeDate: '2026-12-31',
    newLogo: true,
  }
  answers['POST /api/deals'] = () => Response.json({ id: 'deal-1', ...deal }, { status: 201 })
  await userEvent.click(screen.getByRole('button', { name: 'Add deal' }))

  expect(await screen.findByText('Added CRM, 2,500.50, for Amina Dlamini.')).toBeTruthy()
  expect(sentRequests('/api/deals')).toEqual([deal, deal])
  expect((screen.getByLabelText('Product') as HTMLInputElement).value).toBe('')
})

/** The form may have changed since, but the user agreed to the statement on show. */
test('closes the month with the previewed choices', async () => {
  render(<App />)
  await userEvent.click(await screen.findByLabelText('Target'))
  await preview()
  await screen.findByText('Preview, not saved')
  await userEvent.click(screen.getByLabelText('New logo'))
  await close()

  await screen.findByText('Month closed. Payroll has been told.')
  expect(sentRequests('/api/statements')).toEqual([
    { salespersonId: 'sp-amina', month: '2026-12', planCode: null, bonuses: ['TARGET'] },
  ])
})

test('explains that a month is already closed and keeps the preview', async () => {
  const message = 'December 2026 is already closed for Amina Dlamini'
  answers['POST /api/statements'] = () => Response.json({ detail: message }, { status: 409 })
  render(<App />)
  await preview()
  await close()

  expect((await screen.findByRole('alert')).textContent).toBe(message)
  expect(statementPanel().getByText('6,340.00')).toBeTruthy()
  expect(screen.getByText('Preview, not saved')).toBeTruthy()
})
