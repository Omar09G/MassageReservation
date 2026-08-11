import { cn } from '../../lib/cn'

type Tone = 'green' | 'yellow' | 'red' | 'blue' | 'slate' | 'teal' | 'purple'

const toneClasses: Record<Tone, string> = {
  green: 'bg-emerald-50 text-emerald-700 ring-emerald-600/20',
  yellow: 'bg-amber-50 text-amber-700 ring-amber-600/20',
  red: 'bg-rose-50 text-rose-700 ring-rose-600/20',
  blue: 'bg-sky-50 text-sky-700 ring-sky-600/20',
  slate: 'bg-slate-100 text-slate-600 ring-slate-500/20',
  teal: 'bg-teal-50 text-teal-700 ring-teal-600/20',
  purple: 'bg-violet-50 text-violet-700 ring-violet-600/20',
}

interface BadgeProps {
  tone?: Tone
  className?: string
  children: React.ReactNode
}

export function Badge({ tone = 'slate', className, children }: BadgeProps) {
  return (
    <span
      className={cn(
        'inline-flex items-center gap-1 rounded-full px-2.5 py-0.5 text-xs font-medium ring-1 ring-inset',
        toneClasses[tone],
        className,
      )}
    >
      {children}
    </span>
  )
}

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
