import React from 'react';
import { useAuth } from './context/AuthContext';
import ModeToggle from './components/ModeToggle';
import RegisterForm from './components/RegisterForm';
import LoginForm from './components/LoginForm';
import Dashboard from './components/Dashboard';
import './App.css';

function App() {
  const { token, mode } = useAuth();

  return (
    <div className="app">
      <header className="app-header">
        <h1>WebAuthn Demo</h1>
        <ModeToggle />
      </header>

      {mode === 'advanced' && (
        <div className="info-banner">
          <strong>Advanced Mode</strong> — showing step-by-step wizard, browser hints,
          and technical details (server options, credential responses, JWT payload).
        </div>
      )}

      <main className="app-main">
        {token ? (
          <Dashboard />
        ) : (
          <div className="auth-forms">
            <RegisterForm />
            <LoginForm />
          </div>
        )}
      </main>

      <footer className="app-footer">
        <p>WebAuthn Passwordless Authentication Demo</p>
        {mode === 'advanced' && (
          <p className="hint">
            Secure context: {window.isSecureContext ? 'Yes' : 'No'} |
            Origin: {window.location.origin} |
            RP ID: localhost
          </p>
        )}
      </footer>
    </div>
  );
}

export default App;
