export type CatalogType =
  | 'USER_TYPE'
  | 'USER_STATUS'
  | 'DAY_OF_WEEK'
  | 'SERVICE_LOCATION_TYPE'
  | 'RESERVATION_STATUS'
  | 'NOTIFICATION_CHANNEL'
  | 'NOTIFICATION_STATUS'
  | 'MASSAGE_CATEGORY'
  | 'SYSTEM_SETTING'

export const CATALOG_TYPES: CatalogType[] = [
  'USER_TYPE',
  'USER_STATUS',
  'DAY_OF_WEEK',
  'SERVICE_LOCATION_TYPE',
  'RESERVATION_STATUS',
  'NOTIFICATION_CHANNEL',
  'NOTIFICATION_STATUS',
  'MASSAGE_CATEGORY',
  'SYSTEM_SETTING',
]

export interface CatalogItem {
  id: number
  code: string
  name: string
  description: string | null
  active: boolean | null
  isoDayNumber: number | null
  settingKey: string | null
  settingValue: string | null
}

export interface CatalogUpsertRequest {
  code?: string
  name?: string
  description?: string
  active?: boolean
  isoDayNumber?: number
  settingKey?: string
  settingValue?: string
}
