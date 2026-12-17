import { useEffect, useState } from 'react'
import { checkHealth, getApiBaseUrl } from '../services/api.js'
import { Icon } from './Icons.jsx'

export function AuthScreen({ mode, setMode, onLogin, onRegister, busy, error }) {
  const [name, setName] = useState('')
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [showPassword, setShowPassword] = useState(false)
  const [health, setHealth] = useState('checking')

  useEffect(() => {
    let active = true
    checkHealth()
      .then(() => {
        if (active) setHealth('up')
      })
      .catch(() => {
        if (active) setHealth('down')
      })
    return () => {
      active = false
    }
  }, [])

  function handleSubmit(event) {
    event.preventDefault()
    if (mode === 'register') {
      onRegister({ name: name.trim(), email: email.trim(), password })
    } else {
      onLogin({ email: email.trim(), password })
    }
  }

  return (
    <main className="auth-shell">
      <section className="auth-brand-panel">
        <div className="auth-brand-top">
          <div className="brand-lockup brand-lockup-light">
            <div className="brand-mark">
              <Icon name="ticket" size={22} />
            </div>
            <span>
              Issue<span className="brand-soft">Desk</span>
            </span>
          </div>

          <div className={`health-pill health-${health}`} title={`API: ${getApiBaseUrl()}`}>
            <span className="health-dot" />
            {health === 'up'
              ? 'API connected'
              : health === 'down'
                ? 'Backend offline'
                : 'Checking API…'}
          </div>
        </div>

        <div className="auth-brand-copy">
          <span className="eyebrow light-eyebrow">INTERNAL ISSUE TRACKING SYSTEM · FSD-03</span>
          <h1>
            Track every issue
            <br />
            <em>from open to resolved.</em>
          </h1>
          <p>
            A structured workspace where employees report operational blockers and administrators
            guide each request through a verified resolution lifecycle.
          </p>

          <div className="auth-workflow-card">
            <div className="workflow-label">ENFORCED LIFECYCLE</div>
            <div className="workflow-pills">
              <span className="wf-pill wf-open">1. Open</span>
              <Icon name="arrow" size={14} />
              <span className="wf-pill wf-progress">2. In Progress</span>
              <Icon name="arrow" size={14} />
              <span className="wf-pill wf-resolved">3. Resolved</span>
            </div>
          </div>

          <div className="auth-features">
            <div className="auth-feature">
              <span className="feature-icon">
                <Icon name="user" size={18} />
              </span>
              <div>
                <strong>Employee portal</strong>
                <small>Raise new issues and monitor personal ticket progress.</small>
              </div>
            </div>
            <div className="auth-feature">
              <span className="feature-icon">
                <Icon name="shield" size={18} />
              </span>
              <div>
                <strong>Administrator control</strong>
                <small>Inspect all reported issues and advance status step-by-step.</small>
              </div>
            </div>
          </div>
        </div>

        <div className="auth-panel-footer">
          <span>JWT PROTECTED API</span>
          <span>•</span>
          <span>MONGODB PERSISTENCE</span>
          <span>•</span>
          <span>ROLE-BASED ACCESS</span>
        </div>
      </section>

      <section className="auth-form-panel">
        <div className="auth-mobile-brand brand-lockup">
          <div className="brand-mark">
            <Icon name="ticket" size={20} />
          </div>
          <span>
            Issue<span className="brand-soft">Desk</span>
          </span>
        </div>

        <div className="auth-form-wrap">
          <div className="auth-tabs" role="tablist" aria-label="Authentication mode">
            <button
              type="button"
              role="tab"
              aria-selected={mode === 'login'}
              className={`auth-tab ${mode === 'login' ? 'auth-tab-active' : ''}`}
              onClick={() => setMode('login')}
            >
              Sign in
            </button>
            <button
              type="button"
              role="tab"
              aria-selected={mode === 'register'}
              className={`auth-tab ${mode === 'register' ? 'auth-tab-active' : ''}`}
              onClick={() => setMode('register')}
            >
              Create account
            </button>
          </div>

          <h2>{mode === 'login' ? 'Welcome back' : 'Create an employee account'}</h2>
          <p className="auth-intro">
            {mode === 'login'
              ? 'Sign in with your employee or administrator credentials.'
              : 'Public registration creates an employee account so you can raise and track issues.'}
          </p>

          {error && (
            <div className="alert alert-error" role="alert">
              <Icon name="alert" size={17} />
              <span>{error}</span>
            </div>
          )}

          <form className="auth-form" onSubmit={handleSubmit}>
            {mode === 'register' && (
              <label>
                Full name
                <input
                  value={name}
                  onChange={(e) => setName(e.target.value)}
                  placeholder="Alex Morgan"
                  autoComplete="name"
                  required
                  minLength={2}
                />
              </label>
            )}

            <label>
              Work email
              <input
                value={email}
                onChange={(e) => setEmail(e.target.value)}
                type="email"
                placeholder="you@company.com"
                autoComplete="email"
                required
              />
            </label>

            <label>
              Password
              <div className="password-field">
                <input
                  value={password}
                  onChange={(e) => setPassword(e.target.value)}
                  type={showPassword ? 'text' : 'password'}
                  placeholder={mode === 'register' ? 'Minimum 8 characters' : 'Enter your password'}
                  autoComplete={mode === 'login' ? 'current-password' : 'new-password'}
                  required
                  minLength={mode === 'register' ? 8 : 1}
                />
                <button
                  type="button"
                  className="show-password"
                  onClick={() => setShowPassword((prev) => !prev)}
                  aria-label={showPassword ? 'Hide password' : 'Show password'}
                >
                  <Icon name={showPassword ? 'eyeOff' : 'eye'} size={16} />
                </button>
              </div>
              {mode === 'register' && (
                <small className="field-hint">Must be at least 8 characters long.</small>
              )}
            </label>

            <button className="button button-primary button-full auth-submit" type="submit" disabled={busy}>
              {busy && <span className="spinner" />}
              <span>
                {busy
                  ? 'Please wait…'
                  : mode === 'login'
                    ? 'Sign in to workspace'
                    : 'Create employee account'}
              </span>
              {!busy && <Icon name="arrow" size={16} />}
            </button>
          </form>

          <div className="auth-security">
            <Icon name="shield" size={15} />
            <span>Authenticated via JWT bearer tokens · Connected to {getApiBaseUrl()}</span>
          </div>
        </div>
      </section>
    </main>
  )
}
