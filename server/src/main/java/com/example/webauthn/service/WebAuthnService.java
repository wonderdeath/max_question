package com.example.webauthn.service;

import com.example.webauthn.model.User;
import com.example.webauthn.model.WebAuthnCredential;
import com.example.webauthn.repository.ChallengeRepository;
import com.example.webauthn.repository.UserRepository;
import com.example.webauthn.security.JwtUtil;
import com.webauthn4j.WebAuthnManager;
import com.webauthn4j.authenticator.AuthenticatorImpl;
import com.webauthn4j.converter.AttestedCredentialDataConverter;
import com.webauthn4j.converter.util.ObjectConverter;
import com.webauthn4j.data.*;
import com.webauthn4j.data.attestation.authenticator.AttestedCredentialData;
import com.webauthn4j.data.attestation.statement.AttestationStatement;
import com.webauthn4j.data.client.Origin;
import com.webauthn4j.data.client.challenge.Challenge;
import com.webauthn4j.data.client.challenge.DefaultChallenge;
import com.webauthn4j.server.ServerProperty;
import com.webauthn4j.validator.exception.ValidationException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class WebAuthnService {

    private final UserRepository userRepository;
    private final ChallengeRepository challengeRepository;
    private final WebAuthnManager webAuthnManager;
    private final JwtUtil jwtUtil;
    private final SecureRandom secureRandom = new SecureRandom();

    // Store username associated with session for registration
    private final Map<String, String> sessionUsernames = new java.util.concurrent.ConcurrentHashMap<>();

    @Value("${webauthn.rp-id}")
    private String rpId;

    @Value("${webauthn.rp-name}")
    private String rpName;

    @Value("${webauthn.origin}")
    private String origin;

    public WebAuthnService(UserRepository userRepository,
                           ChallengeRepository challengeRepository,
                           WebAuthnManager webAuthnManager,
                           JwtUtil jwtUtil) {
        this.userRepository = userRepository;
        this.challengeRepository = challengeRepository;
        this.webAuthnManager = webAuthnManager;
        this.jwtUtil = jwtUtil;
    }

    /**
     * Start registration: generate challenge and PublicKeyCredentialCreationOptions
     */
    public Map<String, Object> startRegistration(String username) {
        // Check if this is a new user or existing user adding a device
        User user = userRepository.findByUsername(username).orElse(null);
        byte[] userHandle;
        List<Map<String, Object>> excludeCredentials = new ArrayList<>();

        if (user != null) {
            userHandle = user.getUserHandle();
            // Exclude already registered credentials
            for (WebAuthnCredential cred : user.getCredentials()) {
                Map<String, Object> exclude = new LinkedHashMap<>();
                exclude.put("type", "public-key");
                exclude.put("id", Base64.getUrlEncoder().withoutPadding().encodeToString(cred.getCredentialId()));
                exclude.put("transports", Arrays.asList("internal", "usb", "ble", "nfc"));
                excludeCredentials.add(exclude);
            }
        } else {
            userHandle = new byte[32];
            secureRandom.nextBytes(userHandle);
        }

        // Generate challenge
        byte[] challengeBytes = new byte[32];
        secureRandom.nextBytes(challengeBytes);
        Challenge challenge = new DefaultChallenge(challengeBytes);

        String sessionId = UUID.randomUUID().toString();
        challengeRepository.save(sessionId, challenge);
        sessionUsernames.put(sessionId, username);

        // Build the options as a Map to send as JSON to the client
        Map<String, Object> publicKey = new LinkedHashMap<>();

        // RP
        Map<String, Object> rp = new LinkedHashMap<>();
        rp.put("id", rpId);
        rp.put("name", rpName);
        publicKey.put("rp", rp);

        // User
        Map<String, Object> userInfo = new LinkedHashMap<>();
        userInfo.put("id", Base64.getUrlEncoder().withoutPadding().encodeToString(userHandle));
        userInfo.put("name", username);
        userInfo.put("displayName", username);
        publicKey.put("user", userInfo);

        // Challenge
        publicKey.put("challenge", Base64.getUrlEncoder().withoutPadding().encodeToString(challengeBytes));

        // PubKey credential params
        List<Map<String, Object>> pubKeyCredParams = new ArrayList<>();
        Map<String, Object> es256 = new LinkedHashMap<>();
        es256.put("type", "public-key");
        es256.put("alg", -7); // ES256
        pubKeyCredParams.add(es256);
        Map<String, Object> rs256 = new LinkedHashMap<>();
        rs256.put("type", "public-key");
        rs256.put("alg", -257); // RS256
        pubKeyCredParams.add(rs256);
        publicKey.put("pubKeyCredParams", pubKeyCredParams);

        publicKey.put("timeout", 60000);
        publicKey.put("attestation", "none");

        // Authenticator selection
        Map<String, Object> authSelection = new LinkedHashMap<>();
        authSelection.put("authenticatorAttachment", "platform");
        authSelection.put("residentKey", "required");
        authSelection.put("requireResidentKey", true);
        authSelection.put("userVerification", "required");
        publicKey.put("authenticatorSelection", authSelection);

        if (!excludeCredentials.isEmpty()) {
            publicKey.put("excludeCredentials", excludeCredentials);
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("sessionId", sessionId);
        result.put("publicKey", publicKey);
        return result;
    }

    /**
     * Finish registration: validate attestation and store credential
     */
    public Map<String, Object> finishRegistration(String sessionId, String credentialJson) {
        Challenge challenge = challengeRepository.findAndRemove(sessionId)
                .orElseThrow(() -> new RuntimeException("Session not found or expired"));

        String username = sessionUsernames.remove(sessionId);
        if (username == null) {
            throw new RuntimeException("Session not found");
        }

        // Parse the credential JSON from client
        Map<String, Object> credData = parseJson(credentialJson);
        Map<String, Object> response = (Map<String, Object>) credData.get("response");

        byte[] clientDataJSON = Base64.getUrlDecoder().decode((String) response.get("clientDataJSON"));
        byte[] attestationObject = Base64.getUrlDecoder().decode((String) response.get("attestationObject"));

        // Server properties
        Origin originObj = new Origin(origin);
        ServerProperty serverProperty = new ServerProperty(originObj, rpId, challenge, null);

        // Validate using webauthn4j
        RegistrationRequest registrationRequest = new RegistrationRequest(attestationObject, clientDataJSON);
        RegistrationParameters registrationParameters = new RegistrationParameters(
                serverProperty,
                null, // pubKeyCredParams - null means accept any
                false, // userVerificationRequired - we verify separately
                false  // userPresenceRequired
        );

        RegistrationData registrationData;
        try {
            registrationData = webAuthnManager.parse(registrationRequest);
            webAuthnManager.validate(registrationData, registrationParameters);
        } catch (ValidationException e) {
            throw new RuntimeException("Registration validation failed: " + e.getMessage(), e);
        }

        // Extract credential data
        AttestedCredentialData attestedCredentialData =
                registrationData.getAttestationObject().getAuthenticatorData().getAttestedCredentialData();
        byte[] credentialId = attestedCredentialData.getCredentialId();
        AttestationStatement attestationStatement = registrationData.getAttestationObject().getAttestationStatement();
        long signCount = registrationData.getAttestationObject().getAuthenticatorData().getSignCount();

        WebAuthnCredential credential = new WebAuthnCredential(
                credentialId, attestedCredentialData, attestationStatement, signCount);

        // Find or create user
        User user = userRepository.findByUsername(username).orElse(null);
        if (user == null) {
            user = new User(username);
            userRepository.save(user);
        }
        user.addCredential(credential);
        userRepository.indexCredential(credentialId, user);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("status", "ok");
        result.put("username", username);
        result.put("credentialId", Base64.getUrlEncoder().withoutPadding().encodeToString(credentialId));
        result.put("credentialCount", user.getCredentials().size());
        return result;
    }

    /**
     * Start authentication: generate challenge and PublicKeyCredentialRequestOptions
     */
    public Map<String, Object> startAuthentication(String username) {
        byte[] challengeBytes = new byte[32];
        secureRandom.nextBytes(challengeBytes);
        Challenge challenge = new DefaultChallenge(challengeBytes);

        String sessionId = UUID.randomUUID().toString();
        challengeRepository.save(sessionId, challenge);
        if (username != null && !username.isEmpty()) {
            sessionUsernames.put(sessionId, username);
        }

        Map<String, Object> publicKey = new LinkedHashMap<>();
        publicKey.put("challenge", Base64.getUrlEncoder().withoutPadding().encodeToString(challengeBytes));
        publicKey.put("rpId", rpId);
        publicKey.put("timeout", 60000);
        publicKey.put("userVerification", "required");

        // If username provided, add allowCredentials for that user
        if (username != null && !username.isEmpty()) {
            Optional<User> userOpt = userRepository.findByUsername(username);
            if (userOpt.isPresent()) {
                List<Map<String, Object>> allowCredentials = new ArrayList<>();
                for (WebAuthnCredential cred : userOpt.get().getCredentials()) {
                    Map<String, Object> ac = new LinkedHashMap<>();
                    ac.put("type", "public-key");
                    ac.put("id", Base64.getUrlEncoder().withoutPadding().encodeToString(cred.getCredentialId()));
                    ac.put("transports", Arrays.asList("internal", "usb", "ble", "nfc"));
                    allowCredentials.add(ac);
                }
                publicKey.put("allowCredentials", allowCredentials);
            }
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("sessionId", sessionId);
        result.put("publicKey", publicKey);
        return result;
    }

    /**
     * Finish authentication: validate assertion and issue JWT
     */
    public Map<String, Object> finishAuthentication(String sessionId, String credentialJson) {
        Challenge challenge = challengeRepository.findAndRemove(sessionId)
                .orElseThrow(() -> new RuntimeException("Session not found or expired"));

        Map<String, Object> credData = parseJson(credentialJson);
        Map<String, Object> response = (Map<String, Object>) credData.get("response");

        byte[] credentialId = Base64.getUrlDecoder().decode((String) credData.get("rawId"));
        byte[] clientDataJSON = Base64.getUrlDecoder().decode((String) response.get("clientDataJSON"));
        byte[] authenticatorData = Base64.getUrlDecoder().decode((String) response.get("authenticatorData"));
        byte[] signature = Base64.getUrlDecoder().decode((String) response.get("signature"));
        byte[] userHandle = response.get("userHandle") != null
                ? Base64.getUrlDecoder().decode((String) response.get("userHandle"))
                : null;

        // Find the user by credential ID or user handle
        User user = userRepository.findByCredentialId(credentialId)
                .orElseGet(() -> {
                    if (userHandle != null) {
                        return userRepository.findByUserHandle(userHandle).orElse(null);
                    }
                    return null;
                });

        if (user == null) {
            throw new RuntimeException("User not found for credential");
        }

        // Find the matching credential
        WebAuthnCredential matchedCredential = user.getCredentials().stream()
                .filter(c -> Arrays.equals(c.getCredentialId(), credentialId))
                .findFirst()
                .orElseThrow(() -> new RuntimeException("Credential not found"));

        // Build authenticator for validation
        AuthenticatorImpl authenticator = new AuthenticatorImpl(
                matchedCredential.getAttestedCredentialData(),
                matchedCredential.getAttestationStatement(),
                matchedCredential.getSignCount()
        );

        Origin originObj = new Origin(origin);
        ServerProperty serverProperty = new ServerProperty(originObj, rpId, challenge, null);

        AuthenticationRequest authenticationRequest = new AuthenticationRequest(
                credentialId, userHandle, authenticatorData, clientDataJSON, null, signature);

        AuthenticationParameters authenticationParameters = new AuthenticationParameters(
                serverProperty, authenticator, null, false, false);

        AuthenticationData authenticationData;
        try {
            authenticationData = webAuthnManager.parse(authenticationRequest);
            webAuthnManager.validate(authenticationData, authenticationParameters);
        } catch (ValidationException e) {
            throw new RuntimeException("Authentication validation failed: " + e.getMessage(), e);
        }

        // Update sign count
        matchedCredential.setSignCount(authenticationData.getAuthenticatorData().getSignCount());

        // Issue JWT
        String token = jwtUtil.generateToken(user.getUsername(), user.getId());

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("status", "ok");
        result.put("token", token);
        result.put("username", user.getUsername());
        return result;
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> parseJson(String json) {
        try {
            ObjectConverter objectConverter = new ObjectConverter();
            return objectConverter.getJsonConverter().readValue(json, Map.class);
        } catch (Exception e) {
            throw new RuntimeException("Failed to parse JSON: " + e.getMessage(), e);
        }
    }
}
