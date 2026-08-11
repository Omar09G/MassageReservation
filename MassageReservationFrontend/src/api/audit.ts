import api, { unwrap } from '../lib/api'
import type { ApiResponse } from '../types/api'
import type { AuditEvent } from '../types/audit'

export async function listAuditEvents(page = 0, size = 100): Promise<AuditEvent[]> {
  return unwrap(
    api.get<ApiResponse<AuditEvent[]>>('/audit', { params: { page, size } }),
  )
}
