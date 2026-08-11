import api, { unwrap } from '../lib/api'
import type { ApiResponse } from '../types/api'
import type { MassagePackage, MassageType, TherapistRef } from '../types/reference'

export async function listMassageTypes(): Promise<MassageType[]> {
  return unwrap(api.get<ApiResponse<MassageType[]>>('/reference/massage-types'))
}

export async function listMassagePackages(): Promise<MassagePackage[]> {
  return unwrap(api.get<ApiResponse<MassagePackage[]>>('/reference/massage-packages'))
}

export async function listTherapists(): Promise<TherapistRef[]> {
  return unwrap(api.get<ApiResponse<TherapistRef[]>>('/reference/therapists'))
}
