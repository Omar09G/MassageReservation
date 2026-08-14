import { describe, expect, it } from 'vitest'
import { PERMISSIONS, ROLES, hasPermission, hasRole } from '../permissions'

describe('hasPermission', () => {
  it('returns true when the user has the required permission', () => {
    const permissions = [
      PERMISSIONS.RESERVATIONS_CREATE,
      PERMISSIONS.RESERVATIONS_VIEW_OWN,
    ]
    expect(hasPermission(permissions, PERMISSIONS.RESERVATIONS_CREATE)).toBe(true)
  })

  it('returns false when the user lacks the required permission', () => {
    const permissions = [PERMISSIONS.RESERVATIONS_VIEW_OWN]
    expect(hasPermission(permissions, PERMISSIONS.RESERVATIONS_CREATE)).toBe(false)
  })

  it('returns false when permissions are undefined', () => {
    expect(hasPermission(undefined, PERMISSIONS.RESERVATIONS_CREATE)).toBe(false)
  })

  it('returns true when any of the required permissions is present', () => {
    const permissions = [PERMISSIONS.RESERVATIONS_CANCEL]
    expect(
      hasPermission(permissions, [
        PERMISSIONS.RESERVATIONS_CREATE,
        PERMISSIONS.RESERVATIONS_CANCEL,
      ]),
    ).toBe(true)
  })
})

describe('hasRole', () => {
  it('returns true when the user has one of the required roles', () => {
    expect(hasRole([ROLES.CUSTOMER], [ROLES.ADMIN, ROLES.CUSTOMER])).toBe(true)
  })

  it('returns false when the user has none of the required roles', () => {
    expect(hasRole([ROLES.CUSTOMER], [ROLES.ADMIN])).toBe(false)
  })

  it('returns false when roles are undefined', () => {
    expect(hasRole(undefined, ROLES.ADMIN)).toBe(false)
  })
})
