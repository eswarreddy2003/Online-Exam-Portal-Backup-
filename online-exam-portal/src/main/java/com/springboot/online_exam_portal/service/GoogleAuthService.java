package com.springboot.online_exam_portal.service;

import com.google.api.client.googleapis.auth.oauth2.GoogleIdToken;
import com.google.api.client.googleapis.auth.oauth2.GoogleIdToken.Payload;
import com.google.api.client.googleapis.auth.oauth2.GoogleIdTokenVerifier;
import com.google.api.client.http.javanet.NetHttpTransport;
import com.google.api.client.json.gson.GsonFactory;
import com.springboot.online_exam_portal.entity.Role;
import com.springboot.online_exam_portal.entity.User;
import com.springboot.online_exam_portal.repository.RoleRepository;
import com.springboot.online_exam_portal.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.Collections;

/**
 * Verifies a Google ID token coming from the frontend (Google Identity
 * Services / GSI button) and either logs in or auto-registers the user
 * as a STUDENT.
 */
@Service
public class GoogleAuthService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final String clientId;

    public GoogleAuthService(UserRepository userRepository,
                             RoleRepository roleRepository,
                             PasswordEncoder passwordEncoder,
                             @Value("${google.oauth.client-id:}") String clientId) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
        this.clientId = clientId;
    }

    /**
     * Verifies the ID token, returns the matching User (creating it as a STUDENT
     * on first login). Throws on any verification failure.
     */
    public User verifyAndProvision(String idTokenString) {
        if (idTokenString == null || idTokenString.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Missing ID token");
        }
        if (clientId == null || clientId.isBlank() || clientId.startsWith("YOUR-")) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Google client ID not configured on the server");
        }

        GoogleIdTokenVerifier verifier = new GoogleIdTokenVerifier.Builder(
                new NetHttpTransport(), GsonFactory.getDefaultInstance())
                .setAudience(Collections.singletonList(clientId))
                .build();

        GoogleIdToken idToken;
        try {
            idToken = verifier.verify(idTokenString);
        } catch (Exception e) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid Google token");
        }
        if (idToken == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid Google token");
        }

        Payload payload = idToken.getPayload();
        String email = payload.getEmail();
        Boolean emailVerified = payload.getEmailVerified();
        String name = (String) payload.get("name");

        if (email == null || Boolean.FALSE.equals(emailVerified)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,
                    "Google account email is not verified");
        }

        return userRepository.findByEmail(email).orElseGet(() -> {
            // Auto-provision as STUDENT
            Role role = roleRepository.findByRoleName("STUDENT")
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
                            "STUDENT role missing in DB"));
            User newUser = new User();
            newUser.setEmail(email);
            newUser.setUsername(name != null && !name.isBlank() ? name : email.split("@")[0]);
            // Random unguessable password; the user can use Reset / continue with Google.
            newUser.setPasswordHash(passwordEncoder.encode(randomSecret()));
            newUser.setRole(role);
            newUser.setCreatedAt(LocalDateTime.now());
            return userRepository.save(newUser);
        });
    }

    private static String randomSecret() {
        byte[] b = new byte[24];
        new SecureRandom().nextBytes(b);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(b);
    }
}
