package io.github.nguyen_vietanh.ecommerce_api.event;

import static org.mockito.Mockito.verify;

import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import io.github.nguyen_vietanh.ecommerce_api.service.EmailService;

@ExtendWith(MockitoExtension.class)
public class RegistrationEventListenerTests {
    
    @Mock
    EmailService emailService;

    @InjectMocks
    RegistrationEventListener registrationEventListener;

    @Test
    void handleUserRegistrationEvent_sendsVerificationEmail_toRegisteredUser() {
        ReflectionTestUtils.setField(registrationEventListener, "frontendBaseUrl", "https://test.com");
        UserRegistrationEvent userRegistrationEvent = new UserRegistrationEvent("user@email.com", "raw-email-verification-token");
        Map<String, Object> emailTemplateVariables = Map.of(
            "USER_EMAIL", userRegistrationEvent.email(),
            "EXPIRES_IN_MINUTES", 15,
            "EMAIL_VERIFICATION_URL", "https://test.com/verify-email?token=raw-email-verification-token"
        );

        registrationEventListener.handleUserRegistrationEvent(userRegistrationEvent);

        verify(emailService).send(userRegistrationEvent.email(), "email-verification-1", emailTemplateVariables);
    }
}
