import axios, { type AxiosError, type AxiosRequestConfig } from 'axios'
import type { ApiResponse } from '../types/api'
import type { AuthSession } from '../types/auth'
import { useAuthStore } from '../store/authStore'

export const API_BASE: string =
  (import.meta.env.VITE_API_URL as string | undefined) ?? '/api/v1'

const api = axios.create({
  baseURL: API_BASE,
  headers: { 'Content-Type': 'application/json' },
  timeout: 30000,
})

api.interceptors.request.use((config) => {
  const token = useAuthStore.getState().session?.accessToken
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

let refreshPromise: Promise<string | null> | null = null

async function refreshSession(): Promise<string | null> {
  const { session, setSession, clearSession } = useAuthStore.getState()
  const refreshToken = session?.refreshToken
  if (!refreshToken) {
    clearSession()
    return null
  }
  try {
    const res = await axios.post<ApiResponse<AuthSession>>(
      `${API_BASE}/auth/refresh`,
      { refreshToken },
      { timeout: 15000 },
    )
    const next = res.data.data
    if (!next?.accessToken) {
      clearSession()
      return null
    }
    setSession(next)
    return next.accessToken
  } catch {
    clearSession()
    return null
  }
}

type RetriableConfig = AxiosRequestConfig & { _retry?: boolean }

api.interceptors.response.use(
  (response) => response,
  async (error: AxiosError) => {
    const original = error.config as RetriableConfig | undefined
    const status = error.response?.status
    const url = original?.url ?? ''
    const isAuthEndpoint = url.includes('/auth/')

    if (status === 401 && original && !original._retry && !isAuthEndpoint) {
      original._retry = true
      refreshPromise = refreshPromise ?? refreshSession()
      const token = await refreshPromise
      refreshPromise = null
      if (token) {
        original.headers = {
          ...original.headers,
          Authorization: `Bearer ${token}`,
        }
        return api(original)
      }
    }
    return Promise.reject(error)
  },
)

/**
 * Desenvuelve el payload de la respuesta ApiResponse<T> y valida la forma
 * esperada (robustez ante respuestas mal formadas).
 */
export async function unwrap<T>(
  promise: Promise<{ data: ApiResponse<T> }>,
): Promise<T> {
  const res = await promise
  const body = res.data
  if (!body || typeof body.success !== 'boolean') {
    throw new Error('La respuesta del servidor tiene un formato inesperado.')
  }
  if (!body.success) {
    throw new Error(body.message || 'La operación no pudo completarse.')
  }
  return body.data as T
}

/**
 * Extrae un mensaje de error legible a partir de un error desconocido
 * (AxiosError, Error o cualquier otro), priorizando los errores de validación
 * del backend.
 */
export function getErrorMessage(error: unknown): string {
  if (axios.isAxiosError(error)) {
    const body = error.response?.data as ApiResponse<unknown> | undefined
    const status = error.response?.status

    if (status === 401) return 'Tu sesión expiró. Inicia sesión nuevamente.'
    if (status === 403) return 'No tienes permisos para realizar esta operación.'
    if (status === 429) return 'Demasiados intentos. Espera un momento e intenta de nuevo.'

    if (body?.errors && body.errors.length > 0) {
      return body.errors.map((e) => e.message).join(', ')
    }
    if (body?.message) return body.message
    if (error.code === 'ECONNABORTED') return 'La solicitud tardó demasiado. Intenta de nuevo.'
    if (error.code === 'ERR_NETWORK') {
      return 'No se pudo conectar con el servidor. Verifica que el backend esté disponible.'
    }
    return error.message || 'Ocurrió un error de red.'
  }
  if (error instanceof Error) return error.message
  return 'Ocurrió un error inesperado.'
}

export default api
