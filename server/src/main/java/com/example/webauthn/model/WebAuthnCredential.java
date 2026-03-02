package com.example.webauthn.model;

import com.webauthn4j.data.attestation.authenticator.AttestedCredentialData;
import com.webauthn4j.data.attestation.statement.AttestationStatement;

public class WebAuthnCredential {
    private final byte[] credentialId;
    private final AttestedCredentialData attestedCredentialData;
    private final AttestationStatement attestationStatement;
    private long signCount;

    public WebAuthnCredential(byte[] credentialId,
                              AttestedCredentialData attestedCredentialData,
                              AttestationStatement attestationStatement,
                              long signCount) {
        this.credentialId = credentialId;
        this.attestedCredentialData = attestedCredentialData;
        this.attestationStatement = attestationStatement;
        this.signCount = signCount;
    }

    public byte[] getCredentialId() { return credentialId; }
    public AttestedCredentialData getAttestedCredentialData() { return attestedCredentialData; }
    public AttestationStatement getAttestationStatement() { return attestationStatement; }
    public long getSignCount() { return signCount; }
    public void setSignCount(long signCount) { this.signCount = signCount; }
}
