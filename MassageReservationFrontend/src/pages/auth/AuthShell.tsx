import { CalendarHeart, LockKeyhole, Moon, ShieldCheck, Sun } from 'lucide-react'
import type { ReactNode } from 'react'
import { useTheme } from '../../hooks/useTheme'

interface AuthShellProps {
  title: string
  subtitle: string
  children: ReactNode
}

const featureItems = [
  {
    icon: CalendarHeart,
    title: 'Reservaciones simples',
    description: 'Agenda masajes al instante con total claridad.',
  },
  {
    icon: ShieldCheck,
    title: 'Acceso por roles',
    description: 'Menús y permisos adaptados a cada usuario.',
  },
  {
    icon: LockKeyhole,
    title: 'Sesiones seguras',
    description: 'Autenticación con tokens y renovación automática.',
  },
]

export function AuthShell({ title, subtitle, children }: AuthShellProps) {
  const { theme, toggle } = useTheme()

  return (
    <div className="flex min-h-screen bg-slate-100">
      <button
        type="button"
        onClick={toggle}
        className="fixed right-4 top-4 z-20 rounded-lg p-2 text-slate-500 transition-colors hover:bg-slate-200 hover:text-slate-700 dark:text-slate-500 dark:hover:bg-slate-300 dark:hover:text-slate-100"
        aria-label={theme === 'dark' ? 'Activar modo claro' : 'Activar modo oscuro'}
        title={theme === 'dark' ? 'Modo claro' : 'Modo oscuro'}
      >
        {theme === 'dark' ? <Sun className="size-5" /> : <Moon className="size-5" />}
      </button>

      <div className="hidden w-1/2 flex-col justify-between bg-gradient-to-br from-teal-700 via-teal-600 to-emerald-700 p-12 text-white lg:flex">
        <div className="flex items-center gap-3">
          <div className="flex size-11 items-center justify-center rounded-xl bg-white/15">
            <CalendarHeart className="size-6" aria-hidden="true" />
          </div>
          <div>
            <p className="text-lg font-semibold">Massage Reservation</p>
            <p className="text-xs uppercase tracking-widest text-teal-200">
              Bienestar y gestión
            </p>
          </div>
        </div>

        <div className="space-y-8">
          <h1 className="text-3xl font-bold leading-tight">
            Reserva tu momento de relajación de forma fácil y segura.
          </h1>
          <div className="space-y-5">
            {featureItems.map((item) => (
              <div key={item.title} className="flex items-start gap-3">
                <div className="flex size-10 shrink-0 items-center justify-center rounded-lg bg-white/15">
                  <item.icon className="size-5" aria-hidden="true" />
                </div>
                <div>
                  <p className="font-medium">{item.title}</p>
                  <p className="text-sm text-teal-100">{item.description}</p>
                </div>
              </div>
            ))}
          </div>
        </div>

        <p className="text-sm text-teal-200">
          © 2026 Massage Reservation. Todos los derechos reservados.
        </p>
      </div>

      <div className="flex w-full items-center justify-center px-4 py-10 lg:w-1/2">
        <div className="w-full max-w-md">
          <div className="mb-8 flex items-center gap-3 lg:hidden">
            <div className="flex size-11 items-center justify-center rounded-xl bg-gradient-to-br from-teal-500 to-emerald-600 text-white">
              <CalendarHeart className="size-6" aria-hidden="true" />
            </div>
            <div>
              <p className="text-lg font-semibold text-slate-900">Massage Reservation</p>
              <p className="text-xs uppercase tracking-widest text-teal-600 dark:text-teal-400">
                Bienestar y gestión
              </p>
            </div>
          </div>

          <h2 className="text-2xl font-bold text-slate-900">{title}</h2>
          <p className="mt-1 text-sm text-slate-500">{subtitle}</p>

          <div className="mt-8">{children}</div>
        </div>
      </div>
    </div>
  )
}
