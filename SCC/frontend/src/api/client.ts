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

/** Cookie in which the API sends its CSRF token, and the header it expects back. */
const CSRF_COOKIE = 'XSRF-TOKEN'
const CSRF_HEADER = 'X-XSRF-TOKEN'

/** Called when a request finds that the session has ended. */
let loggedOutListener: (() => void) | null = null

const UNREACHABLE = 'Could not reach the API. Check that it is running, then try again.'

/**
 * Registers what to do when the session has ended, for example because it timed out.
 * Keeping this here means no component has to check every request for it.
 *
 * @returns a function that removes the listener
 */
export function onLoggedOut(listener: () => void): () => void {
  loggedOutListener = listener
  return () => {
    loggedOutListener = null
  }
}

/**
 * Returns the username of the person who is logged in, or `null` for nobody.
 *
 * @throws Error with a message that can be shown to the user
 */
export async function loadSession(): Promise<string | null> {
  const response = await send('/api/session')
  if (response.status === 401) {
    return null
  }
  return (await read<{ username: string }>(response)).username
}

/**
 * Logs in. The browser then keeps the session in a cookie this code cannot read.
 *
 * @returns the username
 * @throws Error with a message that can be shown to the user
 */
export async function logIn(username: string, password: string): Promise<string> {
  const response = await sendChange('/api/login', new URLSearchParams({ username, password }))
  if (!response.ok) {
    throw new Error(await errorMessage(response))
  }
  return username
}

/**
 * Ends the session.
 *
 * @throws Error with a message that can be shown to the user
 */
export async function logOut(): Promise<void> {
  const response = await sendChange('/api/logout')
  if (!response.ok) {
    throw new Error(await errorMessage(response))
  }
}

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
 * Closes a month: saves the final statement. The API refuses to close the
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

/** Loads JSON from the API. */
async function request<T>(url: string): Promise<T> {
  return read<T>(await send(url))
}

/** Sends a JSON body and returns the JSON answer. */
async function post<T>(url: string, body: unknown): Promise<T> {
  return read<T>(
    await sendChange(url, JSON.stringify(body), { 'Content-Type': 'application/json' }),
  )
}

/**
 * Sends a POST with the CSRF token, which proves that the request comes from this page.
 * The API replaces the token at login and logout, so it is asked for a new one when the
 * cookie is missing.
 */
async function sendChange(
  url: string,
  body?: BodyInit,
  headers: Record<string, string> = {},
): Promise<Response> {
  if (!csrfToken()) {
    await send('/api/session')
  }
  return send(url, {
    method: 'POST',
    headers: { ...headers, [CSRF_HEADER]: csrfToken() ?? '' },
    body,
  })
}

/** Reads the CSRF token from its cookie. */
function csrfToken(): string | undefined {
  return document.cookie
    .split('; ')
    .find((cookie) => cookie.startsWith(`${CSRF_COOKIE}=`))
    ?.slice(CSRF_COOKIE.length + 1)
}

/** Sends a request, or throws an error the user can read when there is no answer. */
async function send(url: string, init?: RequestInit): Promise<Response> {
  try {
    return await fetch(url, init)
  } catch {
    throw new Error(UNREACHABLE)
  }
}

/** Returns the JSON of an answer, or throws an error that explains what failed. */
async function read<T>(response: Response): Promise<T> {
  if (response.status === 401) {
    loggedOutListener?.()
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
