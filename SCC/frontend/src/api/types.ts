/**
 * The shapes of the JSON exchanged with the Java API.
 * They must match the Java records named in each comment.
 */

/** One person who can be paid. Matches `Salesperson`. */
export interface Salesperson {
  id: string
  name: string
  /** Code of the plan stored for this person, such as `TIERED`. */
  planCode: string
  monthlyQuota: number
}

/** The user's choices. Matches `StatementRequest`. */
export interface StatementRequest {
  salespersonId: string
  /** Month to close, written as `2026-12`. */
  month: string
  /** Plan to use, or `null` for the salesperson's own plan. */
  planCode: string | null
  /** Codes of the bonuses to apply. */
  bonuses: string[]
}

/** A finished payout. Matches `CommissionStatement`. */
export interface CommissionStatement {
  salespersonId: string
  salespersonName: string
  planCode: string
  month: string
  dealCount: number
  revenue: number
  baseCommission: number
  bonuses: number
  totalPayout: number
}

/** A statement stored in the database. Matches `SavedStatement`. */
export interface SavedStatement {
  id: number
  /** When it was saved, as an ISO time in UTC. */
  createdAt: string
  statement: CommissionStatement
}

/** Everything the form needs before it can be shown. */
export interface Options {
  salespeople: Salesperson[]
  plans: string[]
  bonuses: string[]
}
