import { describe, it, expect } from 'vitest';
import { formatCurrency, formatDate, formatPayrollPeriod, formatEnum } from '@/utils/formatters';

describe('formatters utility', () => {
  describe('formatCurrency', () => {
    it('formats positive numbers as INR with rupee symbol and two decimals', () => {
      const result = formatCurrency(50000);
      expect(result).toContain('50,000.00');
      expect(result).toMatch(/₹|Rs/);
    });

    it('formats zero correctly', () => {
      const result = formatCurrency(0);
      expect(result).toContain('0.00');
    });

    it('formats negative amounts safely with leading minus', () => {
      const result = formatCurrency(-1500.5);
      expect(result.startsWith('-')).toBe(true);
      expect(result).toContain('1,500.50');
    });

    it('handles null, undefined, and empty string safely without throwing', () => {
      expect(formatCurrency(null)).toBe('₹0.00');
      expect(formatCurrency(undefined)).toBe('₹0.00');
      expect(formatCurrency('')).toBe('₹0.00');
    });

    it('handles numeric string inputs', () => {
      const result = formatCurrency('125000');
      expect(result).toContain('1,25,000.00');
    });
  });

  describe('formatDate', () => {
    it('formats ISO date string into readable format', () => {
      const formatted = formatDate('2026-10-28T00:00:00Z', 'yyyy-MM-dd');
      expect(formatted).toBe('2026-10-28');
    });

    it('returns dash for null or undefined dates', () => {
      expect(formatDate(null)).toBe('—');
      expect(formatDate(undefined)).toBe('—');
      expect(formatDate('invalid-date')).toBe('—');
    });
  });

  describe('formatPayrollPeriod', () => {
    it('converts YYYY-MM to Month Year', () => {
      expect(formatPayrollPeriod('2026-10')).toBe('October 2026');
      expect(formatPayrollPeriod('2026-01')).toBe('January 2026');
    });

    it('returns dash for missing input', () => {
      expect(formatPayrollPeriod(null)).toBe('—');
    });
  });

  describe('formatEnum', () => {
    it('converts SCREAMING_SNAKE_CASE to Title Case', () => {
      expect(formatEnum('HUMAN_RESOURCES')).toBe('Human Resources');
      expect(formatEnum('ENGINEERING')).toBe('Engineering');
      expect(formatEnum('IT_SUPPORT')).toBe('It Support');
    });

    it('handles null or empty input', () => {
      expect(formatEnum(null)).toBe('—');
      expect(formatEnum('')).toBe('—');
    });
  });
});

