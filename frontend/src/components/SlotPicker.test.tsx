import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { describe, expect, it, vi } from 'vitest';
import { daySlots } from '../test/fixtures';
import SlotPicker from './SlotPicker';

describe('SlotPicker', () => {
  it('disables slots that are not available', () => {
    render(<SlotPicker daySlots={daySlots} loading={false} selected={null} onSelect={vi.fn()} />);

    expect(screen.getByRole('radio', { name: '08:00' })).toBeDisabled();
    expect(screen.getByRole('radio', { name: '08:30' })).toBeEnabled();
  });

  it('reports the chosen slot', async () => {
    const onSelect = vi.fn();
    render(<SlotPicker daySlots={daySlots} loading={false} selected={null} onSelect={onSelect} />);

    await userEvent.click(screen.getByRole('radio', { name: '09:00' }));

    expect(onSelect).toHaveBeenCalledWith('09:00');
  });

  it('tells the user when the branch is closed', () => {
    render(
      <SlotPicker daySlots={{ ...daySlots, open: false, slots: [] }} loading={false} selected={null} onSelect={vi.fn()} />,
    );

    expect(screen.getByText(/branch is closed/i)).toBeInTheDocument();
  });

  it('tells the user when the day is fully booked', () => {
    const fullyBooked = { ...daySlots, slots: daySlots.slots.map((s) => ({ ...s, available: false })) };
    render(<SlotPicker daySlots={fullyBooked} loading={false} selected={null} onSelect={vi.fn()} />);

    expect(screen.getByText(/no times are available/i)).toBeInTheDocument();
  });
});
