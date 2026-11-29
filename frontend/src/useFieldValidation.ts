import { useState } from 'react';
import type { Validator } from './validation';

/**
 * Live form validation.
 *
 * A field's error is not shown while the user is still typing it for the first time. It appears once
 * the field loses focus (or the form is submitted). From then on the field is re-checked on every
 * keystroke, so the message disappears as soon as the value becomes valid and comes back if it
 * becomes invalid again. Errors are derived from the current values, never stored, so they cannot
 * go stale.
 */
export function useFieldValidation<F extends string>(
  values: NoInfer<Record<F, string>>,
  validators: Record<F, Validator>,
) {
  const [touched, setTouched] = useState<Partial<Record<F, boolean>>>({});
  const fields = Object.keys(validators) as F[];

  function errorFor(field: F): string | undefined {
    return touched[field] ? validators[field](values[field]) : undefined;
  }

  function touch(field: F) {
    setTouched((current) => (current[field] ? current : { ...current, [field]: true }));
  }

  /** Marks every field as touched (so all errors show) and reports whether the form is valid. */
  function validateAll(): boolean {
    setTouched(Object.fromEntries(fields.map((f) => [f, true])) as Record<F, boolean>);
    return fields.every((f) => !validators[f](values[f]));
  }

  function reset() {
    setTouched({});
  }

  return { errorFor, touch, validateAll, reset };
}
