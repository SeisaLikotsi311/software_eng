import type { CommissionStatement } from '../api/types.ts'
import { FormResult } from './FormResult.tsx'
import { StatementView } from './StatementView.tsx'

interface StatementPanelProps {
  statement: CommissionStatement
  /** False for a preview, true once the month is closed with this statement. */
  closed: boolean
  /** True while the page is waiting for the API. */
  busy: boolean
  /** Why closing failed, or `null`. */
  error: string | null
  onClose: () => void
}

/**
 * Shows a statement and says whether it is only a preview. Closing starts from here, so
 * the user always sees the amount before it becomes final.
 */
export function StatementPanel({ statement, closed, busy, error, onClose }: StatementPanelProps) {
  return (
    <>
      <p className="status">
        {closed ? 'Month closed. The statement is saved.' : 'Preview, not saved'}
      </p>
      <StatementView statement={statement} />
      {!closed && (
        <div className="close-month">
          <p>Closing makes this statement final and saves it. It can only be done once.</p>
          {/* Disabled while busy, so a double click sends one request. */}
          <button type="button" disabled={busy} onClick={onClose}>
            {busy ? 'Working…' : 'Close month'}
          </button>
          <FormResult error={error} success={null} />
        </div>
      )}
    </>
  )
}
