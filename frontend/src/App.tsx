import { Link, NavLink, Route, Routes } from 'react-router';
import AdminPage from './pages/AdminPage';
import BookingPage from './pages/BookingPage';
import ManageBookingPage from './pages/ManageBookingPage';
import capitecLogo from './assets/capitec-logo.svg';

export default function App() {
  return (
    <div className="app">
      <header className="app-header">
        <div className="container header-inner">
          <Link to="/" className="brand" aria-label="Capitec Branch Appointments, home">
            {/* Bundled by Vite into the build (no hotlinking), so the Docker image is self-contained. */}
            <img src={capitecLogo} alt="Capitec" className="brand-logo" />
            <span className="brand-divider" aria-hidden="true" />
            <span className="brand-name">Branch Appointments</span>
          </Link>
          <nav>
            <NavLink to="/" end>Book</NavLink>
            <NavLink to="/manage">Manage booking</NavLink>
            <NavLink to="/admin">Staff</NavLink>
          </nav>
        </div>
      </header>
      <main className="container">
        <Routes>
          <Route path="/" element={<BookingPage />} />
          <Route path="/manage" element={<ManageBookingPage />} />
          <Route path="/admin" element={<AdminPage />} />
        </Routes>
      </main>
    </div>
  );
}
