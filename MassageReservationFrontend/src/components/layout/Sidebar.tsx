import { NavLink } from 'react-router-dom'
import { Sparkles, X } from 'lucide-react'
import { useAuthStore } from '../../store/authStore'
import { hasPermission, hasRole } from '../../lib/permissions'
import { NAV_ITEMS } from './navItems'
import { cn } from '../../lib/cn'

interface SidebarProps {
  mobileOpen: boolean
  onClose: () => void
}

export function Sidebar({ mobileOpen, onClose }: SidebarProps) {
  const session = useAuthStore((state) => state.session)

  const visibleItems = NAV_ITEMS.filter(
    (item) =>
      (!item.permission ||
        hasPermission(session?.permissions, item.permission)) &&
      (!item.role || hasRole(session?.roles, item.role)),
  )

  return (
    <>
      {mobileOpen && (
        <div
          className="fixed inset-0 z-30 bg-slate-900/50 dark:bg-slate-950/70 lg:hidden"
          onClick={onClose}
          aria-hidden="true"
        />
      )}
      <aside
        className={cn(
          'fixed inset-y-0 left-0 z-40 flex w-72 flex-col bg-slate-900 text-slate-300 dark:bg-slate-950 dark:text-slate-400 transition-transform lg:translate-x-0',
          mobileOpen ? 'translate-x-0' : '-translate-x-full',
        )}
        aria-label="Menú principal"
      >
        <div className="flex h-16 items-center justify-between border-b border-white/10 px-5">
          <div className="flex items-center gap-2.5">
            <div className="flex size-9 items-center justify-center rounded-lg bg-gradient-to-br from-teal-500 to-emerald-600">
              <Sparkles className="size-5 text-white" aria-hidden="true" />
            </div>
            <div>
              <p className="text-sm font-semibold text-white">Massage</p>
              <p className="text-[11px] uppercase tracking-widest text-teal-400">
                Reservation
              </p>
            </div>
          </div>
          <button
            type="button"
            onClick={onClose}
            className="rounded-lg p-1.5 text-slate-400 hover:bg-white/10 hover:text-white dark:text-slate-500 dark:hover:text-white lg:hidden"
            aria-label="Cerrar menú"
          >
            <X className="size-5" />
          </button>
        </div>

        <nav className="flex-1 space-y-1 overflow-y-auto px-3 py-4">
          {visibleItems.map((item) => (
            <NavLink
              key={item.path}
              to={item.path}
              end={item.end}
              onClick={onClose}
              className={({ isActive }) =>
                cn(
                  'flex items-center gap-3 rounded-lg px-3 py-2.5 text-sm font-medium transition-colors',
                  isActive
                    ? 'bg-teal-600/20 text-white ring-1 ring-teal-500/30'
                    : 'text-slate-400 hover:bg-white/5 hover:text-white dark:text-slate-500 dark:hover:text-white',
                )
              }
            >
              <item.icon className="size-5 shrink-0" aria-hidden="true" />
              {item.label}
            </NavLink>
          ))}
        </nav>

        <div className="border-t border-white/10 px-5 py-4">
          <p className="text-[11px] uppercase tracking-widest text-slate-500 dark:text-slate-500">
            Sesión
          </p>
          <p className="mt-1 truncate text-sm font-medium text-slate-200 dark:text-slate-300">
            {session?.email}
          </p>
          <p className="truncate text-xs text-slate-500 dark:text-slate-500">
            {session?.userType ?? '—'}
          </p>
        </div>
      </aside>
    </>
  )
}
