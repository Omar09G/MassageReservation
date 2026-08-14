import { AlertTriangle, Info, XCircle, CheckCircle2 } from 'lucide-react'
import { cn } from '../../lib/cn'

type Tone = 'error' | 'warning' | 'info' | 'success'

const toneStyles: Record<Tone, string> = {
  error: 'border-rose-200 bg-rose-50 text-rose-800 dark:border-rose-500/40 dark:bg-rose-950/60 dark:text-rose-300',
  warning: 'border-amber-200 bg-amber-50 text-amber-800 dark:border-amber-500/40 dark:bg-amber-950/60 dark:text-amber-300',
  info: 'border-sky-200 bg-sky-50 text-sky-800 dark:border-sky-500/40 dark:bg-sky-950/60 dark:text-sky-300',
  success: 'border-emerald-200 bg-emerald-50 text-emerald-800 dark:border-emerald-500/40 dark:bg-emerald-950/60 dark:text-emerald-300',
}

const icons: Record<Tone, typeof AlertTriangle> = {
  error: XCircle,
  warning: AlertTriangle,
  info: Info,
  success: CheckCircle2,
}

interface AlertBannerProps {
  tone?: Tone
  title?: string
  message?: string
  className?: string
}

export function AlertBanner({
  tone = 'error',
  title,
  message,
  className,
}: AlertBannerProps) {
  if (!message && !title) return null
  const Icon = icons[tone]
  return (
    <div
      role={tone === 'error' ? 'alert' : 'status'}
      className={cn('flex items-start gap-3 rounded-lg border px-4 py-3 text-sm', toneStyles[tone], className)}
    >
      <Icon className="mt-0.5 size-4 shrink-0" aria-hidden="true" />
      <div className="min-w-0">
        {title && <p className="font-semibold">{title}</p>}
        {message && <p className={cn(title && 'mt-0.5')}>{message}</p>}
      </div>
    </div>
  )
}
