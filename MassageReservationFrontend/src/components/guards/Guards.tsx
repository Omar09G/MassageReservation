import type { ReactNode } from 'react'
import { Link, Navigate, useLocation } from 'react-router-dom'
import { useAuthStore } from '../../store/authStore'
import { hasPermission, hasRole } from '../../lib/permissions'
import { AlertBanner } from '../ui/AlertBanner'
import { Spinner } from '../ui/Spinner'

interface RequireAuthProps {
  children: ReactNode
}

export function RequireAuth({ children }: RequireAuthProps) {
  const session = useAuthStore((state) => state.session)
  const location = useLocation()

  if (!session) {
    return <Navigate to="/login" state={{ from: location.pathname }} replace />
  }
  return <>{children}</>
}

interface RequirePermissionProps {
  permission?: string | readonly string[]
  role?: string | readonly string[]
  children: ReactNode
}

export function RequirePermission({
  permission,
  role,
  children,
}: RequirePermissionProps) {
  const session = useAuthStore((state) => state.session)

  const allowed =
    (permission ? hasPermission(session?.permissions, permission) : false) ||
    (role ? hasRole(session?.roles, role) : false)

  if (!allowed) {
    return (
      <div className="flex min-h-[60vh] flex-col items-center justify-center gap-4 p-8">
        <div className="w-full max-w-md">
          <AlertBanner
            tone="warning"
            title="Acceso restringido"
            message="No tienes los permisos necesarios para acceder a esta sección."
          />
          <div className="mt-4 text-center">
            <Link
              to="/dashboard"
              className="text-sm font-medium text-teal-600 hover:text-teal-700 dark:text-teal-400 dark:hover:text-teal-300"
            >
              Volver al inicio
            </Link>
          </div>
        </div>
      </div>
    )
  }
  return <>{children}</>
}

interface PermissionGateProps {
  permission?: string | readonly string[]
  role?: string | readonly string[]
  children: ReactNode
}

export function PermissionGate({ permission, role, children }: PermissionGateProps) {
  const session = useAuthStore((state) => state.session)
  const allowed =
    (permission ? hasPermission(session?.permissions, permission) : false) ||
    (role ? hasRole(session?.roles, role) : false)
  if (!allowed) return null
  return <>{children}</>
}

interface PageLoadingProps {
  label?: string
}

export function PageLoading({ label = 'Cargando…' }: PageLoadingProps) {
  return (
    <div className="py-10">
      <Spinner label={label} />
    </div>
  )
}
