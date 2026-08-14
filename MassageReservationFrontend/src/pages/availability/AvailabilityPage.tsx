import { useEffect, useState } from 'react'
import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod'
import { toast } from 'sonner'
import { CalendarClock, Pencil, Plus } from 'lucide-react'
import { useQuery } from '@tanstack/react-query'
import { createAvailability, listAvailability, updateAvailability } from '../../api/availability'
import { listCatalog } from '../../api/catalogs'
import { getErrorMessage } from '../../lib/api'
import { useAuthStore } from '../../store/authStore'
import { PageHeader } from '../../components/ui/PageHeader'
import { Card, CardBody } from '../../components/ui/Card'
import { Button } from '../../components/ui/Button'
import { Input } from '../../components/ui/Input'
import { Select } from '../../components/ui/Select'
import { FormField } from '../../components/ui/FormField'
import { Modal } from '../../components/ui/Modal'
import { Badge } from '../../components/ui/Badge'
import { EmptyState } from '../../components/ui/EmptyState'
import { AlertBanner } from '../../components/ui/AlertBanner'
import { Spinner } from '../../components/ui/Spinner'
import { formatTime, formatDate, titleCase } from '../../lib/format'
import type { CatalogItem } from '../../types/catalog'
import type { TherapistAvailability } from '../../types/availability'

const availabilitySchema = z
  .object({
    dayOfWeekId: z.coerce.number().min(1, 'Selecciona un día'),
    startTimeLocal: z.string().min(1, 'Hora de inicio obligatoria'),
    endTimeLocal: z.string().min(1, 'Hora de fin obligatoria'),
    serviceLocationTypeCode: z.string().min(1, 'Selecciona el tipo de servicio'),
    validFrom: z.string().optional(),
    validTo: z.string().optional(),
    active: z.boolean(),
  })
  .superRefine((data, ctx) => {
    if (data.endTimeLocal <= data.startTimeLocal) {
      ctx.addIssue({
        code: z.ZodIssueCode.custom,
        message: 'La hora de fin debe ser posterior a la de inicio.',
        path: ['endTimeLocal'],
      })
    }
  })

type AvailabilityFormValues = z.infer<typeof availabilitySchema>

export function AvailabilityPage() {
  const session = useAuthStore((state) => state.session)
  const therapistUserId = session?.userId ?? 0

  const [modalOpen, setModalOpen] = useState(false)
  const [editing, setEditing] = useState<TherapistAvailability | null>(null)
  const [serverError, setServerError] = useState<string | null>(null)

  const days = useQuery({
    queryKey: ['catalog', 'DAY_OF_WEEK'],
    queryFn: () => listCatalog('DAY_OF_WEEK'),
  })
  const locations = useQuery({
    queryKey: ['catalog', 'SERVICE_LOCATION_TYPE'],
    queryFn: () => listCatalog('SERVICE_LOCATION_TYPE'),
  })
  const { data, error, isLoading, refetch } = useQuery({
    queryKey: ['availability', therapistUserId],
    queryFn: () => listAvailability(therapistUserId),
  })

  const {
    register,
    handleSubmit,
    reset,
    formState: { errors, isSubmitting },
  } = useForm<AvailabilityFormValues>({
    resolver: zodResolver(availabilitySchema),
    defaultValues: {
      dayOfWeekId: 0,
      startTimeLocal: '09:00',
      endTimeLocal: '18:00',
      serviceLocationTypeCode: 'LOCAL',
      validFrom: '',
      validTo: '',
      active: true,
    },
  })

  useEffect(() => {
    if (modalOpen) {
      setServerError(null)
      reset(
        editing
          ? {
              dayOfWeekId: editing.dayOfWeekId,
              startTimeLocal: editing.startTimeLocal.slice(0, 5),
              endTimeLocal: editing.endTimeLocal.slice(0, 5),
              serviceLocationTypeCode: editing.serviceLocationTypeCode,
              validFrom: editing.validFrom ?? '',
              validTo: editing.validTo ?? '',
              active: editing.active,
            }
          : {
              dayOfWeekId: 0,
              startTimeLocal: '09:00',
              endTimeLocal: '18:00',
              serviceLocationTypeCode: 'LOCAL',
              validFrom: '',
              validTo: '',
              active: true,
            },
      )
    }
  }, [modalOpen, editing, reset])

  const onSubmit = async (values: AvailabilityFormValues) => {
    setServerError(null)
    const payload = {
      therapistUserId,
      dayOfWeekId: values.dayOfWeekId,
      startTimeLocal: values.startTimeLocal,
      endTimeLocal: values.endTimeLocal,
      serviceLocationTypeCode: values.serviceLocationTypeCode,
      validFrom: values.validFrom || undefined,
      validTo: values.validTo || undefined,
      active: values.active,
    }
    try {
      if (editing) {
        await updateAvailability(editing.therapistAvailabilityId, payload)
        toast.success('Disponibilidad actualizada.')
      } else {
        await createAvailability(payload)
        toast.success('Disponibilidad registrada.')
      }
      setModalOpen(false)
      setEditing(null)
      void refetch()
    } catch (err) {
      setServerError(getErrorMessage(err))
    }
  }

  const dayName = (id: number): string => {
    const day = days.data?.find((item: CatalogItem) => item.id === id)
    return day ? day.name : `Día ${id}`
  }

  const openCreate = () => {
    setEditing(null)
    setModalOpen(true)
  }

  const openEdit = (availability: TherapistAvailability) => {
    setEditing(availability)
    setModalOpen(true)
  }

  return (
    <div className="space-y-6">
      <PageHeader
        title="Disponibilidad"
        description="Define tus horarios de atención como masajista."
        icon={<CalendarClock className="size-5" />}
        actions={
          <Button icon={<Plus className="size-4" />} onClick={openCreate}>
            Agregar horario
          </Button>
        }
      />

      <Card>
        <CardBody>
          {isLoading ? (
            <Spinner />
          ) : error ? (
            <AlertBanner
              tone="error"
              title="No se pudo cargar tu disponibilidad"
              message={getErrorMessage(error)}
            />
          ) : (data ?? []).length === 0 ? (
            <EmptyState
              icon={CalendarClock}
              title="Sin disponibilidad registrada"
              description="Agrega tu primer horario de atención para recibir reservaciones."
              action={
                <Button icon={<Plus className="size-4" />} onClick={openCreate}>
                  Agregar horario
                </Button>
              }
            />
          ) : (
            <div className="grid gap-3 sm:grid-cols-2 lg:grid-cols-3">
              {(data ?? []).map((availability) => (
                <div
                  key={availability.therapistAvailabilityId}
                  className="flex items-start justify-between gap-3 rounded-lg border border-slate-200 bg-white p-4 dark:border-slate-300 dark:bg-slate-200"
                >
                  <div>
                    <p className="font-medium text-slate-800">{dayName(availability.dayOfWeekId)}</p>
                    <p className="mt-0.5 text-sm text-slate-500">
                      {formatTime(availability.startTimeLocal)} — {formatTime(availability.endTimeLocal)}
                    </p>
                    <p className="text-xs text-slate-400">
                      {titleCase(availability.serviceLocationTypeCode)}
                      {availability.validFrom ? ` · desde ${formatDate(availability.validFrom)}` : ''}
                    </p>
                    <div className="mt-2">
                      <Badge tone={availability.active ? 'green' : 'slate'}>
                        {availability.active ? 'Activo' : 'Inactivo'}
                      </Badge>
                    </div>
                  </div>
                  <Button
                    variant="ghost"
                    size="icon"
                    aria-label="Editar horario"
                    onClick={() => openEdit(availability)}
                  >
                    <Pencil className="size-4" />
                  </Button>
                </div>
              ))}
            </div>
          )}
        </CardBody>
      </Card>

      <Modal
        open={modalOpen}
        onClose={() => setModalOpen(false)}
        title={editing ? 'Editar disponibilidad' : 'Nueva disponibilidad'}
        footer={
          <>
            <Button variant="outline" onClick={() => setModalOpen(false)} disabled={isSubmitting}>
              Cancelar
            </Button>
            <Button type="submit" form="availability-form" loading={isSubmitting}>
              {editing ? 'Guardar cambios' : 'Registrar'}
            </Button>
          </>
        }
      >
        {serverError && <AlertBanner message={serverError} className="mb-4" />}
        <form id="availability-form" onSubmit={handleSubmit(onSubmit)} className="space-y-4">
          <FormField label="Día de la semana" htmlFor="dayOfWeekId" required error={errors.dayOfWeekId?.message}>
            <Select id="dayOfWeekId" invalid={!!errors.dayOfWeekId} {...register('dayOfWeekId')}>
              <option value={0}>Selecciona…</option>
              {days.data?.map((day) => (
                <option key={day.id} value={day.id}>
                  {day.name}
                </option>
              ))}
            </Select>
          </FormField>

          <div className="grid grid-cols-2 gap-4">
            <FormField label="Inicio" htmlFor="startTimeLocal" required error={errors.startTimeLocal?.message}>
              <Input id="startTimeLocal" type="time" invalid={!!errors.startTimeLocal} {...register('startTimeLocal')} />
            </FormField>
            <FormField label="Fin" htmlFor="endTimeLocal" required error={errors.endTimeLocal?.message}>
              <Input id="endTimeLocal" type="time" invalid={!!errors.endTimeLocal} {...register('endTimeLocal')} />
            </FormField>
          </div>

          <FormField label="Tipo de servicio" htmlFor="serviceLocationTypeCode" required error={errors.serviceLocationTypeCode?.message}>
            <Select id="serviceLocationTypeCode" invalid={!!errors.serviceLocationTypeCode} {...register('serviceLocationTypeCode')}>
              {locations.data?.map((location) => (
                <option key={location.id} value={location.code}>
                  {location.name}
                </option>
              ))}
            </Select>
          </FormField>

          <div className="grid grid-cols-2 gap-4">
            <FormField label="Válido desde" htmlFor="validFrom" hint="Opcional">
              <Input id="validFrom" type="date" {...register('validFrom')} />
            </FormField>
            <FormField label="Válido hasta" htmlFor="validTo" hint="Opcional">
              <Input id="validTo" type="date" {...register('validTo')} />
            </FormField>
          </div>

          <label className="flex items-center gap-2 text-sm text-slate-700">
            <input
              type="checkbox"
              className="size-4 rounded border-slate-300 text-teal-600 focus:ring-teal-500 dark:border-slate-500 dark:text-teal-400 dark:focus:ring-teal-500/30"
              {...register('active')}
            />
            Disponibilidad activa
          </label>
        </form>
      </Modal>
    </div>
  )
}
