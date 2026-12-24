package io.github.nguyen_vietanh.ecommerce_api.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.function.Consumer;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.TransactionTemplate;

import io.github.nguyen_vietanh.ecommerce_api.dto.EmailVerificationDto;
import io.github.nguyen_vietanh.ecommerce_api.dto.UserDto;
import io.github.nguyen_vietanh.ecommerce_api.entity.EmailVerificationToken;
import io.github.nguyen_vietanh.ecommerce_api.entity.User;
import io.github.nguyen_vietanh.ecommerce_api.event.UserRegistrationEvent;
import io.github.nguyen_vietanh.ecommerce_api.exception.AppException;
import io.github.nguyen_vietanh.ecommerce_api.exception.ErrorCode;
import io.github.nguyen_vietanh.ecommerce_api.repository.EmailVerificationTokenRepository;
import io.github.nguyen_vietanh.ecommerce_api.repository.UserRepository;
import io.github.nguyen_vietanh.ecommerce_api.util.EmailVerificationTokenUtil;

@ExtendWith(MockitoExtension.class)
public class RegistrationServiceTests {

    static final Clock CLOCK = Clock.fixed(Instant.parse("2026-01-01T00:00:00Z"), ZoneOffset.UTC);

    @Mock
    TransactionTemplate transactionTemplate;

    @Mock
    UserRepository userRepository;

    @Mock
    EmailVerificationTokenRepository emailVerificationTokenRepository;

    @Mock
    PasswordEncoder passwordEncoder;

    @Mock
    ApplicationEventPublisher applicationEventPublisher;

    RegistrationService registrationService;

    @BeforeEach
    void createRegistrationService() {
        registrationService = new RegistrationService(
            CLOCK,
            transactionTemplate,
            userRepository,
            emailVerificationTokenRepository,
            passwordEncoder,
            applicationEventPublisher);
    }

    @Test
    void register_throwsAppException_whenEmailAlreadyExists() {
        UserDto userDto = new UserDto("already-exists@email.com", "raw-password");
        when(userRepository.existsByEmail(userDto.email())).thenReturn(true);

        AppException appException = catchThrowableOfType(AppException.class, () -> registrationService.register(userDto));
        assertThat(appException).isNotNull();
        assertThat(appException.getErrorResponse().fieldErrors())
            .singleElement()
            .extracting(element -> element.field(), element -> element.code())
            .containsExactly("email", ErrorCode.ALREADY_EXISTS);
        // assertThat(appException.getErrorResponse().fieldErrors())
        // .singleElement()
        // .satisfies(element -> {
        // assertThat(element.field()).isEqualTo("email");
        // assertThat(element.code()).isEqualTo(ErrorCode.ALREADY_EXISTS);
        // });
        assertThat(appException.getErrorResponse().globalErrors()).isEmpty();
        verify(userRepository, never()).save(any(User.class));
        verify(emailVerificationTokenRepository, never()).save(any(EmailVerificationToken.class));
        verify(applicationEventPublisher, never()).publishEvent(any(UserRegistrationEvent.class));
    }

    @Test
    void register_savesUserWithHashedPassword_whenEmailIsNew() {
        UserDto userDto = new UserDto("new@email.com", "raw-password");
        when(userRepository.existsByEmail(userDto.email())).thenReturn(false);
        when(passwordEncoder.encode(userDto.password())).thenReturn("hashed-password");
        ArgumentCaptor<User> userArgumentCaptor = ArgumentCaptor.forClass(User.class);
        doAnswer(invocation -> {
            Consumer<TransactionStatus> consumer = invocation.getArgument(0);
            consumer.accept(mock(TransactionStatus.class));
            return null;
        }).when(transactionTemplate).executeWithoutResult(any());
        when(userRepository.save(any(User.class)))
            .thenAnswer(invocation -> {
                User user = invocation.getArgument(0);
                return user;
            });

        registrationService.register(userDto);

        verify(userRepository).save(userArgumentCaptor.capture());
        User capturedUser = userArgumentCaptor.getValue();
        assertThat(capturedUser.getEmail()).isEqualTo(userDto.email());
        assertThat(capturedUser.getPasswordHash()).isEqualTo("hashed-password");
    }

    @Test
    void register_savesTokenExpiringIn15Minutes_whenEmailIsNew() {
        UserDto userDto = new UserDto("new@email.com", "raw-password");
        ArgumentCaptor<EmailVerificationToken> evTokenArgumentCaptor = ArgumentCaptor.forClass(EmailVerificationToken.class);
        doAnswer(invocation -> {
            Consumer<TransactionStatus> consumer = invocation.getArgument(0);
            consumer.accept(mock(TransactionStatus.class));
            return null;
        }).when(transactionTemplate).executeWithoutResult(any());
        when(userRepository.save(any(User.class)))
            .thenAnswer(invocation -> {
                User user = invocation.getArgument(0);
                return user;
            });

        registrationService.register(userDto);

        verify(emailVerificationTokenRepository).save(evTokenArgumentCaptor.capture());
        EmailVerificationToken capturedEvToken = evTokenArgumentCaptor.getValue();
        assertThat(capturedEvToken.getExpiresAt()).isEqualTo(Instant.parse("2026-01-01T00:15:00Z"));
    }

    @Test
    void register_savesTokenLinkedToSavedUser_whenEmailIsNew() {
        UserDto userDto = new UserDto("new@email.com", "raw-password");
        User savedUser = User.builder().email(userDto.email()).build();
        when(userRepository.save(any(User.class))).thenReturn(savedUser);
        ArgumentCaptor<EmailVerificationToken> evTokenArgumentCaptor = ArgumentCaptor.forClass(EmailVerificationToken.class);
        doAnswer(invocation -> {
            Consumer<TransactionStatus> consumer = invocation.getArgument(0);
            consumer.accept(mock(TransactionStatus.class));
            return null;
        }).when(transactionTemplate).executeWithoutResult(any());

        registrationService.register(userDto);

        verify(emailVerificationTokenRepository).save(evTokenArgumentCaptor.capture());
        EmailVerificationToken capturedEvToken = evTokenArgumentCaptor.getValue();
        assertThat(capturedEvToken.getUser()).isSameAs(savedUser);
    }

    @Test
    void register_publishesEventWithTokenMatchingSavedHash_whenEmailIsNew() {
        UserDto userDto = new UserDto("new@email.com", "raw-password");
        ArgumentCaptor<EmailVerificationToken> evTokenArgumentCaptor = ArgumentCaptor.forClass(EmailVerificationToken.class);
        ArgumentCaptor<UserRegistrationEvent> urEventArgumentCaptor = ArgumentCaptor.forClass(UserRegistrationEvent.class);
        doAnswer(invocation -> {
            Consumer<TransactionStatus> consumer = invocation.getArgument(0);
            consumer.accept(mock(TransactionStatus.class));
            return null;
        }).when(transactionTemplate).executeWithoutResult(any());
        when(userRepository.save(any(User.class)))
            .thenAnswer(invocation -> {
                User user = invocation.getArgument(0);
                return user;
            });

        registrationService.register(userDto);

        verify(emailVerificationTokenRepository).save(evTokenArgumentCaptor.capture());
        EmailVerificationToken capturedEvToken = evTokenArgumentCaptor.getValue();
        verify(applicationEventPublisher).publishEvent(urEventArgumentCaptor.capture());
        UserRegistrationEvent capturedUserRegistrationEvent = urEventArgumentCaptor.getValue();
        assertThat(EmailVerificationTokenUtil.hash(capturedUserRegistrationEvent.emailVerificationToken()))
            .isEqualTo(capturedEvToken.getTokenHash());
    }

    @Test
    void register_publishesEventWithUserEmail_whenEmailIsNew() {
        UserDto userDto = new UserDto("new@email.com", "raw-password");
        ArgumentCaptor<User> userArgumentCaptor = ArgumentCaptor.forClass(User.class);
        ArgumentCaptor<UserRegistrationEvent> urEventArgumentCaptor = ArgumentCaptor.forClass(UserRegistrationEvent.class);
        doAnswer(invocation -> {
            Consumer<TransactionStatus> consumer = invocation.getArgument(0);
            consumer.accept(mock(TransactionStatus.class));
            return null;
        }).when(transactionTemplate).executeWithoutResult(any());
        when(userRepository.save(any(User.class)))
            .thenAnswer(invocation -> {
                User user = invocation.getArgument(0);
                return user;
            });

        registrationService.register(userDto);

        verify(userRepository).save(userArgumentCaptor.capture());
        User capturedUser = userArgumentCaptor.getValue();
        verify(applicationEventPublisher).publishEvent(urEventArgumentCaptor.capture());
        UserRegistrationEvent capturedUserRegistrationEvent = urEventArgumentCaptor.getValue();
        assertThat(capturedUserRegistrationEvent.email())
            .isEqualTo(capturedUser.getEmail());
    }

    @Test
    void verifyEmail_throwsNotFoundError_whenEmailVerificationTokenNotFound() {
        EmailVerificationDto emailVerificationDto = new EmailVerificationDto("raw-email-verification-token");
        String tokenHash = EmailVerificationTokenUtil.hash(emailVerificationDto.token());
        when(emailVerificationTokenRepository.findByTokenHash(tokenHash)).thenReturn(Optional.empty());

        AppException appException = catchThrowableOfType(AppException.class, () -> registrationService.verifyEmail(emailVerificationDto));
        assertThat(appException).isNotNull();
        assertThat(appException.getErrorResponse().fieldErrors())
            .singleElement()
            .extracting(element -> element.field(), element -> element.code())
            .containsExactly("token", ErrorCode.NOT_FOUND);

        verify(transactionTemplate, never()).executeWithoutResult(any());
    }

    @Test
    void verifyEmail_throwsExpiredError_whenEmailVerificationTokenExpired() {
        EmailVerificationDto emailVerificationDto = new EmailVerificationDto("raw-email-verification-token");
        String tokenHash = EmailVerificationTokenUtil.hash(emailVerificationDto.token());
        EmailVerificationToken emailVerificationToken = EmailVerificationToken.builder()
            .expiresAt(Instant.now(CLOCK).minusSeconds(1))
            .build();
        when(emailVerificationTokenRepository.findByTokenHash(tokenHash)).thenReturn(Optional.of(emailVerificationToken));

        AppException appException = catchThrowableOfType(AppException.class, () -> registrationService.verifyEmail(emailVerificationDto));
        assertThat(appException).isNotNull();
        assertThat(appException.getErrorResponse().fieldErrors())
            .singleElement()
            .extracting(element -> element.field(), element -> element.code())
            .containsExactly("token", ErrorCode.EXPIRED);

        verify(transactionTemplate, never()).executeWithoutResult(any());
    }

    @Test
    void verifyEmail_verifiesUserAndDeletesTokens_whenEmailVerificationTokenNotExpired() {
        EmailVerificationDto emailVerificationDto = new EmailVerificationDto("raw-email-verification-token");
        String tokenHash = EmailVerificationTokenUtil.hash(emailVerificationDto.token());
        User user = User.builder().email("new@email.com").build();
        ReflectionTestUtils.setField(user, "id", 1L);
        EmailVerificationToken emailVerificationToken = EmailVerificationToken.builder()
            .expiresAt(Instant.now(CLOCK).plusSeconds(1))
            .user(user)
            .build();
        when(emailVerificationTokenRepository.findByTokenHash(tokenHash)).thenReturn(Optional.of(emailVerificationToken));
        doAnswer(invocation -> {
            Consumer<TransactionStatus> consumer = invocation.getArgument(0);
            consumer.accept(mock(TransactionStatus.class));
            return null;
        }).when(transactionTemplate).executeWithoutResult(any());

        registrationService.verifyEmail(emailVerificationDto);

        assertThat(user.isEmailVerified()).isTrue();
        verify(userRepository).save(user);
        verify(emailVerificationTokenRepository).deleteAllByUserId(1L);
    }
}
