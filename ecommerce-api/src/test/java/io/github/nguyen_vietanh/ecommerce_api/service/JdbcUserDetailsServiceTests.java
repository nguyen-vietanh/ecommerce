package io.github.nguyen_vietanh.ecommerce_api.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import io.github.nguyen_vietanh.ecommerce_api.entity.User;
import io.github.nguyen_vietanh.ecommerce_api.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
public class JdbcUserDetailsServiceTests {
    
    @Mock
    UserRepository userRepository;

    @InjectMocks
    JdbcUserDetailsService jdbcUserDetailsService;

    @Test
    void loadUserByUsername_returnsUserDetails_whenUsernameIsFound() {
        User foundUser = User.builder()
            .email("new@email.com")
            .passwordHash("hashed-password")
            .emailVerified(true)
            .build();
        when(userRepository.findByEmail("new@email.com"))
            .thenReturn(Optional.of(foundUser));

        UserDetails userDetails = jdbcUserDetailsService.loadUserByUsername("new@email.com");

        assertThat(userDetails.getUsername()).isEqualTo(foundUser.getEmail());
        assertThat(userDetails.getPassword()).isEqualTo(foundUser.getPasswordHash());
        assertThat(userDetails.isEnabled()).isEqualTo(foundUser.isEmailVerified());
    }

    @Test
    void loadUserByUsername_throwsUsernameNotFoundException_whenUsernameIsNotFound() {
        when(userRepository.findByEmail(any())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> jdbcUserDetailsService.loadUserByUsername(any()))
            .isInstanceOf(UsernameNotFoundException.class);
    }
}
