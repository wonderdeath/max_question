import React, { useState } from 'react';
import { useAuth } from '../context/AuthContext';
import { performAuthentication } from '../services/api';
import StatusMessage from './StatusMessage';
import TechDetails from './TechDetails';

export default function LoginForm() {
  const { mode, login } = useAuth();
  const [username, setUsername] = useState('');
  const [status, setStatus] = useState(null);
  const [step, setStep] = useState(0);
  const [techData, setTechData] = useState(null);
  const [loading, setLoading] = useState(false);

  const steps = [
    'Enter username (optional)',
    'Requesting challenge from server...',
    'Waiting for authenticator...',
    'Verifying assertion with server...',
    'Authenticated!',
  ];

  const handleLogin = async (e) => {
    e.preventDefault();
    setLoading(true);
    setStatus(null);
    setTechData(null);

    try {
      setStep(1);
      setStep(2);
      const result = await performAuthentication(username.trim());
      setStep(3);

      setTechData(result);
      setStep(4);

      login(result.result.token, result.result.username);
      setStatus({
        type: 'success',
        message: `Welcome back, ${result.result.username}! JWT issued.`,
      });
    } catch (err) {
      setStatus({
        type: 'error',
        message: `Authentication failed: ${err.message}`,
      });
      if (mode === 'advanced') {
        setTechData({ error: err.message, stack: err.stack });
      }
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="card">
      <h2>Login</h2>
      {mode === 'advanced' && step > 0 && (
        <div className="wizard-steps">
          {steps.map((s, i) => (
            <div key={i} className={`wizard-step ${i < step ? 'completed' : ''} ${i === step ? 'active' : ''}`}>
              <span className="step-number">{i + 1}</span>
              <span className="step-label">{s}</span>
            </div>
          ))}
        </div>
      )}

      <form onSubmit={handleLogin}>
        <div className="form-group">
          <label htmlFor="login-username">Username (optional for discoverable credentials)</label>
          <input
            id="login-username"
            type="text"
            value={username}
            onChange={e => setUsername(e.target.value)}
            placeholder="Leave blank for usernameless login"
            disabled={loading}
            autoComplete="username webauthn"
          />
        </div>
        {mode === 'advanced' && (
          <p className="hint">
            Tip: With discoverable (resident) credentials, you can leave
            the username empty. The authenticator will select the credential.
          </p>
        )}
        <button type="submit" className="btn btn-primary" disabled={loading}>
          {loading ? 'Authenticating...' : 'Login with WebAuthn'}
        </button>
      </form>

      <StatusMessage type={status?.type} message={status?.message} />
      <TechDetails label="Technical Details" data={techData} />
    </div>
  );
}
