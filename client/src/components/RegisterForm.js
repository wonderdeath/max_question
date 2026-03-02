import React, { useState } from 'react';
import { useAuth } from '../context/AuthContext';
import { performRegistration } from '../services/api';
import StatusMessage from './StatusMessage';
import TechDetails from './TechDetails';

export default function RegisterForm() {
  const { mode } = useAuth();
  const [username, setUsername] = useState('');
  const [status, setStatus] = useState(null);
  const [step, setStep] = useState(0);
  const [techData, setTechData] = useState(null);
  const [loading, setLoading] = useState(false);

  const steps = [
    'Enter username',
    'Requesting options from server...',
    'Waiting for authenticator...',
    'Verifying with server...',
    'Done!',
  ];

  const handleRegister = async (e) => {
    e.preventDefault();
    if (!username.trim()) return;

    setLoading(true);
    setStatus(null);
    setTechData(null);

    try {
      setStep(1);
      // performRegistration handles the full flow
      setStep(2);
      const result = await performRegistration(username.trim());
      setStep(3);

      setTechData(result);
      setStep(4);
      setStatus({
        type: 'success',
        message: `Registration successful! Credential registered for "${result.result.username}". Total credentials: ${result.result.credentialCount}`,
      });
    } catch (err) {
      setStatus({
        type: 'error',
        message: `Registration failed: ${err.message}`,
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
      <h2>Register</h2>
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

      <form onSubmit={handleRegister}>
        <div className="form-group">
          <label htmlFor="reg-username">Username</label>
          <input
            id="reg-username"
            type="text"
            value={username}
            onChange={e => setUsername(e.target.value)}
            placeholder="Enter username"
            disabled={loading}
            autoComplete="username webauthn"
          />
        </div>
        {mode === 'advanced' && (
          <p className="hint">
            Tip: Use <code>autocomplete="username webauthn"</code> to hint
            the browser about WebAuthn credential creation.
          </p>
        )}
        <button type="submit" className="btn btn-primary" disabled={loading || !username.trim()}>
          {loading ? 'Registering...' : 'Register with WebAuthn'}
        </button>
      </form>

      <StatusMessage type={status?.type} message={status?.message} />
      <TechDetails label="Technical Details" data={techData} />
    </div>
  );
}
