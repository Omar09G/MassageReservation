export type Tone = 'green' | 'yellow' | 'red' | 'blue' | 'slate' | 'teal' | 'purple'

export function reservationStatusTone(status: string): Tone {
  switch (status) {
    case 'PENDING_APPROVAL':
      return 'yellow'
    case 'APPROVED':
      return 'green'
    case 'RESCHEDULE_PROPOSED':
    case 'RESCHEDULED':
      return 'blue'
    case 'COMPLETED':
      return 'teal'
    case 'NO_SHOW':
      return 'purple'
    case 'CANCELLED_BY_CUSTOMER':
    case 'CANCELLED_BY_THERAPIST':
    case 'REJECTED':
      return 'red'
    default:
      return 'slate'
  }
}