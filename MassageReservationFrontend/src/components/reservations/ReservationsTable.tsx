import { memo, useMemo, useState } from 'react'
import { CalendarClock, Pencil } from 'lucide-react'
import { Badge } from '../ui/Badge'
import { reservationStatusTone } from '../../lib/reservationStatus'
import { EmptyState } from '../ui/EmptyState'
import { Button } from '../ui/Button'
import { titleCase, formatDateTime, formatCurrency } from '../../lib/format'
import { useDebounce } from '../../hooks/useDebounce'
import type { Reservation } from '../../types/reservation'

interface ReservationsTableProps {
  reservations: Reservation[]
  onStatusChange?: (reservation: Reservation) => void
}

export const ReservationsTable = memo(function ReservationsTable({
  reservations,
  onStatusChange,
}: ReservationsTableProps) {
  const [search, setSearch] = useState('')
  const debouncedSearch = useDebounce(search, 250)

  const filtered = useMemo(() => {
    const term = debouncedSearch.trim().toLowerCase()
    if (!term) return reservations
    return reservations.filter((reservation) =>
      reservation.folio.toLowerCase().includes(term),
    )
  }, [reservations, debouncedSearch])

  if (reservations.length === 0) {
    return (
      <EmptyState
        icon={CalendarClock}
        title="Sin reservaciones"
        description="Aún no hay reservaciones para mostrar."
      />
    )
  }

  return (
    <div>
      <div className="mb-4">
        <input
          type="search"
          value={search}
          onChange={(event) => setSearch(event.target.value)}
          placeholder="Buscar por folio…"
          aria-label="Buscar reservación"
          className="h-10 w-full max-w-xs rounded-lg border border-slate-300 bg-white px-3 text-sm shadow-sm focus:border-teal-500 focus:outline-none focus:ring-2 focus:ring-teal-100 dark:border-slate-400 dark:bg-slate-200 dark:text-slate-100 dark:placeholder:text-slate-500 dark:focus:border-teal-400 dark:focus:ring-teal-500/20"
        />
      </div>

      <div className="overflow-x-auto">
        <table className="w-full text-sm">
          <thead>
            <tr className="border-b border-slate-200 text-left text-xs uppercase tracking-wider text-slate-400">
              <th className="px-4 py-3">Folio</th>
              <th className="px-4 py-3">Inicio</th>
              <th className="px-4 py-3">Fin</th>
              <th className="px-4 py-3">Total</th>
              <th className="px-4 py-3">Estado</th>
              {onStatusChange && <th className="px-4 py-3 text-right">Acciones</th>}
            </tr>
          </thead>
          <tbody>
            {filtered.map((reservation) => (
              <tr
                key={reservation.reservationId}
                className="border-b border-slate-100 transition-colors last:border-0 hover:bg-slate-50"
              >
                <td className="px-4 py-3 font-medium text-slate-800">{reservation.folio}</td>
                <td className="px-4 py-3 text-slate-600">
                  {formatDateTime(reservation.scheduledStartAtLocal)}
                </td>
                <td className="px-4 py-3 text-slate-600">
                  {formatDateTime(reservation.scheduledEndAtLocal)}
                </td>
                <td className="px-4 py-3 font-medium text-slate-700">
                  {formatCurrency(reservation.totalPrice)}
                </td>
                <td className="px-4 py-3">
                  <Badge tone={reservationStatusTone(reservation.reservationStatusCode)}>
                    {titleCase(reservation.reservationStatusCode)}
                  </Badge>
                </td>
                {onStatusChange && (
                  <td className="px-4 py-3 text-right">
                    <Button
                      variant="outline"
                      size="sm"
                      icon={<Pencil className="size-3.5" />}
                      onClick={() => onStatusChange(reservation)}
                    >
                      Cambiar estado
                    </Button>
                  </td>
                )}
              </tr>
            ))}
          </tbody>
        </table>
      </div>

      {filtered.length === 0 && (
        <p className="py-6 text-center text-sm text-slate-400">
          No se encontraron resultados para «{debouncedSearch}».
        </p>
      )}
    </div>
  )
})
