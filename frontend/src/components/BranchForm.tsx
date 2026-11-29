import { useState, type FormEvent } from 'react';
import { ApiError } from '../api/client';
import type { Branch, BranchRequest, DayOfWeek } from '../api/types';
import TextField from './TextField';

export const DAYS: DayOfWeek[] = ['MONDAY', 'TUESDAY', 'WEDNESDAY', 'THURSDAY', 'FRIDAY', 'SATURDAY', 'SUNDAY'];

/** "MONDAY" -> "Monday" */
export function dayLabel(day: DayOfWeek): string {
  return day.charAt(0) + day.slice(1).toLowerCase();
}

interface DayHours {
  open: boolean;
  openTime: string;
  closeTime: string;
}

export interface BranchFormValues {
  code: string;
  name: string;
  address: string;
  city: string;
  slotDurationMinutes: string;
  hours: Record<DayOfWeek, DayHours>;
}

/** Form state for an existing branch, or a blank form (open weekdays 08:00-17:00) for a new one. */
export function toFormValues(branch?: Branch): BranchFormValues {
  const hours = {} as Record<DayOfWeek, DayHours>;
  for (const day of DAYS) {
    const existing = branch?.openingHours.find((h) => h.dayOfWeek === day);
    hours[day] = existing
      ? { open: true, openTime: existing.openTime, closeTime: existing.closeTime }
      : { open: !branch && day !== 'SATURDAY' && day !== 'SUNDAY', openTime: '08:00', closeTime: '17:00' };
  }
  return {
    code: branch?.code ?? '',
    name: branch?.name ?? '',
    address: branch?.address ?? '',
    city: branch?.city ?? '',
    slotDurationMinutes: String(branch?.slotDurationMinutes ?? 30),
    hours,
  };
}

export function toRequest(values: BranchFormValues): BranchRequest {
  return {
    code: values.code.trim(),
    name: values.name.trim(),
    address: values.address.trim(),
    city: values.city.trim(),
    slotDurationMinutes: Number(values.slotDurationMinutes),
    openingHours: DAYS.filter((day) => values.hours[day].open).map((day) => ({
      dayOfWeek: day,
      openTime: values.hours[day].openTime,
      closeTime: values.hours[day].closeTime,
    })),
  };
}

/** The same rules as BranchRequest.java, for instant feedback. The server checks again either way. */
export function validateBranchForm(values: BranchFormValues): Record<string, string> {
  const errors: Record<string, string> = {};
  if (!/^[A-Z0-9-]{2,20}$/.test(values.code.trim())) {
    errors.code = 'Code must be 2 to 20 capital letters, digits or hyphens, e.g. CPT-CBD.';
  }
  if (!values.name.trim()) errors.name = 'Please enter the branch name.';
  if (!values.address.trim()) errors.address = 'Please enter the street address.';
  if (!values.city.trim()) errors.city = 'Please enter the city.';
  const minutes = Number(values.slotDurationMinutes);
  if (!Number.isInteger(minutes) || minutes < 5 || minutes > 240) {
    errors.slotDurationMinutes = 'Appointment length must be a whole number from 5 to 240 minutes.';
  }
  for (const day of DAYS) {
    const { open, openTime, closeTime } = values.hours[day];
    // "HH:mm" strings compare correctly as text.
    if (open && (!openTime || !closeTime || closeTime <= openTime)) {
      errors[`hours.${day}`] = `${dayLabel(day)}: closing time must be after opening time.`;
    }
  }
  return errors;
}

const SIMPLE_FIELDS = ['code', 'name', 'address', 'city', 'slotDurationMinutes'] as const;

interface BranchFormProps {
  branch?: Branch; // undefined = create a new branch
  onSave: (request: BranchRequest) => Promise<void>;
  onCancel: () => void;
}

export default function BranchForm({ branch, onSave, onCancel }: BranchFormProps) {
  const [values, setValues] = useState<BranchFormValues>(() => toFormValues(branch));
  const [errors, setErrors] = useState<Record<string, string>>({});
  const [error, setError] = useState<string | null>(null);
  const [saving, setSaving] = useState(false);

  function update(field: (typeof SIMPLE_FIELDS)[number], value: string) {
    setValues((current) => ({ ...current, [field]: value }));
  }

  function updateDay(day: DayOfWeek, change: Partial<DayHours>) {
    setValues((current) => ({ ...current, hours: { ...current.hours, [day]: { ...current.hours[day], ...change } } }));
  }

  async function handleSubmit(event: FormEvent) {
    event.preventDefault();
    const clientErrors = validateBranchForm(values);
    setErrors(clientErrors);
    setError(null);
    if (Object.keys(clientErrors).length > 0) return;

    setSaving(true);
    try {
      await onSave(toRequest(values));
    } catch (e) {
      const apiError = e as ApiError;
      setErrors(apiError.fieldErrors ?? {});
      setError(apiError.detail);
      setSaving(false);
    }
  }

  // Server errors that have no input of their own (e.g. "openingHours[0].closeAfterOpen") go in the alert box.
  const otherErrors = Object.entries(errors)
    .filter(([field]) => !(SIMPLE_FIELDS as readonly string[]).includes(field))
    .map(([, message]) => message);

  return (
    <form onSubmit={handleSubmit} noValidate>
      <h2>{branch ? `Edit ${branch.name}` : 'Add a branch'}</h2>
      <TextField id="code" label="Branch code" value={values.code} placeholder="e.g. CPT-CBD" error={errors.code}
                 onChange={(v) => update('code', v.toUpperCase())} />
      <TextField id="name" label="Name" value={values.name} error={errors.name} onChange={(v) => update('name', v)} />
      <TextField id="address" label="Street address" value={values.address} error={errors.address}
                 onChange={(v) => update('address', v)} />
      <TextField id="city" label="City" value={values.city} error={errors.city} onChange={(v) => update('city', v)} />
      <TextField id="slotDurationMinutes" label="Appointment length (minutes)" type="number"
                 value={values.slotDurationMinutes} error={errors.slotDurationMinutes}
                 onChange={(v) => update('slotDurationMinutes', v)} />

      <fieldset className="hours">
        <legend>Opening hours</legend>
        {DAYS.map((day) => {
          const hours = values.hours[day];
          return (
            <div className="hours-row" key={day}>
              <label className="hours-day">
                <input type="checkbox" checked={hours.open}
                       onChange={(e) => updateDay(day, { open: e.target.checked })} />
                {dayLabel(day)}
              </label>
              {hours.open ? (
                <>
                  <input type="time" aria-label={`${dayLabel(day)} opens`} value={hours.openTime}
                         onChange={(e) => updateDay(day, { openTime: e.target.value })} />
                  <span aria-hidden="true">to</span>
                  <input type="time" aria-label={`${dayLabel(day)} closes`} value={hours.closeTime}
                         onChange={(e) => updateDay(day, { closeTime: e.target.value })} />
                </>
              ) : (
                <span className="muted">Closed</span>
              )}
            </div>
          );
        })}
      </fieldset>

      {(error || otherErrors.length > 0) && (
        <div className="error" role="alert">
          {error && <p className="alert-line">{error}</p>}
          {otherErrors.map((message) => <p className="alert-line" key={message}>{message}</p>)}
        </div>
      )}

      <div className="actions">
        <button type="submit" disabled={saving}>{saving ? 'Saving…' : 'Save branch'}</button>
        <button type="button" className="secondary" onClick={onCancel}>Cancel</button>
      </div>
    </form>
  );
}
