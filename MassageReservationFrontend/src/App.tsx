import { lazy, Suspense } from 'react'
import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom'
import { Toaster } from 'sonner'
import { AppLayout } from './components/layout/AppLayout'
import { PageLoading } from './components/guards/AsyncState'
import { ErrorBoundary } from './components/guards/ErrorBoundary'
import { RequireAuth, RequirePermission } from './components/guards/Guards'
import { useTheme } from './hooks/useTheme'
import { LoginPage } from './pages/auth/LoginPage'
import { PERMISSIONS } from './lib/permissions'

const RegisterPage = lazy(() =>
  import('./pages/auth/RegisterPage').then((m) => ({ default: m.RegisterPage })),
)
const DashboardPage = lazy(() =>
  import('./pages/dashboard/DashboardPage').then((m) => ({ default: m.DashboardPage })),
)
const ReservationsPage = lazy(() =>
  import('./pages/reservations/ReservationsPage').then((m) => ({ default: m.ReservationsPage })),
)
const CreateReservationPage = lazy(() =>
  import('./pages/reservations/CreateReservationPage').then((m) => ({
    default: m.CreateReservationPage,
  })),
)
const AssignedReservationsPage = lazy(() =>
  import('./pages/reservations/AssignedReservationsPage').then((m) => ({
    default: m.AssignedReservationsPage,
  })),
)
const AvailabilityPage = lazy(() =>
  import('./pages/availability/AvailabilityPage').then((m) => ({ default: m.AvailabilityPage })),
)
const UsersPage = lazy(() =>
  import('./pages/users/UsersPage').then((m) => ({ default: m.UsersPage })),
)
const CatalogsPage = lazy(() =>
  import('./pages/catalogs/CatalogsPage').then((m) => ({ default: m.CatalogsPage })),
)
const AuditPage = lazy(() =>
  import('./pages/audit/AuditPage').then((m) => ({ default: m.AuditPage })),
)
const ProfilePage = lazy(() =>
  import('./pages/profile/ProfilePage').then((m) => ({ default: m.ProfilePage })),
)
const ChangePasswordPage = lazy(() =>
  import('./pages/profile/ChangePasswordPage').then((m) => ({ default: m.ChangePasswordPage })),
)

export default function App() {
  const { theme } = useTheme()

  return (
    <ErrorBoundary>
      <BrowserRouter>
        <Suspense fallback={<PageLoading />}>
          <Routes>
            <Route path="/login" element={<LoginPage />} />
            <Route path="/register" element={<RegisterPage />} />

            <Route
              path="/"
              element={
                <RequireAuth>
                  <AppLayout />
                </RequireAuth>
              }
            >
              <Route index element={<Navigate to="/dashboard" replace />} />
              <Route
                path="dashboard"
                element={
                  <ErrorBoundary>
                    <DashboardPage />
                  </ErrorBoundary>
                }
              />
              <Route
                path="reservations"
                element={
                  <ErrorBoundary>
                    <RequirePermission permission={PERMISSIONS.RESERVATIONS_VIEW_OWN}>
                      <ReservationsPage />
                    </RequirePermission>
                  </ErrorBoundary>
                }
              />
              <Route
                path="reservations/new"
                element={
                  <ErrorBoundary>
                    <RequirePermission permission={PERMISSIONS.RESERVATIONS_CREATE}>
                      <CreateReservationPage />
                    </RequirePermission>
                  </ErrorBoundary>
                }
              />
              <Route
                path="reservations/assigned"
                element={
                  <ErrorBoundary>
                    <RequirePermission permission={PERMISSIONS.RESERVATIONS_APPROVE}>
                      <AssignedReservationsPage />
                    </RequirePermission>
                  </ErrorBoundary>
                }
              />
              <Route
                path="availability"
                element={
                  <ErrorBoundary>
                    <RequirePermission permission={PERMISSIONS.AVAILABILITY_MANAGE}>
                      <AvailabilityPage />
                    </RequirePermission>
                  </ErrorBoundary>
                }
              />
              <Route
                path="users"
                element={
                  <ErrorBoundary>
                    <RequirePermission permission={PERMISSIONS.ADMIN_MANAGE_ALL}>
                      <UsersPage />
                    </RequirePermission>
                  </ErrorBoundary>
                }
              />
              <Route
                path="catalogs"
                element={
                  <ErrorBoundary>
                    <RequirePermission permission={PERMISSIONS.CATALOGS_READ}>
                      <CatalogsPage />
                    </RequirePermission>
                  </ErrorBoundary>
                }
              />
              <Route
                path="audit"
                element={
                  <ErrorBoundary>
                    <RequirePermission permission={PERMISSIONS.AUDIT_VIEW_ALL}>
                      <AuditPage />
                    </RequirePermission>
                  </ErrorBoundary>
                }
              />
              <Route
                path="profile"
                element={
                  <ErrorBoundary>
                    <RequirePermission permission={PERMISSIONS.VIEW_SELF}>
                      <ProfilePage />
                    </RequirePermission>
                  </ErrorBoundary>
                }
              />
              <Route
                path="change-password"
                element={
                  <ErrorBoundary>
                    <ChangePasswordPage />
                  </ErrorBoundary>
                }
              />
            </Route>

            <Route path="*" element={<Navigate to="/dashboard" replace />} />
          </Routes>
        </Suspense>
      </BrowserRouter>
      <Toaster position="top-right" richColors closeButton theme={theme} />
    </ErrorBoundary>
  )
}