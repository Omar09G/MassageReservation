import {
  CalendarClock,
  CalendarDays,
  CalendarPlus,
  KeyRound,
  LayoutDashboard,
  ScrollText,
  Tags,
  UserCircle,
  Users,
  type LucideIcon,
} from 'lucide-react'
import { PERMISSIONS } from '../../lib/permissions'

export interface NavItem {
  label: string
  path: string
  icon: LucideIcon
  permission?: string | readonly string[]
  role?: string | readonly string[]
  end?: boolean
}

export const NAV_ITEMS: NavItem[] = [
  { label: 'Dashboard', path: '/dashboard', icon: LayoutDashboard, end: true },
  {
    label: 'Mis Reservaciones',
    path: '/reservations',
    icon: CalendarDays,
    permission: PERMISSIONS.RESERVATIONS_VIEW_OWN,
  },
  {
    label: 'Nueva Reservación',
    path: '/reservations/new',
    icon: CalendarPlus,
    permission: PERMISSIONS.RESERVATIONS_CREATE,
  },
  {
    label: 'Reservas Asignadas',
    path: '/reservations/assigned',
    icon: CalendarClock,
    permission: PERMISSIONS.RESERVATIONS_APPROVE,
  },
  {
    label: 'Disponibilidad',
    path: '/availability',
    icon: CalendarClock,
    permission: PERMISSIONS.AVAILABILITY_MANAGE,
  },
  {
    label: 'Usuarios',
    path: '/users',
    icon: Users,
    permission: PERMISSIONS.ADMIN_MANAGE_ALL,
  },
  {
    label: 'Catálogos',
    path: '/catalogs',
    icon: Tags,
    permission: PERMISSIONS.CATALOGS_READ,
  },
  {
    label: 'Auditoría',
    path: '/audit',
    icon: ScrollText,
    permission: PERMISSIONS.AUDIT_VIEW_ALL,
  },
  {
    label: 'Perfil',
    path: '/profile',
    icon: UserCircle,
    permission: PERMISSIONS.VIEW_SELF,
  },
  {
    label: 'Cambiar Contraseña',
    path: '/change-password',
    icon: KeyRound,
  },
]
