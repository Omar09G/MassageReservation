import {
  Bar,
  BarChart,
  Cell,
  Pie,
  PieChart,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from 'recharts'
import {
  CalendarDays,
  CalendarHeart,
  CalendarPlus,
  ScrollText,
  Users,
} from 'lucide-react'
import { useAuthStore } from '../../store/authStore'
import { useQuery } from '@tanstack/react-query'
import { hasPermission } from '../../lib/permissions'
import { PERMISSIONS } from '../../lib/permissions'
import { getErrorMessage } from '../../lib/api'
import { listUsers } from '../../api/users'
import { listMyReservations, listAssignedReservations } from '../../api/reservations'
import { listAuditEvents } from '../../api/audit'
import { listTherapists } from '../../api/reference'
import { PageHeader } from '../../components/ui/PageHeader'
import { StatCard } from '../../components/ui/StatCard'
import { Card, CardBody, CardHeader } from '../../components/ui/Card'
import { Badge } from '../../components/ui/Badge'
import { reservationStatusTone } from '../../lib/reservationStatus'
import { AsyncState } from '../../components/guards/AsyncState'
import { titleCase } from '../../lib/format'
import type { Reservation } from '../../types/reservation'

const CHART_COLORS = ['#0d9488', '#0f766e', '#14b8a6', '#2dd4bf', '#99f6e4', '#cffafe']

function buildStatusCounts(reservations: Reservation[]) {
  const counts = new Map<string, number>()
  for (const reservation of reservations) {
    counts.set(
      reservation.reservationStatusCode,
      (counts.get(reservation.reservationStatusCode) ?? 0) + 1,
    )
  }
  return Array.from(counts.entries()).map(([name, value]) => ({
    name: titleCase(name),
    value,
  }))
}

function statusChartData(reservations: Reservation[]) {
  const data = buildStatusCounts(reservations)
  return {
    total: reservations.length,
    data,
  }
}

export function DashboardPage() {
  const session = useAuthStore((state) => state.session)
  const isAdmin = hasPermission(session?.permissions, PERMISSIONS.ADMIN_MANAGE_ALL)
  const canCreate = hasPermission(session?.permissions, PERMISSIONS.RESERVATIONS_CREATE)
  const canApprove = hasPermission(session?.permissions, PERMISSIONS.RESERVATIONS_APPROVE)
  const canViewOwn = hasPermission(session?.permissions, PERMISSIONS.RESERVATIONS_VIEW_OWN)

  const users = useQuery({
    queryKey: ['users'],
    queryFn: listUsers,
  })
  const therapists = useQuery({
    queryKey: ['therapists'],
    queryFn: listTherapists,
  })
  const audit = useQuery({
    queryKey: ['auditEvents'],
    queryFn: () => listAuditEvents(0, 500),
  })
  const myReservations = useQuery({
    queryKey: ['myReservations', canViewOwn],
    queryFn: listMyReservations,
    enabled: canViewOwn,
  })
  const assignedReservations = useQuery({
    queryKey: ['assignedReservations', canApprove],
    queryFn: listAssignedReservations,
    enabled: canApprove,
  })

  const reservations: Reservation[] = isAdmin
    ? myReservations.data ?? []
    : [...(myReservations.data ?? []), ...(assignedReservations.data ?? [])]

  const statusChart = statusChartData(reservations)

  const userTypes = new Map<string, number>()
  for (const user of users.data ?? []) {
    userTypes.set(user.userTypeCode, (userTypes.get(user.userTypeCode) ?? 0) + 1)
  }
  const usersByType = Array.from(userTypes.entries()).map(([name, value]) => ({
    name: titleCase(name),
    value,
  }))

  const auditActions = new Map<string, number>()
  for (const event of audit.data ?? []) {
    auditActions.set(event.actionCode, (auditActions.get(event.actionCode) ?? 0) + 1)
  }
  const auditChart = Array.from(auditActions.entries())
    .map(([name, value]) => ({ name, value }))
    .sort((a, b) => b.value - a.value)
    .slice(0, 8)

  return (
    <div className="space-y-6">
      <PageHeader
        title="Dashboard"
        description={`Bienvenido de nuevo, ${session?.email ?? ''}`}
        icon={<CalendarHeart className="size-5" />}
      />

      <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
        {isAdmin && (
          <>
            <StatCard
              title="Usuarios registrados"
              value={users.data?.length ?? 0}
              icon={Users}
            />
            <StatCard
              title="Masajistas activos"
              value={therapists.data?.length ?? 0}
              icon={CalendarPlus}
              iconClassName="bg-emerald-50 text-emerald-600 dark:bg-emerald-950 dark:text-emerald-400"
            />
            <StatCard
              title="Eventos de auditoría"
              value={audit.data?.length ?? 0}
              icon={ScrollText}
              iconClassName="bg-violet-50 text-violet-600 dark:bg-violet-950 dark:text-violet-400"
            />
            <StatCard
              title="Mis reservaciones"
              value={reservations.length}
              icon={CalendarDays}
              iconClassName="bg-sky-50 text-sky-600 dark:bg-sky-950 dark:text-sky-400"
            />
          </>
        )}
        {!isAdmin && (
          <>
            <StatCard
              title="Mis reservaciones"
              value={myReservations.data?.length ?? 0}
              icon={CalendarDays}
            />
            {canApprove && (
              <StatCard
                title="Reservaciones asignadas"
                value={assignedReservations.data?.length ?? 0}
                icon={CalendarPlus}
iconClassName="bg-emerald-50 text-emerald-600 dark:bg-emerald-950 dark:text-emerald-400"
              />
            )}
            {canCreate && (
              <StatCard
                title="Reservaciones creadas"
                value={canCreate ? reservations.length : 0}
                icon={CalendarHeart}
                iconClassName="bg-sky-50 text-sky-600 dark:bg-sky-950 dark:text-sky-400"
              />
            )}
          </>
        )}
      </div>

      <div className="grid gap-6 lg:grid-cols-2">
        <Card>
          <CardHeader>
            <h3 className="font-semibold text-slate-800">Reservaciones por estado</h3>
            <p className="text-xs text-slate-400">Distribución actual</p>
          </CardHeader>
          <CardBody>
            {statusChart.total === 0 ? (
              <p className="py-8 text-center text-sm text-slate-400">
                Aún no hay reservaciones para mostrar.
              </p>
            ) : (
              <ResponsiveContainer width="100%" height={260}>
                <PieChart>
                  <Pie
                    data={statusChart.data}
                    dataKey="value"
                    nameKey="name"
                    innerRadius={55}
                    outerRadius={90}
                    paddingAngle={3}
                    label={(entry) => `${entry.name}`}
                    labelLine={false}
                  >
                    {statusChart.data.map((entry, index) => (
                      <Cell key={entry.name} fill={CHART_COLORS[index % CHART_COLORS.length]} />
                    ))}
                  </Pie>
                  <Tooltip />
                </PieChart>
              </ResponsiveContainer>
            )}
          </CardBody>
        </Card>

        {isAdmin ? (
          <Card>
            <CardHeader>
              <h3 className="font-semibold text-slate-800">Actividad de auditoría</h3>
              <p className="text-xs text-slate-400">Principales acciones registradas</p>
            </CardHeader>
            <CardBody>
              {auditChart.length === 0 ? (
                <p className="py-8 text-center text-sm text-slate-400">
                  Sin actividad de auditoría registrada.
                </p>
              ) : (
                <ResponsiveContainer width="100%" height={260}>
                  <BarChart data={auditChart}>
                    <XAxis dataKey="name" tick={{ fontSize: 10 }} interval={0} angle={-20} textAnchor="end" height={60} />
                    <YAxis allowDecimals={false} tick={{ fontSize: 11 }} />
                    <Tooltip />
                    <Bar dataKey="value" fill="#0d9488" radius={[4, 4, 0, 0]} />
                  </BarChart>
                </ResponsiveContainer>
              )}
            </CardBody>
          </Card>
        ) : (
          <Card>
            <CardHeader>
              <h3 className="font-semibold text-slate-800">Usuarios por tipo</h3>
              <p className="text-xs text-slate-400">Distribución global</p>
            </CardHeader>
            <CardBody>
              {usersByType.length === 0 ? (
                <p className="py-8 text-center text-sm text-slate-400">
                  Sin datos disponibles.
                </p>
              ) : (
                <ResponsiveContainer width="100%" height={260}>
                  <BarChart data={usersByType}>
                    <XAxis dataKey="name" tick={{ fontSize: 11 }} />
                    <YAxis allowDecimals={false} tick={{ fontSize: 11 }} />
                    <Tooltip />
                    <Bar dataKey="value" fill="#0f766e" radius={[4, 4, 0, 0]} />
                  </BarChart>
                </ResponsiveContainer>
              )}
            </CardBody>
          </Card>
        )}
      </div>

      {reservations.length > 0 && (
        <Card>
          <CardHeader>
            <h3 className="font-semibold text-slate-800">Reservaciones recientes</h3>
          </CardHeader>
          <CardBody className="px-0">
            <div className="overflow-x-auto">
              <table className="w-full text-sm">
                <thead>
                  <tr className="border-b border-slate-100 text-left text-xs uppercase tracking-wider text-slate-400">
                    <th className="px-5 py-3">Folio</th>
                    <th className="px-5 py-3">Inicio</th>
                    <th className="px-5 py-3">Fin</th>
                    <th className="px-5 py-3">Total</th>
                    <th className="px-5 py-3">Estado</th>
                  </tr>
                </thead>
                <tbody>
                  {reservations.slice(0, 6).map((reservation) => (
                    <tr key={reservation.reservationId} className="border-b border-slate-50 last:border-0">
                      <td className="px-5 py-3 font-medium text-slate-800">{reservation.folio}</td>
                      <td className="px-5 py-3 text-slate-600">
                        {new Date(reservation.scheduledStartAtLocal).toLocaleString()}
                      </td>
                      <td className="px-5 py-3 text-slate-600">
                        {new Date(reservation.scheduledEndAtLocal).toLocaleString()}
                      </td>
                      <td className="px-5 py-3 text-slate-600">
                        {Number(reservation.totalPrice).toLocaleString('es-MX', {
                          style: 'currency',
                          currency: 'MXN',
                        })}
                      </td>
                      <td className="px-5 py-3">
                        <Badge tone={reservationStatusTone(reservation.reservationStatusCode)}>
                          {titleCase(reservation.reservationStatusCode)}
                        </Badge>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </CardBody>
        </Card>
      )}

      <AsyncState
        loading={users.isPending || audit.isPending}
        error={users.error || audit.error ? getErrorMessage(users.error ?? audit.error) : null}
      >
        <span className="sr-only">Datos cargados</span>
      </AsyncState>
    </div>
  )
}
