/** Functions that turn API values into text for the page. They never change an amount. */

const MONEY = new Intl.NumberFormat('en-US', {
  minimumFractionDigits: 2,
  maximumFractionDigits: 2,
})

const MONTH = new Intl.DateTimeFormat('en-GB', {
  month: 'long',
  year: 'numeric',
  timeZone: 'UTC',
})

/** Uses the time zone of the person looking at the page. */
const DATE_TIME = new Intl.DateTimeFormat('en-GB', { dateStyle: 'medium', timeStyle: 'short' })

/** Formats an amount with two decimals, such as `6,340.00`. */
export function formatMoney(amount: number): string {
  return MONEY.format(amount)
}

/** Formats `2026-12` as `December 2026`. UTC stops time zones from shifting the month. */
export function formatMonth(month: string): string {
  return MONTH.format(new Date(`${month}-01T00:00:00Z`))
}

/** Formats an ISO time as a local date and time, such as `2 Jan 2027, 12:15`. */
export function formatDateTime(time: string): string {
  return DATE_TIME.format(new Date(time))
}

/**
 * Turns a code into a label: `NEW_LOGO` becomes `New logo`. Labels are derived, not
 * listed, so a plan or bonus added in Java appears here without a frontend change.
 */
export function formatCode(code: string): string {
  const words = code.toLowerCase().replaceAll('_', ' ')
  return words.charAt(0).toUpperCase() + words.slice(1)
}
