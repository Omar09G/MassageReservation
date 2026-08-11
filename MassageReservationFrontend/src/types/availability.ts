export interface TherapistAvailability {
  therapistAvailabilityId: number
  therapistUserId: number
  dayOfWeekId: number
  dayCode: string
  startTimeLocal: string
  endTimeLocal: string
  validFrom: string | null
  validTo: string | null
  serviceLocationTypeCode: string
  active: boolean
}

export interface AvailabilityRequest {
  therapistUserId: number
  dayOfWeekId: number
  startTimeLocal: string
  endTimeLocal: string
  validFrom?: string
  validTo?: string
  serviceLocationTypeCode: string
  active?: boolean
}
