import api, { unwrap } from '../lib/api'
import type { ApiResponse } from '../types/api'
import type { AvailabilityRequest, TherapistAvailability } from '../types/availability'

export async function createAvailability(
  payload: AvailabilityRequest,
): Promise<TherapistAvailability> {
  return unwrap(api.post<ApiResponse<TherapistAvailability>>('/therapists/availability', payload))
}

export async function listAvailability(
  therapistUserId: number,
): Promise<TherapistAvailability[]> {
  return unwrap(
    api.get<ApiResponse<TherapistAvailability[]>>(
      `/therapists/availability/${therapistUserId}`,
    ),
  )
}

export async function updateAvailability(
  availabilityId: number,
  payload: AvailabilityRequest,
): Promise<TherapistAvailability> {
  return unwrap(
    api.put<ApiResponse<TherapistAvailability>>(
      `/therapists/availability/${availabilityId}`,
      payload,
    ),
  )
}
