package com.spendsense.auth;

import com.spendsense.auth.AuthDtos.AuthResult;
import com.spendsense.auth.AuthDtos.LoginRequest;
import com.spendsense.auth.AuthDtos.RegisterRequest;
import com.spendsense.auth.AuthDtos.TokenResponse;
import com.spendsense.common.ApiException;
import com.spendsense.user.Role;
import com.spendsense.user.User;
import com.spendsense.user.UserDtos.UserProfileResponse;
import com.spendsense.user.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

@Service
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);
    private static final String INVALID_CREDENTIALS = "Invalid email or password";

    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final LoginRateLimiter loginRateLimiter;
    private final ApplicationEventPublisher eventPublisher;
    private final Duration refreshTokenTtl;

    public AuthService(
            UserRepository userRepository,
            RefreshTokenRepository refreshTokenRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            LoginRateLimiter loginRateLimiter,
            ApplicationEventPublisher eventPublisher,
            @Value("${spendsense.jwt.refresh-token-ttl:P7D}") Duration refreshTokenTtl) {
        this.userRepository = userRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.loginRateLimiter = loginRateLimiter;
        this.eventPublisher = eventPublisher;
        this.refreshTokenTtl = refreshTokenTtl;
    }

    @Transactional
    public AuthResult register(RegisterRequest request) {
        if (userRepository.existsByEmailIgnoreCase(request.email().trim())) {
            throw ApiException.conflict("An account with this email already exists");
        }
        String hash = passwordEncoder.encode(request.password());
        User saved = userRepository.save(new User(request.name().trim(), request.email(), hash, Role.USER));
        eventPublisher.publishEvent(new UserRegisteredEvent(saved.getId()));
        return issueTokenPair(saved, UUID.randomUUID());
    }

    @Transactional
    public AuthResult login(LoginRequest request, String clientIp) {
        String email = request.email().trim().toLowerCase();
        loginRateLimiter.checkAllowed(email, clientIp);

        User user = userRepository.findByEmailIgnoreCase(email).orElse(null);
        if (user == null || !user.isActive() || !passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            loginRateLimiter.recordFailure(email, clientIp);
            throw ApiException.unauthorized(INVALID_CREDENTIALS);
        }

        loginRateLimiter.clear(email, clientIp);
        return issueTokenPair(user, UUID.randomUUID());
    }

    @Transactional
    public AuthResult refresh(String rawRefreshToken) {
        if (rawRefreshToken == null || rawRefreshToken.isBlank()) {
            throw ApiException.unauthorized("Refresh token is missing");
        }
        Instant now = Instant.now();
        String hash = TokenHashUtil.sha256Hex(rawRefreshToken);
        RefreshToken existing = refreshTokenRepository.findByTokenHash(hash)
                .orElseThrow(() -> ApiException.unauthorized("Invalid refresh token"));

        if (existing.isRevoked()) {
            int revoked = refreshTokenRepository.revokeFamily(existing.getFamilyId(), now);
            log.warn("SECURITY: Refresh token reuse detected for userId={} familyId={}, revoked {} tokens",
                    existing.getUserId(), existing.getFamilyId(), revoked);
            throw ApiException.unauthorized("Refresh token was already used; session family revoked");
        }
        if (existing.isExpired(now)) {
            existing.revoke(now, null);
            throw ApiException.unauthorized("Refresh token expired");
        }

        User user = userRepository.findById(existing.getUserId())
                .filter(User::isActive)
                .orElseThrow(() -> ApiException.unauthorized("Account is inactive or missing"));

        String nextRaw = TokenHashUtil.generateOpaqueToken();
        RefreshToken replacement = refreshTokenRepository.save(new RefreshToken(
                user.getId(),
                existing.getFamilyId(),
                TokenHashUtil.sha256Hex(nextRaw),
                now.plus(refreshTokenTtl),
                now
        ));
        existing.revoke(now, replacement.getId());

        String accessToken = jwtService.issueAccessToken(user);
        return new AuthResult(
                new TokenResponse(accessToken, jwtService.accessTokenTtlSeconds(), UserProfileResponse.from(user)),
                nextRaw
        );
    }

    @Transactional
    public void logout(String rawRefreshToken) {
        if (rawRefreshToken == null || rawRefreshToken.isBlank()) {
            return;
        }
        Instant now = Instant.now();
        refreshTokenRepository.findByTokenHash(TokenHashUtil.sha256Hex(rawRefreshToken))
                .ifPresent(token -> refreshTokenRepository.revokeFamily(token.getFamilyId(), now));
    }

    @Transactional(readOnly = true)
    public UserProfileResponse getProfile(Long userId) {
        User user = userRepository.findById(userId)
                .filter(User::isActive)
                .orElseThrow(() -> ApiException.notFound("User not found"));
        return UserProfileResponse.from(user);
    }

    private AuthResult issueTokenPair(User user, UUID familyId) {
        Instant now = Instant.now();
        String rawRefresh = TokenHashUtil.generateOpaqueToken();
        refreshTokenRepository.save(new RefreshToken(
                user.getId(),
                familyId,
                TokenHashUtil.sha256Hex(rawRefresh),
                now.plus(refreshTokenTtl),
                now
        ));
        String accessToken = jwtService.issueAccessToken(user);
        return new AuthResult(
                new TokenResponse(accessToken, jwtService.accessTokenTtlSeconds(), UserProfileResponse.from(user)),
                rawRefresh
        );
    }
}
