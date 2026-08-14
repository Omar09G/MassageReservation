import { useEffect, useState } from 'react'
import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod'
import { toast } from 'sonner'
import { updateReservationStatus } from '../../api/reservations'
import { getErrorMessage } from '../../lib/api'
import { useAuthStore } from '../../store/authStore'
import { hasPermission } from '../../lib/permissions'
import { PERMISSIONS } from '../../lib/permissions'
import { Modal } from '../ui/Modal'
import { Button } from '../ui/Button'
import { Input } from '../ui/Input'
import { FormField } from '../ui/FormField'
import { AlertBanner } from '../ui/AlertBanner'
import type { Reservation } from '../../types/reservation'

interface StatusOption {
  code: string
  label: string
  description: string
  tone: 'green' | 'yellow' | 'red' | 'blue' | 'teal' | 'purple' | 'slate'
}

const statusSchema = z.object({
  statusCode: z.string().min(1, 'Selecciona un estado'),
  therapistNotes: z.string().optional(),
})

type StatusFormValues = z.infer<typeof statusSchema>

interface StatusChangeModalProps {
  reservation: Reservation
  open: boolean
  onClose: () => void
  onSuccess: () => void
}

export function StatusChangeModal({
  reservation,
  open,
  onClose,
  onSuccess,
}: StatusChangeModalProps) {
  const session = useAuthStore((state) => state.session)
  const [serverError, setServerError] = useState<string | null>(null)

  const canApprove = hasPermission(session?.permissions, PERMISSIONS.RESERVATIONS_APPROVE)
  const canCancel = hasPermission(session?.permissions, PERMISSIONS.RESERVATIONS_CANCEL)
  const canReschedule = hasPermission(
    session?.permissions,
    PERMISSIONS.RESERVATIONS_RESCHEDULE,
  )

  const options: StatusOption[] = [
    ...(canApprove
      ? [
          { code: 'APPROVED', label: 'Aprobar', description: 'Confirmar la reservación', tone: 'green' as const },
          { code: 'REJECTED', label: 'Rechazar', description: 'Declinar la reservación', tone: 'red' as const },
          { code: 'COMPLETED', label: 'Completar', description: 'Marcar como servicio concluido', tone: 'teal' as const },
          { code: 'NO_SHOW', label: 'No asistió', description: 'Alguna de las partes no asistió', tone: 'purple' as const },
        ]
      : []),
    ...(canReschedule
      ? [
          { code: 'RESCHEDULE_PROPOSED', label: 'Proponer cambio de horario', description: 'Sugerir una nueva fecha/hora', tone: 'blue' as const },
          { code: 'RESCHEDULED', label: 'Reagendar', description: 'Confirmar la nueva fecha/hora', tone: 'blue' as const },
        ]
      : []),
    ...(canCancel
      ? [
          { code: 'CANCELLED_BY_CUSTOMER', label: 'Cancelar (cliente)', description: 'El cliente cancela la reservación', tone: 'red' as const },
          { code: 'CANCELLED_BY_THERAPIST', label: 'Cancelar (masajista)', description: 'El masajista cancela la reservación', tone: 'red' as const },
        ]
      : []),
  ]

  const {
    register,
    handleSubmit,
    watch,
    reset,
    formState: { errors, isSubmitting },
  } = useForm<StatusFormValues>({
    resolver: zodResolver(statusSchema),
    defaultValues: { statusCode: options[0]?.code ?? '', therapistNotes: '' },
  })

  useEffect(() => {
    if (open) {
      setServerError(null)
      reset({ statusCode: options[0]?.code ?? '', therapistNotes: '' })
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [open])

  const selected = options.find((option) => option.code === watch('statusCode'))

  const onSubmit = async (values: StatusFormValues) => {
    setServerError(null)
    try {
      await updateReservationStatus(reservation.reservationId, {
        statusCode: values.statusCode,
        therapistNotes: values.therapistNotes,
      })
      toast.success('Estado de la reservación actualizado.')
      onSuccess()
      onClose()
    } catch (err) {
      setServerError(getErrorMessage(err))
    }
  }

  return (
    <Modal
      open={open}
      onClose={onClose}
      title="Cambiar estado"
      description={`Reservación ${reservation.folio}`}
      footer={
        <>
          <Button variant="outline" onClick={onClose} disabled={isSubmitting}>
            Cancelar
          </Button>
          <Button type="submit" form="status-form" loading={isSubmitting}>
            Guardar
          </Button>
        </>
      }
    >
      <form id="status-form" onSubmit={handleSubmit(onSubmit)} className="space-y-4">
        {serverError && <AlertBanner message={serverError} />}
        <FormField label="Nuevo estado" htmlFor="statusCode" required error={errors.statusCode?.message}>
          <select
            id="statusCode"
            className="h-10 w-full rounded-lg border border-slate-300 bg-white px-3 text-sm shadow-sm focus:border-teal-500 focus:outline-none focus:ring-2 focus:ring-teal-100 dark:border-slate-400 dark:bg-slate-200 dark:text-slate-100 dark:focus:border-teal-400 dark:focus:ring-teal-500/20"
            {...register('statusCode')}
          >
            {options.map((option) => (
              <option key={option.code} value={option.code}>
                {option.label}
              </option>
            ))}
          </select>
        </FormField>
        {selected && (
          <p className="rounded-lg bg-slate-50 px-3 py-2 text-xs text-slate-500 dark:bg-slate-300 dark:text-slate-700">
            {selected.description}
          </p>
        )}
        <FormField label="Notas del terapeuta" htmlFor="therapistNotes" hint="Opcional, visible para las partes">
          <Input
            id="therapistNotes"
            placeholder="Motivo del cambio de estado…"
            {...register('therapistNotes')}
          />
        </FormField>
      </form>
    </Modal>
  )
}
