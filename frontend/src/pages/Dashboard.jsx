import { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { useAuth } from '../auth/AuthContext.jsx';

// Placeholder home page. Module 2 (chat UI) will replace this.
export default function Dashboard() {
  const { user, logout, updateName } = useAuth();
  const navigate = useNavigate();
  const [name, setName] = useState(user.name);
  const [msg, setMsg] = useState('');
  const [error, setError] = useState('');

  const onSave = async (e) => {
    e.preventDefault();
    setMsg(''); setError('');
    try {
      await updateName(name.trim());
      setMsg('Profile updated');
    } catch (err) {
      setError(err.fieldErrors?.name || err.message);
    }
  };

  const onLogout = async () => {
    await logout();
    navigate('/login', { replace: true });
  };

  return (
    <main className="card">
      <h1>Welcome, {user.name}</h1>
      <p className="muted">{user.email} · role: {user.role}</p>
      <form onSubmit={onSave} noValidate>
        <label>Display name
          <input value={name} onChange={(e) => setName(e.target.value)} />
        </label>
        {msg && <p className="ok">{msg}</p>}
        {error && <p className="error" role="alert">{error}</p>}
        <button>Save</button>
      </form>
      <button className="secondary" onClick={onLogout}>Log out</button>
    </main>
  );
}
