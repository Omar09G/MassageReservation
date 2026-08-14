import type { LucideIcon } from 'lucide-react'
import { cn } from '../../lib/cn'

interface StatCardProps {
  title: string
  value: string | number
  icon: LucideIcon
  iconClassName?: string
  subtitle?: string
  className?: string
}

export function StatCard({
  title,
  value,
  icon: Icon,
  iconClassName,
  subtitle,
  className,
}: StatCardProps) {
  return (
    <div className={cn('rounded-xl border border-slate-200 bg-white p-5 shadow-sm dark:border-slate-300 dark:bg-slate-200', className)}>
      <div className="flex items-start justify-between gap-3">
        <div className="min-w-0">
          <p className="truncate text-sm font-medium text-slate-500">{title}</p>
          <p className="mt-1 text-2xl font-bold text-slate-900">{value}</p>
          {subtitle && <p className="mt-1 text-xs text-slate-400">{subtitle}</p>}
        </div>
        <div
          className={cn(
            'flex size-11 shrink-0 items-center justify-center rounded-lg',
            iconClassName ?? 'bg-teal-50 text-teal-600 dark:bg-teal-950 dark:text-teal-400',
          )}
        >
          <Icon className="size-5" aria-hidden="true" />
        </div>
      </div>
    </div>
  )
}
