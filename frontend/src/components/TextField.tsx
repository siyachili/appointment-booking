interface TextFieldProps {
  id: string;
  label: string;
  value: string;
  onChange: (value: string) => void;
  onBlur?: () => void;
  type?: string;
  autoComplete?: string;
  placeholder?: string;
  error?: string;
}

/** Labelled input with an accessible inline error message. */
export default function TextField(
  { id, label, value, onChange, onBlur, type = 'text', autoComplete, placeholder, error }: TextFieldProps,
) {
  return (
    <>
      <label htmlFor={id}>{label}</label>
      <input
        id={id}
        type={type}
        value={value}
        autoComplete={autoComplete}
        placeholder={placeholder}
        aria-invalid={error ? true : undefined}
        aria-describedby={error ? `${id}-error` : undefined}
        onChange={(e) => onChange(e.target.value)}
        onBlur={onBlur}
      />
      {error && <span id={`${id}-error`} className="field-error">{error}</span>}
    </>
  );
}
