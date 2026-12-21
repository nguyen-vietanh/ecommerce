package io.github.nguyen_vietanh.ecommerce_api.service;

import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.resend.Resend;
import com.resend.core.exception.ResendException;
import com.resend.services.emails.model.CreateEmailOptions;
import com.resend.services.emails.model.Template;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.experimental.NonFinal;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class EmailService {

    Resend resend;

    @NonFinal
    @Value("${resend.from}")
    String from;

    public void send(String to, String templateId, Map<String, Object> data) {
        Template.Builder templateBuilder = Template.builder()
            .id(templateId);
        data.forEach((key, value) -> {
            templateBuilder.addVariable(key, value);
        });

        CreateEmailOptions createEmailOptions = CreateEmailOptions.builder()
            .from(from)
            .to(to)
            .template(templateBuilder.build())
            .build();

        try {
            resend.emails().send(createEmailOptions);
        } catch (ResendException resendException) {
            log.error("Failed to send verification email to {}", to, resendException);
        }
    }
}
