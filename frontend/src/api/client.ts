import type { Booking, Branch, BranchRequest, CreateBookingRequest, Credentials, DaySlots } from './types';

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

/** HTTP Basic: "Basic " + base64("username:password"). Only safe over HTTPS, which any real deployment uses. */
function authorization({ username, password }: Credentials) {
  return { Authorization: `Basic ${btoa(`${username}:${password}`)}` };
}

/** Staff endpoints. Every call needs the staff login; a wrong or missing login gives ApiError with status 401. */
export const adminApi = {
  listBranches: (credentials: Credentials) =>
    request<Branch[]>('/api/admin/branches', { headers: authorization(credentials) }),

  createBranch: (credentials: Credentials, body: BranchRequest) =>
    request<Branch>('/api/admin/branches', {
      method: 'POST',
      body: JSON.stringify(body),
      headers: authorization(credentials),
    }),

  updateBranch: (credentials: Credentials, id: number, body: BranchRequest) =>
    request<Branch>(`/api/admin/branches/${id}`, {
      method: 'PUT',
      body: JSON.stringify(body),
      headers: authorization(credentials),
    }),

  bookingsOn: (credentials: Credentials, branchId: number, date: string) =>
    request<Booking[]>(`/api/admin/branches/${branchId}/bookings?date=${encodeURIComponent(date)}`, {
      headers: authorization(credentials),
    }),
};
