import { useState } from 'react'
import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod'
import { toast } from 'sonner'
import { Pencil, Plus, Tags, Trash2 } from 'lucide-react'
import { useQuery } from '@tanstack/react-query'
import {
  createCatalogItem,
  deleteCatalogItem,
  listCatalog,
  updateCatalogItem,
} from '../../api/catalogs'
import { getErrorMessage } from '../../lib/api'
import { CATALOG_TYPES, type CatalogItem, type CatalogType } from '../../types/catalog'
import { PageHeader } from '../../components/ui/PageHeader'
import { Card, CardBody } from '../../components/ui/Card'
import { Button } from '../../components/ui/Button'
import { Input } from '../../components/ui/Input'
import { Select } from '../../components/ui/Select'
import { FormField } from '../../components/ui/FormField'
import { Modal } from '../../components/ui/Modal'
import { Badge } from '../../components/ui/Badge'
import { EmptyState } from '../../components/ui/EmptyState'
import { AlertBanner } from '../../components/ui/AlertBanner'
import { TableSkeleton } from '../../components/ui/Skeleton'
import { ConfirmDialog } from '../../components/ui/ConfirmDialog'
import { titleCase } from '../../lib/format'

const itemSchema = z.object({
  code: z.string().min(1, 'El código es obligatorio'),
  name: z.string().min(1, 'El nombre es obligatorio'),
  description: z.string().optional(),
  isoDayNumber: z.coerce.number().optional(),
  settingKey: z.string().optional(),
  settingValue: z.string().optional(),
  active: z.boolean(),
})

type ItemFormValues = z.infer<typeof itemSchema>

export function CatalogsPage() {
  const [selectedType, setSelectedType] = useState<CatalogType>('USER_TYPE')
  const catalog = useQuery({
    queryKey: ['catalog', selectedType],
    queryFn: () => listCatalog(selectedType),
  })

  const [modalOpen, setModalOpen] = useState(false)
  const [editing, setEditing] = useState<CatalogItem | null>(null)
  const [serverError, setServerError] = useState<string | null>(null)
  const [deleting, setDeleting] = useState<CatalogItem | null>(null)
  const [deleteLoading, setDeleteLoading] = useState(false)

  const {
    register,
    handleSubmit,
    reset,
    formState: { errors, isSubmitting },
  } = useForm<ItemFormValues>({
    resolver: zodResolver(itemSchema),
    defaultValues: { code: '', name: '', active: true },
  })

  const openCreate = () => {
    setServerError(null)
    setEditing(null)
    reset({ code: '', name: '', description: '', isoDayNumber: 0, settingKey: '', settingValue: '', active: true })
    setModalOpen(true)
  }

  const openEdit = (item: CatalogItem) => {
    setServerError(null)
    setEditing(item)
    reset({
      code: item.code ?? '',
      name: item.name ?? '',
      description: item.description ?? '',
      isoDayNumber: item.isoDayNumber ?? 0,
      settingKey: item.settingKey ?? '',
      settingValue: item.settingValue ?? '',
      active: item.active ?? true,
    })
    setModalOpen(true)
  }

  const onSubmit = async (values: ItemFormValues) => {
    setServerError(null)
    const payload = {
      code: values.code || undefined,
      name: values.name || undefined,
      description: values.description || undefined,
      isoDayNumber: values.isoDayNumber ? Number(values.isoDayNumber) : undefined,
      settingKey: values.settingKey || undefined,
      settingValue: values.settingValue || undefined,
      active: values.active,
    }
    try {
      if (editing) {
        await updateCatalogItem(selectedType, editing.id, payload)
        toast.success('Elemento actualizado.')
      } else {
        await createCatalogItem(selectedType, payload)
        toast.success('Elemento creado.')
      }
      setModalOpen(false)
      setEditing(null)
      void catalog.refetch()
    } catch (err) {
      setServerError(getErrorMessage(err))
    }
  }

  const handleDelete = async () => {
    if (!deleting) return
    setDeleteLoading(true)
    try {
      await deleteCatalogItem(selectedType, deleting.id)
      toast.success('Elemento eliminado.')
      setDeleting(null)
      void catalog.refetch()
    } catch (err) {
      toast.error(getErrorMessage(err))
      setDeleting(null)
    } finally {
      setDeleteLoading(false)
    }
  }

  const isDayType = selectedType === 'DAY_OF_WEEK'
  const isSettingType = selectedType === 'SYSTEM_SETTING'

  return (
    <div className="space-y-6">
      <PageHeader
        title="Catálogos"
        description="Administra los catálogos del sistema."
        icon={<Tags className="size-5" />}
        actions={
          <Button icon={<Plus className="size-4" />} onClick={openCreate}>
            Nuevo elemento
          </Button>
        }
      />

      <Card>
        <CardBody className="space-y-4">
          <div className="max-w-sm">
            <FormField label="Catálogo" htmlFor="catalogType">
              <Select id="catalogType" value={selectedType} onChange={(event) => setSelectedType(event.target.value as CatalogType)}>
                {CATALOG_TYPES.map((type) => (
                  <option key={type} value={type}>
                    {titleCase(type)}
                  </option>
                ))}
              </Select>
            </FormField>
          </div>

          {catalog.isLoading ? (
            <TableSkeleton rows={6} columns={5} />
          ) : catalog.error ? (
            <AlertBanner tone="error" title="No se pudo cargar el catálogo" message={getErrorMessage(catalog.error)} />
          ) : (catalog.data?.length ?? 0) === 0 ? (
            <EmptyState
              icon={Tags}
              title="Catálogo vacío"
              description="Este catálogo aún no tiene elementos."
              action={
                <Button icon={<Plus className="size-4" />} onClick={openCreate}>
                  Nuevo elemento
                </Button>
              }
            />
          ) : (
            <div className="overflow-x-auto">
              <table className="w-full text-sm">
                <thead>
                  <tr className="border-b border-slate-200 text-left text-xs uppercase tracking-wider text-slate-400">
                    <th className="px-4 py-3">Código</th>
                    <th className="px-4 py-3">Nombre</th>
                    <th className="px-4 py-3">Descripción</th>
                    {isDayType && <th className="px-4 py-3">Día ISO</th>}
                    {isSettingType && <th className="px-4 py-3">Clave / Valor</th>}
                    <th className="px-4 py-3">Estado</th>
                    <th className="px-4 py-3 text-right">Acciones</th>
                  </tr>
                </thead>
                <tbody>
                  {(catalog.data ?? []).map((item) => (
                    <tr key={item.id} className="border-b border-slate-100 last:border-0">
                      <td className="px-4 py-3 font-mono text-xs font-medium text-slate-700">{item.code ?? '—'}</td>
                      <td className="px-4 py-3 font-medium text-slate-800">{item.name}</td>
                      <td className="px-4 py-3 text-slate-600">{item.description ?? '—'}</td>
                      {isDayType && <td className="px-4 py-3 text-slate-600">{item.isoDayNumber ?? '—'}</td>}
                      {isSettingType && (
                        <td className="px-4 py-3 text-slate-600">
                          {item.settingKey ? `${item.settingKey} = ${item.settingValue}` : '—'}
                        </td>
                      )}
                      <td className="px-4 py-3">
                        <Badge tone={item.active ? 'green' : 'slate'}>
                          {item.active ? 'Activo' : 'Inactivo'}
                        </Badge>
                      </td>
                      <td className="px-4 py-3">
                        <div className="flex justify-end gap-1">
                          <Button
                            variant="ghost"
                            size="icon"
                            onClick={() => openEdit(item)}
                            aria-label="Editar elemento"
                          >
                            <Pencil className="size-4" />
                          </Button>
                          <Button
                            variant="ghost"
                            size="icon"
                            onClick={() => setDeleting(item)}
                            aria-label="Eliminar elemento"
                            className="text-rose-500 hover:bg-rose-50 hover:text-rose-600 dark:hover:bg-rose-950"
                          >
                            <Trash2 className="size-4" />
                          </Button>
                        </div>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </CardBody>
      </Card>

      <Modal
        open={modalOpen}
        onClose={() => setModalOpen(false)}
        title={editing ? 'Editar elemento' : 'Nuevo elemento'}
        footer={
          <>
            <Button variant="outline" onClick={() => setModalOpen(false)} disabled={isSubmitting}>
              Cancelar
            </Button>
            <Button type="submit" form="catalog-item-form" loading={isSubmitting}>
              Guardar
            </Button>
          </>
        }
      >
        {serverError && <AlertBanner message={serverError} className="mb-4" />}
        <form id="catalog-item-form" onSubmit={handleSubmit(onSubmit)} className="space-y-4">
          <div className="grid gap-4 sm:grid-cols-2">
            <FormField label="Código" htmlFor="code" required error={errors.code?.message}>
              <Input id="code" invalid={!!errors.code} {...register('code')} />
            </FormField>
            <FormField label="Nombre" htmlFor="name" required error={errors.name?.message}>
              <Input id="name" invalid={!!errors.name} {...register('name')} />
            </FormField>
          </div>
          <FormField label="Descripción" htmlFor="description">
            <Input id="description" {...register('description')} />
          </FormField>
          {isDayType && (
            <FormField label="Día ISO (1 = lunes … 7 = domingo)" htmlFor="isoDayNumber">
              <Input id="isoDayNumber" type="number" min={1} max={7} {...register('isoDayNumber')} />
            </FormField>
          )}
          {isSettingType && (
            <div className="grid gap-4 sm:grid-cols-2">
              <FormField label="Clave" htmlFor="settingKey">
                <Input id="settingKey" {...register('settingKey')} />
              </FormField>
              <FormField label="Valor" htmlFor="settingValue">
                <Input id="settingValue" {...register('settingValue')} />
              </FormField>
            </div>
          )}
          <label className="flex items-center gap-2 text-sm text-slate-700">
            <input
              type="checkbox"
              className="size-4 rounded border-slate-300 text-teal-600 focus:ring-teal-500 dark:border-slate-500 dark:text-teal-400 dark:focus:ring-teal-500/30"
              {...register('active')}
            />
            Activo
          </label>
        </form>
      </Modal>

      <ConfirmDialog
        open={!!deleting}
        title="Eliminar elemento"
        message={`¿Eliminar "${deleting?.name}"? Esta acción no se puede deshacer.`}
        confirmLabel="Eliminar"
        loading={deleteLoading}
        onConfirm={handleDelete}
        onCancel={() => setDeleting(null)}
      />
    </div>
  )
}
