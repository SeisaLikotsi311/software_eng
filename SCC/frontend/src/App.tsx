import { useEffect, useState } from 'react'
import {
  closeMonth,
  createDeal,
  createSalesperson,
  loadHistory,
  loadOptions,
  previewStatement,
} from './api/client.ts'
import type {
  CommissionStatement,
  NewSalesperson,
  Options,
  SavedStatement,
  StatementRequest,
} from './api/types.ts'
import { CommissionForm } from './components/CommissionForm.tsx'
import { DealForm } from './components/DealForm.tsx'
import { HistoryTable } from './components/HistoryTable.tsx'
import { SalespersonForm } from './components/SalespersonForm.tsx'
import { StatementPanel } from './components/StatementPanel.tsx'

/** The statement on show, with the choices that produced it. */
interface Result {
  request: StatementRequest
  statement: CommissionStatement
  /** False for a preview, true once the month is closed with this statement. */
  closed: boolean
}

/**
 * The whole page: the calculation form and its statement, the forms that add data, and
 * the saved statements.
 *
 * App keeps the state and calls the API. The components only display what they
 * are given, much as `PayoutService` coordinates classes that each do one job.
 */
export default function App() {
  const [options, setOptions] = useState<Options | null>(null)
  /** The chosen person, or `null` until the user picks one. */
  const [chosenId, setChosenId] = useState<string | null>(null)
  const [result, setResult] = useState<Result | null>(null)
  /** Why closing failed. Shown beside the Close button, with the preview still visible. */
  const [closeError, setCloseError] = useState<string | null>(null)
  const [error, setError] = useState<string | null>(null)
  const [busy, setBusy] = useState(false)
  const [history, setHistory] = useState<SavedStatement[] | null>(null)
  /** Kept apart from `error`, so a history problem does not hide the form. */
  const [historyError, setHistoryError] = useState<string | null>(null)
  /** Increased after each closed month, which loads the history again. */
  const [savedCount, setSavedCount] = useState(0)
  /** Increased by Try again, which makes the effects below run once more. */
  const [attempt, setAttempt] = useState(0)

  /** Starts with the first person on the list. Empty only when there is nobody. */
  const salespersonId = chosenId ?? options?.salespeople[0]?.id ?? ''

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

  // Load the history when the page opens, after each retry, and after each closed month.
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
   * Previews a statement. The old one is removed first, so a failed preview cannot leave
   * an earlier result looking like the new one.
   */
  async function preview(request: StatementRequest) {
    setBusy(true)
    setError(null)
    setCloseError(null)
    setResult(null)
    try {
      setResult({ request, statement: await previewStatement(request), closed: false })
    } catch (problem) {
      setError((problem as Error).message)
    } finally {
      setBusy(false)
    }
  }

  /**
   * Closes the month with the choices that were previewed, even if the form has changed
   * since. Shows the saved statement, in case a deal was added after the preview.
   */
  async function close({ request }: Result) {
    setBusy(true)
    setCloseError(null)
    try {
      setResult({ request, statement: await closeMonth(request), closed: true })
      setSavedCount((count) => count + 1)
    } catch (problem) {
      setCloseError((problem as Error).message)
    } finally {
      setBusy(false)
    }
  }

  /**
   * Adds a salesperson and selects them. The list is updated here instead of loaded
   * again, so a failed reload cannot make a saved person look like an error.
   */
  async function addSalesperson(person: NewSalesperson) {
    const added = await createSalesperson(person)
    setOptions(
      (current) =>
        current && {
          ...current,
          salespeople: [...current.salespeople, added].sort((a, b) =>
            a.name.localeCompare(b.name),
          ),
        },
    )
    setChosenId(added.id)
    return added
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
        <p>There are no salespeople yet. Add the first one below.</p>
      )}

      {options && options.salespeople.length > 0 && (
        <div className="layout">
          <CommissionForm
            options={options}
            salespersonId={salespersonId}
            onSalespersonChange={setChosenId}
            busy={busy}
            onSubmit={preview}
          />
          {/* Screen readers announce the statement when it appears. */}
          <section aria-label="Statement" aria-live="polite">
            {result ? (
              <StatementPanel
                statement={result.statement}
                closed={result.closed}
                busy={busy}
                error={closeError}
                onClose={() => close(result)}
              />
            ) : (
              <p className="empty">
                {busy ? 'Calculating…' : 'The statement appears here. Previewing saves nothing.'}
              </p>
            )}
          </section>
        </div>
      )}

      {options && (
        <div className="additions">
          {options.salespeople.length > 0 && (
            <details>
              <summary>Add a deal</summary>
              <DealForm
                salespeople={options.salespeople}
                salespersonId={salespersonId}
                onSalespersonChange={setChosenId}
                onAdd={createDeal}
              />
            </details>
          )}
          <details>
            <summary>Add a salesperson</summary>
            <SalespersonForm plans={options.plans} onAdd={addSalesperson} />
          </details>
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
