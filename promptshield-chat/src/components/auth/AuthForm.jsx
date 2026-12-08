import { useState } from "react";
import { Link, useNavigate } from "react-router-dom";
import { useAuth } from "../../context/AuthContext";
import { USE_MOCK } from "../../config";
import Brand from "../layout/Brand";
import Spinner from "../common/Spinner";
import { useTheme } from "../../context/ThemeContext";
import { MoonIcon, SunIcon } from "../common/Icons";

/** Shared login/register form. mode = "login" | "register". */
export default function AuthForm({ mode }) {
  const isRegister = mode === "register";
  const { login, register } = useAuth();
  const { theme, toggleTheme } = useTheme();
  const navigate = useNavigate();

  const [form, setForm] = useState({ name: "", email: "", password: "" });
  const [error, setError] = useState(null);
  const [busy, setBusy] = useState(false);

  const set = (field) => (e) => setForm((f) => ({ ...f, [field]: e.target.value }));

  async function onSubmit(e) {
    e.preventDefault();
    setError(null);
    if (isRegister && form.password.length < 8) {
      setError("Password must be at least 8 characters.");
      return;
    }
    setBusy(true);
    try {
      if (isRegister) await register({ name: form.name.trim(), email: form.email.trim(), password: form.password });
      else await login({ email: form.email.trim(), password: form.password });
      navigate("/", { replace: true });
    } catch (err) {
      setError(err.message || "Something went wrong. Please try again.");
      setBusy(false);
    }
  }

  return (
    <div className="auth">
      <button
        type="button"
        className="icon-btn auth__theme"
        onClick={toggleTheme}
        aria-label={theme === "dark" ? "Switch to light mode" : "Switch to dark mode"}
      >
        {theme === "dark" ? <SunIcon /> : <MoonIcon />}
      </button>

      <div className="auth__card">
        <Brand size="lg" />
        <h1 className="auth__title">{isRegister ? "Create your account" : "Welcome back"}</h1>
        <p className="auth__sub">
          {isRegister
            ? "Chat with AI while PromptShield keeps personal data private."
            : "Sign in to continue to your protected chats."}
        </p>

        <form onSubmit={onSubmit} noValidate={false} className="form">
          {isRegister && (
            <div className="field">
              <label htmlFor="name">Full name</label>
              <input id="name" autoComplete="name" required value={form.name} onChange={set("name")} />
            </div>
          )}
          <div className="field">
            <label htmlFor="email">Email</label>
            <input
              id="email"
              type="email"
              autoComplete="email"
              required
              value={form.email}
              onChange={set("email")}
            />
          </div>
          <div className="field">
            <label htmlFor="password">Password</label>
            <input
              id="password"
              type="password"
              autoComplete={isRegister ? "new-password" : "current-password"}
              required
              minLength={isRegister ? 8 : undefined}
              value={form.password}
              onChange={set("password")}
            />
          </div>

          {error && (
            <p className="form-error" role="alert">
              {error}
            </p>
          )}

          <button type="submit" className="btn btn--primary btn--block btn--lg" disabled={busy}>
            {busy && <Spinner size={16} label="Please wait" />}
            {isRegister ? "Create account" : "Sign in"}
          </button>
        </form>

        <p className="auth__switch">
          {isRegister ? (
            <>
              Already have an account? <Link to="/login">Sign in</Link>
            </>
          ) : (
            <>
              New to PromptShield? <Link to="/register">Create an account</Link>
            </>
          )}
        </p>

        {USE_MOCK && !isRegister && (
          <p className="auth__demo">
            Demo mode (no backend): <code>demo@promptshield.dev</code> / <code>Demo@1234</code>
          </p>
        )}
      </div>
    </div>
  );
}
