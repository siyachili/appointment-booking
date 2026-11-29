import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import { api, ApiError } from '../api/client';
import { booking } from '../test/fixtures';
import ManageBookingPage from './ManageBookingPage';

vi.mock('../api/client', async (importOriginal) => {
  const original = await importOriginal<typeof import('../api/client')>();
  return { ...original, api: { lookupBooking: vi.fn(), cancelBooking: vi.fn() } };
});

const mockedApi = vi.mocked(api);

async function lookUp(user: ReturnType<typeof userEvent.setup>) {
  await user.type(screen.getByLabelText('Booking reference'), 'K7M2QX9P');
  await user.type(screen.getByLabelText('Email address used when booking'), 'thandi@example.com');
  await user.click(screen.getByRole('button', { name: 'Find booking' }));
}

describe('ManageBookingPage', () => {
  beforeEach(() => vi.resetAllMocks());

  it('finds and cancels a booking', async () => {
    const user = userEvent.setup();
    mockedApi.lookupBooking.mockResolvedValue(booking);
    mockedApi.cancelBooking.mockResolvedValue({ ...booking, status: 'CANCELLED' });
    render(<ManageBookingPage />);

    await lookUp(user);
    expect(await screen.findByText('CONFIRMED')).toBeInTheDocument();

    await user.click(screen.getByRole('button', { name: 'Cancel this appointment' }));

    expect(await screen.findByText('CANCELLED')).toBeInTheDocument();
    expect(mockedApi.cancelBooking).toHaveBeenCalledWith('K7M2QX9P', 'thandi@example.com');
    expect(screen.queryByRole('button', { name: 'Cancel this appointment' })).not.toBeInTheDocument();
  });

  it('shows an error when the booking is not found', async () => {
    const user = userEvent.setup();
    mockedApi.lookupBooking.mockRejectedValue(new ApiError(404, 'We could not find a booking with that reference and email address.'));
    render(<ManageBookingPage />);

    await lookUp(user);

    expect(await screen.findByRole('alert')).toHaveTextContent('could not find a booking');
  });

  it('checks the fields before calling the server and re-checks them as the user types', async () => {
    const user = userEvent.setup();
    render(<ManageBookingPage />);

    await user.click(screen.getByRole('button', { name: 'Find booking' }));
    expect(screen.getByText('Please enter your booking reference.')).toBeInTheDocument();
    expect(screen.getByText('Please enter your email address.')).toBeInTheDocument();
    expect(mockedApi.lookupBooking).not.toHaveBeenCalled();

    await user.type(screen.getByLabelText('Email address used when booking'), 'thandi@example');
    expect(screen.getByText('Please enter a valid email address.')).toBeInTheDocument();
    await user.type(screen.getByLabelText('Email address used when booking'), '.com');
    expect(screen.queryByText('Please enter a valid email address.')).not.toBeInTheDocument();
  });
});
