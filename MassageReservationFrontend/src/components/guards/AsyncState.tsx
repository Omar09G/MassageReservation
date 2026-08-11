import type { ReactNode } from 'react'
import { AlertBanner } from '../ui/AlertBanner'
import { Spinner } from '../ui/Spinner'

interface AsyncStateProps {
  loading: boolean
  error?: string | null
  onRetry?: () => void
  children: ReactNode
}

export function AsyncState({ loading, error, onRetry, children }: AsyncStateProps) {
  if (loading) {
    return (
      <div className="py-8">
        <Spinner />
      </div>
    )
  }
  if (error) {
    return (
      <div className="mx-auto max-w-lg py-8">
        <AlertBanner
          tone="error"
          title="No se pudo completar la operación"
          message={error}
        />
        {onRetry && (
          <div className="mt-4 text-center">
            <button
              type="button"
              onClick={onRetry}
              className="text-sm font-medium text-teal-600 hover:text-teal-700"
            >
              Reintentar
            </button>
          </div>
        )}
      </div>
    )
  }
  return <>{children}</>
}
