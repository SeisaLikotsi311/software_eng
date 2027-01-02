import type { CommissionStatement } from '../api/types.ts'
import { formatCode, formatMoney, formatMonth } from '../format.ts'

interface StatementViewProps {
  statement: CommissionStatement
}

/**
 * Shows a finished statement, ending with how the total was reached.
 *
 * This is the web version of the Java `StatementPrinter`. Every amount comes from
 * the API; nothing is calculated here.
 */
export function StatementView({ statement }: StatementViewProps) {
  return (
    <article className="statement">
      <header>
        <h2>{statement.salespersonName}</h2>
        <p>{formatMonth(statement.month)}</p>
      </header>

      <dl>
        <Row label="Plan" value={formatCode(statement.planCode)} />
        <Row label="Deals" value={String(statement.dealCount)} />
        <Row label="Revenue" value={formatMoney(statement.revenue)} />
      </dl>

      <dl className="payout">
        <Row label="Base commission" value={formatMoney(statement.baseCommission)} />
        <Row label="Bonuses" value={formatMoney(statement.bonuses)} />
        <Row label="Total payout" value={formatMoney(statement.totalPayout)} className="total" />
      </dl>
    </article>
  )
}

/** One label and value in a statement. */
function Row({ label, value, className }: { label: string; value: string; className?: string }) {
  return (
    <div className={className}>
      <dt>{label}</dt>
      <dd>{value}</dd>
    </div>
  )
}
