package com.spendsense.auth;

import com.spendsense.auth.AuthDtos.AuthResult;
import com.spendsense.auth.AuthDtos.LoginRequest;
import com.spendsense.auth.AuthDtos.RegisterRequest;
import com.spendsense.common.ApiException;
import com.spendsense.user.Role;
import com.spendsense.user.User;
import com.spendsense.user.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock UserRepository userRepository;
    @Mock RefreshTokenRepository refreshTokenRepository;
    @Mock ApplicationEventPublisher eventPublisher;

    private AuthService authService;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder(4);

    @BeforeEach
    void setUp() {
        String secret = Base64.getEncoder().encodeToString("0123456789abcdef0123456789abcdef".getBytes());
        JwtService jwtService = new JwtService(secret, "spendsense", Duration.ofMinutes(15));
        authService = new AuthService(
                userRepository,
                refreshTokenRepository,
                encoder,
                jwtService,
                new LoginRateLimiter(),
                eventPublisher,
                Duration.ofDays(7)
        );
    }

    @Test
    void registerPublishesEventAndRejectsDuplicateEmail() {
        when(userRepository.existsByEmailIgnoreCase("kiran@example.com")).thenReturn(false);
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            ReflectionTestUtils.setField(u, "id", 10L);
            return u;
        });
        when(refreshTokenRepository.save(any(RefreshToken.class))).thenAnswer(inv -> inv.getArgument(0));

        AuthResult result = authService.register(new RegisterRequest("Kiran", "kiran@example.com", "strongPass123"));

        assertThat(result.response().accessToken()).isNotBlank();
        assertThat(result.rawRefreshToken()).isNotBlank();
        verify(eventPublisher).publishEvent(new UserRegisteredEvent(10L));

        when(userRepository.existsByEmailIgnoreCase("kiran@example.com")).thenReturn(true);
        assertThatThrownBy(() -> authService.register(new RegisterRequest("Kiran", "kiran@example.com", "strongPass123")))
                .isInstanceOf(ApiException.class)
                .extracting(e -> ((ApiException) e).getStatus())
                .isEqualTo(HttpStatus.CONFLICT);
    }

    @Test
    void loginLocksOutAfterFiveFailures() {
        when(userRepository.findByEmailIgnoreCase("kiran@example.com")).thenReturn(Optional.empty());
        LoginRequest req = new LoginRequest("kiran@example.com", "wrongPass");

        for (int i = 0; i < 5; i++) {
            assertThatThrownBy(() -> authService.login(req, "127.0.0.1"))
                    .isInstanceOf(ApiException.class)
                    .extracting(e -> ((ApiException) e).getStatus())
                    .isEqualTo(HttpStatus.UNAUTHORIZED);
        }

        assertThatThrownBy(() -> authService.login(req, "127.0.0.1"))
                .isInstanceOf(ApiException.class)
                .extracting(e -> ((ApiException) e).getStatus())
                .isEqualTo(HttpStatus.TOO_MANY_REQUESTS);
    }

    @Test
    void refreshReuseRevokesEntireFamily() {
        UUID familyId = UUID.randomUUID();
        RefreshToken reused = new RefreshToken(7L, familyId, "hash", Instant.now().plusSeconds(3600), Instant.now());
        reused.revoke(Instant.now(), 99L);
        when(refreshTokenRepository.findByTokenHash(any())).thenReturn(Optional.of(reused));

        assertThatThrownBy(() -> authService.refresh("old-raw-token"))
                .isInstanceOf(ApiException.class)
                .extracting(e -> ((ApiException) e).getStatus())
                .isEqualTo(HttpStatus.UNAUTHORIZED);

        verify(refreshTokenRepository).revokeFamily(eq(familyId), any(Instant.class));
    }
}
