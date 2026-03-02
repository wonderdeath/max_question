package com.example.webauthn.repository;

import com.example.webauthn.model.User;
import com.example.webauthn.model.WebAuthnCredential;
import org.springframework.stereotype.Repository;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Repository
public class UserRepository {
    private final Map<String, User> usersById = new ConcurrentHashMap<>();
    private final Map<String, User> usersByUsername = new ConcurrentHashMap<>();
    private final Map<String, User> usersByUserHandle = new ConcurrentHashMap<>();
    private final Map<String, User> usersByCredentialId = new ConcurrentHashMap<>();

    public User save(User user) {
        usersById.put(user.getId(), user);
        usersByUsername.put(user.getUsername().toLowerCase(), user);
        usersByUserHandle.put(Base64.getEncoder().encodeToString(user.getUserHandle()), user);
        return user;
    }

    public Optional<User> findByUsername(String username) {
        return Optional.ofNullable(usersByUsername.get(username.toLowerCase()));
    }

    public Optional<User> findByUserHandle(byte[] userHandle) {
        String key = Base64.getEncoder().encodeToString(userHandle);
        return Optional.ofNullable(usersByUserHandle.get(key));
    }

    public Optional<User> findByCredentialId(byte[] credentialId) {
        String key = Base64.getEncoder().encodeToString(credentialId);
        return Optional.ofNullable(usersByCredentialId.get(key));
    }

    public void indexCredential(byte[] credentialId, User user) {
        String key = Base64.getEncoder().encodeToString(credentialId);
        usersByCredentialId.put(key, user);
    }

    public boolean existsByUsername(String username) {
        return usersByUsername.containsKey(username.toLowerCase());
    }
}
