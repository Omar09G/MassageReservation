import { useMemo, useState } from 'react'
import { Plus, Search, ShieldCheck, UserCog, Users } from 'lucide-react'
import { toast } from 'sonner'
import { useQuery } from '@tanstack/react-query'
import { listUsers, updateUser } from '../../api/users'
import { listCatalog } from '../../api/catalogs'
import { getErrorMessage } from '../../lib/api'
import { useDebounce } from '../../hooks/useDebounce'
import { PageHeader } from '../../components/ui/PageHeader'
import { Card, CardBody } from '../../components/ui/Card'
import { Button } from '../../components/ui/Button'
import { Input } from '../../components/ui/Input'
import { Badge } from '../../components/ui/Badge'
import { EmptyState } from '../../components/ui/EmptyState'
import { AlertBanner } from '../../components/ui/AlertBanner'
import { TableSkeleton } from '../../components/ui/Skeleton'
import { ConfirmDialog } from '../../components/ui/ConfirmDialog'
import { formatDate } from '../../lib/format'
import { UserFormModal, UserRolesModal } from './UserModals'
import type { UserResponse } from '../../types/user'

function userTypeTone(userType: string): 'teal' | 'purple' | 'blue' | 'slate' {
  switch (userType) {
    case 'ADMINISTRATOR':
      return 'purple'
    case 'THERAPIST':
      return 'teal'
    case 'CUSTOMER':
      return 'blue'
    default:
      return 'slate'
  }
}

function userStatusTone(status: string): 'green' | 'red' | 'yellow' | 'slate' {
  switch (status) {
    case 'ACTIVE':
      return 'green'
    case 'INACTIVE':
      return 'slate'
    case 'BLOCKED':
      return 'red'
    default:
      return 'slate'
  }
}

export function UsersPage() {
  const { data, error, isLoading, refetch } = useQuery({
    queryKey: ['users'],
    queryFn: listUsers,
  })
  const userTypes = useQuery({
    queryKey: ['catalog', 'USER_TYPE'],
    queryFn: () => listCatalog('USER_TYPE'),
  })
  const [query, setQuery] = useState('')
  const debouncedQuery = useDebounce(query, 250)

  const [createOpen, setCreateOpen] = useState(false)
  const [rolesFor, setRolesFor] = useState<UserResponse | null>(null)
  const [toggling, setToggling] = useState<UserResponse | null>(null)
  const [togglingError, setTogglingError] = useState<string | null>(null)
  const [actionLoading, setActionLoading] = useState(false)

  const filtered = useMemo(() => {
    const term = debouncedQuery.trim().toLowerCase()
    if (!term) return data ?? []
    return (data ?? []).filter(
      (user) =>
        user.email.toLowerCase().includes(term) ||
        `${user.firstName} ${user.lastName}`.toLowerCase().includes(term) ||
        user.userTypeCode.toLowerCase().includes(term),
    )
  }, [data, debouncedQuery])

  const handleToggleActive = async () => {
    if (!toggling) return
    setActionLoading(true)
    setTogglingError(null)
    try {
      await updateUser(toggling.userId, {
        firstName: toggling.firstName,
        lastName: toggling.lastName,
        active: !toggling.active,
      })
      toast.success(toggling.active ? 'Usuario desactivado.' : 'Usuario activado.')
      setToggling(null)
      void refetch()
    } catch (err) {
      setTogglingError(getErrorMessage(err))
    } finally {
      setActionLoading(false)
    }
  }

  const userTypeName = (code: string): string =>
    userTypes.data?.find((item) => item.code === code)?.name ?? code

  return (
    <div className="space-y-6">
      <PageHeader
        title="Usuarios"
        description="Gestiona las cuentas del sistema."
        icon={<Users className="size-5" />}
        actions={
          <Button icon={<Plus className="size-4" />} onClick={() => setCreateOpen(true)}>
            Nuevo usuario
          </Button>
        }
      />

      <Card>
        <CardBody>
          <div className="mb-4 max-w-sm">
            <div className="relative">
              <Search className="pointer-events-none absolute left-3 top-1/2 size-4 -translate-y-1/2 text-slate-400" aria-hidden="true" />
              <Input
                value={query}
                onChange={(event) => setQuery(event.target.value)}
                placeholder="Buscar por nombre, correo o tipo…"
                className="pl-9"
                aria-label="Buscar usuarios"
              />
            </div>
          </div>

          {isLoading ? (
            <TableSkeleton rows={6} columns={6} />
          ) : error ? (
            <AlertBanner tone="error" title="No se pudieron cargar los usuarios" message={getErrorMessage(error)} />
          ) : filtered.length === 0 ? (
            <EmptyState
              icon={Users}
              title="Sin resultados"
              description="No se encontraron usuarios con el criterio indicado."
              action={
                query ? (
                  <Button variant="outline" onClick={() => setQuery('')}>
                    Limpiar búsqueda
                  </Button>
                ) : (
                  <Button icon={<Plus className="size-4" />} onClick={() => setCreateOpen(true)}>
                    Nuevo usuario
                  </Button>
                )
              }
            />
          ) : (
            <div className="overflow-x-auto">
              <table className="w-full text-sm">
                <thead>
                  <tr className="border-b border-slate-200 text-left text-xs uppercase tracking-wider text-slate-400">
                    <th className="px-4 py-3">Usuario</th>
                    <th className="px-4 py-3">Tipo</th>
                    <th className="px-4 py-3">Estado</th>
                    <th className="px-4 py-3">Roles</th>
                    <th className="px-4 py-3">Nacimiento</th>
                    <th className="px-4 py-3 text-right">Acciones</th>
                  </tr>
                </thead>
                <tbody>
                  {filtered.map((user) => (
                    <tr key={user.userId} className="border-b border-slate-100 last:border-0">
                      <td className="px-4 py-3">
                        <p className="font-medium text-slate-800">
                          {user.firstName} {user.lastName}
                        </p>
                        <p className="text-xs text-slate-500">{user.email}</p>
                      </td>
                      <td className="px-4 py-3">
                        <Badge tone={userTypeTone(user.userTypeCode)}>
                          {userTypeName(user.userTypeCode)}
                        </Badge>
                      </td>
                      <td className="px-4 py-3">
                        <Badge tone={userStatusTone(user.userStatusCode)}>
                          {user.userStatusCode}
                        </Badge>
                      </td>
                      <td className="px-4 py-3">
                        <div className="flex flex-wrap gap-1">
                          {user.roles.map((role) => (
                            <span
                              key={role}
                              className="inline-flex items-center rounded-md bg-slate-100 px-2 py-0.5 text-[11px] font-medium text-slate-600 dark:bg-slate-300 dark:text-slate-700"
                            >
                              {role.replace('ROLE_', '')}
                            </span>
                          ))}
                        </div>
                      </td>
                      <td className="px-4 py-3 text-slate-600">{formatDate(user.birthDate)}</td>
                      <td className="px-4 py-3">
                        <div className="flex justify-end gap-1">
                          <Button
                            variant="ghost"
                            size="icon"
                            onClick={() => setRolesFor(user)}
                            aria-label={`Asignar roles a ${user.firstName}`}
                            title="Asignar roles"
                          >
                            <ShieldCheck className="size-4" />
                          </Button>
                          <Button
                            variant="ghost"
                            size="icon"
                            onClick={() => setToggling(user)}
                            aria-label={user.active ? 'Desactivar usuario' : 'Activar usuario'}
                            title={user.active ? 'Desactivar usuario' : 'Activar usuario'}
                          >
                            <UserCog className="size-4" />
                          </Button>
                        </div>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </CardBody>
      </Card>

      <UserFormModal
        open={createOpen}
        onClose={() => setCreateOpen(false)}
        onSuccess={() => void refetch()}
      />

      {rolesFor && (
        <UserRolesModal
          user={rolesFor}
          open
          onClose={() => setRolesFor(null)}
          onSuccess={() => void refetch()}
        />
      )}

      <ConfirmDialog
        open={!!toggling}
        title={toggling?.active ? 'Desactivar usuario' : 'Activar usuario'}
        message={
          toggling?.active
            ? `¿Seguro que deseas desactivar a ${toggling.firstName} ${toggling.lastName}? No podrá iniciar sesión hasta reactivarlo.`
            : `¿Deseas activar a ${toggling?.firstName} ${toggling?.lastName}?`
        }
        confirmLabel={toggling?.active ? 'Desactivar' : 'Activar'}
        loading={actionLoading}
        onConfirm={handleToggleActive}
        onCancel={() => {
          if (!actionLoading) setToggling(null)
        }}
      />
      {togglingError && <AlertBanner message={togglingError} className="mt-4" />}
    </div>
  )
}
