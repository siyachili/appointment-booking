import type { Booking } from '../api/types';
import { formatLongDate } from '../dates';

export default function BookingDetails({ booking }: { booking: Booking }) {
  return (
    <dl className="details">
      <dt>Reference</dt>
      <dd className="reference">{booking.reference}</dd>
      <dt>Status</dt>
      <dd>
        <span className={`badge ${booking.status.toLowerCase()}`}>{booking.status}</span>
      </dd>
      <dt>Branch</dt>
      <dd>
        {booking.branch.name}
        <br />
        <span className="muted">{booking.branch.address}, {booking.branch.city}</span>
      </dd>
      <dt>Date</dt>
      <dd>{formatLongDate(booking.date)}</dd>
      <dt>Time</dt>
      <dd>{booking.startTime} – {booking.endTime}</dd>
      <dt>Name</dt>
      <dd>{booking.customerName}</dd>
    </dl>
  );
}
