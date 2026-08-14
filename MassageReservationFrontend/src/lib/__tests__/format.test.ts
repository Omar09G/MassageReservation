import { describe, expect, it } from 'vitest'
import {
  formatCurrency,
  formatDate,
  formatDateTime,
  formatTime,
  initials,
  minutesToTime,
  timeToMinutes,
  titleCase,
} from '../format'

describe('formatCurrency', () => {
  it('formats a number as MXN currency', () => {
    expect(formatCurrency(1250.5)).toBe('$1,250.50')
  })

  it('returns $0.00 for null or undefined', () => {
    expect(formatCurrency(null)).toBe('$0.00')
    expect(formatCurrency(undefined)).toBe('$0.00')
  })

  it('handles raw string input', () => {
    expect(formatCurrency('500')).toBe('$500.00')
  })
})

describe('formatDate', () => {
  it('formats a valid ISO date as dd/MM/yyyy', () => {
    expect(formatDate('2026-08-15T10:00:00')).toBe('15/08/2026')
  })

  it('returns an em dash for empty or invalid values', () => {
    expect(formatDate(null)).toBe('—')
    expect(formatDate('not-a-date')).toBe('—')
  })
})

describe('formatDateTime', () => {
  it('formats a valid ISO datetime', () => {
    expect(formatDateTime('2026-08-15T10:00:00')).toContain('15/08/2026')
    expect(formatDateTime('2026-08-15T10:00:00')).toContain('10:00')
  })

  it('returns an em dash for empty values', () => {
    expect(formatDateTime(undefined)).toBe('—')
  })
})

describe('formatTime', () => {
  it('keeps hour and minute from a time value', () => {
    expect(formatTime('09:30:00')).toBe('09:30')
  })

  it('returns an em dash for empty values', () => {
    expect(formatTime('')).toBe('—')
  })
})

describe('timeToMinutes / minutesToTime', () => {
  it('converts time to minutes', () => {
    expect(timeToMinutes('10:30')).toBe(630)
  })

  it('converts minutes back to zero-padded time', () => {
    expect(minutesToTime(630)).toBe('10:30')
    expect(minutesToTime(90)).toBe('01:30')
  })
})

describe('initials', () => {
  it('combines the first letters of first and last name', () => {
    expect(initials('Juan', 'Pérez')).toBe('JP')
  })

  it('returns a fallback when values are absent', () => {
    expect(initials()).toBe('?')
  })
})

describe('titleCase', () => {
  it('converts dashed codes to title case', () => {
    expect(titleCase('PENDING_APPROVAL')).toBe('Pending Approval')
  })

  it('returns an empty string for empty values', () => {
    expect(titleCase(null)).toBe('')
  })
})