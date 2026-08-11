import { AlertCircle } from 'lucide-react'
import { cn } from '../../lib/cn'

interface FieldErrorProps {
  message?: string
  className?: string
}

export function FieldError({ message, className }: FieldErrorProps) {
  if (!message) return null
  return (
    <p
      role="alert"
      className={cn('mt-1 flex items-center gap-1 text-xs text-rose-600', className)}
    >
      <AlertCircle className="size-3.5 shrink-0" aria-hidden="true" />
      {message}
    </p>
  )
}
