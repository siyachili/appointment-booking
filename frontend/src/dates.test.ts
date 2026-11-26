import { describe, expect, it } from 'vitest';
import { addDaysIso, formatLongDate, todayIso } from './dates';

describe('dates', () => {
  it('uses the bank time zone for today', () => {
    // 23:30 UTC on 7 Dec is already 01:30 on 8 Dec in Johannesburg (UTC+2).
    expect(todayIso(new Date('2026-12-07T23:30:00Z'))).toBe('2026-12-08');
  });

  it('adds days across month boundaries', () => {
    expect(addDaysIso('2026-12-20', 30)).toBe('2027-01-19');
  });

  it('formats a long date', () => {
    expect(formatLongDate('2026-12-08')).toBe('Tuesday, 8 December 2026');
  });
});
