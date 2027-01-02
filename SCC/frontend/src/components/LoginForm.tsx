import { useState, type FormEvent } from 'react'
import { FormResult } from './FormResult.tsx'

interface LoginFormProps {
  /** Logs in. Throws an error the user can read when that fails. */
  onLogIn: (username: string, password: string) => Promise<void>
}

/**
 * Asks for the username and password. The `autoComplete` values let password managers
 * fill them in.
 */
export function LoginForm({ onLogIn }: LoginFormProps) {
  const [username, setUsername] = useState('')
  const [password, setPassword] = useState('')
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState<string | null>(null)

  /**
   * Sends the login. When it succeeds the page replaces this form, so only a failure
   * needs handling: the password is cleared and the username stays.
   */
  async function handleSubmit(event: FormEvent) {
    event.preventDefault()
    setBusy(true)
    setError(null)
    try {
      await onLogIn(username, password)
    } catch (problem) {
      setError((problem as Error).message)
      setPassword('')
      setBusy(false)
    }
  }

  return (
    <form className="form login" onSubmit={handleSubmit}>
      <label className="field">
        <span>Username</span>
        <input
          required
          autoComplete="username"
          value={username}
          onChange={(event) => setUsername(event.target.value)}
        />
      </label>

      <label className="field">
        <span>Password</span>
        <input
          type="password"
          required
          autoComplete="current-password"
          value={password}
          onChange={(event) => setPassword(event.target.value)}
        />
      </label>

      <button type="submit" disabled={busy}>
        {busy ? 'Logging in…' : 'Log in'}
      </button>
      <FormResult error={error} success={null} />
    </form>
  )
}
