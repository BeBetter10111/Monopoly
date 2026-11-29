package com.monopoly.account;

import com.monopoly.controller.GameRuleException;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Collection;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

/**
 * Sign up, log in, log out and game statistics.
 * Passwords are hashed with BCrypt; login tokens are random and only their SHA-256 hash is stored.
 */
@Service
public class AuthService {

    public static final Duration TOKEN_LIFETIME = Duration.ofDays(30);
    private static final Pattern USERNAME = Pattern.compile("^[a-z0-9_]{3,20}$");
    private static final int MIN_PASSWORD = 6;
    private static final int MAX_PASSWORD = 72;          // BCrypt only uses the first 72 bytes
    private static final int MAX_FAILURES = 5;
    private static final Duration LOCKOUT = Duration.ofMinutes(1);

    private final UserAccountRepository users;
    private final AuthTokenRepository tokens;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
    private final SecureRandom random = new SecureRandom();
    private final Map<String, Failures> failures = new ConcurrentHashMap<>();
    /** Compared against when the user does not exist, so both cases take the same time. */
    private final String dummyHash;

    private record Failures(int count, Instant lockedUntil) {
    }

    public record Session(String token, UserAccount user) {
    }

    public AuthService(UserAccountRepository users, AuthTokenRepository tokens) {
        this.users = users;
        this.tokens = tokens;
        this.dummyHash = encoder.encode("not-a-real-password");
    }

    @Transactional
    public Session signUp(String rawUsername, String password, String rawDisplayName) {
        String username = normalize(rawUsername);
        if (!USERNAME.matcher(username).matches()) {
            throw new GameRuleException("Username: 3-20 letters, numbers or _.");
        }
        if (password == null || password.length() < MIN_PASSWORD) {
            throw new GameRuleException("Password: at least " + MIN_PASSWORD + " characters.");
        }
        if (password.getBytes(StandardCharsets.UTF_8).length > MAX_PASSWORD) {
            throw new GameRuleException("Password is too long.");
        }
        String displayName = rawDisplayName == null || rawDisplayName.isBlank() ? rawUsername.trim() : rawDisplayName.trim();
        if (displayName.length() > 16) displayName = displayName.substring(0, 16);
        if (users.existsByUsername(username)) {
            throw new GameRuleException("That username is taken.");
        }
        UserAccount account = users.save(new UserAccount(username, displayName, encoder.encode(password)));
        return new Session(issueToken(account), account);
    }

    @Transactional
    public Session logIn(String rawUsername, String password) {
        String username = normalize(rawUsername);
        Failures f = failures.get(username);
        if (f != null && f.lockedUntil() != null && Instant.now().isBefore(f.lockedUntil())) {
            throw new GameRuleException("Too many wrong attempts. Wait a minute and try again.");
        }
        Optional<UserAccount> account = users.findByUsername(username);
        String hash = account.map(UserAccount::getPasswordHash).orElse(dummyHash);
        boolean ok = password != null && encoder.matches(password, hash) && account.isPresent();
        if (!ok) {
            registerFailure(username);
            throw new UnauthorizedException("Wrong username or password.");
        }
        failures.remove(username);
        return new Session(issueToken(account.get()), account.get());
    }

    @Transactional
    public void logOut(String token) {
        if (token != null && !token.isBlank()) tokens.deleteById(hash(token));
    }

    /** The account behind a token, if the token is valid. */
    @Transactional(readOnly = true)
    public Optional<UserAccount> findUser(String token) {
        if (token == null || token.isBlank()) return Optional.empty();
        return tokens.findById(hash(token))
                .filter(t -> t.getExpiresAt().isAfter(Instant.now()))
                .flatMap(t -> users.findById(t.getUserId()));
    }

    public UserAccount requireUser(String token) {
        return findUser(token).orElseThrow(() -> new UnauthorizedException("Please log in again."));
    }

    /** Called once when a game ends, for every seat that belonged to an account. */
    @Transactional
    public void recordGame(Collection<Long> userIds, Long winnerId) {
        for (Long id : userIds) {
            users.findById(id).ifPresent(u -> u.recordGame(id.equals(winnerId)));
        }
    }

    @Scheduled(fixedDelay = 6 * 60 * 60 * 1000L, initialDelay = 60 * 1000L)
    public void removeExpiredTokens() {
        tokens.deleteExpired(Instant.now());
    }

    // ── helpers ──

    /** Accepts "Bearer xyz" or just "xyz". */
    public static String tokenFromHeader(String header) {
        if (header == null) return null;
        String h = header.trim();
        return h.regionMatches(true, 0, "Bearer ", 0, 7) ? h.substring(7).trim() : h;
    }

    private String issueToken(UserAccount account) {
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        tokens.save(new AuthToken(hash(token), account.getId(), Instant.now().plus(TOKEN_LIFETIME)));
        return token;
    }

    private void registerFailure(String username) {
        failures.compute(username, (k, old) -> {
            int count = old == null ? 1 : old.count() + 1;
            return count >= MAX_FAILURES ? new Failures(0, Instant.now().plus(LOCKOUT)) : new Failures(count, null);
        });
    }

    private static String normalize(String username) {
        return username == null ? "" : username.trim().toLowerCase(Locale.ROOT);
    }

    private static String hash(String token) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
