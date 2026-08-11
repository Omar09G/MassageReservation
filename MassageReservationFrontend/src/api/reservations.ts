import api, { unwrap } from '../lib/api'
import type { ApiResponse } from '../types/api'
import type {
  Reservation,
  ReservationCreateRequest,
  ReservationStatusChangeRequest,
} from '../types/reservation'
import { AxiosError } from 'axios'

export async function createReservation(
  payload: ReservationCreateRequest,
): Promise<Reservation> {
  return unwrap(api.post<ApiResponse<Reservation>>('/reservations', payload))
}

export async function listMyReservations(): Promise<Reservation[]> {
  try {
    return await unwrap(api.get<ApiResponse<Reservation[]>>('/reservations/me'))
  } catch (err) {
    // El backend responde 404 cuando el cliente aún no tiene reservaciones.
    if (err instanceof AxiosError && err.response?.status === 404) return []
    throw err
  }
}

export async function listAssignedReservations(): Promise<Reservation[]> {
  return unwrap(api.get<ApiResponse<Reservation[]>>('/reservations/assigned'))
}

export async function updateReservationStatus(
  reservationId: number,
  payload: ReservationStatusChangeRequest,
): Promise<Reservation> {
  return unwrap(
    api.put<ApiResponse<Reservation>>(`/reservations/${reservationId}/status`, payload),
  )
}
