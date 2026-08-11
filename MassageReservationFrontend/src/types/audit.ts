export interface AuditEvent {
  auditEventId: number
  actorUserId: number | null
  actorRoleId: number | null
  customerUserId: number | null
  therapistUserId: number | null
  reservationId: number | null
  entityTable: string
  entityId: number | null
  actionCode: string
  eventDescription: string
  oldValuesJson: string | null
  newValuesJson: string | null
  ipAddress: string | null
  adminOnly: boolean
  createdAtLocal: string
}
