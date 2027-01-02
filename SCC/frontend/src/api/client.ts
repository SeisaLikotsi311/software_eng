/**
 * The only file that talks to the Java API (Single Responsibility).
 * Components call these functions and never deal with URLs or HTTP.
 */
import type {
  CommissionStatement,
  Deal,
  NewDeal,
  NewSalesperson,
  Options,
  SavedStatement,
  Salesperson,
  StatementRequest,
} from './types.ts'

const UNREACHABLE = 'Could not reach the API. Check that it is running, then try again.'

/**
 * Loads the salespeople, plan codes, and bonus codes for the form.
 *
 * @throws Error with a message that can be shown to the user
 */
export async function loadOptions(): Promise<Options> {
  const [salespeople, plans, bonuses] = await Promise.all([
    request<Options['salespeople']>('/api/salespeople'),
    request<string[]>('/api/plans'),
    request<string[]>('/api/bonuses'),
  ])
  return { salespeople, plans, bonuses }
}

/**
 * Calculates a statement without saving it, so it can be repeated freely.
 *
 * @throws Error with a message that can be shown to the user
 */
export function previewStatement(body: StatementRequest): Promise<CommissionStatement> {
  return post<CommissionStatement>('/api/statements/preview', body)
}

/**
 * Closes a month: saves the statement and tells payroll. The API refuses to close the
 * same month twice for one salesperson.
 *
 * @throws Error with a message that can be shown to the user
 */
export function closeMonth(body: StatementRequest): Promise<CommissionStatement> {
  return post<CommissionStatement>('/api/statements', body)
}

/**
 * Adds a salesperson and returns them with their new id.
 *
 * @throws Error with a message that can be shown to the user
 */
export function createSalesperson(body: NewSalesperson): Promise<Salesperson> {
  return post<Salesperson>('/api/salespeople', body)
}

/**
 * Adds a deal and returns it with its new id.
 *
 * @throws Error with a message that can be shown to the user
 */
export function createDeal(body: NewDeal): Promise<Deal> {
  return post<Deal>('/api/deals', body)
}

/**
 * Loads the most recently saved statements, newest first. The API sends at most 50.
 *
 * @throws Error with a message that can be shown to the user
 */
export function loadHistory(): Promise<SavedStatement[]> {
  return request<SavedStatement[]>('/api/statements')
}

/** Sends a JSON body and returns the JSON answer. */
function post<T>(url: string, body: unknown): Promise<T> {
  return request<T>(url, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(body),
  })
}

/** Sends a request and returns its JSON, or throws an error that explains what failed. */
async function request<T>(url: string, init?: RequestInit): Promise<T> {
  let response: Response
  try {
    response = await fetch(url, init)
  } catch {
    throw new Error(UNREACHABLE)
  }
  if (!response.ok) {
    throw new Error(await errorMessage(response))
  }
  return (await response.json()) as T
}

/**
 * Reads the explanation the API puts in `detail`. When the API is not running, the
 * development server answers with an error that has no such explanation.
 */
async function errorMessage(response: Response): Promise<string> {
  try {
    const problem = (await response.json()) as { detail?: string }
    return problem.detail ?? UNREACHABLE
  } catch {
    return UNREACHABLE
  }
}
