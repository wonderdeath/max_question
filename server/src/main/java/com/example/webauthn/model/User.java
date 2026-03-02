package com.example.webauthn.model;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class User {
    private final String id;
    private final String username;
    private final byte[] userHandle;
    private final List<WebAuthnCredential> credentials;

    public User(String username) {
        this.id = UUID.randomUUID().toString();
        this.username = username;
        this.userHandle = UUID.randomUUID().toString().getBytes();
        this.credentials = new ArrayList<>();
    }

    public String getId() { return id; }
    public String getUsername() { return username; }
    public byte[] getUserHandle() { return userHandle; }
    public List<WebAuthnCredential> getCredentials() { return credentials; }

    public void addCredential(WebAuthnCredential credential) {
        this.credentials.add(credential);
    }
}
