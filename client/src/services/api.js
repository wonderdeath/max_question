const API_BASE = process.env.REACT_APP_API_URL || 'https://localhost:8443';

async function request(path, options = {}) {
  const url = `${API_BASE}${path}`;
  const headers = { 'Content-Type': 'application/json', ...options.headers };

  const token = localStorage.getItem('jwt');
  if (token) {
    headers['Authorization'] = `Bearer ${token}`;
  }

  const response = await fetch(url, { ...options, headers });
  const data = await response.json();

  if (!response.ok) {
    throw new Error(data.error || `Request failed: ${response.status}`);
  }
  return data;
}

// --- Helpers to convert between base64url and ArrayBuffer ---

function base64urlToBuffer(base64url) {
  const base64 = base64url.replace(/-/g, '+').replace(/_/g, '/');
  const pad = base64.length % 4;
  const padded = pad ? base64 + '='.repeat(4 - pad) : base64;
  const binary = atob(padded);
  const bytes = new Uint8Array(binary.length);
  for (let i = 0; i < binary.length; i++) {
    bytes[i] = binary.charCodeAt(i);
  }
  return bytes.buffer;
}

function bufferToBase64url(buffer) {
  const bytes = new Uint8Array(buffer);
  let binary = '';
  for (let i = 0; i < bytes.length; i++) {
    binary += String.fromCharCode(bytes[i]);
  }
  return btoa(binary).replace(/\+/g, '-').replace(/\//g, '_').replace(/=+$/, '');
}

// --- Registration ---

export async function startRegistration(username) {
  const data = await request('/api/auth/register/start', {
    method: 'POST',
    body: JSON.stringify({ username }),
  });
  return data;
}

export async function performRegistration(username) {
  // Step 1: Get options from server
  const { sessionId, publicKey } = await startRegistration(username);

  // Step 2: Convert options for navigator.credentials.create
  const createOptions = {
    publicKey: {
      rp: publicKey.rp,
      user: {
        id: base64urlToBuffer(publicKey.user.id),
        name: publicKey.user.name,
        displayName: publicKey.user.displayName,
      },
      challenge: base64urlToBuffer(publicKey.challenge),
      pubKeyCredParams: publicKey.pubKeyCredParams,
      timeout: publicKey.timeout,
      attestation: publicKey.attestation,
      authenticatorSelection: publicKey.authenticatorSelection,
      excludeCredentials: (publicKey.excludeCredentials || []).map(c => ({
        ...c,
        id: base64urlToBuffer(c.id),
      })),
    },
  };

  // Step 3: Call WebAuthn API
  const credential = await navigator.credentials.create(createOptions);

  // Step 4: Encode response for server
  const credentialForServer = {
    id: credential.id,
    rawId: bufferToBase64url(credential.rawId),
    type: credential.type,
    response: {
      clientDataJSON: bufferToBase64url(credential.response.clientDataJSON),
      attestationObject: bufferToBase64url(credential.response.attestationObject),
    },
  };

  // Step 5: Send to server
  const result = await request('/api/auth/register/finish', {
    method: 'POST',
    body: JSON.stringify({
      sessionId,
      credential: JSON.stringify(credentialForServer),
    }),
  });

  return {
    serverOptions: publicKey,
    credentialResponse: credentialForServer,
    result,
  };
}

// --- Authentication ---

export async function startAuthentication(username) {
  const data = await request('/api/auth/login/start', {
    method: 'POST',
    body: JSON.stringify({ username: username || '' }),
  });
  return data;
}

export async function performAuthentication(username) {
  // Step 1: Get options from server
  const { sessionId, publicKey } = await startAuthentication(username);

  // Step 2: Convert options for navigator.credentials.get
  const getOptions = {
    publicKey: {
      challenge: base64urlToBuffer(publicKey.challenge),
      rpId: publicKey.rpId,
      timeout: publicKey.timeout,
      userVerification: publicKey.userVerification,
      allowCredentials: (publicKey.allowCredentials || []).map(c => ({
        ...c,
        id: base64urlToBuffer(c.id),
      })),
    },
  };

  // Step 3: Call WebAuthn API
  const credential = await navigator.credentials.get(getOptions);

  // Step 4: Encode response for server
  const credentialForServer = {
    id: credential.id,
    rawId: bufferToBase64url(credential.rawId),
    type: credential.type,
    response: {
      clientDataJSON: bufferToBase64url(credential.response.clientDataJSON),
      authenticatorData: bufferToBase64url(credential.response.authenticatorData),
      signature: bufferToBase64url(credential.response.signature),
      userHandle: credential.response.userHandle
        ? bufferToBase64url(credential.response.userHandle)
        : null,
    },
  };

  // Step 5: Send to server
  const result = await request('/api/auth/login/finish', {
    method: 'POST',
    body: JSON.stringify({
      sessionId,
      credential: JSON.stringify(credentialForServer),
    }),
  });

  // Store JWT
  if (result.token) {
    localStorage.setItem('jwt', result.token);
  }

  return {
    serverOptions: publicKey,
    credentialResponse: credentialForServer,
    result,
  };
}

// --- Protected resources ---

export async function getProfile() {
  return request('/api/protected/profile');
}

export function logout() {
  localStorage.removeItem('jwt');
}

export function getStoredToken() {
  return localStorage.getItem('jwt');
}
