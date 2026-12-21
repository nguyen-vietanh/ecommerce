package io.github.nguyen_vietanh.ecommerce_api.event;

import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import io.github.nguyen_vietanh.ecommerce_api.service.EmailService;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.experimental.NonFinal;

@Component
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class RegistrationEventListener {

    @NonFinal
    @Value("${frontend-base-url}")
    String frontendBaseUrl;

    EmailService emailService;
    
    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void handleUserRegistrationEvent(UserRegistrationEvent userRegistrationEvent) {
        String to = userRegistrationEvent.email();
        String templateId = "email-verification-1"; // get this id on Resend dashboard
        Map<String, Object> data = Map.of(
            "USER_EMAIL", to,
            "EXPIRES_IN_MINUTES", 15,
            "EMAIL_VERIFICATION_URL", frontendBaseUrl + "/verify-email?token=" + userRegistrationEvent.emailVerificationToken()
        );
        emailService.send(to, templateId, data);
    }
}
