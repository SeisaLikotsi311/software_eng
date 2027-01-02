interface FormResultProps {
  error: string | null
  success: string | null
}

/** Shows how the last submit went. Screen readers announce either message. */
export function FormResult({ error, success }: FormResultProps) {
  if (error) {
    return (
      <p className="result failed" role="alert">
        {error}
      </p>
    )
  }
  return success && <output className="result">{success}</output>
}
