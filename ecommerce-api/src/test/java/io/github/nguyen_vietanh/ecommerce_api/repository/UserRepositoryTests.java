package io.github.nguyen_vietanh.ecommerce_api.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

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
import io.github.nguyen_vietanh.ecommerce_api.entity.User;

@DataJpaTest
@Testcontainers
@Import({ ClockConfig.class, JpaAuditingConfig.class })
public class UserRepositoryTests {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:18-alpine");

    @Autowired
    UserRepository userRepository;

    @Test
    void existsByEmail_returnsTrue_whenEmailExists() {
        User user = User.builder()
            .email("new@email.com")
            .passwordHash("hashed-password")
            .build();
        userRepository.save(user);

        boolean actualResult = userRepository.existsByEmail("new@email.com");

        assertThat(actualResult).isTrue();
    }

    @Test
    void existsByEmail_returnsFalse_whenEmailDoesNotExist() {
        User user = User.builder()
            .email("other@email.com")
            .passwordHash("hashed-password")
            .build();
        userRepository.save(user);
        boolean actualResult = userRepository.existsByEmail("new@email.com");
        assertThat(actualResult).isFalse();
    }

    @Test
    void existsByEmail_returnsFalse_whenEmailDiffersOnlyInCase() {
        User user = User.builder()
            .email("new@email.com")
            .passwordHash("hashed-password")
            .build();
        userRepository.save(user);

        boolean actualResult = userRepository.existsByEmail("New@email.com");

        assertThat(actualResult).isFalse();
    }

    @Test
    void saveAndFlush_throwsDataIntegrityViolationException_whenEmailAlreadyExists() {
        User user = User.builder()
            .email("new@email.com")
            .passwordHash("hashed-password")
            .build();
        userRepository.saveAndFlush(user);
        User otherUser = User.builder()
            .email("new@email.com")
            .passwordHash("hashed-password")
            .build();
        assertThrows(DataIntegrityViolationException.class, () -> userRepository.saveAndFlush(otherUser));
    }
}
