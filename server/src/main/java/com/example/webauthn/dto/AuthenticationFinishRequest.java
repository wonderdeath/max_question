package com.example.webauthn.dto;

public class AuthenticationFinishRequest {
    private String sessionId;
    private String credential;

    public String getSessionId() { return sessionId; }
    public void setSessionId(String sessionId) { this.sessionId = sessionId; }
    public String getCredential() { return credential; }
    public void setCredential(String credential) { this.credential = credential; }
}
