import { Component, type ErrorInfo, type ReactNode } from 'react'

interface ErrorBoundaryProps {
  children: ReactNode
  fallback?: ReactNode
  resetKey?: string | number | null
}

interface ErrorBoundaryState {
  hasError: boolean
  error: Error | null
}

interface DefaultErrorFallbackProps {
  message?: string
  onReset?: () => void
}

export function DefaultErrorFallback({
  message = 'Ocurrió un error inesperado en la aplicación.',
  onReset,
}: DefaultErrorFallbackProps) {
  return (
    <div className="flex min-h-screen items-center justify-center bg-slate-100 p-6">
      <div className="w-full max-w-md rounded-xl bg-white p-6 text-center shadow-sm ring-1 ring-slate-200 dark:bg-slate-200 dark:ring-slate-300">
        <p className="text-4xl" role="presentation">
          ⚠️
        </p>
        <h2 className="mt-3 text-lg font-semibold text-slate-800">Algo salió mal</h2>
        <p className="mt-2 text-sm text-slate-500">{message}</p>
        {onReset && (
          <button
            type="button"
            onClick={onReset}
            className="mt-4 rounded-lg bg-teal-600 px-4 py-2 text-sm font-medium text-white hover:bg-teal-700"
          >
            Volver a intentar
          </button>
        )}
      </div>
    </div>
  )
}

export class ErrorBoundary extends Component<ErrorBoundaryProps, ErrorBoundaryState> {
  state: ErrorBoundaryState = { hasError: false, error: null }

  static getDerivedStateFromError(error: Error): ErrorBoundaryState {
    return { hasError: true, error }
  }

  componentDidCatch(error: Error, errorInfo: ErrorInfo) {
    console.error('Uncaught render error:', error, errorInfo.componentStack)
  }

  componentDidUpdate(prevProps: ErrorBoundaryProps) {
    if (this.props.resetKey !== prevProps.resetKey && this.state.hasError) {
      this.setState({ hasError: false, error: null })
    }
  }

  private handleReset = () => {
    this.setState({ hasError: false, error: null })
  }

  render() {
    if (this.state.hasError) {
      if (this.props.fallback) return this.props.fallback
      return (
        <DefaultErrorFallback
          message={this.state.error?.message}
          onReset={this.handleReset}
        />
      )
    }
    return this.props.children
  }
}