import React from 'react';
import { useAuth } from '../context/AuthContext';

export default function ModeToggle() {
  const { mode, toggleMode } = useAuth();

  return (
    <div className="mode-toggle">
      <button onClick={toggleMode} className="btn btn-mode">
        Mode: {mode === 'basic' ? 'Basic' : 'Advanced'}
      </button>
    </div>
  );
}
