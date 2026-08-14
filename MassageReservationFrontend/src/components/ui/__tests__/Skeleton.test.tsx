import { render, screen } from '@testing-library/react'
import { describe, expect, it } from 'vitest'
import { TableSkeleton } from '../Skeleton'

describe('TableSkeleton', () => {
  it('renders the default number of rows', () => {
    const { container } = render(<TableSkeleton />)
    const rows = container.querySelectorAll('[aria-hidden="true"]')
    expect(rows).toHaveLength(1 + 6 * 5)
    expect(screen.getByRole('status')).toHaveAttribute('aria-label', 'Cargando tabla')
  })

  it('renders a custom number of rows and columns', () => {
    const { container } = render(<TableSkeleton rows={3} columns={4} />)
    const rows = container.querySelectorAll('[aria-hidden="true"]')
    expect(rows).toHaveLength(1 + 3 * 4)
  })
})
