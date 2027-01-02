import { useState } from 'react'

/**
 * Runs a form's request and keeps track of how it went. The forms that add data share
 * it, so they all prevent double submits and report results in the same way.
 */
export function useSubmit() {
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState<string | null>(null)
  const [success, setSuccess] = useState<string | null>(null)

  /**
   * Runs one request.
   *
   * @param action sends the request and returns the message to show when it succeeds
   */
  async function submit(action: () => Promise<string>) {
    setBusy(true)
    setError(null)
    setSuccess(null)
    try {
      setSuccess(await action())
    } catch (problem) {
      setError((problem as Error).message)
    } finally {
      setBusy(false)
    }
  }

  return { busy, error, success, submit }
}
