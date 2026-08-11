export interface UserResponse {
  userId: number
  email: string
  firstName: string
  lastName: string
  phoneNumber: string | null
  birthDate: string | null
  userTypeCode: string
  userStatusCode: string
  active: boolean
  roles: string[]
  details: Record<string, string | null>
}

export interface UserCreateRequest {
  email: string
  password: string
  firstName: string
  lastName: string
  phoneNumber?: string
  birthDate?: string
  userTypeCode: string
  userStatusCode: string
  roleCodes: string[]
}

export interface UserUpdateRequest {
  firstName: string
  lastName: string
  phoneNumber?: string
  birthDate?: string
  active?: boolean
}

export interface UserRoleAssignRequest {
  roleCodes: string[]
}

export interface TherapistProfileRequest {
  therapistUserId: number
  professionalLicense: string
  canHomeService: boolean
  canLocalService: boolean
  homeServiceExtraPct: number
  baseCurrencyCode: string
  yearsOfExperience: number
  biography: string
  approvalRequired: boolean
}

export interface CustomerProfileRequest {
  preferredNotificationChannelId: number
  emergencyContactName: string
  emergencyContactPhone: string
  medicalNotes: string
}

export interface UserType {
  code: string
  name: string
}
