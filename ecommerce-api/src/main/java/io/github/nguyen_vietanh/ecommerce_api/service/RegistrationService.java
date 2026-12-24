package io.github.nguyen_vietanh.ecommerce_api.service;

import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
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
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class RegistrationService {

    Clock clock;
    TransactionTemplate transactionTemplate;
    UserRepository userRepository;
    EmailVerificationTokenRepository emailVerificationTokenRepository;
    PasswordEncoder passwordEncoder;
    ApplicationEventPublisher applicationEventPublisher;

    public void register(UserDto userDto) {
        String passwordHash = passwordEncoder.encode(userDto.password());

        if (userRepository.existsByEmail(userDto.email())) {
            throw AppException.field("email", ErrorCode.ALREADY_EXISTS, "email already exists");
        }

        transactionTemplate.executeWithoutResult(status -> {
            User user = userRepository.save(User.builder()
                .email(userDto.email())
                .passwordHash(passwordHash)
                .build());

            String rawEmailVerificationToken = EmailVerificationTokenUtil.generateRawToken();
            emailVerificationTokenRepository.save(EmailVerificationToken.builder()
                .tokenHash(EmailVerificationTokenUtil.hash(rawEmailVerificationToken))
                .expiresAt(Instant.now(clock).plus(15, ChronoUnit.MINUTES))
                .user(user)
                .build());

            applicationEventPublisher.publishEvent(new UserRegistrationEvent(user.getEmail(), rawEmailVerificationToken));
        });
    }

    public void verifyEmail(EmailVerificationDto emailVerificationDto) {
        String tokenHash = EmailVerificationTokenUtil.hash(emailVerificationDto.token());
        EmailVerificationToken emailVerificationToken = emailVerificationTokenRepository.findByTokenHash(tokenHash)
            .orElseThrow(() -> AppException.field("token", ErrorCode.NOT_FOUND, "email verification token not found"));
        if (emailVerificationToken.getExpiresAt().isBefore(Instant.now(clock))) {
            throw AppException.field("token", ErrorCode.EXPIRED, "email verification token expired");
        }

        transactionTemplate.executeWithoutResult(transactionStatus -> {
            User user = emailVerificationToken.getUser();
            user.setEmailVerified(true);
            userRepository.save(user);
            emailVerificationTokenRepository.deleteAllByUserId(user.getId());
        });
    }
}
