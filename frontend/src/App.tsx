import { NavLink, Route, Routes } from 'react-router';
import BookingPage from './pages/BookingPage';
import ManageBookingPage from './pages/ManageBookingPage';

export default function App() {
  return (
    <div className="app">
      <header className="app-header">
        <div className="container header-inner">
          <span className="brand">Branch Appointments</span>
          <nav>
            <NavLink to="/" end>Book</NavLink>
            <NavLink to="/manage">Manage booking</NavLink>
          </nav>
        </div>
      </header>
      <main className="container">
        <Routes>
          <Route path="/" element={<BookingPage />} />
          <Route path="/manage" element={<ManageBookingPage />} />
        </Routes>
      </main>
    </div>
  );
}
