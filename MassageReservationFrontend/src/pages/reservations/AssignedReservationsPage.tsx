import { useState } from 'react'
import { CalendarClock } from 'lucide-react'
import { useQuery } from '@tanstack/react-query'
import { listAssignedReservations } from '../../api/reservations'
import { getErrorMessage } from '../../lib/api'
import { PageHeader } from '../../components/ui/PageHeader'
import { Card, CardBody } from '../../components/ui/Card'
import { ReservationsTable } from '../../components/reservations/ReservationsTable'
import { StatusChangeModal } from '../../components/reservations/StatusChangeModal'
import { TableSkeleton } from '../../components/ui/Skeleton'
import { AlertBanner } from '../../components/ui/AlertBanner'
import type { Reservation } from '../../types/reservation'

export function AssignedReservationsPage() {
  const { data, error, isLoading, refetch } = useQuery({
    queryKey: ['assignedReservations'],
    queryFn: listAssignedReservations,
  })
  const [selected, setSelected] = useState<Reservation | null>(null)

  return (
    <div className="space-y-6">
      <PageHeader
        title="Reservaciones Asignadas"
        description="Reservaciones que requieren tu atención como masajista."
        icon={<CalendarClock className="size-5" />}
      />

      <Card>
        <CardBody>
          {isLoading ? (
            <TableSkeleton rows={6} columns={5} />
          ) : error ? (
            <AlertBanner
              tone="error"
              title="No se pudieron cargar las reservaciones"
              message={getErrorMessage(error)}
            />
          ) : (
            <ReservationsTable
              reservations={data ?? []}
              onStatusChange={setSelected}
            />
          )}
        </CardBody>
      </Card>

      {selected && (
        <StatusChangeModal
          reservation={selected}
          open
          onClose={() => setSelected(null)}
          onSuccess={() => void refetch()}
        />
      )}
    </div>
  )
}
