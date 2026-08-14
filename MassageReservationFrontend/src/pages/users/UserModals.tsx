import { useEffect, useState } from 'react'
import { useForm, Controller } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod'
import { toast } from 'sonner'
import { useQuery } from '@tanstack/react-query'
import { createUser, assignRoles } from '../../api/users'
import { getErrorMessage } from '../../lib/api'
import { listCatalog } from '../../api/catalogs'
import { Modal } from '../../components/ui/Modal'
import { Button } from '../../components/ui/Button'
import { Input } from '../../components/ui/Input'
import { Select } from '../../components/ui/Select'
import { FormField } from '../../components/ui/FormField'
import { AlertBanner } from '../../components/ui/AlertBanner'
import { ROLES } from '../../lib/permissions'
import type { UserCreateRequest, UserResponse } from '../../types/user'

const USER_TYPES = ['ADMINISTRATOR', 'CUSTOMER', 'THERAPIST'] as const
const USER_STATUSES = ['ACTIVE', 'INACTIVE', 'BLOCKED'] as const
const ROLE_OPTIONS = [
  { code: ROLES.ADMIN, label: 'Administrador' },
  { code: ROLES.CUSTOMER, label: 'Cliente' },
  { code: ROLES.THERAPIST, label: 'Masajista' },
]

const createSchema = z
  .object({
    email: z.string().min(1, 'El correo es obligatorio').email('Correo inválido'),
    password: z.string().min(8, 'Mínimo 8 caracteres').max(64),
    firstName: z.string().min(1, 'El nombre es obligatorio'),
    lastName: z.string().min(1, 'Los apellidos son obligatorios'),
    phoneNumber: z.string().optional(),
    birthDate: z.string().optional(),
    userTypeCode: z.string().min(1, 'Selecciona el tipo'),
    userStatusCode: z.string().min(1, 'Selecciona el estado'),
    roleCodes: z.array(z.string()).min(1, 'Asigna al menos un rol!'),
  })
  .superRefine((data, ctx) => {
    if (
      data.userTypeCode === 'ADMINISTRATOR' &&
      !data.roleCodes.includes(ROLES.ADMIN)
    ) {
      ctx.addIssue({
        code: z.ZodIssueCode.custom,
        message: 'Un usuario administrador debe tener el rol ROLE_ADMIN.',
        path: ['roleCodes'],
      })
    }
  })

type CreateFormValues = z.infer<typeof createSchema>

interface UserFormModalProps {
  open: boolean
  onClose: () => void
  onSuccess: () => void
}

export function UserFormModal({ open, onClose, onSuccess }: UserFormModalProps) {
  const userTypes = useQuery({
    queryKey: ['catalog', 'USER_TYPE'],
    queryFn: () => listCatalog('USER_TYPE'),
  })
  const userStatuses = useQuery({
    queryKey: ['catalog', 'USER_STATUS'],
    queryFn: () => listCatalog('USER_STATUS'),
  })
  const [serverError, setServerError] = useState<string | null>(null)

  const {
    register,
    handleSubmit,
    reset,
    watch,
    control,
    formState: { errors, isSubmitting },
  } = useForm<CreateFormValues>({
    resolver: zodResolver(createSchema),
    defaultValues: {
      email: '',
      password: '',
      firstName: '',
      lastName: '',
      phoneNumber: '',
      birthDate: '',
      userTypeCode: '',
      userStatusCode: 'ACTIVE',
      roleCodes: [],
    },
  })

  useEffect(() => {
    if (open) {
      setServerError(null)
      reset({
        email: '',
        password: '',
        firstName: '',
        lastName: '',
        phoneNumber: '',
        birthDate: '',
        userTypeCode: 'CUSTOMER',
        userStatusCode: 'ACTIVE',
        roleCodes: [],
      })
    }
  }, [open, reset])

  const userTypeCode = watch('userTypeCode')
  const roleCodes = watch('roleCodes')

  const onSubmit = async (values: CreateFormValues) => {
    setServerError(null)
    if (values.roleCodes.length === 0) {
      setServerError('Asigna al menos un rol al usuario.')
      return
    }
    const payload: UserCreateRequest = {
      ...values,
      roleCodes: values.roleCodes,
      phoneNumber: values.phoneNumber || undefined,
      birthDate: values.birthDate || undefined,
    }
    try {
      await createUser(payload)
      toast.success('Usuario creado correctamente.')
      onSuccess()
      onClose()
    } catch (err) {
      setServerError(getErrorMessage(err))
    }
  }

  const roleError = errors.roleCodes?.message

  return (
    <Modal
      open={open}
      onClose={onClose}
      title="Nuevo usuario"
      description="Crea un usuario y asígnale su tipo y roles."
      size="lg"
      footer={
        <>
          <Button variant="outline" onClick={onClose} disabled={isSubmitting}>
            Cancelar
          </Button>
          <Button type="submit" form="user-form" loading={isSubmitting}>
            Crear usuario
          </Button>
        </>
      }
    >
      {serverError && <AlertBanner message={serverError} className="mb-4" />}
      <form id="user-form" onSubmit={handleSubmit(onSubmit)} className="space-y-4">
        <div className="grid gap-4 sm:grid-cols-2">
          <FormField label="Correo electrónico" htmlFor="email" required error={errors.email?.message}>
            <Input id="email" type="email" invalid={!!errors.email} {...register('email')} />
          </FormField>
          <FormField label="Contraseña" htmlFor="password" required hint="Mínimo 8 caracteres" error={errors.password?.message}>
            <Input id="password" type="password" autoComplete="new-password" invalid={!!errors.password} {...register('password')} />
          </FormField>
        </div>
        <div className="grid gap-4 sm:grid-cols-2">
          <FormField label="Nombre" htmlFor="firstName" required error={errors.firstName?.message}>
            <Input id="firstName" invalid={!!errors.firstName} {...register('firstName')} />
          </FormField>
          <FormField label="Apellidos" htmlFor="lastName" required error={errors.lastName?.message}>
            <Input id="lastName" invalid={!!errors.lastName} {...register('lastName')} />
          </FormField>
        </div>
        <div className="grid gap-4 sm:grid-cols-2">
          <FormField label="Teléfono" htmlFor="phoneNumber">
            <Input id="phoneNumber" {...register('phoneNumber')} />
          </FormField>
          <FormField label="Fecha de nacimiento" htmlFor="birthDate">
            <Input id="birthDate" type="date" {...register('birthDate')} />
          </FormField>
        </div>
        <div className="grid gap-4 sm:grid-cols-2">
          <FormField label="Tipo de usuario" htmlFor="userTypeCode" required error={errors.userTypeCode?.message}>
            <Select id="userTypeCode" invalid={!!errors.userTypeCode} {...register('userTypeCode')}>
              <option value="">Selecciona…</option>
              {USER_TYPES.map((code) => {
                const catalog = userTypes.data?.find((item) => item.code === code)
                return (
                  <option key={code} value={code}>
                    {catalog?.name ?? code}
                  </option>
                )
              })}
            </Select>
          </FormField>
          <FormField label="Estado" htmlFor="userStatusCode" required error={errors.userStatusCode?.message}>
            <Select id="userStatusCode" invalid={!!errors.userStatusCode} {...register('userStatusCode')}>
              {USER_STATUSES.map((code) => {
                const catalog = userStatuses.data?.find((item) => item.code === code)
                return (
                  <option key={code} value={code}>
                    {catalog?.name ?? code}
                  </option>
                )
              })}
            </Select>
          </FormField>
        </div>

        <div>
          <span className="mb-2 block text-sm font-medium text-slate-700">
            Roles <span className="text-rose-500">*</span>
          </span>
          <Controller
            control={control}
            name="roleCodes"
            render={({ field }) => (
              <div className="grid gap-2 sm:grid-cols-3">
                {ROLE_OPTIONS.map((role) => {
                  const checked = field.value.includes(role.code)
                  return (
                    <label
                      key={role.code}
                      className={
                        checked
                          ? 'flex cursor-pointer items-center gap-2 rounded-lg border border-teal-500 bg-teal-50 px-3 py-2 text-sm text-teal-700 dark:border-teal-400 dark:bg-teal-950 dark:text-teal-300'
                          : 'flex cursor-pointer items-center gap-2 rounded-lg border border-slate-200 px-3 py-2 text-sm text-slate-600 hover:border-slate-300'
                      }
                    >
                      <input
                        type="checkbox"
                        checked={checked}
                        onChange={(event) => {
                          const value = event.target.checked
                            ? [...field.value, role.code]
                            : field.value.filter((item) => item !== role.code)
                          field.onChange(value)
                        }}
                        className="size-4 rounded border-slate-300 text-teal-600 focus:ring-teal-500 dark:border-slate-500 dark:text-teal-400 dark:focus:ring-teal-500/30"
                      />
                      {role.label}
                    </label>
                  )
                })}
              </div>
            )}
          />
          {(roleError || (userTypeCode === 'ADMINISTRATOR' && !roleCodes.includes(ROLES.ADMIN))) && (
            <p className="mt-1 text-xs text-rose-600">
              {roleError ?? 'Un usuario administrador debe tener el rol ROLE_ADMIN.'}
            </p>
          )}
        </div>
      </form>
    </Modal>
  )
}

interface UserRolesModalProps {
  user: UserResponse
  open: boolean
  onClose: () => void
  onSuccess: () => void
}

export function UserRolesModal({ user, open, onClose, onSuccess }: UserRolesModalProps) {
  const [selectedRoles, setSelectedRoles] = useState<string[]>([])
  const [serverError, setServerError] = useState<string | null>(null)
  const [saving, setSaving] = useState(false)

  useEffect(() => {
    if (open) {
      setSelectedRoles(user.roles)
      setServerError(null)
    }
  }, [open, user])

  const toggleRole = (code: string) => {
    setSelectedRoles((prev) =>
      prev.includes(code) ? prev.filter((item) => item !== code) : [...prev, code],
    )
  }

  const handleSave = async () => {
    if (selectedRoles.length === 0) {
      setServerError('Asigna al menos un rol.')
      return
    }
    setServerError(null)
    setSaving(true)
    try {
      await assignRoles(user.userId, { roleCodes: selectedRoles })
      toast.success('Roles actualizados. La sesión del usuario se reiniciará.')
      onSuccess()
      onClose()
    } catch (err) {
      setServerError(getErrorMessage(err))
    } finally {
      setSaving(false)
    }
  }

  return (
    <Modal
      open={open}
      onClose={onClose}
      title={`Roles de ${user.firstName} ${user.lastName}`}
      description="Los permisos del usuario se recalculan al cambiar sus roles."
      footer={
        <>
          <Button variant="outline" onClick={onClose} disabled={saving}>
            Cancelar
          </Button>
          <Button onClick={handleSave} loading={saving}>
            Guardar roles
          </Button>
        </>
      }
    >
      {serverError && <AlertBanner message={serverError} className="mb-4" />}
      <div className="space-y-2">
        {ROLE_OPTIONS.map((role) => (
          <label
            key={role.code}
            className={
              selectedRoles.includes(role.code)
                ? 'flex cursor-pointer items-center gap-2 rounded-lg border border-teal-500 bg-teal-50 px-3 py-2.5 text-sm text-teal-700 dark:border-teal-400 dark:bg-teal-950 dark:text-teal-300'
                : 'flex cursor-pointer items-center gap-2 rounded-lg border border-slate-200 px-3 py-2.5 text-sm text-slate-600 hover:border-slate-300'
            }
          >
            <input
              type="checkbox"
              checked={selectedRoles.includes(role.code)}
              onChange={() => toggleRole(role.code)}
              className="size-4 rounded border-slate-300 text-teal-600 focus:ring-teal-500 dark:border-slate-500 dark:text-teal-400 dark:focus:ring-teal-500/30"
            />
            <span>
              <span className="font-medium">{role.label}</span>
              <span className="ml-2 text-xs text-slate-400">{role.code}</span>
            </span>
          </label>
        ))}
      </div>
    </Modal>
  )
}
