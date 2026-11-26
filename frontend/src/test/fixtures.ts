import type { Booking, Branch, DaySlots } from '../api/types';

export const branch: Branch = {
  id: 1,
  code: 'CPT-CBD',
  name: 'Cape Town CBD',
  address: '10 Adderley Street',
  city: 'Cape Town',
  slotDurationMinutes: 30,
  openingHours: [{ dayOfWeek: 'MONDAY', openTime: '08:00', closeTime: '17:00' }],
};

export const daySlots: DaySlots = {
  branchId: 1,
  date: '2026-12-08',
  open: true,
  slots: [
    { startTime: '08:00', endTime: '08:30', available: false },
    { startTime: '08:30', endTime: '09:00', available: true },
    { startTime: '09:00', endTime: '09:30', available: true },
  ],
};

export const booking: Booking = {
  reference: 'K7M2QX9P',
  status: 'CONFIRMED',
  branch: { id: 1, name: 'Cape Town CBD', address: '10 Adderley Street', city: 'Cape Town' },
  date: '2026-12-08',
  startTime: '08:30',
  endTime: '09:00',
  customerName: 'Thandi Mokoena',
  customerEmail: 'thandi@example.com',
  customerPhone: null,
  reason: null,
  createdAt: '2026-12-07T08:00:00Z',
  cancelledAt: null,
};
