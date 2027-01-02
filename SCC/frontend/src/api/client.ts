/**
 * The only file that talks to the Java API (Single Responsibility).
 * Components call these functions and never deal with URLs or HTTP.
 */
import type { CommissionStatement, Options, SavedStatement, StatementRequest } from './types.ts'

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
 * Calculates and saves one statement. Every call adds a row to the database.
 *
 * @throws Error with a message that can be shown to the user
 */
export function createStatement(body: StatementRequest): Promise<CommissionStatement> {
  return request<CommissionStatement>('/api/statements', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(body),
  })
}

/**
 * Loads the most recently saved statements, newest first. The API sends at most 50.
 *
 * @throws Error with a message that can be shown to the user
 */
export function loadHistory(): Promise<SavedStatement[]> {
  return request<SavedStatement[]>('/api/statements')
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
