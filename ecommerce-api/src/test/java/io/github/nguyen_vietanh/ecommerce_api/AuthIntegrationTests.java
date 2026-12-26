package io.github.nguyen_vietanh.ecommerce_api;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import org.springframework.test.web.servlet.result.MockMvcResultMatchers;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import io.github.nguyen_vietanh.ecommerce_api.entity.RefreshToken;
import io.github.nguyen_vietanh.ecommerce_api.entity.User;
import io.github.nguyen_vietanh.ecommerce_api.repository.RefreshTokenRepository;
import io.github.nguyen_vietanh.ecommerce_api.repository.UserRepository;
import io.github.nguyen_vietanh.ecommerce_api.util.OpaqueTokenUtil;

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
public class AuthIntegrationTests {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:18-alpine");

    @Autowired
    MockMvc mockMvc;

    @Autowired
    JwtDecoder jwtDecoder;

    @Autowired
    PasswordEncoder passwordEncoder;

    @Autowired
    UserRepository userRepository;

    @Autowired
    RefreshTokenRepository refreshTokenRepository;

    @AfterEach
    void deleteAllRecords() {
        refreshTokenRepository.deleteAll();
        userRepository.deleteAll();
    }

    @Test
    void login_setsTokenCookiesAndSavesRefreshToken_whenCredentialsAreValidAndEmailIsVerified() throws Exception {
        userRepository.save(User.builder()
            .email("new@email.com")
            .passwordHash(passwordEncoder.encode("Abcdefgh12!"))
            .emailVerified(true)
            .build());

        MockHttpServletResponse mockHttpServletResponse = mockMvc.perform(MockMvcRequestBuilders.post("/api/v1/auth/login")
            .contentType(MediaType.APPLICATION_JSON_VALUE)
            .content("""
                {"email": "new@email.com", "password": "Abcdefgh12!"}
                """))
            .andExpect(MockMvcResultMatchers.status().isOk())
            .andReturn()
            .getResponse();

        Jwt accessToken = jwtDecoder.decode(mockHttpServletResponse.getCookie("access_token").getValue());
        assertThat(accessToken.getSubject()).isEqualTo("new@email.com");
        
        assertThat(refreshTokenRepository.count()).isOne();
        RefreshToken savedRefreshToken = refreshTokenRepository.findAll().getFirst();
        assertThat(OpaqueTokenUtil.hash(mockHttpServletResponse.getCookie("refresh_token").getValue()))
            .isEqualTo(savedRefreshToken.getTokenHash());
        assertThat(savedRefreshToken.getUser().getEmail()).isEqualTo("new@email.com");
    }

    @Test
    void login_returnsUnauthorized_whenEmailIsNotFound() throws Exception {
        mockMvc.perform(MockMvcRequestBuilders.post("/api/v1/auth/login")
            .contentType(MediaType.APPLICATION_JSON_VALUE)
            .content("""
                {"email": "new@email.com", "password": "Abcdefgh12!"}
                """))
            .andExpect(MockMvcResultMatchers.status().isUnauthorized());
    }

    @Test
    void login_returnsUnauthorizedAndSavesNoRefreshToken_whenPasswordIsIncorrect() throws Exception {
        userRepository.save(User.builder()
            .email("new@email.com")
            .passwordHash(passwordEncoder.encode("Abcdefgh12!"))
            .emailVerified(true)
            .build());

        mockMvc.perform(MockMvcRequestBuilders.post("/api/v1/auth/login")
            .contentType(MediaType.APPLICATION_JSON_VALUE)
            .content("""
                {"email": "new@email.com", "password": "Abcdefgh12@"}
                """))
            .andExpect(MockMvcResultMatchers.status().isUnauthorized());

        assertThat(refreshTokenRepository.count()).isZero();
    }

    @Test
    void login_returnsUnauthorizedAndSavesNoRefreshToken_whenEmailIsNotVerified() throws Exception {
        userRepository.save(User.builder()
            .email("new@email.com")
            .passwordHash(passwordEncoder.encode("Abcdefgh12!"))
            .emailVerified(false)
            .build());

        mockMvc.perform(MockMvcRequestBuilders.post("/api/v1/auth/login")
            .contentType(MediaType.APPLICATION_JSON_VALUE)
            .content("""
                {"email": "new@email.com", "password": "Abcdefgh12!"}
                """))
            .andExpect(MockMvcResultMatchers.status().isUnauthorized());

        assertThat(refreshTokenRepository.count()).isZero();
    }
}
