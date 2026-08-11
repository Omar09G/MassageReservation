import api, { unwrap } from '../lib/api'
import type { ApiResponse } from '../types/api'
import type { CatalogItem, CatalogType, CatalogUpsertRequest } from '../types/catalog'

export async function listCatalog(type: CatalogType): Promise<CatalogItem[]> {
  return unwrap(api.get<ApiResponse<CatalogItem[]>>(`/catalogs/${type}`))
}

export async function createCatalogItem(
  type: CatalogType,
  payload: CatalogUpsertRequest,
): Promise<CatalogItem> {
  return unwrap(api.post<ApiResponse<CatalogItem>>(`/catalogs/${type}`, payload))
}

export async function updateCatalogItem(
  type: CatalogType,
  itemId: number,
  payload: CatalogUpsertRequest,
): Promise<CatalogItem> {
  return unwrap(api.put<ApiResponse<CatalogItem>>(`/catalogs/${type}/${itemId}`, payload))
}

export async function deleteCatalogItem(
  type: CatalogType,
  itemId: number,
): Promise<void> {
  await unwrap(api.delete<ApiResponse<null>>(`/catalogs/${type}/${itemId}`))
}
