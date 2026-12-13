package com.mwus.security;

import com.mwus.entity.AuthSession;
import com.mwus.repository.AuthSessionRepository;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.HexFormat;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Creates and revokes login sessions.
 *
 * How it works: on login we generate a long random token and send it to the client. In the database we store
 * only its SHA-256 hash, so a leaked database does not leak usable tokens. Logging out deletes the row, so a
 * token stops working immediately (something stateless JWTs cannot easily do).
 */
@Service
public class TokenService {

    private static final SecureRandom RANDOM = new SecureRandom();

    private final AuthSessionRepository sessions;
    private final long sessionHours;

    public TokenService(AuthSessionRepository sessions, @Value("${mwus.session.hours:12}") long sessionHours) {
        this.sessions = sessions;
        this.sessionHours = sessionHours;
    }

    /** Returns the raw token (shown to the client once) together with its expiry. */
    @Transactional
    public IssuedToken issue(Long userId) {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);

        AuthSession s = new AuthSession();
        s.setTokenHash(hash(token));
        s.setUserId(userId);
        s.setCreatedAt(LocalDateTime.now());
        s.setExpiresAt(LocalDateTime.now().plusHours(sessionHours));
        sessions.save(s);
        return new IssuedToken(token, s.getExpiresAt());
    }

    @Transactional
    public void revoke(String token) {
        sessions.findByTokenHash(hash(token)).ifPresent(sessions::delete);
    }

    @Transactional
    public void revokeAllForUser(Long userId) {
        sessions.deleteAll(sessions.findByUserId(userId));
    }

    public static String hash(String token) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(md.digest(token.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    public record IssuedToken(String token, LocalDateTime expiresAt) { }
}
