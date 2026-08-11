import { useCallback, useEffect, useRef, useState } from 'react'
import { getErrorMessage } from '../lib/api'

interface AsyncState<T> {
  data: T | null
  error: string | null
  loading: boolean
}

/**
 * Ejecuta una función async con manejo de estado de carga/error,
 * protección contra carreras (cancelled) y posibilidad de reintento.
 */
export function useAsync<T>(
  fn: () => Promise<T>,
  deps: ReadonlyArray<unknown> = [],
): AsyncState<T> & { reload: () => void } {
  const [state, setState] = useState<AsyncState<T>>({
    data: null,
    error: null,
    loading: true,
  })
  const fnRef = useRef(fn)
  fnRef.current = fn

  const execute = useCallback(async () => {
    setState((prev) => ({ ...prev, loading: true, error: null }))
    try {
      const data = await fnRef.current()
      setState({ data, error: null, loading: false })
    } catch (err) {
      setState((prev) => ({
        ...prev,
        error: getErrorMessage(err),
        loading: false,
      }))
    }
  }, [])

  useEffect(() => {
    let cancelled = false
    setState((prev) => ({ ...prev, loading: true, error: null }))
    fnRef
      .current()
      .then((data) => {
        if (!cancelled) setState({ data, error: null, loading: false })
      })
      .catch((err) => {
        if (!cancelled) {
          setState((prev) => ({
            ...prev,
            error: getErrorMessage(err),
            loading: false,
          }))
        }
      })
    return () => {
      cancelled = true
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [...deps])

  return { ...state, reload: execute }
}
