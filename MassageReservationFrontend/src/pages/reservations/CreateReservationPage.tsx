import { useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { useForm, Controller } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod'
import { toast } from 'sonner'
import { CalendarPlus, Home, Store } from 'lucide-react'
import { createReservation } from '../../api/reservations'
import { listMassagePackages, listMassageTypes, listTherapists } from '../../api/reference'
import { listCatalog } from '../../api/catalogs'
import { getErrorMessage } from '../../lib/api'
import { useQuery } from '@tanstack/react-query'
import { PageHeader } from '../../components/ui/PageHeader'
import { Card, CardBody, CardHeader } from '../../components/ui/Card'
import { Button } from '../../components/ui/Button'
import { Input } from '../../components/ui/Input'
import { Select } from '../../components/ui/Select'
import { Textarea } from '../../components/ui/Textarea'
import { FormField } from '../../components/ui/FormField'
import { AlertBanner } from '../../components/ui/AlertBanner'
import { Spinner } from '../../components/ui/Spinner'
import { cn } from '../../lib/cn'

const createSchema = z
  .object({
    therapistUserId: z.coerce.number().min(1, 'Selecciona un masajista'),
    serviceLocationTypeCode: z.string().min(1, 'Selecciona el tipo de servicio'),
    scheduledStartAtLocal: z.string().min(1, 'Selecciona la fecha de inicio'),
    scheduledEndAtLocal: z.string().min(1, 'Selecciona la fecha de fin'),
    massageTypeId: z.coerce.number().optional(),
    massagePackageId: z.coerce.number().optional(),
    serviceAddressLine: z.string().optional(),
    serviceNeighborhood: z.string().optional(),
    serviceCity: z.string().optional(),
    serviceState: z.string().optional(),
    servicePostalCode: z.string().optional(),
    serviceReference: z.string().optional(),
    customerNotes: z.string().optional(),
  })
  .superRefine((data, ctx) => {
    const hasType = data.massageTypeId != null && data.massageTypeId > 0
    const hasPackage = data.massagePackageId != null && data.massagePackageId > 0
    if (hasType === hasPackage) {
      ctx.addIssue({
        code: z.ZodIssueCode.custom,
        message: 'Selecciona un tipo de masaje o un paquete, pero no ambos.',
        path: ['massageTypeId'],
      })
    }
    const start = new Date(data.scheduledStartAtLocal)
    const end = new Date(data.scheduledEndAtLocal)
    if (start <= new Date()) {
      ctx.addIssue({
        code: z.ZodIssueCode.custom,
        message: 'La fecha de inicio debe ser futura.',
        path: ['scheduledStartAtLocal'],
      })
    }
    if (end <= start) {
      ctx.addIssue({
        code: z.ZodIssueCode.custom,
        message: 'La fecha de fin debe ser posterior al inicio.',
        path: ['scheduledEndAtLocal'],
      })
    }
  })

type CreateFormValues = z.infer<typeof createSchema>

type SelectionMode = 'type' | 'package'

export function CreateReservationPage() {
  const navigate = useNavigate()
  const therapists = useQuery({
    queryKey: ['therapists'],
    queryFn: listTherapists,
  })
  const massageTypes = useQuery({
    queryKey: ['massageTypes'],
    queryFn: listMassageTypes,
  })
  const massagePackages = useQuery({
    queryKey: ['massagePackages'],
    queryFn: listMassagePackages,
  })
  const locations = useQuery({
    queryKey: ['catalog', 'SERVICE_LOCATION_TYPE'],
    queryFn: () => listCatalog('SERVICE_LOCATION_TYPE'),
  })
  const [mode, setMode] = useState<SelectionMode>('type')
  const [serverError, setServerError] = useState<string | null>(null)

  const {
    register,
    handleSubmit,
    watch,
    control,
    formState: { errors, isSubmitting },
  } = useForm<CreateFormValues>({
    resolver: zodResolver(createSchema),
    defaultValues: {
      therapistUserId: 0,
      serviceLocationTypeCode: '',
      scheduledStartAtLocal: '',
      scheduledEndAtLocal: '',
      massageTypeId: 0,
      massagePackageId: 0,
    },
  })

  const serviceLocation = watch('serviceLocationTypeCode')

  const loading =
    therapists.isPending ||
    massageTypes.isPending ||
    massagePackages.isPending ||
    locations.isPending
  const loadError = therapists.error ?? massageTypes.error ?? massagePackages.error ?? locations.error

  const onSubmit = async (values: CreateFormValues) => {
    setServerError(null)
    try {
      const payload = {
        therapistUserId: values.therapistUserId,
        serviceLocationTypeCode: values.serviceLocationTypeCode,
        scheduledStartAtLocal: values.scheduledStartAtLocal,
        scheduledEndAtLocal: values.scheduledEndAtLocal,
        massageTypeId: values.massageTypeId && values.massageTypeId > 0 ? values.massageTypeId : undefined,
        massagePackageId:
          values.massagePackageId && values.massagePackageId > 0 ? values.massagePackageId : undefined,
        serviceAddressLine: values.serviceAddressLine || undefined,
        serviceNeighborhood: values.serviceNeighborhood || undefined,
        serviceCity: values.serviceCity || undefined,
        serviceState: values.serviceState || undefined,
        servicePostalCode: values.servicePostalCode || undefined,
        serviceReference: values.serviceReference || undefined,
        customerNotes: values.customerNotes || undefined,
      }
      const created = await createReservation(payload)
      toast.success(`Reservación ${created.folio} creada correctamente.`)
      navigate('/reservations')
    } catch (err) {
      setServerError(getErrorMessage(err))
    }
  }

  if (loading) return <Spinner />
  if (loadError) {
    return (
      <AlertBanner
        tone="error"
        title="No se pudo cargar la información"
        message={loadError ? getErrorMessage(loadError) : ''}
      />
    )
  }

  return (
    <div className="mx-auto max-w-3xl space-y-6">
      <PageHeader
        title="Nueva Reservación"
        description="Agenda un masaje seleccionando terapeuta, servicio y horario."
        icon={<CalendarPlus className="size-5" />}
      />

      <Card>
        <CardHeader>
          <h3 className="font-semibold text-slate-800">Datos de la reservación</h3>
        </CardHeader>
        <CardBody>
          {serverError && <AlertBanner message={serverError} className="mb-4" />}
          <form onSubmit={handleSubmit(onSubmit)} className="space-y-5" noValidate>
            <FormField
              label="Masajista"
              htmlFor="therapistUserId"
              required
              error={errors.therapistUserId?.message}
            >
              <Select id="therapistUserId" invalid={!!errors.therapistUserId} {...register('therapistUserId')}>
                <option value="">Selecciona un masajista…</option>
                {therapists.data?.map((therapist) => (
                  <option key={therapist.userId} value={therapist.userId}>
                    {therapist.firstName} {therapist.lastName}
                  </option>
                ))}
              </Select>
            </FormField>

            <div>
              <span className="mb-2 block text-sm font-medium text-slate-700">
                Tipo de servicio <span className="text-rose-500">*</span>
              </span>
              <div className="grid gap-3 sm:grid-cols-2">
                {locations.data?.map((location) => (
                  <label
                    key={location.id}
                    className={cn(
                      'flex cursor-pointer items-center gap-3 rounded-lg border p-3 transition-colors',
                      serviceLocation === location.code
                        ? 'border-teal-500 bg-teal-50 ring-1 ring-teal-500 dark:border-teal-400 dark:bg-teal-950 dark:ring-teal-500/40'
                        : 'border-slate-200 hover:border-slate-300',
                    )}
                  >
                    <input
                      type="radio"
                      value={location.code}
                      className="sr-only"
                      {...register('serviceLocationTypeCode')}
                    />
                    {location.code === 'LOCAL' ? (
                      <Store className="size-5 text-teal-600 dark:text-teal-400" aria-hidden="true" />
                    ) : (
                      <Home className="size-5 text-teal-600 dark:text-teal-400" aria-hidden="true" />
                    )}
                    <div>
                      <p className="text-sm font-medium text-slate-800">{location.name}</p>
                      <p className="text-xs text-slate-500">{location.description}</p>
                    </div>
                  </label>
                ))}
              </div>
              {errors.serviceLocationTypeCode && (
                <p className="mt-1 text-xs text-rose-600">{errors.serviceLocationTypeCode.message}</p>
              )}
            </div>

            {serviceLocation === 'HOME' && (
              <div className="grid gap-4 rounded-lg border border-slate-200 bg-slate-50 p-4 sm:grid-cols-2">
                <FormField label="Dirección" htmlFor="serviceAddressLine">
                  <Input id="serviceAddressLine" placeholder="Calle y número" {...register('serviceAddressLine')} />
                </FormField>
                <FormField label="Colonia" htmlFor="serviceNeighborhood">
                  <Input id="serviceNeighborhood" placeholder="Colonia" {...register('serviceNeighborhood')} />
                </FormField>
                <FormField label="Ciudad" htmlFor="serviceCity">
                  <Input id="serviceCity" placeholder="Ciudad" {...register('serviceCity')} />
                </FormField>
                <FormField label="Estado" htmlFor="serviceState">
                  <Input id="serviceState" placeholder="Estado" {...register('serviceState')} />
                </FormField>
                <FormField label="Código postal" htmlFor="servicePostalCode">
                  <Input id="servicePostalCode" placeholder="00000" {...register('servicePostalCode')} />
                </FormField>
                <FormField label="Referencia" htmlFor="serviceReference">
                  <Input id="serviceReference" placeholder="Puntos de referencia" {...register('serviceReference')} />
                </FormField>
              </div>
            )}

            <div>
              <span className="mb-2 block text-sm font-medium text-slate-700">
                Servicio solicitado <span className="text-rose-500">*</span>
              </span>
              <div className="mb-3 inline-flex rounded-lg bg-slate-100 p-1">
                <button
                  type="button"
                  onClick={() => setMode('type')}
                  className={cn(
                    'rounded-md px-4 py-1.5 text-sm font-medium transition-colors',
                    mode === 'type' ? 'bg-white text-slate-900 shadow-sm dark:bg-slate-200 dark:text-slate-100' : 'text-slate-500',
                  )}
                >
                  Tipo de masaje
                </button>
                <button
                  type="button"
                  onClick={() => setMode('package')}
                  className={cn(
                    'rounded-md px-4 py-1.5 text-sm font-medium transition-colors',
                    mode === 'package' ? 'bg-white text-slate-900 shadow-sm dark:bg-slate-200 dark:text-slate-100' : 'text-slate-500',
                  )}
                >
                  Paquete
                </button>
              </div>
              {mode === 'type' ? (
                <FormField label="Tipo de masaje" htmlFor="massageTypeId" error={errors.massageTypeId?.message}>
                  <Controller
                    name="massageTypeId"
                    control={control}
                    render={({ field }) => (
                      <Select id="massageTypeId" {...field}>
                        <option value={0}>Selecciona…</option>
                        {massageTypes.data?.map((type) => (
                          <option key={type.massageTypeId} value={type.massageTypeId}>
                            {type.name} — {type.durationMinutes} min — $
                            {type.localPrice}
                          </option>
                        ))}
                      </Select>
                    )}
                  />
                </FormField>
              ) : (
                <FormField label="Paquete" htmlFor="massagePackageId" error={errors.massagePackageId?.message}>
                  <Controller
                    name="massagePackageId"
                    control={control}
                    render={({ field }) => (
                      <Select id="massagePackageId" {...field}>
                        <option value={0}>Selecciona…</option>
                        {massagePackages.data?.map((pkg) => (
                          <option key={pkg.massagePackageId} value={pkg.massagePackageId}>
                            {pkg.name} — {pkg.totalDurationMinutes} min — $
                            {pkg.localPrice}
                          </option>
                        ))}
                      </Select>
                    )}
                  />
                </FormField>
              )}
            </div>

            <div className="grid gap-4 sm:grid-cols-2">
              <FormField label="Inicio" htmlFor="scheduledStartAtLocal" required error={errors.scheduledStartAtLocal?.message}>
                <Input id="scheduledStartAtLocal" type="datetime-local" invalid={!!errors.scheduledStartAtLocal} {...register('scheduledStartAtLocal')} />
              </FormField>
              <FormField label="Fin" htmlFor="scheduledEndAtLocal" required error={errors.scheduledEndAtLocal?.message}>
                <Input id="scheduledEndAtLocal" type="datetime-local" invalid={!!errors.scheduledEndAtLocal} {...register('scheduledEndAtLocal')} />
              </FormField>
            </div>

            <FormField label="Notas para el terapeuta" htmlFor="customerNotes">
              <Textarea id="customerNotes" rows={3} placeholder="Preferencias, molestias, instrucciones…" {...register('customerNotes')} />
            </FormField>

            <div className="flex justify-end gap-3 border-t border-slate-100 pt-4">
              <Button type="button" variant="outline" onClick={() => navigate(-1)}>
                Cancelar
              </Button>
              <Button type="submit" loading={isSubmitting} icon={<CalendarPlus className="size-4" />}>
                Crear reservación
              </Button>
            </div>
          </form>
        </CardBody>
      </Card>
    </div>
  )
}
