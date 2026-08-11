import api, { unwrap } from '../lib/api'
import type { ApiResponse } from '../types/api'
import type {
  CustomerProfileRequest,
  TherapistProfileRequest,
  UserCreateRequest,
  UserResponse,
  UserRoleAssignRequest,
  UserUpdateRequest,
} from '../types/user'

export async function listUsers(): Promise<UserResponse[]> {
  return unwrap(api.get<ApiResponse<UserResponse[]>>('/users'))
}

export async function getUser(userId: number): Promise<UserResponse> {
  return unwrap(api.get<ApiResponse<UserResponse>>(`/users/${userId}`))
}

export async function createUser(payload: UserCreateRequest): Promise<UserResponse> {
  return unwrap(api.post<ApiResponse<UserResponse>>('/users', payload))
}

export async function updateUser(
  userId: number,
  payload: UserUpdateRequest,
): Promise<UserResponse> {
  return unwrap(api.put<ApiResponse<UserResponse>>(`/users/${userId}`, payload))
}

export async function assignRoles(
  userId: number,
  payload: UserRoleAssignRequest,
): Promise<UserResponse> {
  return unwrap(api.put<ApiResponse<UserResponse>>(`/users/${userId}/roles`, payload))
}

export async function updateTherapistProfile(
  userId: number,
  payload: TherapistProfileRequest,
): Promise<UserResponse> {
  return unwrap(
    api.put<ApiResponse<UserResponse>>(`/users/${userId}/profile/therapist`, payload),
  )
}

export async function updateCustomerProfile(
  userId: number,
  payload: CustomerProfileRequest,
): Promise<UserResponse> {
  return unwrap(
    api.put<ApiResponse<UserResponse>>(`/users/${userId}/profile/customer`, payload),
  )
}
