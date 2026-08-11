import api, { unwrap } from '../lib/api'
import type { ApiResponse } from '../types/api'
import type {
  AuthSession,
  ChangePasswordRequest,
  LoginRequest,
  RegisterRequest,
} from '../types/auth'

export async function login(payload: LoginRequest): Promise<AuthSession> {
  return unwrap(api.post<ApiResponse<AuthSession>>('/auth/login', payload))
}

export async function register(payload: RegisterRequest): Promise<AuthSession> {
  return unwrap(api.post<ApiResponse<AuthSession>>('/auth/register', payload))
}

export async function logout(): Promise<void> {
  try {
    await api.post<ApiResponse<null>>('/auth/logout')
  } catch {
    // El logout local se completa aunque el servidor no responda.
  }
}

export async function changePassword(payload: ChangePasswordRequest): Promise<void> {
  await unwrap(api.post<ApiResponse<null>>('/auth/change-password', payload))
}
