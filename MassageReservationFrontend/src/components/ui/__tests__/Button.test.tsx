import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { describe, expect, it, vi } from 'vitest'
import { Button } from '../Button'

describe('Button', () => {
  it('renders its children', () => {
    render(<Button>Guardar</Button>)
    expect(screen.getByRole('button', { name: 'Guardar' })).toBeInTheDocument()
  })

  it('applies the default primary variant styles', () => {
    render(<Button>Guardar</Button>)
    const button = screen.getByRole('button')
    expect(button).toHaveClass('bg-teal-600')
  })

  it('applies an outline variant when requested', () => {
    render(<Button variant="outline">Cancelar</Button>)
    expect(screen.getByRole('button')).toHaveClass('border')
  })

  it('invokes the click handler', async () => {
    const onClick = vi.fn()
    const user = userEvent.setup()
    render(<Button onClick={onClick}>Aceptar</Button>)

    await user.click(screen.getByRole('button'))

    expect(onClick).toHaveBeenCalledTimes(1)
  })

  it('disables the button while loading and renders a spinner', () => {
    render(<Button loading>Procesando</Button>)
    const button = screen.getByRole('button')
    expect(button).toBeDisabled()
    expect(button.querySelector('.animate-spin')).toBeInTheDocument()
  })

  it('is disabled when the disabled prop is set', () => {
    render(<Button disabled>Bloqueado</Button>)
    expect(screen.getByRole('button')).toBeDisabled()
  })
})