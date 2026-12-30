package com.spendsense.auth;

import com.spendsense.user.Role;
import com.spendsense.user.User;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Duration;
import java.util.Base64;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtServiceTest {

    private static final String SECRET = Base64.getEncoder()
            .encodeToString("0123456789abcdef0123456789abcdef".getBytes());

    @Test
    void roundTripsValidAccessToken() {
        JwtService service = new JwtService(SECRET, "spendsense", Duration.ofMinutes(15));
        User user = new User("Kiran", "kiran@example.com", "hash", Role.USER);
        ReflectionTestUtils.setField(user, "id", 42L);

        String token = service.issueAccessToken(user);
        Optional<AuthenticatedUser> parsed = service.parseToken(token);

        assertThat(parsed).isPresent();
        assertThat(parsed.get().id()).isEqualTo(42L);
        assertThat(parsed.get().email()).isEqualTo("kiran@example.com");
        assertThat(parsed.get().role()).isEqualTo(Role.USER);
    }

    @Test
    void rejectsWrongIssuerAndTamperedToken() {
        JwtService issuerA = new JwtService(SECRET, "spendsense", Duration.ofMinutes(15));
        JwtService issuerB = new JwtService(SECRET, "other-app", Duration.ofMinutes(15));
        User user = new User("Kiran", "kiran@example.com", "hash", Role.USER);
        ReflectionTestUtils.setField(user, "id", 1L);

        String token = issuerA.issueAccessToken(user);
        assertThat(issuerB.parseToken(token)).isEmpty();
        assertThat(issuerA.parseToken(token + "tamper")).isEmpty();
    }

    @Test
    void rejectsShortSecret() {
        String tooShort = Base64.getEncoder().encodeToString("short".getBytes());
        assertThatThrownBy(() -> new JwtService(tooShort, "spendsense", Duration.ofMinutes(15)))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
