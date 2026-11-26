import type { Booking, Branch, CreateBookingRequest, DaySlots } from './types';

/**
 * Error thrown for any non-2xx response. The backend always answers errors with an RFC 9457
 * "problem detail" body, so `detail` is a message we can show to the user as-is.
 */
export class ApiError extends Error {
  constructor(
    readonly status: number,
    readonly detail: string,
    readonly fieldErrors: Record<string, string> = {},
  ) {
    super(detail);
    this.name = 'ApiError';
  }
}

async function request<T>(path: string, init?: RequestInit): Promise<T> {
  let response: Response;
  try {
    response = await fetch(path, {
      ...init,
      headers: { 'Content-Type': 'application/json', Accept: 'application/json', ...init?.headers },
    });
  } catch {
    throw new ApiError(0, 'Could not reach the server. Please check your connection and try again.');
  }

  if (!response.ok) {
    const problem = await response.json().catch(() => ({}));
    throw new ApiError(
      response.status,
      problem.detail ?? 'Something went wrong. Please try again.',
      problem.errors ?? {},
    );
  }
  return response.json() as Promise<T>;
}

export const api = {
  listBranches: () => request<Branch[]>('/api/branches'),

  getSlots: (branchId: number, date: string) =>
    request<DaySlots>(`/api/branches/${branchId}/slots?date=${encodeURIComponent(date)}`),

  createBooking: (body: CreateBookingRequest) =>
    request<Booking>('/api/bookings', { method: 'POST', body: JSON.stringify(body) }),

  lookupBooking: (reference: string, email: string) =>
    request<Booking>('/api/bookings/lookup', {
      method: 'POST',
      body: JSON.stringify({ reference, email }),
    }),

  cancelBooking: (reference: string, email: string) =>
    request<Booking>(`/api/bookings/${encodeURIComponent(reference)}/cancel`, {
      method: 'POST',
      body: JSON.stringify({ email }),
    }),
};
