/**
 * Client-side checks that mirror the server's Bean Validation rules (CreateBookingRequest,
 * BookingLookupRequest). They exist for fast feedback only: the server stays the source of truth.
 * Each validator returns an error message, or undefined when the value is valid.
 */
export type Validator = (value: string) => string | undefined;

// Deliberately simple: something@something.tld, no spaces. The server does the full RFC check.
const EMAIL_PATTERN = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
const SA_PHONE_PATTERN = /^(\+27|0)[0-9]{9}$/;

export const validateName: Validator = (value) => {
  if (!value.trim()) return 'Please enter your name.';
  if (value.length > 100) return 'Name must be at most 100 characters.';
  return undefined;
};

export const validateEmail: Validator = (value) => {
  const email = value.trim();
  if (!email) return 'Please enter your email address.';
  if (!EMAIL_PATTERN.test(email)) return 'Please enter a valid email address.';
  if (email.length > 254) return 'Email must be at most 254 characters.';
  return undefined;
};

/** Optional field: empty is fine, anything else must be a South African number. */
export const validatePhone: Validator = (value) => {
  if (value && !SA_PHONE_PATTERN.test(value)) {
    return 'Please enter a valid South African phone number, e.g. 0821234567.';
  }
  return undefined;
};

export const validateReference: Validator = (value) =>
  value.trim() ? undefined : 'Please enter your booking reference.';
