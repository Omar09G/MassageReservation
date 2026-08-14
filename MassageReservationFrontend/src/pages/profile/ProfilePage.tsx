import { useEffect, useState } from 'react'
import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod'
import { toast } from 'sonner'
import { UserCircle } from 'lucide-react'
import { getUser, updateCustomerProfile, updateTherapistProfile, updateUser } from '../../api/users'
import { listCatalog } from '../../api/catalogs'
import { getErrorMessage } from '../../lib/api'
import { useAuthStore } from '../../store/authStore'
import { useQuery } from '@tanstack/react-query'
import { hasRole } from '../../lib/permissions'
import { ROLES } from '../../lib/permissions'
import { PageHeader } from '../../components/ui/PageHeader'
import { Card, CardBody, CardHeader } from '../../components/ui/Card'
import { Button } from '../../components/ui/Button'
import { Input } from '../../components/ui/Input'
import { Select } from '../../components/ui/Select'
import { Textarea } from '../../components/ui/Textarea'
import { FormField } from '../../components/ui/FormField'
import { AlertBanner } from '../../components/ui/AlertBanner'
import { Spinner } from '../../components/ui/Spinner'
import { Badge } from '../../components/ui/Badge'
import { formatDate } from '../../lib/format'

const baseSchema = z.object({
  firstName: z.string().min(1, 'El nombre es obligatorio'),
  lastName: z.string().min(1, 'Los apellidos son obligatorios'),
  phoneNumber: z.string().optional(),
  birthDate: z.string().optional(),
})

type BaseFormValues = z.infer<typeof baseSchema>

const therapistSchema = z.object({
  professionalLicense: z.string().optional(),
  canHomeService: z.boolean(),
  canLocalService: z.boolean(),
  homeServiceExtraPct: z.coerce.number().min(0).max(100).optional(),
  baseCurrencyCode: z.string().min(1, 'Selecciona la moneda'),
  yearsOfExperience: z.coerce.number().min(0).optional(),
  biography: z.string().optional(),
  approvalRequired: z.boolean(),
})

type TherapistFormValues = z.infer<typeof therapistSchema>

const customerSchema = z.object({
  preferredNotificationChannelId: z.coerce.number(),
  emergencyContactName: z.string().optional(),
  emergencyContactPhone: z.string().optional(),
  medicalNotes: z.string().optional(),
})

type CustomerFormValues = z.infer<typeof customerSchema>

export function ProfilePage() {
  const session = useAuthStore((state) => state.session)
  const userId = session?.userId ?? 0
  const isTherapist = hasRole(session?.roles, ROLES.THERAPIST)
  const isCustomer = hasRole(session?.roles, ROLES.CUSTOMER)

  const profile = useQuery({
    queryKey: ['user', userId],
    queryFn: () => getUser(userId),
  })
  const channels = useQuery({
    queryKey: ['catalog', 'NOTIFICATION_CHANNEL'],
    queryFn: () => listCatalog('NOTIFICATION_CHANNEL'),
  })

  const [serverError, setServerError] = useState<string | null>(null)
  const [saving, setSaving] = useState(false)

  const baseForm = useForm<BaseFormValues>({
    resolver: zodResolver(baseSchema),
    defaultValues: { firstName: '', lastName: '', phoneNumber: '', birthDate: '' },
  })
  const therapistForm = useForm<TherapistFormValues>({
    resolver: zodResolver(therapistSchema),
    defaultValues: {
      professionalLicense: '',
      canHomeService: true,
      canLocalService: true,
      homeServiceExtraPct: 0,
      baseCurrencyCode: 'MXN',
      yearsOfExperience: 0,
      biography: '',
      approvalRequired: true,
    },
  })
  const customerForm = useForm<CustomerFormValues>({
    resolver: zodResolver(customerSchema),
    defaultValues: {
      preferredNotificationChannelId: 0,
      emergencyContactName: '',
      emergencyContactPhone: '',
      medicalNotes: '',
    },
  })

  const user = profile.data

  useEffect(() => {
    if (!user) return
    baseForm.reset({
      firstName: user.firstName,
      lastName: user.lastName,
      phoneNumber: user.phoneNumber ?? '',
      birthDate: user.birthDate ?? '',
    })
    if (isTherapist) {
      therapistForm.reset({
        professionalLicense: user.details.professionalLicense ?? '',
        canHomeService: user.details.canHomeService === 'true',
        canLocalService: user.details.canLocalService === 'true',
        homeServiceExtraPct: Number(user.details.homeServiceExtraPct ?? 0),
        baseCurrencyCode: user.details.baseCurrencyCode ?? 'MXN',
        yearsOfExperience: Number(user.details.yearsOfExperience ?? 0),
        biography: user.details.biography ?? '',
        approvalRequired: user.details.approvalRequired === 'true',
      })
    }
    if (isCustomer) {
      customerForm.reset({
        preferredNotificationChannelId: Number(user.details.preferredNotificationChannelId ?? 0),
        emergencyContactName: user.details.emergencyContactName ?? '',
        emergencyContactPhone: user.details.emergencyContactPhone ?? '',
        medicalNotes: user.details.medicalNotes ?? '',
      })
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [user, isTherapist, isCustomer])

  const saveBase = async (values: BaseFormValues) => {
    setServerError(null)
    setSaving(true)
    try {
      await updateUser(userId, {
        firstName: values.firstName,
        lastName: values.lastName,
        phoneNumber: values.phoneNumber || undefined,
        birthDate: values.birthDate || undefined,
      })
      toast.success('Información general actualizada.')
      void profile.refetch()
    } catch (err) {
      setServerError(getErrorMessage(err))
    } finally {
      setSaving(false)
    }
  }

  const saveTherapist = async (values: TherapistFormValues) => {
    setServerError(null)
    setSaving(true)
    try {
      await updateTherapistProfile(userId, {
        therapistUserId: userId,
        professionalLicense: values.professionalLicense ?? '',
        canHomeService: values.canHomeService,
        canLocalService: values.canLocalService,
        homeServiceExtraPct: Number(values.homeServiceExtraPct ?? 0),
        baseCurrencyCode: values.baseCurrencyCode,
        yearsOfExperience: Number(values.yearsOfExperience ?? 0),
        biography: values.biography ?? '',
        approvalRequired: values.approvalRequired,
      })
      toast.success('Perfil de masajista actualizado.')
      void profile.refetch()
    } catch (err) {
      setServerError(getErrorMessage(err))
    } finally {
      setSaving(false)
    }
  }

  const saveCustomer = async (values: CustomerFormValues) => {
    setServerError(null)
    setSaving(true)
    try {
      await updateCustomerProfile(userId, {
        preferredNotificationChannelId: Number(values.preferredNotificationChannelId),
        emergencyContactName: values.emergencyContactName ?? '',
        emergencyContactPhone: values.emergencyContactPhone ?? '',
        medicalNotes: values.medicalNotes ?? '',
      })
      toast.success('Perfil de cliente actualizado.')
      void profile.refetch()
    } catch (err) {
      setServerError(getErrorMessage(err))
    } finally {
      setSaving(false)
    }
  }

  if (profile.isPending || channels.isPending) return <Spinner />
  if (profile.error) {
    return (
      <AlertBanner tone="error" title="No se pudo cargar tu perfil" message={getErrorMessage(profile.error)} />
    )
  }

  return (
    <div className="space-y-6">
      <PageHeader
        title="Perfil"
        description="Consulta y actualiza tu información."
        icon={<UserCircle className="size-5" />}
      />

      {serverError && <AlertBanner message={serverError} />}

      <div className="grid gap-6 lg:grid-cols-3">
        <Card>
          <CardHeader>
            <h3 className="font-semibold text-slate-800">Resumen</h3>
          </CardHeader>
          <CardBody className="space-y-3 text-sm">
            <div className="flex size-16 items-center justify-center rounded-full bg-gradient-to-br from-teal-500 to-emerald-600 text-2xl font-bold text-white">
              {(user?.firstName ?? '?').charAt(0)}
              {(user?.lastName ?? '').charAt(0)}
            </div>
            <div>
              <p className="font-medium text-slate-800">
                {user?.firstName} {user?.lastName}
              </p>
              <p className="text-slate-500">{user?.email}</p>
            </div>
            <dl className="space-y-2">
              <div className="flex justify-between">
                <dt className="text-slate-500">Tipo</dt>
                <dd className="font-medium text-slate-700">{user?.userTypeCode}</dd>
              </div>
              <div className="flex justify-between">
                <dt className="text-slate-500">Estado</dt>
                <dd>
                  <Badge tone={user?.active ? 'green' : 'slate'}>
                    {user?.userStatusCode}
                  </Badge>
                </dd>
              </div>
              <div className="flex justify-between">
                <dt className="text-slate-500">Nacimiento</dt>
                <dd className="text-slate-700">{formatDate(user?.birthDate)}</dd>
              </div>
              <div className="flex justify-between">
                <dt className="text-slate-500">Teléfono</dt>
                <dd className="text-slate-700">{user?.phoneNumber ?? '—'}</dd>
              </div>
            </dl>
            <div>
              <p className="mb-1 text-xs uppercase tracking-wider text-slate-400">Roles</p>
              <div className="flex flex-wrap gap-1">
                {user?.roles.map((role) => (
                  <span key={role} className="rounded-md bg-slate-100 px-2 py-0.5 text-[11px] font-medium text-slate-600">
                    {role.replace('ROLE_', '')}
                  </span>
                ))}
              </div>
            </div>
          </CardBody>
        </Card>

        <div className="space-y-6 lg:col-span-2">
          <Card>
            <CardHeader>
              <h3 className="font-semibold text-slate-800">Información general</h3>
            </CardHeader>
            <CardBody>
              <form onSubmit={baseForm.handleSubmit(saveBase)} className="grid gap-4 sm:grid-cols-2" noValidate>
                <FormField label="Nombre" htmlFor="firstName" required error={baseForm.formState.errors.firstName?.message}>
                  <Input id="firstName" invalid={!!baseForm.formState.errors.firstName} {...baseForm.register('firstName')} />
                </FormField>
                <FormField label="Apellidos" htmlFor="lastName" required error={baseForm.formState.errors.lastName?.message}>
                  <Input id="lastName" invalid={!!baseForm.formState.errors.lastName} {...baseForm.register('lastName')} />
                </FormField>
                <FormField label="Teléfono" htmlFor="phoneNumber">
                  <Input id="phoneNumber" {...baseForm.register('phoneNumber')} />
                </FormField>
                <FormField label="Fecha de nacimiento" htmlFor="birthDate">
                  <Input id="birthDate" type="date" {...baseForm.register('birthDate')} />
                </FormField>
                <div className="sm:col-span-2">
                  <Button type="submit" loading={saving}>
                    Guardar cambios
                  </Button>
                </div>
              </form>
            </CardBody>
          </Card>

          {isTherapist && (
            <Card>
              <CardHeader>
                <h3 className="font-semibold text-slate-800">Perfil de masajista</h3>
              </CardHeader>
              <CardBody>
                <form onSubmit={therapistForm.handleSubmit(saveTherapist)} className="grid gap-4 sm:grid-cols-2" noValidate>
                  <FormField label="Licencia profesional" htmlFor="professionalLicense">
                    <Input id="professionalLicense" {...therapistForm.register('professionalLicense')} />
                  </FormField>
                  <FormField label="Moneda base" htmlFor="baseCurrencyCode" error={therapistForm.formState.errors.baseCurrencyCode?.message}>
                    <Select id="baseCurrencyCode" invalid={!!therapistForm.formState.errors.baseCurrencyCode} {...therapistForm.register('baseCurrencyCode')}>
                      <option value="MXN">MXN</option>
                      <option value="USD">USD</option>
                      <option value="EUR">EUR</option>
                    </Select>
                  </FormField>
                  <FormField label="Años de experiencia" htmlFor="yearsOfExperience">
                    <Input id="yearsOfExperience" type="number" min={0} {...therapistForm.register('yearsOfExperience')} />
                  </FormField>
                  <FormField label="% extra servicio a domicilio" htmlFor="homeServiceExtraPct">
                    <Input id="homeServiceExtraPct" type="number" min={0} max={100} {...therapistForm.register('homeServiceExtraPct')} />
                  </FormField>
                  <div className="flex items-center gap-6 sm:col-span-2">
                    <label className="flex items-center gap-2 text-sm text-slate-700">
                      <input type="checkbox" className="size-4 rounded border-slate-300 text-teal-600 focus:ring-teal-500 dark:border-slate-500 dark:text-teal-400 dark:focus:ring-teal-500/30" {...therapistForm.register('canLocalService')} />
                      Servicio en local
                    </label>
                    <label className="flex items-center gap-2 text-sm text-slate-700">
                      <input type="checkbox" className="size-4 rounded border-slate-300 text-teal-600 focus:ring-teal-500 dark:border-slate-500 dark:text-teal-400 dark:focus:ring-teal-500/30" {...therapistForm.register('canHomeService')} />
                      Servicio a domicilio
                    </label>
                    <label className="flex items-center gap-2 text-sm text-slate-700">
                      <input type="checkbox" className="size-4 rounded border-slate-300 text-teal-600 focus:ring-teal-500 dark:border-slate-500 dark:text-teal-400 dark:focus:ring-teal-500/30" {...therapistForm.register('approvalRequired')} />
                      Requiere aprobación
                    </label>
                  </div>
                  <FormField label="Biografía" htmlFor="biography" className="sm:col-span-2">
                    <Textarea id="biography" rows={3} placeholder="Describe tu experiencia y especialidades…" {...therapistForm.register('biography')} />
                  </FormField>
                  <div className="sm:col-span-2">
                    <Button type="submit" loading={saving}>
                      Guardar perfil
                    </Button>
                  </div>
                </form>
              </CardBody>
            </Card>
          )}

          {isCustomer && (
            <Card>
              <CardHeader>
                <h3 className="font-semibold text-slate-800">Perfil de cliente</h3>
              </CardHeader>
              <CardBody>
                <form onSubmit={customerForm.handleSubmit(saveCustomer)} className="grid gap-4 sm:grid-cols-2" noValidate>
                  <FormField label="Canal de notificación preferido" htmlFor="preferredNotificationChannelId" className="sm:col-span-2">
                    <Select id="preferredNotificationChannelId" {...customerForm.register('preferredNotificationChannelId')}>
                      <option value={0}>Selecciona…</option>
                      {channels.data?.map((channel) => (
                        <option key={channel.id} value={channel.id}>
                          {channel.name}
                        </option>
                      ))}
                    </Select>
                  </FormField>
                  <FormField label="Contacto de emergencia" htmlFor="emergencyContactName">
                    <Input id="emergencyContactName" {...customerForm.register('emergencyContactName')} />
                  </FormField>
                  <FormField label="Teléfono de emergencia" htmlFor="emergencyContactPhone">
                    <Input id="emergencyContactPhone" {...customerForm.register('emergencyContactPhone')} />
                  </FormField>
                  <FormField label="Notas médicas" htmlFor="medicalNotes" className="sm:col-span-2">
                    <Textarea id="medicalNotes" rows={3} {...customerForm.register('medicalNotes')} />
                  </FormField>
                  <div className="sm:col-span-2">
                    <Button type="submit" loading={saving}>
                      Guardar perfil
                    </Button>
                  </div>
                </form>
              </CardBody>
            </Card>
          )}
        </div>
      </div>
    </div>
  )
}
