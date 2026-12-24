package io.github.nguyen_vietanh.ecommerce_api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.after;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;

import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import org.springframework.test.web.servlet.result.MockMvcResultMatchers;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import io.github.nguyen_vietanh.ecommerce_api.entity.EmailVerificationToken;
import io.github.nguyen_vietanh.ecommerce_api.entity.User;
import io.github.nguyen_vietanh.ecommerce_api.repository.EmailVerificationTokenRepository;
import io.github.nguyen_vietanh.ecommerce_api.repository.UserRepository;
import io.github.nguyen_vietanh.ecommerce_api.service.EmailService;
import io.github.nguyen_vietanh.ecommerce_api.util.EmailVerificationTokenUtil;

@SpringBootTest(properties = "resend.api-key=test-resend-api-key") // start Spring Boot application with all default beans and custom beans
@AutoConfigureMockMvc // tell Spring Boot to create a MockMvc bean and put it into IoC container for DI
@Testcontainers
public class RegistrationIntegrationTests {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:18-alpine"); // static: use the same container for all test
    @Autowired
    Clock clock;

    @Autowired
    MockMvc mockMvc;

    @Autowired
    PasswordEncoder passwordEncoder;

    @Autowired
    UserRepository userRepository;

    @MockitoSpyBean // create a spy wrapping real EmailVerificationTokenRepository bean for stubbing if needed
    EmailVerificationTokenRepository emailVerificationTokenRepository;

    @MockitoBean // create an EmailService mock and put it into Ioc container for DI to replace real EmailService bean
    EmailService emailService;

    @AfterEach
    void deleteAllRecords() {
        emailVerificationTokenRepository.deleteAll();
        userRepository.deleteAll();
    }

    @Test
    void register_savesUserAndTokenAndSendsEmail_whenRequestIsValid() throws Exception {
        mockMvc.perform(MockMvcRequestBuilders.post("/api/v1/register")
            .contentType(MediaType.APPLICATION_JSON_VALUE)
            .content("""
                {"email": "new@email.com", "password": "Abcdefgh123!"}
                """))
            .andExpect(MockMvcResultMatchers.status().isCreated());

        assertThat(userRepository.count()).isEqualTo(1);
        User user = userRepository.findAll().getFirst();
        assertThat(user.getEmail()).isEqualTo("new@email.com");
        assertThat(passwordEncoder.matches("Abcdefgh123!", user.getPasswordHash())).isTrue();

        assertThat(emailVerificationTokenRepository.count()).isEqualTo(1);
        EmailVerificationToken emailVerificationToken = emailVerificationTokenRepository.findAll().getFirst();
        assertThat(emailVerificationToken.getUser().getId()).isEqualTo(user.getId());

        ArgumentCaptor<Map<String, Object>> emailTemplateVariablesCaptor = ArgumentCaptor.captor();
        verify(emailService, timeout(2000))
            .send(eq("new@email.com"), eq("email-verification-1"), emailTemplateVariablesCaptor.capture());
        String emailVerificationUrl = (String) emailTemplateVariablesCaptor.getValue().get("EMAIL_VERIFICATION_URL");
        String rawEmailVerificationToken = emailVerificationUrl.split("token=")[1];
        assertThat(EmailVerificationTokenUtil.hash(rawEmailVerificationToken))
            .isEqualTo(emailVerificationToken.getTokenHash());
    }

    @Test
    void register_savesNothingAndSendsNoEmail_whenSavingTokenFails() throws Exception {
        doThrow(new RuntimeException()).when(emailVerificationTokenRepository).save(any(EmailVerificationToken.class));

        mockMvc.perform(MockMvcRequestBuilders.post("/api/v1/register")
            .contentType(MediaType.APPLICATION_JSON_VALUE)
            .content("""
                {"email": "new@email.com", "password": "Abcdefgh123!"}
                """))
            .andExpect(MockMvcResultMatchers.status().isInternalServerError());

        assertThat(userRepository.count()).isZero();
        assertThat(emailVerificationTokenRepository.count()).isZero();
        verify(emailService, after(500).never()).send(any(), any(), any());
    }

    @Test
    void register_returnsAlreadyExistsAndChangesNothing_whenEmailAlreadyExists() throws Exception {
        userRepository.saveAndFlush(User.builder()
            .email("new@email.com")
            .passwordHash(passwordEncoder.encode("Abcdefgh123!"))
            .build());

        mockMvc.perform(MockMvcRequestBuilders.post("/api/v1/register")
            .contentType(MediaType.APPLICATION_JSON_VALUE)
            .content("""
                {"email": "new@email.com", "password": "Abcdefgh123!"}
                """))
            .andExpect(MockMvcResultMatchers.status().isBadRequest())
            .andExpect(MockMvcResultMatchers.jsonPath("$.fieldErrors.length()").value(1))
            .andExpect(MockMvcResultMatchers.jsonPath("$.fieldErrors[0].field").value("email"))
            .andExpect(MockMvcResultMatchers.jsonPath("$.fieldErrors[0].code").value("ALREADY_EXISTS"));

        assertThat(userRepository.count()).isOne();
        assertThat(emailVerificationTokenRepository.count()).isZero();
        verify(emailService, after(500).never()).send(any(), any(), any());
    }

    @Test
    void verifyEmail_verifiesUserAndDeletesTokens_whenTokenIsValid() throws Exception {
        User savedUser = userRepository.save(User.builder()
            .email("new@email.com")
            .passwordHash(passwordEncoder.encode("raw-password"))
            .build());
        String tokenRaw = "raw-email-verification-token";
        String tokenHash = EmailVerificationTokenUtil.hash(tokenRaw);
        emailVerificationTokenRepository.save(EmailVerificationToken.builder()
            .tokenHash(tokenHash)
            .expiresAt(Instant.now(clock).plus(15, ChronoUnit.MINUTES))
            .user(savedUser)
            .build());

        mockMvc.perform(MockMvcRequestBuilders.post("/api/v1/register/verify-email")
            .contentType(MediaType.APPLICATION_JSON_VALUE)
            .content("""
                {"token": "raw-email-verification-token"}
                """))
            .andExpect(MockMvcResultMatchers.status().isOk());

        User user = userRepository.findByEmail("new@email.com").orElseThrow();
        assertThat(user.isEmailVerified()).isTrue();
        assertThat(emailVerificationTokenRepository.count()).isZero();
    }

    @Test
    void verifyEmail_returnsExpiredErrorAndChangesNothing_whenTokenIsExpired() throws Exception {
        User savedUser = userRepository.save(User.builder()
            .email("new@email.com")
            .passwordHash(passwordEncoder.encode("raw-password"))
            .build());
        String tokenRaw = "raw-email-verification-token";
        String tokenHash = EmailVerificationTokenUtil.hash(tokenRaw);
        emailVerificationTokenRepository.save(EmailVerificationToken.builder()
            .tokenHash(tokenHash)
            .expiresAt(Instant.now(clock).minus(1, ChronoUnit.MINUTES))
            .user(savedUser)
            .build());

        mockMvc.perform(MockMvcRequestBuilders.post("/api/v1/register/verify-email")
            .contentType(MediaType.APPLICATION_JSON_VALUE)
            .content("""
                {"token": "raw-email-verification-token"}
                """))
            .andExpect(MockMvcResultMatchers.status().isBadRequest())
            .andExpect(MockMvcResultMatchers.jsonPath("$.fieldErrors.length()").value(1))
            .andExpect(MockMvcResultMatchers.jsonPath("$.fieldErrors[0].field").value("token"))
            .andExpect(MockMvcResultMatchers.jsonPath("$.fieldErrors[0].code").value("EXPIRED"));

        User user = userRepository.findByEmail("new@email.com").orElseThrow();
        assertThat(user.isEmailVerified()).isFalse();
        assertThat(emailVerificationTokenRepository.count()).isOne();
    }

    @Test
    void verifyEmail_changesNothing_whenDeletingTokensFails() throws Exception {
        doThrow(new RuntimeException()).when(emailVerificationTokenRepository).deleteAllByUserId(anyLong());
        User savedUser = userRepository.save(User.builder()
            .email("new@email.com")
            .passwordHash(passwordEncoder.encode("raw-password"))
            .build());
        String tokenRaw = "raw-email-verification-token";
        String tokenHash = EmailVerificationTokenUtil.hash(tokenRaw);
        emailVerificationTokenRepository.save(EmailVerificationToken.builder()
            .tokenHash(tokenHash)
            .expiresAt(Instant.now(clock).plus(15, ChronoUnit.MINUTES))
            .user(savedUser)
            .build());

        mockMvc.perform(MockMvcRequestBuilders.post("/api/v1/register/verify-email")
            .contentType(MediaType.APPLICATION_JSON_VALUE)
            .content("""
                {"token": "raw-email-verification-token"}
                """))
            .andExpect(MockMvcResultMatchers.status().isInternalServerError());

        User user = userRepository.findByEmail("new@email.com").orElseThrow();
        assertThat(user.isEmailVerified()).isFalse();
        assertThat(emailVerificationTokenRepository.count()).isOne();
    }
}
