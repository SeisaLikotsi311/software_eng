import { useState, type FormEvent } from 'react'
import type { Options, StatementRequest } from '../api/types.ts'
import { formatCode, formatMoney } from '../format.ts'

/** Month of the deals in `seed.sql`, so the sample data shows up straight away. */
const SAMPLE_MONTH = '2026-12'

interface CommissionFormProps {
  /** Choices loaded from the API. Must contain at least one salesperson. */
  options: Options
  /** Id of the person selected on the page, shared with the deal form. */
  salespersonId: string
  onSalespersonChange: (id: string) => void
  /** True while a calculation is running. */
  busy: boolean
  /** Called with the user's choices when they press Preview. */
  onSubmit: (request: StatementRequest) => void
}

/**
 * Collects the choices for one calculation.
 *
 * It only reports what was chosen. It does not call the API or know any commission
 * rules, which stay in the Java code.
 */
export function CommissionForm({
  options,
  salespersonId,
  onSalespersonChange,
  busy,
  onSubmit,
}: CommissionFormProps) {
  const [month, setMonth] = useState(SAMPLE_MONTH)
  /** An empty string means the salesperson's own plan. */
  const [planCode, setPlanCode] = useState('')
  const [bonuses, setBonuses] = useState<string[]>([])

  const salesperson = options.salespeople.find((person) => person.id === salespersonId)

  /** Switches one bonus on or off. */
  function toggleBonus(code: string) {
    setBonuses((current) =>
      current.includes(code) ? current.filter((other) => other !== code) : [...current, code],
    )
  }

  /** Stops the browser from reloading the page, then reports the choices. */
  function handleSubmit(event: FormEvent) {
    event.preventDefault()
    onSubmit({ salespersonId, month, planCode: planCode || null, bonuses })
  }

  return (
    <form className="form" onSubmit={handleSubmit}>
      <div className="field">
        <label htmlFor="salesperson">Salesperson</label>
        <select
          id="salesperson"
          aria-describedby="quota"
          value={salespersonId}
          onChange={(event) => onSalespersonChange(event.target.value)}
        >
          {options.salespeople.map((person) => (
            <option key={person.id} value={person.id}>
              {person.name}
            </option>
          ))}
        </select>
        {/* Outside the label, so screen readers treat it as a hint and not as the name. */}
        {salesperson && (
          <small id="quota">Monthly quota: {formatMoney(salesperson.monthlyQuota)}</small>
        )}
      </div>

      <label className="field">
        <span>Month</span>
        {/* Browsers without a month picker show a text box, so the format is checked too. */}
        <input
          type="month"
          required
          pattern="[0-9]{4}-(0[1-9]|1[0-2])"
          placeholder="YYYY-MM"
          title="Use the format YYYY-MM, for example 2026-12"
          value={month}
          onChange={(event) => setMonth(event.target.value)}
        />
      </label>

      <label className="field">
        <span>Commission plan</span>
        <select value={planCode} onChange={(event) => setPlanCode(event.target.value)}>
          <option value="">
            Own plan{salesperson && ` (${formatCode(salesperson.planCode)})`}
          </option>
          {options.plans.map((code) => (
            <option key={code} value={code}>
              {formatCode(code)}
            </option>
          ))}
        </select>
      </label>

      <fieldset className="field">
        <legend>Bonuses</legend>
        {options.bonuses.map((code) => (
          <label key={code} className="check">
            <input
              type="checkbox"
              checked={bonuses.includes(code)}
              onChange={() => toggleBonus(code)}
            />
            {formatCode(code)}
          </label>
        ))}
      </fieldset>

      <button type="submit" disabled={busy}>
        {busy ? 'Working…' : 'Preview statement'}
      </button>
    </form>
  )
}
