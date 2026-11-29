import { useEffect, useState } from 'react';
import { adminApi, ApiError } from '../api/client';
import type { Booking, Branch, Credentials } from '../api/types';
import { todayIso } from '../dates';

interface BranchBookingsProps {
  branch: Branch;
  credentials: Credentials;
  onBack: () => void;
}

/** A branch's bookings (confirmed and cancelled) for one day, so staff can see who is coming in. */
export default function BranchBookings({ branch, credentials, onBack }: BranchBookingsProps) {
  const [date, setDate] = useState(todayIso());
  const [bookings, setBookings] = useState<Booking[] | null>(null);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    let ignore = false; // drop the response if the date changed before it arrived
    setBookings(null);
    setError(null);
    adminApi.bookingsOn(credentials, branch.id, date)
      .then((result) => { if (!ignore) setBookings(result); })
      .catch((e: ApiError) => { if (!ignore) setError(e.detail); });
    return () => { ignore = true; };
  }, [branch.id, credentials, date]);

  return (
    <div>
      <h2>Bookings at {branch.name}</h2>
      <label htmlFor="bookingsDate">Date</label>
      <input id="bookingsDate" type="date" value={date} onChange={(e) => setDate(e.target.value)} />

      {error && <p className="error" role="alert">{error}</p>}
      {bookings === null && !error && <p className="muted">Loading…</p>}
      {bookings?.length === 0 && <p className="muted">No bookings on this day.</p>}
      {bookings && bookings.length > 0 && (
        <div className="table-wrap">
          <table className="table">
            <thead>
              <tr><th>Time</th><th>Customer</th><th>Reference</th><th>Status</th></tr>
            </thead>
            <tbody>
              {bookings.map((b) => (
                <tr key={b.reference}>
                  <td>{b.startTime} – {b.endTime}</td>
                  <td>
                    {b.customerName}
                    <br />
                    <span className="muted small">{b.customerEmail}{b.customerPhone && ` · ${b.customerPhone}`}</span>
                    {b.reason && <><br /><span className="muted small">{b.reason}</span></>}
                  </td>
                  <td className="mono">{b.reference}</td>
                  <td><span className={`badge ${b.status.toLowerCase()}`}>{b.status}</span></td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
      <button type="button" className="secondary" onClick={onBack}>Back to branches</button>
    </div>
  );
}
