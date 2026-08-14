import { act, renderHook } from '@testing-library/react'
import { describe, expect, it, vi } from 'vitest'
import { useDebounce } from '../useDebounce'

describe('useDebounce', () => {
  beforeEach(() => vi.useFakeTimers())
  afterEach(() => vi.useRealTimers())

  it('returns the initial value immediately', () => {
    const { result } = renderHook(() => useDebounce('hola', 300))
    expect(result.current).toBe('hola')
  })

  it('returns the updated value after the delay elapses', () => {
    const { rerender, result } = renderHook(({ value }) => useDebounce(value, 300), {
      initialProps: { value: 'hola' },
    })

    rerender({ value: 'hola mundo' })
    expect(result.current).toBe('hola')

    act(() => {
      vi.advanceTimersByTime(300)
    })
    expect(result.current).toBe('hola mundo')
  })

  it('resets the timer when the value changes quickly', () => {
    const { rerender, result } = renderHook(({ value }) => useDebounce(value, 300), {
      initialProps: { value: 'a' },
    })

    rerender({ value: 'b' })
    act(() => {
      vi.advanceTimersByTime(200)
    })
    rerender({ value: 'c' })
    act(() => {
      vi.advanceTimersByTime(200)
    })

    expect(result.current).toBe('a')
    act(() => {
      vi.advanceTimersByTime(100)
    })
    expect(result.current).toBe('c')
  })

  it('uses the default delay when none is provided', () => {
    const { rerender, result } = renderHook(({ value }) => useDebounce(value), {
      initialProps: { value: 1 },
    })

    rerender({ value: 2 })
    act(() => {
      vi.advanceTimersByTime(300)
    })
    expect(result.current).toBe(2)
  })
})