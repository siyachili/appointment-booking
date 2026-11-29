import { useEffect, useState, type FormEvent } from 'react';
import { Link } from 'react-router';
import { api, ApiError } from '../api/client';
import type { Booking, Branch, DaySlots } from '../api/types';
import BookingDetails from '../components/BookingDetails';
import SlotPicker from '../components/SlotPicker';
import TextField from '../components/TextField';
import { addDaysIso, MAX_DAYS_AHEAD, todayIso } from '../dates';
import { useFieldValidation } from '../useFieldValidation';
import { validateEmail, validateName, validatePhone } from '../validation';

interface CustomerDetails {
  customerName: string;
  customerEmail: string;
  customerPhone: string;
  reason: string;
}

const emptyDetails: CustomerDetails = { customerName: '', customerEmail: '', customerPhone: '', reason: '' };

const detailValidators = { customerName: validateName, customerEmail: validateEmail, customerPhone: validatePhone };

export default function BookingPage() {
  const today = todayIso();

  const [branches, setBranches] = useState<Branch[]>([]);
  const [branchId, setBranchId] = useState<number | null>(null);
  const [date, setDate] = useState(today);
  const [daySlots, setDaySlots] = useState<DaySlots | null>(null);
  const [slotsLoading, setSlotsLoading] = useState(false);
  const [startTime, setStartTime] = useState<string | null>(null);
  const [details, setDetails] = useState<CustomerDetails>(emptyDetails);

  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [fieldErrors, setFieldErrors] = useState<Record<string, string>>({});
  const [confirmed, setConfirmed] = useState<Booking | null>(null);
  // Bumped to force the slot list to reload (e.g. after someone else took our slot).
  const [slotsVersion, setSlotsVersion] = useState(0);
  const validation = useFieldValidation(details, detailValidators);

  useEffect(() => {
    api.listBranches()
      .then(setBranches)
      .catch((e: ApiError) => setError(e.detail));
  }, []);

  // Load availability whenever branch or date changes.
  useEffect(() => {
    if (branchId === null || !date) {
      setDaySlots(null);
      return;
    }
    let ignore = false; // drop the response if the user changed branch/date before it arrived
    setSlotsLoading(true);
    api.getSlots(branchId, date)
      .then((result) => { if (!ignore) setDaySlots(result); })
      .catch((e: ApiError) => {
        if (!ignore) {
          setDaySlots(null);
          setError(e.detail);
        }
      })
      .finally(() => { if (!ignore) setSlotsLoading(false); });
    return () => { ignore = true; };
  }, [branchId, date, slotsVersion]);

  function chooseBranch(value: string) {
    setBranchId(value ? Number(value) : null);
    setStartTime(null);
    setError(null);
  }

  function chooseDate(value: string) {
    setDate(value);
    setStartTime(null);
    setError(null);
  }

  function updateDetail(field: keyof CustomerDetails, value: string) {
    setDetails((current) => ({ ...current, [field]: value }));
    // A server-side error for this field no longer describes what is in the box: drop it.
    setFieldErrors((current) => {
      const { [field]: _edited, ...rest } = current;
      return rest;
    });
  }

  /** The live client-side error wins; otherwise show whatever the server said on the last submit. */
  function errorFor(field: keyof typeof detailValidators): string | undefined {
    return validation.errorFor(field) ?? fieldErrors[field];
  }

  async function handleSubmit(event: FormEvent) {
    event.preventDefault();
    if (!validation.validateAll()) {
      return; // the field messages are now visible and update as the user fixes them
    }
    if (branchId === null || !startTime) {
      setError('Please choose a branch, date and time.');
      return;
    }
    setSubmitting(true);
    setError(null);
    setFieldErrors({});
    try {
      const booking = await api.createBooking({
        branchId,
        date,
        startTime,
        customerName: details.customerName,
        customerEmail: details.customerEmail,
        customerPhone: details.customerPhone || undefined,
        reason: details.reason || undefined,
      });
      setConfirmed(booking);
    } catch (e) {
      const apiError = e as ApiError;
      setError(apiError.detail);
      setFieldErrors(apiError.fieldErrors ?? {});
      if (apiError.status === 409) {
        // Someone else booked this slot first: refresh the times so the user can pick another.
        setStartTime(null);
        setSlotsVersion((v) => v + 1);
      }
    } finally {
      setSubmitting(false);
    }
  }

  function startOver() {
    setConfirmed(null);
    setStartTime(null);
    setDetails(emptyDetails);
    validation.reset();
    setSlotsVersion((v) => v + 1);
  }

  if (confirmed) {
    return (
      <section className="card" aria-live="polite">
        <h1>Your appointment is booked</h1>
        <p>
          A confirmation email has been sent to <strong>{confirmed.customerEmail}</strong>. Keep your reference
          number: you need it to <Link to="/manage">view or cancel</Link> the booking.
        </p>
        <BookingDetails booking={confirmed} />
        <button type="button" className="secondary" onClick={startOver}>Book another appointment</button>
      </section>
    );
  }

  const selectedBranch = branches.find((b) => b.id === branchId);

  return (
    <form className="card" onSubmit={handleSubmit} noValidate>
      <h1>Book a branch appointment</h1>

      <fieldset>
        <legend>1. Where and when</legend>
        <label htmlFor="branch">Branch</label>
        <select id="branch" value={branchId ?? ''} onChange={(e) => chooseBranch(e.target.value)}>
          <option value="">Select a branch</option>
          {branches.map((branch) => (
            <option key={branch.id} value={branch.id}>{branch.name} ({branch.city})</option>
          ))}
        </select>
        {selectedBranch && <p className="muted small">{selectedBranch.address}, {selectedBranch.city}</p>}

        <label htmlFor="date">Date</label>
        <input
          id="date"
          type="date"
          value={date}
          min={today}
          max={addDaysIso(today, MAX_DAYS_AHEAD)}
          onChange={(e) => chooseDate(e.target.value)}
        />

        <span className="label">Time</span>
        <SlotPicker daySlots={daySlots} loading={slotsLoading} selected={startTime} onSelect={setStartTime} />
      </fieldset>

      <fieldset>
        <legend>2. Your details</legend>
        <TextField id="customerName" label="Full name" value={details.customerName} autoComplete="name"
                   error={errorFor('customerName')} onBlur={() => validation.touch('customerName')}
                   onChange={(v) => updateDetail('customerName', v)} />
        <TextField id="customerEmail" label="Email address" type="email" value={details.customerEmail}
                   autoComplete="email" error={errorFor('customerEmail')}
                   onBlur={() => validation.touch('customerEmail')}
                   onChange={(v) => updateDetail('customerEmail', v)} />
        <TextField id="customerPhone" label="Phone number (optional)" type="tel" value={details.customerPhone}
                   autoComplete="tel" error={errorFor('customerPhone')}
                   onBlur={() => validation.touch('customerPhone')}
                   onChange={(v) => updateDetail('customerPhone', v)} />
        <label htmlFor="reason">Reason for visit (optional)</label>
        <textarea id="reason" rows={3} maxLength={500} value={details.reason}
                  onChange={(e) => updateDetail('reason', e.target.value)} />
      </fieldset>

      {error && <p className="error" role="alert">{error}</p>}

      <button type="submit" disabled={submitting || !startTime}>
        {submitting ? 'Booking…' : 'Confirm booking'}
      </button>
    </form>
  );
}
