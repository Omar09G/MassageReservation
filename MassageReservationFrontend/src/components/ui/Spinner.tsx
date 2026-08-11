import { Loader2 } from 'lucide-react'
import { cn } from '../../lib/cn'

interface SpinnerProps {
  size?: 'sm' | 'md' | 'lg'
  label?: string
  className?: string
}

const sizes = {
  sm: 'size-4',
  md: 'size-8',
  lg: 'size-12',
}

export function Spinner({ size = 'md', label = 'Cargando…', className }: SpinnerProps) {
  return (
    <div
      role="status"
      aria-live="polite"
      className={cn('flex flex-col items-center justify-center gap-3 py-12 text-slate-500', className)}
    >
      <Loader2 className={cn('animate-spin text-teal-600', sizes[size])} aria-hidden="true" />
      <span className="text-sm">{label}</span>
    </div>
  )
}
