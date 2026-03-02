package com.example.webauthn.repository;

import com.webauthn4j.data.client.challenge.Challenge;
import org.springframework.stereotype.Repository;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@Repository
public class ChallengeRepository {
    private final Map<String, Challenge> challenges = new ConcurrentHashMap<>();

    public void save(String sessionId, Challenge challenge) {
        challenges.put(sessionId, challenge);
    }

    public Optional<Challenge> findAndRemove(String sessionId) {
        Challenge challenge = challenges.remove(sessionId);
        return Optional.ofNullable(challenge);
    }
}
