import React, { useState } from 'react';
import { useAuth } from '../context/AuthContext';

export default function TechDetails({ label, data }) {
  const { mode } = useAuth();
  const [expanded, setExpanded] = useState(false);

  if (mode !== 'advanced' || !data) return null;

  return (
    <div className="tech-details">
      <button
        className="btn btn-small btn-outline"
        onClick={() => setExpanded(!expanded)}
      >
        {expanded ? 'Hide' : 'Show'} {label}
      </button>
      {expanded && (
        <pre className="tech-json">
          {JSON.stringify(data, null, 2)}
        </pre>
      )}
    </div>
  );
}
