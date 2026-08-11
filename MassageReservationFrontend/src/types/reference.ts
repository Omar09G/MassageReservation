export interface MassageType {
  massageTypeId: number
  categoryCode: string | null
  code: string
  name: string
  description: string | null
  durationMinutes: number
  localPrice: number
  homeServiceExtraPct: number
  currencyCode: string
  allowsLocalService: boolean
  allowsHomeService: boolean
  active: boolean
}

export interface MassagePackage {
  massagePackageId: number
  code: string
  name: string
  description: string | null
  totalDurationMinutes: number
  localPrice: number
  homeServiceExtraPct: number
  currencyCode: string
  allowsLocalService: boolean
  allowsHomeService: boolean
  active: boolean
}

export interface TherapistRef {
  userId: number
  email: string
  firstName: string
  lastName: string
  details: Record<string, string | null>
}
