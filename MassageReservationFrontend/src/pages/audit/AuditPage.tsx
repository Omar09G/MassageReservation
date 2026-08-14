import { useState } from 'react'
import { ScrollText } from 'lucide-react'
import { useQuery } from '@tanstack/react-query'
import { listAuditEvents } from '../../api/audit'
import { getErrorMessage } from '../../lib/api'
import { PageHeader } from '../../components/ui/PageHeader'
import { Card, CardBody } from '../../components/ui/Card'
import { Button } from '../../components/ui/Button'
import { Badge } from '../../components/ui/Badge'
import { EmptyState } from '../../components/ui/EmptyState'
import { AlertBanner } from '../../components/ui/AlertBanner'
import { TableSkeleton } from '../../components/ui/Skeleton'
import { formatDateTime, titleCase } from '../../lib/format'

const PAGE_SIZE = 50

function actionTone(action: string): 'green' | 'red' | 'blue' | 'yellow' | 'slate' {
  const upper = action.toUpperCase()
  if (upper.includes('DELETE') || upper.includes('CANCEL') || upper.includes('REJECT')) return 'red'
  if (upper.includes('CREATE') || upper.includes('APPROVE') || upper.includes('COMPLETE')) return 'green'
  if (upper.includes('UPDATE') || upper.includes('CHANGE') || upper.includes('ASSIGN')) return 'blue'
  if (upper.includes('LOGIN') || upper.includes('LOGOUT')) return 'yellow'
  return 'slate'
}

export function AuditPage() {
  const [page, setPage] = useState(0)
  const { data, error, isLoading, refetch } = useQuery({
    queryKey: ['auditEvents', page],
    queryFn: () => listAuditEvents(page, PAGE_SIZE),
  })

  const total = data?.length ?? 0
  const hasMore = total === PAGE_SIZE

  return (
    <div className="space-y-6">
      <PageHeader
        title="Auditoría"
        description="Registro de eventos y acciones del sistema."
        icon={<ScrollText className="size-5" />}
      />

      <Card>
        <CardBody>
          {isLoading ? (
            <TableSkeleton rows={8} columns={6} />
          ) : error ? (
            <AlertBanner tone="error" title="No se pudieron cargar los eventos" message={getErrorMessage(error)} />
          ) : total === 0 ? (
            <EmptyState
              icon={ScrollText}
              title="Sin eventos"
              description="Aún no hay eventos de auditoría registrados."
            />
          ) : (
            <div className="overflow-x-auto">
              <table className="w-full text-sm">
                <thead>
                  <tr className="border-b border-slate-200 text-left text-xs uppercase tracking-wider text-slate-400">
                    <th className="px-4 py-3">Fecha</th>
                    <th className="px-4 py-3">Acción</th>
                    <th className="px-4 py-3">Descripción</th>
                    <th className="px-4 py-3">Entidad</th>
                    <th className="px-4 py-3">Actor</th>
                    <th className="px-4 py-3">IP</th>
                  </tr>
                </thead>
                <tbody>
                  {(data ?? []).map((event) => (
                    <tr key={event.auditEventId} className="border-b border-slate-100 last:border-0">
                      <td className="whitespace-nowrap px-4 py-3 text-slate-600">
                        {formatDateTime(event.createdAtLocal)}
                      </td>
                      <td className="px-4 py-3">
                        <Badge tone={actionTone(event.actionCode)}>
                          {titleCase(event.actionCode)}
                        </Badge>
                      </td>
                      <td className="max-w-md px-4 py-3 text-slate-600">
                        <p className="truncate" title={event.eventDescription ?? undefined}>
                          {event.eventDescription}
                        </p>
                      </td>
                      <td className="px-4 py-3">
                        <span className="text-xs text-slate-500">
                          {event.entityTable}
                          {event.entityId != null ? ` #${event.entityId}` : ''}
                        </span>
                      </td>
                      <td className="px-4 py-3 text-slate-600">
                        {event.actorUserId != null ? `User #${event.actorUserId}` : '—'}
                      </td>
                      <td className="px-4 py-3 font-mono text-xs text-slate-500">
                        {event.ipAddress ?? '—'}
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </CardBody>
      </Card>

      {total > 0 && (
        <div className="flex items-center justify-end gap-3">
          <Button variant="outline" size="sm" disabled={page === 0 || isLoading} onClick={() => setPage((p) => p - 1)}>
            Anterior
          </Button>
          <span className="text-sm text-slate-500">Página {page + 1}</span>
          <Button variant="outline" size="sm" disabled={!hasMore || isLoading} onClick={() => setPage((p) => p + 1)}>
            Siguiente
          </Button>
          <Button variant="ghost" size="sm" onClick={() => void refetch()}>
            Recargar
          </Button>
        </div>
      )}
    </div>
  )
}
