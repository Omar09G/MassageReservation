import { useState } from 'react'
import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod'
import { toast } from 'sonner'
import { KeyRound } from 'lucide-react'
import { changePassword } from '../../api/auth'
import { getErrorMessage } from '../../lib/api'
import { PageHeader } from '../../components/ui/PageHeader'
import { Card, CardBody } from '../../components/ui/Card'
import { Button } from '../../components/ui/Button'
import { Input } from '../../components/ui/Input'
import { FormField } from '../../components/ui/FormField'
import { AlertBanner } from '../../components/ui/AlertBanner'

const passwordSchema = z
  .object({
    currentPassword: z.string().min(1, 'Ingresa tu contraseña actual'),
    newPassword: z
      .string()
      .min(8, 'La nueva contraseña debe tener al menos 8 caracteres')
      .max(64, 'La contraseña no puede exceder 64 caracteres'),
    confirmPassword: z.string().min(1, 'Confirma la nueva contraseña'),
  })
  .refine((data) => data.newPassword === data.confirmPassword, {
    message: 'Las contraseñas no coinciden',
    path: ['confirmPassword'],
  })

type PasswordFormValues = z.infer<typeof passwordSchema>

export function ChangePasswordPage() {
  const [serverError, setServerError] = useState<string | null>(null)

  const {
    register,
    handleSubmit,
    reset,
    formState: { errors, isSubmitting },
  } = useForm<PasswordFormValues>({
    resolver: zodResolver(passwordSchema),
    defaultValues: { currentPassword: '', newPassword: '', confirmPassword: '' },
  })

  const onSubmit = async (values: PasswordFormValues) => {
    setServerError(null)
    try {
      await changePassword({
        currentPassword: values.currentPassword,
        newPassword: values.newPassword,
      })
      toast.success('Contraseña actualizada correctamente.')
      reset()
    } catch (err) {
      setServerError(getErrorMessage(err))
    }
  }

  return (
    <div className="mx-auto max-w-xl space-y-6">
      <PageHeader
        title="Cambiar Contraseña"
        description="Actualiza la contraseña de tu cuenta."
        icon={<KeyRound className="size-5" />}
      />

      <Card>
        <CardBody>
          {serverError && <AlertBanner message={serverError} className="mb-4" />}
          <form onSubmit={handleSubmit(onSubmit)} className="space-y-4" noValidate>
            <FormField
              label="Contraseña actual"
              htmlFor="currentPassword"
              required
              error={errors.currentPassword?.message}
            >
              <Input
                id="currentPassword"
                type="password"
                autoComplete="current-password"
                invalid={!!errors.currentPassword}
                {...register('currentPassword')}
              />
            </FormField>
            <FormField
              label="Nueva contraseña"
              htmlFor="newPassword"
              required
              hint="Mínimo 8 caracteres"
              error={errors.newPassword?.message}
            >
              <Input
                id="newPassword"
                type="password"
                autoComplete="new-password"
                invalid={!!errors.newPassword}
                {...register('newPassword')}
              />
            </FormField>
            <FormField
              label="Confirmar nueva contraseña"
              htmlFor="confirmPassword"
              required
              error={errors.confirmPassword?.message}
            >
              <Input
                id="confirmPassword"
                type="password"
                autoComplete="new-password"
                invalid={!!errors.confirmPassword}
                {...register('confirmPassword')}
              />
            </FormField>
            <div className="flex justify-end border-t border-slate-100 pt-4">
              <Button type="submit" loading={isSubmitting} icon={<KeyRound className="size-4" />}>
                Actualizar contraseña
              </Button>
            </div>
          </form>
        </CardBody>
      </Card>
    </div>
  )
}
