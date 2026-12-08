import { useState } from 'react';
import { Link, Navigate, useNavigate } from 'react-router-dom';
import { useAuth } from '../auth/AuthContext.jsx';

// Mirrors the backend rules for quick feedback. The backend still re-validates everything.
function validate({ name, email, password }) {
  const errors = {};
  if (name.trim().length < 2) errors.name = 'Name must be at least 2 characters';
  if (!/^\S+@\S+\.\S+$/.test(email)) errors.email = 'Enter a valid email';
  if (password.length < 8) errors.password = 'Password must be at least 8 characters';
  else if (!/[a-z]/.test(password) || !/[A-Z]/.test(password) || !/\d/.test(password))
    errors.password = 'Use an uppercase letter, a lowercase letter and a digit';
  return errors;
}

export default function Register() {
  const { register, isAuthenticated } = useAuth();
  const navigate = useNavigate();
  const [form, setForm] = useState({ name: '', email: '', password: '' });
  const [fieldErrors, setFieldErrors] = useState({});
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);

  if (isAuthenticated) return <Navigate to="/dashboard" replace />;

  const onChange = (e) => setForm({ ...form, [e.target.name]: e.target.value });

  const onSubmit = async (e) => {
    e.preventDefault();
    setError('');
    const local = validate(form);
    setFieldErrors(local);
    if (Object.keys(local).length) return;

    setBusy(true);
    try {
      await register(form.name.trim(), form.email.trim(), form.password);
      navigate('/dashboard', { replace: true });
    } catch (err) {
      setFieldErrors(err.fieldErrors || {});
      setError(err.message);
    } finally {
      setBusy(false);
    }
  };

  return (
    <main className="card">
      <h1>Create account</h1>
      <form onSubmit={onSubmit} noValidate>
        <label>Name
          <input name="name" autoComplete="name" value={form.name} onChange={onChange} />
          {fieldErrors.name && <span className="error">{fieldErrors.name}</span>}
        </label>
        <label>Email
          <input name="email" type="email" autoComplete="email" value={form.email} onChange={onChange} />
          {fieldErrors.email && <span className="error">{fieldErrors.email}</span>}
        </label>
        <label>Password
          <input name="password" type="password" autoComplete="new-password" value={form.password}
                 onChange={onChange} />
          {fieldErrors.password && <span className="error">{fieldErrors.password}</span>}
        </label>
        {error && <p className="error" role="alert">{error}</p>}
        <button disabled={busy}>{busy ? 'Creating…' : 'Register'}</button>
      </form>
      <p>Already registered? <Link to="/login">Sign in</Link></p>
    </main>
  );
}
