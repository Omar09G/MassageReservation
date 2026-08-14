import { useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod'
import { toast } from 'sonner'
import { Eye, EyeOff, UserPlus } from 'lucide-react'
import { register as registerUser } from '../../api/auth'
import { getErrorMessage } from '../../lib/api'
import { useAuthStore } from '../../store/authStore'
import { Button } from '../../components/ui/Button'
import { Input } from '../../components/ui/Input'
import { FieldError } from '../../components/ui/FieldError'
import { AlertBanner } from '../../components/ui/AlertBanner'
import { AuthShell } from './AuthShell'

const registerSchema = z
  .object({
    email: z.string().min(1, 'El correo es obligatorio').email('Correo electrónico inválido'),
    password: z
      .string()
      .min(8, 'La contraseña debe tener al menos 8 caracteres')
      .max(64, 'La contraseña no puede exceder 64 caracteres'),
    confirmPassword: z.string().min(1, 'Confirma tu contraseña'),
    firstName: z.string().min(1, 'El nombre es obligatorio'),
    lastName: z.string().min(1, 'Los apellidos son obligatorios'),
    phoneNumber: z
      .string()
      .optional()
      .refine((value) => !value || /^[0-9+\-\s]{8,15}$/.test(value), {
        message: 'Número de teléfono inválido',
      }),
    birthDate: z.string().optional(),
  })
  .refine((data) => data.password === data.confirmPassword, {
    message: 'Las contraseñas no coinciden',
    path: ['confirmPassword'],
  })

type RegisterFormValues = z.infer<typeof registerSchema>

export function RegisterPage() {
  const navigate = useNavigate()
  const setSession = useAuthStore((state) => state.setSession)
  const [showPassword, setShowPassword] = useState(false)
  const [serverError, setServerError] = useState<string | null>(null)

  const {
    register,
    handleSubmit,
    formState: { errors, isSubmitting },
  } = useForm<RegisterFormValues>({
    resolver: zodResolver(registerSchema),
    defaultValues: {
      email: '',
      password: '',
      confirmPassword: '',
      firstName: '',
      lastName: '',
      phoneNumber: '',
      birthDate: '',
    },
  })

  const onSubmit = async (values: RegisterFormValues) => {
    setServerError(null)
    try {
      const session = await registerUser({
        email: values.email,
        password: values.password,
        firstName: values.firstName,
        lastName: values.lastName,
        phoneNumber: values.phoneNumber || undefined,
        birthDate: values.birthDate || undefined,
      })
      setSession(session)
      toast.success('¡Cuenta creada correctamente!')
      navigate('/dashboard', { replace: true })
    } catch (err) {
      setServerError(getErrorMessage(err))
    }
  }

  return (
    <AuthShell
      title="Crear cuenta"
      subtitle="Regístrate para comenzar a reservar tus masajes."
    >
      {serverError && <AlertBanner message={serverError} className="mb-4" />}
      <form onSubmit={handleSubmit(onSubmit)} className="space-y-4" noValidate>
        <div className="grid gap-4 sm:grid-cols-2">
          <div className="space-y-1.5">
            <label htmlFor="firstName" className="block text-sm font-medium text-slate-700">
              Nombre
            </label>
            <Input
              id="firstName"
              placeholder="Nombre"
              autoComplete="given-name"
              invalid={!!errors.firstName}
              {...register('firstName')}
            />
            <FieldError message={errors.firstName?.message} />
          </div>
          <div className="space-y-1.5">
            <label htmlFor="lastName" className="block text-sm font-medium text-slate-700">
              Apellidos
            </label>
            <Input
              id="lastName"
              placeholder="Apellidos"
              autoComplete="family-name"
              invalid={!!errors.lastName}
              {...register('lastName')}
            />
            <FieldError message={errors.lastName?.message} />
          </div>
        </div>

        <div className="space-y-1.5">
          <label htmlFor="email" className="block text-sm font-medium text-slate-700">
            Correo electrónico
          </label>
          <Input
            id="email"
            type="email"
            autoComplete="email"
            placeholder="tucorreo@ejemplo.com"
            invalid={!!errors.email}
            {...register('email')}
          />
          <FieldError message={errors.email?.message} />
        </div>

        <div className="grid gap-4 sm:grid-cols-2">
          <div className="space-y-1.5">
            <label htmlFor="password" className="block text-sm font-medium text-slate-700">
              Contraseña
            </label>
            <div className="relative">
              <Input
                id="password"
                type={showPassword ? 'text' : 'password'}
                autoComplete="new-password"
                placeholder="Mínimo 8 caracteres"
                invalid={!!errors.password}
                className="pr-10"
                {...register('password')}
              />
              <button
                type="button"
                onClick={() => setShowPassword((prev) => !prev)}
                className="absolute inset-y-0 right-0 flex items-center px-3 text-slate-400 hover:text-slate-600"
                aria-label={showPassword ? 'Ocultar contraseña' : 'Mostrar contraseña'}
              >
                {showPassword ? <EyeOff className="size-4" /> : <Eye className="size-4" />}
              </button>
            </div>
            <FieldError message={errors.password?.message} />
          </div>
          <div className="space-y-1.5">
            <label htmlFor="confirmPassword" className="block text-sm font-medium text-slate-700">
              Confirmar contraseña
            </label>
            <Input
              id="confirmPassword"
              type={showPassword ? 'text' : 'password'}
              autoComplete="new-password"
              placeholder="Repite la contraseña"
              invalid={!!errors.confirmPassword}
              {...register('confirmPassword')}
            />
            <FieldError message={errors.confirmPassword?.message} />
          </div>
        </div>

        <div className="grid gap-4 sm:grid-cols-2">
          <div className="space-y-1.5">
            <label htmlFor="phoneNumber" className="block text-sm font-medium text-slate-700">
              Teléfono
            </label>
            <Input
              id="phoneNumber"
              placeholder="55 0000 0000"
              autoComplete="tel"
              invalid={!!errors.phoneNumber}
              {...register('phoneNumber')}
            />
            <FieldError message={errors.phoneNumber?.message} />
          </div>
          <div className="space-y-1.5">
            <label htmlFor="birthDate" className="block text-sm font-medium text-slate-700">
              Fecha de nacimiento
            </label>
            <Input id="birthDate" type="date" {...register('birthDate')} />
            <FieldError message={errors.birthDate?.message} />
          </div>
        </div>

        <Button
          type="submit"
          size="lg"
          loading={isSubmitting}
          icon={<UserPlus className="size-4" />}
          className="w-full"
        >
          Crear cuenta
        </Button>
      </form>

<p className="mt-6 text-center text-sm text-slate-500">
          ¿Ya tienes cuenta?{' '}
          <Link to="/login" className="font-medium text-teal-600 hover:text-teal-700 dark:text-teal-400 dark:hover:text-teal-300">
            Inicia sesión
          </Link>
        </p>
    </AuthShell>
  )
}
