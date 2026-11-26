import type { DaySlots } from '../api/types';

interface Props {
  daySlots: DaySlots | null;
  loading: boolean;
  selected: string | null;
  onSelect: (startTime: string) => void;
}

/** Grid of time buttons. Taken or past slots are shown but disabled. */
export default function SlotPicker({ daySlots, loading, selected, onSelect }: Props) {
  if (loading) {
    return <p className="muted">Loading available times…</p>;
  }
  if (!daySlots) {
    return <p className="muted">Choose a branch and date to see available times.</p>;
  }
  if (!daySlots.open) {
    return <p className="notice">The branch is closed on this day. Please choose another date.</p>;
  }
  if (!daySlots.slots.some((slot) => slot.available)) {
    return <p className="notice">No times are available on this day. Please choose another date.</p>;
  }

  return (
    <div className="slot-grid" role="radiogroup" aria-label="Available times">
      {daySlots.slots.map((slot) => (
        <button
          key={slot.startTime}
          type="button"
          role="radio"
          aria-checked={selected === slot.startTime}
          className={selected === slot.startTime ? 'slot selected' : 'slot'}
          disabled={!slot.available}
          onClick={() => onSelect(slot.startTime)}
          title={slot.available ? `${slot.startTime} - ${slot.endTime}` : 'Not available'}
        >
          {slot.startTime}
        </button>
      ))}
    </div>
  );
}
