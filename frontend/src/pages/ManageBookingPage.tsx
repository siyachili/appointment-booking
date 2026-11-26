import { useState, type FormEvent } from 'react';
import { api, ApiError } from '../api/client';
import type { Booking } from '../api/types';
import BookingDetails from '../components/BookingDetails';

export default function ManageBookingPage() {
  const [reference, setReference] = useState('');
  const [email, setEmail] = useState('');
  const [booking, setBooking] = useState<Booking | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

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
      <form onSubmit={handleLookup}>
        <label htmlFor="reference">Booking reference</label>
        <input id="reference" value={reference} required placeholder="e.g. K7M2QX9P"
               onChange={(e) => setReference(e.target.value)} />
        <label htmlFor="lookupEmail">Email address used when booking</label>
        <input id="lookupEmail" type="email" value={email} required autoComplete="email"
               onChange={(e) => setEmail(e.target.value)} />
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
