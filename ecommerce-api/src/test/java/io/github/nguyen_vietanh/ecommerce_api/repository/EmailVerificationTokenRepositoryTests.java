package io.github.nguyen_vietanh.ecommerce_api.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.Instant;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import io.github.nguyen_vietanh.ecommerce_api.config.ClockConfig;
import io.github.nguyen_vietanh.ecommerce_api.config.JpaAuditingConfig;
import io.github.nguyen_vietanh.ecommerce_api.entity.EmailVerificationToken;
import io.github.nguyen_vietanh.ecommerce_api.entity.User;
import io.github.nguyen_vietanh.ecommerce_api.util.EmailVerificationTokenUtil;

@DataJpaTest
@Testcontainers
@Import({ ClockConfig.class, JpaAuditingConfig.class })
public class EmailVerificationTokenRepositoryTests {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:18-alpine");

    @Autowired
    UserRepository userRepository;

    @Autowired
    EmailVerificationTokenRepository emailVerificationTokenRepository;

    @Test
    void findByTokenHash_returnsToken_whenTokenHashExists() {
        User savedUser = userRepository.save(User.builder()
            .email("new@email.com")
            .passwordHash("hashed-password")
            .build());
        emailVerificationTokenRepository.save(EmailVerificationToken.builder()
            .tokenHash(EmailVerificationTokenUtil.hash("raw-email-verification-token-1"))
            .expiresAt(Instant.parse("2026-01-01T00:15:00Z"))
            .user(savedUser)
            .build());
        String tokenHash = EmailVerificationTokenUtil.hash("raw-email-verification-token-2");
        emailVerificationTokenRepository.save(EmailVerificationToken.builder()
            .tokenHash(tokenHash)
            .expiresAt(Instant.parse("2026-01-01T00:15:00Z"))
            .user(savedUser)
            .build());

        Optional<EmailVerificationToken> nullableEvToken = emailVerificationTokenRepository.findByTokenHash(tokenHash);

        assertThat(nullableEvToken.isPresent()).isTrue();
        assertThat(nullableEvToken.get().getTokenHash()).isEqualTo(tokenHash);
    }

    @Test
    void findByTokenHash_returnsEmpty_whenTokenHashDoesNotExist() {
        User savedUser = userRepository.save(User.builder()
            .email("new@email.com")
            .passwordHash("hashed-password")
            .build());
        emailVerificationTokenRepository.save(EmailVerificationToken.builder()
            .tokenHash(EmailVerificationTokenUtil.hash("raw-email-verification-token-1"))
            .expiresAt(Instant.parse("2026-01-01T00:15:00Z"))
            .user(savedUser)
            .build());

        Optional<EmailVerificationToken> nullableEvToken = emailVerificationTokenRepository
            .findByTokenHash(EmailVerificationTokenUtil.hash("raw-email-verification-token-2"));

        assertThat(nullableEvToken.isEmpty()).isTrue();
    }

    @Test
    void deleteAllByUserId_deletesAllTokensOfUser() {
        User savedUser = userRepository.save(User.builder()
            .email("new@email.com")
            .passwordHash("hashed-password")
            .build());
        emailVerificationTokenRepository.save(EmailVerificationToken.builder()
            .tokenHash(EmailVerificationTokenUtil.hash("raw-email-verification-token-1"))
            .expiresAt(Instant.parse("2026-01-01T00:15:00Z"))
            .user(savedUser)
            .build());
        emailVerificationTokenRepository.save(EmailVerificationToken.builder()
            .tokenHash(EmailVerificationTokenUtil.hash("raw-email-verification-token-2"))
            .expiresAt(Instant.parse("2026-01-01T00:15:00Z"))
            .user(savedUser)
            .build());

        emailVerificationTokenRepository.deleteAllByUserId(savedUser.getId());

        assertThat(emailVerificationTokenRepository.count()).isZero();
    }

    @Test
    void deleteAllByUserId_keepsTokensOfOtherUsers() {
        User user1 = userRepository.save(User.builder()
            .email("user1@email.com")
            .passwordHash("hashed-password")
            .build());
        emailVerificationTokenRepository.save(EmailVerificationToken.builder()
            .tokenHash(EmailVerificationTokenUtil.hash("raw-email-verification-token-of-user1"))
            .expiresAt(Instant.parse("2026-01-01T00:15:00Z"))
            .user(user1)
            .build());
        User user2 = userRepository.save(User.builder()
            .email("user2@email.com")
            .passwordHash("hashed-password")
            .build());
        emailVerificationTokenRepository.save(EmailVerificationToken.builder()
            .tokenHash(EmailVerificationTokenUtil.hash("raw-email-verification-token-of-user2"))
            .expiresAt(Instant.parse("2026-01-01T00:15:00Z"))
            .user(user2)
            .build());

        emailVerificationTokenRepository.deleteAllByUserId(user1.getId());

        assertThat(emailVerificationTokenRepository.count()).isOne();
        EmailVerificationToken emailVerificationToken = emailVerificationTokenRepository.findAll().getFirst();
        assertThat(emailVerificationToken.getUser().getId()).isEqualTo(user2.getId());
    }

    @Test
    void saveAndFlush_throwsDataIntegrityViolationException_whenTokenHashAlreadyExists() {
        User savedUser = userRepository.save(User.builder()
            .email("new@email.com")
            .passwordHash("hashed-password")
            .build());
        emailVerificationTokenRepository.save(EmailVerificationToken.builder()
            .tokenHash(EmailVerificationTokenUtil.hash("raw-email-verification-token"))
            .expiresAt(Instant.parse("2026-01-01T00:15:00Z"))
            .user(savedUser)
            .build());

        assertThrows(DataIntegrityViolationException.class,
            () -> emailVerificationTokenRepository.saveAndFlush(EmailVerificationToken.builder()
                .tokenHash(EmailVerificationTokenUtil.hash("raw-email-verification-token"))
                .expiresAt(Instant.parse("2026-01-01T00:15:00Z"))
                .user(savedUser)
                .build()));
    }
}
