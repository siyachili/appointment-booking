import { render, screen, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import { adminApi, ApiError } from '../api/client';
import { booking, branch } from '../test/fixtures';
import AdminPage from './AdminPage';

vi.mock('../api/client', async (importOriginal) => {
  const original = await importOriginal<typeof import('../api/client')>();
  return {
    ...original,
    adminApi: { listBranches: vi.fn(), createBranch: vi.fn(), updateBranch: vi.fn(), bookingsOn: vi.fn() },
  };
});

const mockedApi = vi.mocked(adminApi);
const login = { username: 'admin', password: 'secret' };

async function signIn(user: ReturnType<typeof userEvent.setup>, password = 'secret') {
  await user.type(screen.getByLabelText('Username'), 'admin');
  await user.type(screen.getByLabelText('Password'), password);
  await user.click(screen.getByRole('button', { name: 'Sign in' }));
}

describe('AdminPage', () => {
  beforeEach(() => vi.resetAllMocks());

  it('shows an error for a wrong password and stays on the sign-in form', async () => {
    const user = userEvent.setup();
    mockedApi.listBranches.mockRejectedValue(new ApiError(401, 'Please sign in with the staff account.'));
    render(<AdminPage />);

    await signIn(user, 'wrong');

    expect(await screen.findByRole('alert')).toHaveTextContent('Incorrect username or password.');
    expect(screen.queryByRole('heading', { name: 'Branch admin' })).not.toBeInTheDocument();
  });

  it('signs in and lists the branches', async () => {
    const user = userEvent.setup();
    mockedApi.listBranches.mockResolvedValue([branch]);
    render(<AdminPage />);

    await signIn(user);

    expect(await screen.findByRole('heading', { name: 'Branch admin' })).toBeInTheDocument();
    expect(screen.getByText('Cape Town CBD')).toBeInTheDocument();
    expect(mockedApi.listBranches).toHaveBeenCalledWith(login);
  });

  it('edits the opening hours of a branch', async () => {
    const user = userEvent.setup();
    mockedApi.listBranches.mockResolvedValue([branch]); // open on Monday only
    mockedApi.updateBranch.mockResolvedValue(branch);
    render(<AdminPage />);
    await signIn(user);

    await user.click(await screen.findByRole('button', { name: 'Edit Cape Town CBD' }));
    expect(screen.getByLabelText('Branch code')).toHaveValue('CPT-CBD');
    await user.click(screen.getByRole('checkbox', { name: 'Tuesday' })); // now open, 08:00 - 17:00 by default
    await user.click(screen.getByRole('button', { name: 'Save branch' }));

    expect(mockedApi.updateBranch).toHaveBeenCalledWith(login, 1, {
      code: 'CPT-CBD',
      name: 'Cape Town CBD',
      address: '10 Adderley Street',
      city: 'Cape Town',
      slotDurationMinutes: 30,
      openingHours: [
        { dayOfWeek: 'MONDAY', openTime: '08:00', closeTime: '17:00' },
        { dayOfWeek: 'TUESDAY', openTime: '08:00', closeTime: '17:00' },
      ],
    });
    expect(await screen.findByRole('status')).toHaveTextContent('Cape Town CBD was saved.');
  });

  it('checks a new branch before sending it, and shows a server error that has no field', async () => {
    const user = userEvent.setup();
    mockedApi.listBranches.mockResolvedValue([branch]);
    mockedApi.createBranch.mockRejectedValue(
      new ApiError(409, 'Another branch already uses the code CPT-CBD.'));
    render(<AdminPage />);
    await signIn(user);

    await user.click(await screen.findByRole('button', { name: 'Add a branch' }));
    await user.click(screen.getByRole('button', { name: 'Save branch' }));
    expect(screen.getByText('Please enter the branch name.')).toBeInTheDocument();
    expect(mockedApi.createBranch).not.toHaveBeenCalled();

    await user.type(screen.getByLabelText('Branch code'), 'cpt-cbd'); // typed in lower case, sent in capitals
    await user.type(screen.getByLabelText('Name'), 'Second Cape Town');
    await user.type(screen.getByLabelText('Street address'), '1 Long Street');
    await user.type(screen.getByLabelText('City'), 'Cape Town');
    await user.click(screen.getByRole('button', { name: 'Save branch' }));

    expect(mockedApi.createBranch).toHaveBeenCalledWith(login, expect.objectContaining({ code: 'CPT-CBD' }));
    expect(await screen.findByRole('alert')).toHaveTextContent('Another branch already uses the code CPT-CBD.');
  });

  it('shows the bookings of a branch for a day', async () => {
    const user = userEvent.setup();
    mockedApi.listBranches.mockResolvedValue([branch]);
    mockedApi.bookingsOn.mockResolvedValue([booking]);
    render(<AdminPage />);
    await signIn(user);

    await user.click(await screen.findByRole('button', { name: 'Bookings at Cape Town CBD' }));

    const row = (await screen.findByText('Thandi Mokoena')).closest('tr')!;
    expect(within(row).getByText('K7M2QX9P')).toBeInTheDocument();
    expect(within(row).getByText('CONFIRMED')).toBeInTheDocument();
    expect(mockedApi.bookingsOn).toHaveBeenCalledWith(login, 1, expect.stringMatching(/^\d{4}-\d{2}-\d{2}$/));
  });
});
