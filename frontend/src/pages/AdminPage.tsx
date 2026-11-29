import { useState, type FormEvent } from 'react';
import { adminApi, ApiError } from '../api/client';
import type { Branch, BranchRequest, Credentials } from '../api/types';
import BranchBookings from '../components/BranchBookings';
import BranchForm from '../components/BranchForm';
import TextField from '../components/TextField';

type View =
  | { kind: 'list' }
  | { kind: 'edit'; branch?: Branch } // no branch = adding a new one
  | { kind: 'bookings'; branch: Branch };

/**
 * Staff page: sign in, then add or edit branches and their opening hours, and see a branch's bookings.
 * The login is kept in memory only, so refreshing the page signs you out.
 */
export default function AdminPage() {
  const [credentials, setCredentials] = useState<Credentials | null>(null);
  const [branches, setBranches] = useState<Branch[]>([]);
  const [view, setView] = useState<View>({ kind: 'list' });
  const [notice, setNotice] = useState<string | null>(null);

  async function signIn(login: Credentials) {
    // Loading the branch list is also the login check: a wrong password gives 401.
    setBranches(await adminApi.listBranches(login));
    setCredentials(login);
  }

  function signOut() {
    setCredentials(null);
    setBranches([]);
    setView({ kind: 'list' });
    setNotice(null);
  }

  if (!credentials) {
    return <SignInForm onSignIn={signIn} />;
  }

  async function save(request: BranchRequest) {
    const editing = view.kind === 'edit' ? view.branch : undefined;
    const saved = editing
      ? await adminApi.updateBranch(credentials!, editing.id, request)
      : await adminApi.createBranch(credentials!, request);
    setBranches(await adminApi.listBranches(credentials!));
    setNotice(`${saved.name} was saved. Customers see the new details straight away.`);
    setView({ kind: 'list' });
  }

  return (
    <section className="card">
      <div className="page-header">
        <h1>Branch admin</h1>
        <button type="button" className="secondary small-button" onClick={signOut}>Sign out</button>
      </div>

      {view.kind === 'edit' && (
        <BranchForm branch={view.branch} onSave={save} onCancel={() => setView({ kind: 'list' })} />
      )}

      {view.kind === 'bookings' && (
        <BranchBookings branch={view.branch} credentials={credentials} onBack={() => setView({ kind: 'list' })} />
      )}

      {view.kind === 'list' && (
        <>
          {notice && <p className="success" role="status">{notice}</p>}
          <div className="table-wrap">
            <table className="table">
              <thead>
                <tr><th>Branch</th><th>Code</th><th>Slot</th><th><span className="visually-hidden">Actions</span></th></tr>
              </thead>
              <tbody>
                {branches.map((branch) => (
                  <tr key={branch.id}>
                    <td>{branch.name}<br /><span className="muted small">{branch.city}</span></td>
                    <td className="mono">{branch.code}</td>
                    <td>{branch.slotDurationMinutes} min</td>
                    <td>
                      <div className="row-actions">
                      <button type="button" className="secondary small-button"
                              aria-label={`Edit ${branch.name}`}
                              onClick={() => { setNotice(null); setView({ kind: 'edit', branch }); }}>
                        Edit
                      </button>
                      <button type="button" className="secondary small-button"
                              aria-label={`Bookings at ${branch.name}`}
                              onClick={() => { setNotice(null); setView({ kind: 'bookings', branch }); }}>
                        Bookings
                      </button>
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
          <button type="button" onClick={() => { setNotice(null); setView({ kind: 'edit' }); }}>Add a branch</button>
        </>
      )}
    </section>
  );
}

function SignInForm({ onSignIn }: { onSignIn: (login: Credentials) => Promise<void> }) {
  const [username, setUsername] = useState('');
  const [password, setPassword] = useState('');
  const [error, setError] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  async function handleSubmit(event: FormEvent) {
    event.preventDefault();
    if (!username || !password) {
      setError('Please enter the staff username and password.');
      return;
    }
    setBusy(true);
    setError(null);
    try {
      await onSignIn({ username, password });
    } catch (e) {
      const apiError = e as ApiError;
      setError(apiError.status === 401 ? 'Incorrect username or password.' : apiError.detail);
      setBusy(false);
    }
  }

  return (
    <section className="card">
      <h1>Staff sign in</h1>
      <p className="muted">Branch staff can manage branches, opening hours and bookings here.</p>
      <form onSubmit={handleSubmit} noValidate>
        <TextField id="username" label="Username" value={username} autoComplete="username" onChange={setUsername} />
        <TextField id="password" label="Password" type="password" value={password}
                   autoComplete="current-password" onChange={setPassword} />
        {error && <p className="error" role="alert">{error}</p>}
        <button type="submit" disabled={busy}>Sign in</button>
      </form>
    </section>
  );
}
