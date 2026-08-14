import type { ReactNode } from 'react'
import { AlertBanner } from '../ui/AlertBanner'
import { Spinner } from '../ui/Spinner'

export function PageLoading() {
  return (
    <div className="flex min-h-screen items-center justify-center bg-slate-100">
      <div className="flex flex-col items-center gap-3">
        <Spinner />
        <p className="text-sm text-slate-500">Cargando…</p>
      </div>
    </div>
  )
}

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
              className="text-sm font-medium text-teal-600 hover:text-teal-700 dark:text-teal-400 dark:hover:text-teal-300"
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
