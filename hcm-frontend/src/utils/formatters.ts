import { format, parseISO, isValid } from 'date-fns';

/**
 * Format a number or numeric string as Indian Rupee currency (INR).
 * Handles zero, negative, and missing values safely.
 */
export function formatCurrency(amount: number | string | null | undefined): string {
  if (amount === null || amount === undefined || amount === '') {
    return '₹0.00';
  }
  const numericVal = typeof amount === 'string' ? parseFloat(amount) : amount;
  if (isNaN(numericVal)) {
    return '₹0.00';
  }

  // Use en-IN locale standard for Lakhs and Crores grouping
  const isNegative = numericVal < 0;
  const absVal = Math.abs(numericVal);
  const formatted = new Intl.NumberFormat('en-IN', {
    style: 'currency',
    currency: 'INR',
    minimumFractionDigits: 2,
    maximumFractionDigits: 2,
  }).format(absVal);

  return isNegative ? `-${formatted}` : formatted;
}

/**
 * Safe date formatter.
 */
export function formatDate(dateString: string | null | undefined, dateFormat: string = 'dd MMM yyyy'): string {
  if (!dateString) return '—';
  try {
    const parsed = typeof dateString === 'string' ? parseISO(dateString) : new Date(dateString);
    if (!isValid(parsed)) return '—';
    return format(parsed, dateFormat);
  } catch {
    return '—';
  }
}

/**
 * Formats a period string like "2026-10" to "October 2026".
 */
export function formatPayrollPeriod(period: string | null | undefined): string {
  if (!period) return '—';
  try {
    const [year, month] = period.split('-');
    if (!year || !month) return period;
    const date = new Date(parseInt(year, 10), parseInt(month, 10) - 1, 1);
    return format(date, 'MMMM yyyy');
  } catch {
    return period;
  }
}

/**
 * Capitalizes snake_case or SCREAMING_SNAKE_CASE to Title Case.
 */
export function formatEnum(text: string | null | undefined): string {
  if (!text) return '—';
  return text
    .split('_')
    .map((word) => word.charAt(0).toUpperCase() + word.slice(1).toLowerCase())
    .join(' ');
}

