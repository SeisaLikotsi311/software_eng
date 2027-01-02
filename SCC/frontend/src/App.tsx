import { useEffect, useState } from 'react'
import { loadSession, logIn, logOut, onLoggedOut } from './api/client.ts'
import { Calculator } from './components/Calculator.tsx'
import { LoginForm } from './components/LoginForm.tsx'

/**
 * Decides what to show: the login form, or the calculator once someone is logged in.
 *
 * This only controls what is visible. The API checks the login on every request, so
 * hiding the page is not what protects the data.
 */
export default function App() {
  /** Who is logged in, `null` for nobody, or `undefined` while that is being checked. */
  const [username, setUsername] = useState<string | null | undefined>(undefined)
  const [error, setError] = useState<string | null>(null)
  /** Increased by Try again, which checks the session once more. */
  const [attempt, setAttempt] = useState(0)

  // A reload keeps the session, so ask the API who is logged in when the page opens.
  useEffect(() => {
    let current = true
    loadSession()
      .then((name) => current && setUsername(name))
      .catch((problem: Error) => current && setError(problem.message))
    return () => {
      current = false
    }
  }, [attempt])

  // Return to the login form when any request finds that the session has ended.
  useEffect(
    () =>
      onLoggedOut(() => {
        setUsername(null)
        setError('Your session has ended. Log in again.')
      }),
    [],
  )

  /** Clears the error and checks the session again. */
  function retry() {
    setError(null)
    setAttempt((count) => count + 1)
  }

  /** Logs in and shows the calculator. A failure is shown by the form. */
  async function handleLogIn(name: string, password: string) {
    const loggedIn = await logIn(name, password)
    setError(null)
    setUsername(loggedIn)
  }

  /** Logs out. If that fails the user is still logged in, so the page stays open. */
  async function handleLogOut() {
    setError(null)
    try {
      await logOut()
      setUsername(null)
    } catch (problem) {
      setError((problem as Error).message)
    }
  }

  return (
    <main>
      <header className="page-header">
        <h1>Sales Commission Calculator</h1>
        {username && (
          <button type="button" className="quiet" onClick={handleLogOut}>
            Log out {username}
          </button>
        )}
      </header>

      {error && (
        <div className="error" role="alert">
          <p>{error}</p>
          {username === undefined && (
            <button type="button" onClick={retry}>
              Try again
            </button>
          )}
        </div>
      )}

      {username === undefined && !error && <p>Loading…</p>}
      {username === null && <LoginForm onLogIn={handleLogIn} />}
      {username && <Calculator />}
    </main>
  )
}
