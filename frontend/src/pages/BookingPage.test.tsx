import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter } from 'react-router';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import { api, ApiError } from '../api/client';
import { booking, branch, daySlots } from '../test/fixtures';
import BookingPage from './BookingPage';

// Replace the HTTP calls with mocks; keep the real ApiError class.
vi.mock('../api/client', async (importOriginal) => {
  const original = await importOriginal<typeof import('../api/client')>();
  return {
    ...original,
    api: {
      listBranches: vi.fn(),
      getSlots: vi.fn(),
      createBooking: vi.fn(),
      lookupBooking: vi.fn(),
      cancelBooking: vi.fn(),
    },
  };
});

const mockedApi = vi.mocked(api);

function renderPage() {
  return render(
    <MemoryRouter>
      <BookingPage />
    </MemoryRouter>,
  );
}

async function chooseBranchAndSlot(user: ReturnType<typeof userEvent.setup>) {
  await user.selectOptions(await screen.findByLabelText('Branch'), 'Cape Town CBD (Cape Town)');
  await user.click(await screen.findByRole('radio', { name: '08:30' }));
}

async function fillDetails(user: ReturnType<typeof userEvent.setup>) {
  await user.type(screen.getByLabelText('Full name'), 'Thandi Mokoena');
  await user.type(screen.getByLabelText('Email address'), 'thandi@example.com');
}

describe('BookingPage', () => {
  beforeEach(() => {
    vi.resetAllMocks();
    mockedApi.listBranches.mockResolvedValue([branch]);
    mockedApi.getSlots.mockResolvedValue(daySlots);
  });

  it('books an appointment and shows the confirmation', async () => {
    const user = userEvent.setup();
    mockedApi.createBooking.mockResolvedValue(booking);
    renderPage();

    await chooseBranchAndSlot(user);
    await fillDetails(user);
    await user.click(screen.getByRole('button', { name: 'Confirm booking' }));

    expect(await screen.findByText('Your appointment is booked')).toBeInTheDocument();
    expect(screen.getByText('K7M2QX9P')).toBeInTheDocument();
    expect(mockedApi.createBooking).toHaveBeenCalledWith(expect.objectContaining({
      branchId: 1,
      startTime: '08:30',
      customerName: 'Thandi Mokoena',
      customerEmail: 'thandi@example.com',
    }));
  });

  it('keeps the submit button disabled until a time is chosen', async () => {
    renderPage();
    await screen.findByLabelText('Branch');

    expect(screen.getByRole('button', { name: 'Confirm booking' })).toBeDisabled();
  });

  it('refreshes the times when someone else booked the slot first', async () => {
    const user = userEvent.setup();
    mockedApi.createBooking.mockRejectedValue(new ApiError(409, 'This time slot has just been booked by someone else.'));
    renderPage();

    await chooseBranchAndSlot(user);
    await fillDetails(user);
    await user.click(screen.getByRole('button', { name: 'Confirm booking' }));

    expect(await screen.findByRole('alert')).toHaveTextContent('just been booked by someone else');
    expect(mockedApi.getSlots).toHaveBeenCalledTimes(2); // initial load + refresh after the conflict
  });

  it('shows field errors returned by the server', async () => {
    const user = userEvent.setup();
    mockedApi.createBooking.mockRejectedValue(
      new ApiError(400, 'One or more fields are invalid.', { customerEmail: 'Please enter a valid email address.' }),
    );
    renderPage();

    await chooseBranchAndSlot(user);
    await fillDetails(user);
    await user.click(screen.getByRole('button', { name: 'Confirm booking' }));

    expect(await screen.findByText('Please enter a valid email address.')).toBeInTheDocument();
    expect(screen.getByLabelText('Email address')).toHaveAttribute('aria-invalid', 'true');
  });
});
