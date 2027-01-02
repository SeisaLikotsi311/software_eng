import { useState, type FormEvent } from 'react'
import type { NewSalesperson, Salesperson } from '../api/types.ts'
import { formatCode } from '../format.ts'
import { useSubmit } from '../useSubmit.ts'
import { FormResult } from './FormResult.tsx'

interface SalespersonFormProps {
  /** Valid plan codes, loaded from the API. */
  plans: string[]
  /** Stores the person and returns them. Throws an error the user can read. */
  onAdd: (person: NewSalesperson) => Promise<Salesperson>
}

/** Adds a salesperson. The API checks the values, so the rules are the same everywhere. */
export function SalespersonForm({ plans, onAdd }: SalespersonFormProps) {
  const [name, setName] = useState('')
  const [planCode, setPlanCode] = useState(plans[0])
  /** Kept as text while typing, and converted when the form is sent. */
  const [quota, setQuota] = useState('')
  const { busy, error, success, submit } = useSubmit()

  /** Sends the person, then empties the form for the next one. */
  function handleSubmit(event: FormEvent) {
    event.preventDefault()
    submit(async () => {
      const added = await onAdd({ name, planCode, monthlyQuota: Number(quota) })
      setName('')
      setQuota('')
      return `Added ${added.name}.`
    })
  }

  return (
    <form className="form" onSubmit={handleSubmit}>
      <label className="field">
        <span>Name</span>
        <input required value={name} onChange={(event) => setName(event.target.value)} />
      </label>

      <label className="field">
        <span>Plan</span>
        <select value={planCode} onChange={(event) => setPlanCode(event.target.value)}>
          {plans.map((code) => (
            <option key={code} value={code}>
              {formatCode(code)}
            </option>
          ))}
        </select>
      </label>

      <label className="field">
        <span>Monthly quota</span>
        <input
          type="number"
          required
          min="0.01"
          step="0.01"
          value={quota}
          onChange={(event) => setQuota(event.target.value)}
        />
      </label>

      <button type="submit" disabled={busy}>
        {busy ? 'Adding…' : 'Add salesperson'}
      </button>
      <FormResult error={error} success={success} />
    </form>
  )
}
