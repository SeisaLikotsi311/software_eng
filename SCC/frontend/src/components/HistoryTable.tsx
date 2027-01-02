import type { SavedStatement } from '../api/types.ts'
import { formatCode, formatDateTime, formatMoney, formatMonth } from '../format.ts'

interface HistoryTableProps {
  /** Saved statements in the order they should appear. */
  history: SavedStatement[]
}

/** Lists saved statements. Like `StatementView`, it displays amounts as the API sent them. */
export function HistoryTable({ history }: HistoryTableProps) {
  if (history.length === 0) {
    return <p className="empty">No statements have been saved yet.</p>
  }
  return (
    // Scrolls sideways on narrow screens. tabIndex lets keyboard users scroll it too.
    <div className="table-scroll" role="region" aria-label="Saved statements table" tabIndex={0}>
      <table>
        <thead>
          <tr>
            <th scope="col">Saved</th>
            <th scope="col">Salesperson</th>
            <th scope="col">Month</th>
            <th scope="col">Plan</th>
            <th scope="col" className="amount">Base</th>
            <th scope="col" className="amount">Bonuses</th>
            <th scope="col" className="amount">Total payout</th>
          </tr>
        </thead>
        <tbody>
          {history.map(({ id, createdAt, statement }) => (
            <tr key={id}>
              <td>{formatDateTime(createdAt)}</td>
              <td>{statement.salespersonName}</td>
              <td>{formatMonth(statement.month)}</td>
              <td>{formatCode(statement.planCode)}</td>
              <td className="amount">{formatMoney(statement.baseCommission)}</td>
              <td className="amount">{formatMoney(statement.bonuses)}</td>
              <td className="amount total">{formatMoney(statement.totalPayout)}</td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  )
}
