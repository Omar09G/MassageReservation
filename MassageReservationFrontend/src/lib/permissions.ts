export const PERMISSIONS = {
  LOGIN: 'AUTH.LOGIN',
  VIEW_SELF: 'USERS.VIEW_SELF',
  UPDATE_SELF: 'USERS.UPDATE_SELF',
  RESERVATIONS_CREATE: 'RESERVATIONS.CREATE',
  RESERVATIONS_VIEW_OWN: 'RESERVATIONS.VIEW_OWN',
  RESERVATIONS_APPROVE: 'RESERVATIONS.APPROVE',
  RESERVATIONS_CANCEL: 'RESERVATIONS.CANCEL',
  RESERVATIONS_RESCHEDULE: 'RESERVATIONS.RESCHEDULE',
  AVAILABILITY_MANAGE: 'THERAPIST_AVAILABILITY.MANAGE',
  CATALOGS_READ: 'CATALOGS.READ',
  NOTIFICATIONS_VIEW_OWN: 'NOTIFICATIONS.VIEW_OWN',
  AUDIT_VIEW_ALL: 'AUDIT.VIEW_ALL',
  ADMIN_MANAGE_ALL: 'ADMIN.MANAGE_ALL',
} as const

export const ROLES = {
  ADMIN: 'ROLE_ADMIN',
  CUSTOMER: 'ROLE_CUSTOMER',
  THERAPIST: 'ROLE_THERAPIST',
} as const

export const USER_TYPES = {
  ADMINISTRATOR: 'ADMINISTRATOR',
  CUSTOMER: 'CUSTOMER',
  THERAPIST: 'THERAPIST',
} as const

export function hasPermission(
  permissions: readonly string[] | undefined,
  required: string | readonly string[],
): boolean {
  if (!permissions) return false
  const list = Array.isArray(required) ? required : [required]
  return list.some((permission) => permissions.includes(permission))
}

export function hasRole(
  roles: readonly string[] | undefined,
  required: string | readonly string[],
): boolean {
  if (!roles) return false
  const list = Array.isArray(required) ? required : [required]
  return list.some((role) => roles.includes(role))
}
