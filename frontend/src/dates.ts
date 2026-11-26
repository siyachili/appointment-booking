/** The bank's time zone. "Today" is based on this, not on the visitor's device, to match the backend. */
export const BANK_TIME_ZONE = 'Africa/Johannesburg';

/** Must match app.booking.max-days-ahead on the backend (the backend enforces it either way). */
export const MAX_DAYS_AHEAD = 30;

/** Today's date in the bank's time zone as "YYYY-MM-DD". */
export function todayIso(now: Date = new Date()): string {
  // The en-CA locale formats dates as YYYY-MM-DD.
  return new Intl.DateTimeFormat('en-CA', { timeZone: BANK_TIME_ZONE }).format(now);
}

export function addDaysIso(isoDate: string, days: number): string {
  const date = new Date(`${isoDate}T00:00:00Z`);
  date.setUTCDate(date.getUTCDate() + days);
  return date.toISOString().slice(0, 10);
}

/** "2026-12-08" -> "Tuesday, 8 December 2026" */
export function formatLongDate(isoDate: string): string {
  return new Intl.DateTimeFormat('en-ZA', {
    weekday: 'long',
    day: 'numeric',
    month: 'long',
    year: 'numeric',
    timeZone: 'UTC',
  }).format(new Date(`${isoDate}T00:00:00Z`));
}
