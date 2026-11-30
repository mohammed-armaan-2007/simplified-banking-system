import React, { useState } from 'react';

const DEMO_ACCOUNTS = [
  {
    label: 'Customer: Alice',
    username: 'alice',
    password: 'password123',
    note: 'Card 4111...1111 • PIN 1234'
  },
  {
    label: 'Customer: Bob',
    username: 'bob',
    password: 'password123',
    note: 'Card 4222...2222 • PIN 5678'
  },
  {
    label: 'Super Admin',
    username: 'admin',
    password: 'admin123',
    note: 'System-wide monitoring'
  }
];

export default function LoginView({ onLogin, loading, error }) {
  const [username, setUsername] = useState('');
  const [password, setPassword] = useState('');
  const [validationError, setValidationError] = useState('');

  const handleSubmit = (event) => {
    event.preventDefault();
    if (!username.trim() || !password) {
      setValidationError('Please enter both username and password.');
      return;
    }
    setValidationError('');
    onLogin(username.trim(), password);
  };

  const applyDemoAccount = (account) => {
    setUsername(account.username);
    setPassword(account.password);
    setValidationError('');
  };

  return (
    <div className="login-shell">
      <div className="login-card">
        <div className="login-brand">
          <div className="brand-mark">NB</div>
          <div>
            <h1>NovaBank POC</h1>
            <p>Simplified Banking System • Routing &amp; Processing</p>
          </div>
        </div>

        <form onSubmit={handleSubmit} className="login-form" noValidate>
          <div className="form-group">
            <label htmlFor="username">Username</label>
            <input
              id="username"
              type="text"
              placeholder="e.g. alice or admin"
              value={username}
              onChange={(e) => setUsername(e.target.value)}
              autoComplete="username"
              disabled={loading}
            />
          </div>

          <div className="form-group">
            <label htmlFor="password">Password</label>
            <input
              id="password"
              type="password"
              placeholder="Enter password"
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              autoComplete="current-password"
              disabled={loading}
            />
          </div>

          {(validationError || error) && (
            <div className="alert alert-error" role="alert">
              {validationError || error}
            </div>
          )}

          <button type="submit" className="btn btn-primary btn-full" disabled={loading}>
            {loading ? 'Signing in...' : 'Sign In to Dashboard'}
          </button>
        </form>

        <div className="demo-accounts">
          <span className="demo-title">Quick Demo Credentials (Fictional)</span>
          <div className="demo-grid">
            {DEMO_ACCOUNTS.map((acct) => (
              <button
                key={acct.username}
                type="button"
                className="demo-chip"
                onClick={() => applyDemoAccount(acct)}
                disabled={loading}
              >
                <strong>{acct.label}</strong>
                <span>{acct.note}</span>
              </button>
            ))}
          </div>
        </div>
      </div>
    </div>
  );
}

