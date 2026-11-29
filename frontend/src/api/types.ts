// These types mirror the Java DTOs in the backend (BranchResponse, DaySlotsResponse, BookingResponse, ...).

export type DayOfWeek =
  | 'MONDAY' | 'TUESDAY' | 'WEDNESDAY' | 'THURSDAY' | 'FRIDAY' | 'SATURDAY' | 'SUNDAY';

export interface OpeningHours {
  dayOfWeek: DayOfWeek;
  openTime: string; // "08:00"
  closeTime: string;
}

export interface Branch {
  id: number;
  code: string;
  name: string;
  address: string;
  city: string;
  slotDurationMinutes: number;
  openingHours: OpeningHours[];
}

export interface Slot {
  startTime: string; // "09:30"
  endTime: string;
  available: boolean;
}

export interface DaySlots {
  branchId: number;
  date: string; // "2026-12-08"
  open: boolean;
  slots: Slot[];
}

export type BookingStatus = 'CONFIRMED' | 'CANCELLED';

export interface Booking {
  reference: string;
  status: BookingStatus;
  branch: { id: number; name: string; address: string; city: string };
  date: string;
  startTime: string;
  endTime: string;
  customerName: string;
  customerEmail: string;
  customerPhone: string | null;
  reason: string | null;
  createdAt: string;
  cancelledAt: string | null;
}

export interface CreateBookingRequest {
  branchId: number;
  date: string;
  startTime: string;
  customerName: string;
  customerEmail: string;
  customerPhone?: string;
  reason?: string;
}

// ---- Staff admin (/api/admin/**) ----

export interface OpeningHoursRequest {
  dayOfWeek: DayOfWeek;
  openTime: string;
  closeTime: string;
}

/** Body for creating or replacing a branch. Days missing from openingHours are closed. */
export interface BranchRequest {
  code: string;
  name: string;
  address: string;
  city: string;
  slotDurationMinutes: number;
  openingHours: OpeningHoursRequest[];
}

/** The staff login. Kept in memory only (never in localStorage) and sent with every admin request. */
export interface Credentials {
  username: string;
  password: string;
}
