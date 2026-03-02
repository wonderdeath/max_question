import React from 'react';

export default function StatusMessage({ type, message }) {
  if (!message) return null;

  return (
    <div className={`status-message status-${type}`}>
      {message}
    </div>
  );
}
