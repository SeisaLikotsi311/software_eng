import { useState, type FormEvent } from 'react'
import type { Deal, NewDeal, Salesperson } from '../api/types.ts'
import { formatMoney } from '../format.ts'
import { useSubmit } from '../useSubmit.ts'
import { FormResult } from './FormResult.tsx'

interface DealFormProps {
  salespeople: Salesperson[]
  /** Id of the person selected on the page, shared with the calculation form. */
  salespersonId: string
  onSalespersonChange: (id: string) => void
  /** Stores the deal and returns it. Throws an error the user can read. */
  onAdd: (deal: NewDeal) => Promise<Deal>
}

/** Adds a deal. The API runs the checks, so the rules are the same everywhere. */
export function DealForm({
  salespeople,
  salespersonId,
  onSalespersonChange,
  onAdd,
}: DealFormProps) {
  const [product, setProduct] = useState('')
  /** Kept as text while typing, and converted when the form is sent. */
  const [amount, setAmount] = useState('')
  const [closeDate, setCloseDate] = useState('')
  const [newLogo, setNewLogo] = useState(false)
  const { busy, error, success, submit } = useSubmit()

  /** Sends the deal, then empties the form. The date stays, for entering several deals. */
  function handleSubmit(event: FormEvent) {
    event.preventDefault()
    const person = salespeople.find(({ id }) => id === salespersonId)
    submit(async () => {
      const added = await onAdd({
        salespersonId,
        product,
        amount: Number(amount),
        closeDate,
        newLogo,
      })
      setProduct('')
      setAmount('')
      setNewLogo(false)
      return `Added ${added.product}, ${formatMoney(added.amount)}, for ${person?.name}.`
    })
  }

  return (
    <form className="form" onSubmit={handleSubmit}>
      <label className="field">
        <span>Closed by</span>
        <select value={salespersonId} onChange={(event) => onSalespersonChange(event.target.value)}>
          {salespeople.map((person) => (
            <option key={person.id} value={person.id}>
              {person.name}
            </option>
          ))}
        </select>
      </label>

      <label className="field">
        <span>Product</span>
        <input required value={product} onChange={(event) => setProduct(event.target.value)} />
      </label>

      <label className="field">
        <span>Amount</span>
        <input
          type="number"
          required
          min="0.01"
          step="0.01"
          value={amount}
          onChange={(event) => setAmount(event.target.value)}
        />
      </label>

      <label className="field">
        <span>Close date</span>
        <input
          type="date"
          required
          value={closeDate}
          onChange={(event) => setCloseDate(event.target.value)}
        />
      </label>

      <label className="check">
        <input
          type="checkbox"
          checked={newLogo}
          onChange={(event) => setNewLogo(event.target.checked)}
        />
        New customer
      </label>

      <button type="submit" disabled={busy}>
        {busy ? 'Adding…' : 'Add deal'}
      </button>
      <FormResult error={error} success={success} />
    </form>
  )
}
