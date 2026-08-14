import { useState } from 'react'
import { CalendarDays } from 'lucide-react'
import { useQuery } from '@tanstack/react-query'
import { useAuthStore } from '../../store/authStore'
import { hasPermission } from '../../lib/permissions'
import { PERMISSIONS } from '../../lib/permissions'
import { listMyReservations } from '../../api/reservations'
import { getErrorMessage } from '../../lib/api'
import { PageHeader } from '../../components/ui/PageHeader'
import { Card, CardBody } from '../../components/ui/Card'
import { ReservationsTable } from '../../components/reservations/ReservationsTable'
import { StatusChangeModal } from '../../components/reservations/StatusChangeModal'
import { TableSkeleton } from '../../components/ui/Skeleton'
import { AlertBanner } from '../../components/ui/AlertBanner'
import type { Reservation } from '../../types/reservation'

export function ReservationsPage() {
  const session = useAuthStore((state) => state.session)
  const canCancel = hasPermission(session?.permissions, PERMISSIONS.RESERVATIONS_CANCEL)
  const canReschedule = hasPermission(session?.permissions, PERMISSIONS.RESERVATIONS_RESCHEDULE)
  const canChange = canCancel || canReschedule

  const { data, error, isLoading, refetch } = useQuery({
    queryKey: ['myReservations'],
    queryFn: listMyReservations,
  })
  const [selected, setSelected] = useState<Reservation | null>(null)

  return (
    <div className="space-y-6">
      <PageHeader
        title="Mis Reservaciones"
        description="Consulta y gestiona tus reservaciones."
        icon={<CalendarDays className="size-5" />}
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
              onStatusChange={canChange ? setSelected : undefined}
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
