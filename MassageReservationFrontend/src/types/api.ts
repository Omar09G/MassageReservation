export interface ApiErrorDetail {
  code: string
  field?: string
  message: string
}

export interface ApiResponse<T> {
  success: boolean
  message: string
  data: T
  errors: ApiErrorDetail[]
  timestamp: string
  traceId: string
}
