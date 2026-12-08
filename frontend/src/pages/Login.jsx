import { useState } from 'react';
import { Link, Navigate, useNavigate } from 'react-router-dom';
import { useAuth } from '../auth/AuthContext.jsx';

export default function Login() {
  const { login, isAuthenticated } = useAuth();
  const navigate = useNavigate();
  const [form, setForm] = useState({ email: '', password: '' });
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);

  if (isAuthenticated) return <Navigate to="/dashboard" replace />;

  const onChange = (e) => setForm({ ...form, [e.target.name]: e.target.value });

  const onSubmit = async (e) => {
    e.preventDefault();
    setError('');
    setBusy(true);
    try {
      await login(form.email.trim(), form.password);
      navigate('/dashboard', { replace: true });
    } catch (err) {
      setError(err.message);
    } finally {
      setBusy(false);
    }
  };

  return (
    <main className="card">
      <h1>PromptShield</h1>
      <p className="muted">Sign in to chat with AI privately.</p>
      <form onSubmit={onSubmit} noValidate>
        <label>Email
          <input name="email" type="email" autoComplete="email" value={form.email} onChange={onChange} required />
        </label>
        <label>Password
          <input name="password" type="password" autoComplete="current-password" value={form.password}
                 onChange={onChange} required />
        </label>
        {error && <p className="error" role="alert">{error}</p>}
        <button disabled={busy || !form.email || !form.password}>{busy ? 'Signing in…' : 'Sign in'}</button>
      </form>
      <p>No account? <Link to="/register">Register</Link></p>
    </main>
  );
}
