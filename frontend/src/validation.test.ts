import { describe, expect, it } from 'vitest';
import { validateEmail, validateName, validatePhone, validateReference } from './validation';

describe('validation', () => {
  it.each(['thandi@example.com', 'a.b+c@sub.example.co.za', '  thandi@example.com  '])('accepts email %s', (value) => {
    expect(validateEmail(value)).toBeUndefined();
  });

  it.each(['thandi', 'thandi@', 'thandi@example', '@example.com', 'than di@example.com'])('rejects email %s', (value) => {
    expect(validateEmail(value)).toBe('Please enter a valid email address.');
  });

  it('requires an email', () => {
    expect(validateEmail('   ')).toBe('Please enter your email address.');
  });

  it('requires a name of at most 100 characters', () => {
    expect(validateName(' ')).toBe('Please enter your name.');
    expect(validateName('x'.repeat(101))).toBe('Name must be at most 100 characters.');
    expect(validateName('Thandi Mokoena')).toBeUndefined();
  });

  it('accepts an empty phone or a South African number', () => {
    expect(validatePhone('')).toBeUndefined();
    expect(validatePhone('0821234567')).toBeUndefined();
    expect(validatePhone('+27821234567')).toBeUndefined();
    expect(validatePhone('082123')).toMatch(/valid South African phone number/);
  });

  it('requires a booking reference', () => {
    expect(validateReference('')).toBe('Please enter your booking reference.');
    expect(validateReference('K7M2QX9P')).toBeUndefined();
  });
});
