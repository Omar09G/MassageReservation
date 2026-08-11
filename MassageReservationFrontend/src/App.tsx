import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom'
import { AppLayout } from './components/layout/AppLayout'
import { RequireAuth, RequirePermission } from './components/guards/Guards'
import { PERMISSIONS } from './lib/permissions'
import { LoginPage } from './pages/auth/LoginPage'
import { RegisterPage } from './pages/auth/RegisterPage'
import { DashboardPage } from './pages/dashboard/DashboardPage'
import { ReservationsPage } from './pages/reservations/ReservationsPage'
import { CreateReservationPage } from './pages/reservations/CreateReservationPage'
import { AssignedReservationsPage } from './pages/reservations/AssignedReservationsPage'
import { AvailabilityPage } from './pages/availability/AvailabilityPage'
import { UsersPage } from './pages/users/UsersPage'
import { CatalogsPage } from './pages/catalogs/CatalogsPage'
import { AuditPage } from './pages/audit/AuditPage'
import { ProfilePage } from './pages/profile/ProfilePage'
import { ChangePasswordPage } from './pages/profile/ChangePasswordPage'

export default function App() {
  return (
    <BrowserRouter>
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
          <Route path="dashboard" element={<DashboardPage />} />
          <Route
            path="reservations"
            element={
              <RequirePermission permission={PERMISSIONS.RESERVATIONS_VIEW_OWN}>
                <ReservationsPage />
              </RequirePermission>
            }
          />
          <Route
            path="reservations/new"
            element={
              <RequirePermission permission={PERMISSIONS.RESERVATIONS_CREATE}>
                <CreateReservationPage />
              </RequirePermission>
            }
          />
          <Route
            path="reservations/assigned"
            element={
              <RequirePermission permission={PERMISSIONS.RESERVATIONS_APPROVE}>
                <AssignedReservationsPage />
              </RequirePermission>
            }
          />
          <Route
            path="availability"
            element={
              <RequirePermission permission={PERMISSIONS.AVAILABILITY_MANAGE}>
                <AvailabilityPage />
              </RequirePermission>
            }
          />
          <Route
            path="users"
            element={
              <RequirePermission permission={PERMISSIONS.ADMIN_MANAGE_ALL}>
                <UsersPage />
              </RequirePermission>
            }
          />
          <Route
            path="catalogs"
            element={
              <RequirePermission permission={PERMISSIONS.CATALOGS_READ}>
                <CatalogsPage />
              </RequirePermission>
            }
          />
          <Route
            path="audit"
            element={
              <RequirePermission permission={PERMISSIONS.AUDIT_VIEW_ALL}>
                <AuditPage />
              </RequirePermission>
            }
          />
          <Route
            path="profile"
            element={
              <RequirePermission permission={PERMISSIONS.VIEW_SELF}>
                <ProfilePage />
              </RequirePermission>
            }
          />
          <Route path="change-password" element={<ChangePasswordPage />} />
        </Route>

        <Route path="*" element={<Navigate to="/dashboard" replace />} />
      </Routes>
    </BrowserRouter>
  )
}
