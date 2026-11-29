import { useState, type FormEvent } from 'react';
import { api, ApiError } from '../api/client';
import type { Booking } from '../api/types';
import BookingDetails from '../components/BookingDetails';
import TextField from '../components/TextField';
import { useFieldValidation } from '../useFieldValidation';
import { validateEmail, validateReference } from '../validation';

const lookupValidators = { reference: validateReference, email: validateEmail };

export default function ManageBookingPage() {
  const [reference, setReference] = useState('');
  const [email, setEmail] = useState('');
  const [booking, setBooking] = useState<Booking | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);
  const validation = useFieldValidation({ reference, email }, lookupValidators);

  async function run(action: () => Promise<Booking>) {
    setBusy(true);
    setError(null);
    try {
      setBooking(await action());
    } catch (e) {
      setError((e as ApiError).detail);
    } finally {
      setBusy(false);
    }
  }

  function handleLookup(event: FormEvent) {
    event.preventDefault();
    if (!validation.validateAll()) return;
    setBooking(null);
    run(() => api.lookupBooking(reference, email));
  }

  function handleCancel() {
    if (!booking) return;
    run(() => api.cancelBooking(booking.reference, email));
  }

  return (
    <section className="card">
      <h1>Manage your booking</h1>
      <form onSubmit={handleLookup} noValidate>
        <TextField id="reference" label="Booking reference" value={reference} placeholder="e.g. K7M2QX9P"
                   error={validation.errorFor('reference')} onBlur={() => validation.touch('reference')}
                   onChange={setReference} />
        <TextField id="lookupEmail" label="Email address used when booking" type="email" value={email}
                   autoComplete="email" error={validation.errorFor('email')}
                   onBlur={() => validation.touch('email')} onChange={setEmail} />
        <button type="submit" disabled={busy}>Find booking</button>
      </form>

      {error && <p className="error" role="alert">{error}</p>}

      {booking && (
        <div className="result">
          <BookingDetails booking={booking} />
          {booking.status === 'CONFIRMED' && (
            <button type="button" className="danger" disabled={busy} onClick={handleCancel}>
              Cancel this appointment
            </button>
          )}
        </div>
      )}
    </section>
  );
}
