import { render, screen } from '@testing-library/react'
import { describe, expect, it, vi } from 'vitest'
import { ErrorBoundary, DefaultErrorFallback } from '../ErrorBoundary'

function Boom(): never {
  throw new Error('Explosión controlada')
}

describe('ErrorBoundary', () => {
  it('renders children when there is no error', () => {
    render(
      <ErrorBoundary>
        <p>Contenido normal</p>
      </ErrorBoundary>,
    )
    expect(screen.getByText('Contenido normal')).toBeInTheDocument()
  })

  it('renders the default fallback when a child throws', () => {
    const spy = vi.spyOn(console, 'error').mockImplementation(() => undefined)
    render(
      <ErrorBoundary>
        <Boom />
      </ErrorBoundary>,
    )
    expect(screen.getByRole('heading', { name: 'Algo salió mal' })).toBeInTheDocument()
    expect(screen.getByText('Explosión controlada')).toBeInTheDocument()
    spy.mockRestore()
  })

  it('renders a custom fallback when provided', () => {
    const spy = vi.spyOn(console, 'error').mockImplementation(() => undefined)
    render(
      <ErrorBoundary fallback={<p>Fallback personalizado</p>}>
        <Boom />
      </ErrorBoundary>,
    )
    expect(screen.getByText('Fallback personalizado')).toBeInTheDocument()
    spy.mockRestore()
  })

  it('releases the error when the resetKey changes', () => {
    const spy = vi.spyOn(console, 'error').mockImplementation(() => undefined)
    const { rerender } = render(
      <ErrorBoundary resetKey={1}>
        <Boom />
      </ErrorBoundary>,
    )
    expect(screen.getByRole('heading', { name: 'Algo salió mal' })).toBeInTheDocument()

    rerender(
      <ErrorBoundary resetKey={2}>
        <p>Recuperado</p>
      </ErrorBoundary>,
    )
    expect(screen.getByText('Recuperado')).toBeInTheDocument()
    spy.mockRestore()
  })

  it('re-renders children after clicking "Volver a intentar"', () => {
    const spy = vi.spyOn(console, 'error').mockImplementation(() => undefined)
    const { rerender } = render(
      <ErrorBoundary>
        <Boom />
      </ErrorBoundary>,
    )
    const retry = screen.getByRole('button', { name: 'Volver a intentar' })
    retry.click()
    rerender(
      <ErrorBoundary>
        <p>Después del reintento</p>
      </ErrorBoundary>,
    )
    expect(screen.getByText('Después del reintento')).toBeInTheDocument()
    spy.mockRestore()
  })
})

describe('DefaultErrorFallback', () => {
  it('shows a default message and hides the retry button when onReset is missing', () => {
    render(<DefaultErrorFallback />)
    expect(screen.getByText('Ocurrió un error inesperado en la aplicación.')).toBeInTheDocument()
    expect(screen.queryByRole('button', { name: 'Volver a intentar' })).not.toBeInTheDocument()
  })
})
