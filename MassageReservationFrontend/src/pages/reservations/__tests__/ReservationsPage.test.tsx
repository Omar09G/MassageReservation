import { render, screen, waitFor } from '@testing-library/react'
import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { describe, expect, it, vi } from 'vitest'
import { ReservationsPage } from '../ReservationsPage'
import { useAuthStore } from '../../../store/authStore'
import type { Reservation } from '../../../types/reservation'

vi.mock('../../../api/reservations', () => ({
  listMyReservations: vi.fn(),
}))

import { listMyReservations } from '../../../api/reservations'

const session = {
  accessToken: 'token',
  refreshToken: 'refresh',
  userId: 1,
  email: 'cliente@test.com',
  userType: 'CUSTOMER',
  roles: ['ROLE_CUSTOMER'],
  permissions: ['RESERVATIONS.VIEW_OWN'],
}

function makeReservation(id: number): Reservation {
  return {
    reservationId: id,
    folio: `F-00${id}`,
    reservationStatusCode: 'SCHEDULED',
    scheduledStartAtLocal: '2026-08-13T10:00:00',
    scheduledEndAtLocal: '2026-08-13T11:00:00',
    totalPrice: 450,
  } as Reservation
}

function renderPage() {
  const queryClient = new QueryClient({
    defaultOptions: { queries: { retry: false } },
  })
  return render(
    <QueryClientProvider client={queryClient}>
      <ReservationsPage />
    </QueryClientProvider>,
  )
}

describe('ReservationsPage', () => {
  it('shows the table skeleton while loading', () => {
    vi.mocked(listMyReservations).mockReturnValue(new Promise(() => undefined))
    useAuthStore.setState({ session })
    renderPage()
    expect(screen.getByRole('status', { name: 'Cargando tabla' })).toBeInTheDocument()
  })

  it('renders reservations returned by the query', async () => {
    vi.mocked(listMyReservations).mockResolvedValue([makeReservation(1), makeReservation(2)])
    useAuthStore.setState({ session })
    renderPage()

    expect(await screen.findByText('F-001')).toBeInTheDocument()
    expect(screen.getByText('F-002')).toBeInTheDocument()
  })

  it('shows an error banner when the query fails', async () => {
    vi.mocked(listMyReservations).mockRejectedValue(new Error('Red caída'))
    useAuthStore.setState({ session })
    renderPage()

    expect(
      await screen.findByText('No se pudieron cargar las reservaciones'),
    ).toBeInTheDocument()
    expect(await screen.findByText('Red caída')).toBeInTheDocument()
  })

  it('does not offer status change actions without permissions', async () => {
    vi.mocked(listMyReservations).mockResolvedValue([makeReservation(1)])
    useAuthStore.setState({ session })
    renderPage()

    await waitFor(() => expect(screen.getByText('F-001')).toBeInTheDocument())
    expect(
      screen.queryByRole('button', { name: 'Cambiar estado' }),
    ).not.toBeInTheDocument()
  })
})
