import React, { useState, useEffect } from 'react';
import { useAuth } from '../context/AuthContext';
import { getProfile } from '../services/api';
import TechDetails from './TechDetails';

export default function Dashboard() {
  const { username, token, logout, mode } = useAuth();
  const [profile, setProfile] = useState(null);
  const [error, setError] = useState(null);

  useEffect(() => {
    getProfile()
      .then(setProfile)
      .catch(err => setError(err.message));
  }, []);

  // Decode JWT payload for display
  const decodeJwt = (jwt) => {
    try {
      const parts = jwt.split('.');
      const payload = JSON.parse(atob(parts[1]));
      return payload;
    } catch {
      return null;
    }
  };

  return (
    <div className="card">
      <h2>Dashboard</h2>
      <p>Authenticated as: <strong>{username || profile?.username}</strong></p>

      {error && <div className="status-message status-error">{error}</div>}

      {profile && (
        <div className="profile-info">
          <p>{profile.message}</p>
        </div>
      )}

      {mode === 'advanced' && token && (
        <div className="jwt-info">
          <h3>JWT Token</h3>
          <pre className="tech-json jwt-token">{token}</pre>
          <TechDetails label="Decoded JWT Payload" data={decodeJwt(token)} />
        </div>
      )}

      <button onClick={logout} className="btn btn-secondary">
        Logout
      </button>
    </div>
  );
}
