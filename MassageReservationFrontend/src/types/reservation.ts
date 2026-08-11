export interface Reservation {
  reservationId: number
  folio: string
  customerUserId: number
  therapistUserId: number
  reservationStatusCode: string
  scheduledStartAtLocal: string
  scheduledEndAtLocal: string
  totalPrice: number
  customerNotes: string | null
  therapistNotes: string | null
}

export interface ReservationCreateRequest {
  therapistUserId: number
  massageTypeId?: number
  massagePackageId?: number
  serviceLocationTypeCode: string
  scheduledStartAtLocal: string
  scheduledEndAtLocal: string
  serviceAddressLine?: string
  serviceNeighborhood?: string
  serviceCity?: string
  serviceState?: string
  servicePostalCode?: string
  serviceReference?: string
  customerNotes?: string
}

export interface ReservationStatusChangeRequest {
  statusCode: string
  therapistNotes?: string
}
