import { useEffect, useState } from 'react'
import { createStatement, loadHistory, loadOptions } from './api/client.ts'
import type {
  CommissionStatement,
  Options,
  SavedStatement,
  StatementRequest,
} from './api/types.ts'
import { CommissionForm } from './components/CommissionForm.tsx'
import { HistoryTable } from './components/HistoryTable.tsx'
import { StatementView } from './components/StatementView.tsx'

/**
 * The whole page: the form, the statement it produces, and the saved statements below.
 *
 * App keeps the state and calls the API. The components only display what they
 * are given, much as `PayoutService` coordinates classes that each do one job.
 */
export default function App() {
  const [options, setOptions] = useState<Options | null>(null)
  const [statement, setStatement] = useState<CommissionStatement | null>(null)
  const [error, setError] = useState<string | null>(null)
  const [busy, setBusy] = useState(false)
  const [history, setHistory] = useState<SavedStatement[] | null>(null)
  /** Kept apart from `error`, so a history problem does not hide the form. */
  const [historyError, setHistoryError] = useState<string | null>(null)
  /** Increased after each calculation, which loads the history again. */
  const [savedCount, setSavedCount] = useState(0)
  /** Increased by Try again, which makes the effects below run once more. */
  const [attempt, setAttempt] = useState(0)

  // Load the form's choices when the page opens, and again after each retry.
  useEffect(() => {
    let current = true
    loadOptions()
      .then((loaded) => current && setOptions(loaded))
      .catch((problem: Error) => current && setError(problem.message))
    // Ignore an answer that arrives after the page has moved on.
    return () => {
      current = false
    }
  }, [attempt])

  // Load the history when the page opens, after each retry, and after each calculation.
  useEffect(() => {
    let current = true
    loadHistory()
      .then((loaded) => {
        if (current) {
          setHistory(loaded)
          setHistoryError(null)
        }
      })
      .catch((problem: Error) => current && setHistoryError(problem.message))
    return () => {
      current = false
    }
  }, [attempt, savedCount])

  /** Clears the error and loads everything again. */
  function retry() {
    setError(null)
    setAttempt((count) => count + 1)
  }

  /**
   * Calculates a statement. The old one is removed first, so a failed calculation
   * cannot leave an earlier result looking like the new one.
   */
  async function calculate(request: StatementRequest) {
    setBusy(true)
    setError(null)
    setStatement(null)
    try {
      setStatement(await createStatement(request))
      setSavedCount((count) => count + 1)
    } catch (problem) {
      setError((problem as Error).message)
    } finally {
      setBusy(false)
    }
  }

  return (
    <main>
      <h1>Sales Commission Calculator</h1>

      {error && (
        <div className="error" role="alert">
          <p>{error}</p>
          {!options && (
            <button type="button" onClick={retry}>
              Try again
            </button>
          )}
        </div>
      )}

      {!options && !error && <p>Loading…</p>}

      {options?.salespeople.length === 0 && (
        <p>There are no salespeople yet. Run seed.sql to add the sample data.</p>
      )}

      {options && options.salespeople.length > 0 && (
        <div className="layout">
          <CommissionForm options={options} busy={busy} onSubmit={calculate} />
          {/* Screen readers announce the statement when it appears. */}
          <section aria-label="Statement" aria-live="polite">
            {statement ? (
              <StatementView statement={statement} />
            ) : (
              <p className="empty">
                {busy ? 'Calculating…' : 'The statement appears here. Each calculation is saved.'}
              </p>
            )}
          </section>
        </div>
      )}

      {options && (
        <section className="history" aria-labelledby="history-heading">
          <h2 id="history-heading">Saved statements</h2>
          {historyError && (
            <div className="error" role="alert">
              <p>{historyError}</p>
              <button type="button" onClick={retry}>
                Try again
              </button>
            </div>
          )}
          {!history && !historyError && <p>Loading…</p>}
          {history && !historyError && <HistoryTable history={history} />}
        </section>
      )}
    </main>
  )
}
