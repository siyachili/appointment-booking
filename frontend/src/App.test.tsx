import { render, screen } from '@testing-library/react';
import { MemoryRouter } from 'react-router';
import { describe, expect, it, vi } from 'vitest';
import App from './App';

vi.mock('./api/client', async (importOriginal) => {
  const original = await importOriginal<typeof import('./api/client')>();
  return { ...original, api: { listBranches: vi.fn().mockResolvedValue([]), getSlots: vi.fn() } };
});

describe('App', () => {
  it('shows the Capitec logo in the header, linking home', async () => {
    render(<MemoryRouter initialEntries={['/manage']}><App /></MemoryRouter>);

    const logo = screen.getByRole('img', { name: 'Capitec' });
    expect(logo.closest('a')).toHaveAttribute('href', '/');
    expect(await screen.findByRole('heading', { name: 'Manage your booking' })).toBeInTheDocument();
  });
});
