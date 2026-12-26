package io.github.nguyen_vietanh.ecommerce_api.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import org.springframework.test.web.servlet.result.MockMvcResultMatchers;

import io.github.nguyen_vietanh.ecommerce_api.config.SecurityConfig;
import io.github.nguyen_vietanh.ecommerce_api.dto.EmailVerificationDto;
import io.github.nguyen_vietanh.ecommerce_api.dto.UserDto;
import io.github.nguyen_vietanh.ecommerce_api.exception.AppException;
import io.github.nguyen_vietanh.ecommerce_api.exception.ErrorCode;
import io.github.nguyen_vietanh.ecommerce_api.service.RegistrationService;

@WebMvcTest(RegistrationController.class) // start up IoC container
@Import(SecurityConfig.class)
public class RegistrationControllerTests {

    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    UserDetailsService userDetailsService;

    @MockitoBean
    RegistrationService registrationService;

    @Test
    void register_passesNormalizedEmailToService_whenEmailHasSpacesAndUppercase() throws Exception {
        UserDto userDto = new UserDto("new@email.com", "Abcdefgh12!");
        mockMvc.perform(MockMvcRequestBuilders.post("/api/v1/register")
            .contentType(MediaType.APPLICATION_JSON_VALUE)
            .content("""
                {"email": " New@Email.com ", "password": "Abcdefgh12!"}
                """))
            .andExpect(MockMvcResultMatchers.status().isCreated());

        verify(registrationService).register(userDto);
    }

    @ParameterizedTest
    @ValueSource(strings = { "=S-%lsP9", "yP.].#0#X7SFO,!r" })
    void register_returnsCreated_whenPasswordLengthIsAtBoundary(String password) throws Exception {
        mockMvc.perform(MockMvcRequestBuilders.post("/api/v1/register")
            .contentType(MediaType.APPLICATION_JSON_VALUE)
            .content("""
                {"email": "new@email.com", "password": "%s"}
                """.formatted(password)))
            .andExpect(MockMvcResultMatchers.status().isCreated());
    }

    @Test
    void register_returnsNotNullError_whenPasswordIsNull() throws Exception {
        mockMvc.perform(MockMvcRequestBuilders.post("/api/v1/register")
            .contentType(MediaType.APPLICATION_JSON_VALUE)
            .content("""
                {"email": "new@email.com", "password": null}
                """))
            .andExpect(MockMvcResultMatchers.status().isBadRequest())
            .andExpect(MockMvcResultMatchers.jsonPath("$.fieldErrors.length()").value(1))
            .andExpect(MockMvcResultMatchers.jsonPath("$.fieldErrors[0].field").value("password"))
            .andExpect(MockMvcResultMatchers.jsonPath("$.fieldErrors[0].code").value("NOT_NULL"));

        verify(registrationService, never()).register(any(UserDto.class));
    }

    @ParameterizedTest
    @ValueSource(strings = { "i2hLg&.", "d9]qXQY;rv{;$[0O1" })
    void register_returnsInvalidLengthError_whenPasswordLengthIsOutOfRange(String password) throws Exception {
        mockMvc.perform(MockMvcRequestBuilders.post("/api/v1/register")
            .contentType(MediaType.APPLICATION_JSON_VALUE)
            .content("""
                {"email": "new@email.com", "password": "%s"}
                """.formatted(password)))
            .andExpect(MockMvcResultMatchers.status().isBadRequest())
            .andExpect(MockMvcResultMatchers.jsonPath("$.fieldErrors.length()").value(1))
            .andExpect(MockMvcResultMatchers.jsonPath("$.fieldErrors[0].field").value("password"))
            .andExpect(MockMvcResultMatchers.jsonPath("$.fieldErrors[0].code").value("INVALID_LENGTH"));

        verify(registrationService, never()).register(any(UserDto.class));
    }

    @ParameterizedTest
    @ValueSource(strings = { "ABCDEFGH12!", "abcdefgh12!", "Abcdefghij!", "Abcdefgh123" })
    void register_returnsInvalidFormatError_whenPasswordLacksRequiredCharacter(String password) throws Exception {
        mockMvc.perform(MockMvcRequestBuilders.post("/api/v1/register")
            .contentType(MediaType.APPLICATION_JSON_VALUE)
            .content("""
                {"email": "new@email.com", "password": "%s"}
                """.formatted(password)))
            .andExpect(MockMvcResultMatchers.status().isBadRequest())
            .andExpect(MockMvcResultMatchers.jsonPath("$.fieldErrors.length()").value(1))
            .andExpect(MockMvcResultMatchers.jsonPath("$.fieldErrors[0].field").value("password"))
            .andExpect(MockMvcResultMatchers.jsonPath("$.fieldErrors[0].code").value("INVALID_FORMAT"));

        verify(registrationService, never()).register(any(UserDto.class));
    }

    @Test
    void register_returnsNotBlankError_whenEmailIsNull() throws Exception {
        mockMvc.perform(MockMvcRequestBuilders.post("/api/v1/register")
            .contentType(MediaType.APPLICATION_JSON_VALUE)
            .content("""
                {"email": null, "password": "Abcdefgh12!"}
                """))
            .andExpect(MockMvcResultMatchers.status().isBadRequest())
            .andExpect(MockMvcResultMatchers.jsonPath("$.fieldErrors.length()").value(1))
            .andExpect(MockMvcResultMatchers.jsonPath("$.fieldErrors[0].field").value("email"))
            .andExpect(MockMvcResultMatchers.jsonPath("$.fieldErrors[0].code").value("NOT_BLANK"));

        verify(registrationService, never()).register(any(UserDto.class));
    }

    @ParameterizedTest
    @ValueSource(strings = { "", " " })
    void register_returnsNotBlankError_whenEmailIsBlank(String email) throws Exception {
        mockMvc.perform(MockMvcRequestBuilders.post("/api/v1/register")
            .contentType(MediaType.APPLICATION_JSON_VALUE)
            .content("""
                {"email": "%s", "password": "Abcdefgh12!"}
                """.formatted(email)))
            .andExpect(MockMvcResultMatchers.status().isBadRequest())
            .andExpect(MockMvcResultMatchers.jsonPath("$.fieldErrors.length()").value(1))
            .andExpect(MockMvcResultMatchers.jsonPath("$.fieldErrors[0].field").value("email"))
            .andExpect(MockMvcResultMatchers.jsonPath("$.fieldErrors[0].code").value("NOT_BLANK"));

        verify(registrationService, never()).register(any(UserDto.class));
    }

    @ParameterizedTest
    @ValueSource(strings = { "not-an-email", "@email.com", "new@" })
    void register_returnsInvalidFormatError_whenEmailIsMalformed(String email) throws Exception {
        mockMvc.perform(MockMvcRequestBuilders.post("/api/v1/register")
            .contentType(MediaType.APPLICATION_JSON_VALUE)
            .content("""
                {"email": "%s", "password": "Abcdefgh12!"}
                """.formatted(email)))
            .andExpect(MockMvcResultMatchers.status().isBadRequest())
            .andExpect(MockMvcResultMatchers.jsonPath("$.fieldErrors.length()").value(1))
            .andExpect(MockMvcResultMatchers.jsonPath("$.fieldErrors[0].field").value("email"))
            .andExpect(MockMvcResultMatchers.jsonPath("$.fieldErrors[0].code").value("INVALID_FORMAT"));

        verify(registrationService, never()).register(any(UserDto.class));
    }

    @Test
    void register_returnsErrorResponse_whenServiceThrowsAppException() throws Exception {
        doThrow(AppException.field("email", ErrorCode.ALREADY_EXISTS, "email already exists"))
            .when(registrationService).register(any(UserDto.class));
        mockMvc.perform(MockMvcRequestBuilders.post("/api/v1/register")
            .contentType(MediaType.APPLICATION_JSON_VALUE)
            .content("""
                {"email": "new@email.com", "password": "Abcdefgh12!"}
                """))
            .andExpect(MockMvcResultMatchers.status().isBadRequest())
            .andExpect(MockMvcResultMatchers.jsonPath("$.fieldErrors.length()").value(1))
            .andExpect(MockMvcResultMatchers.jsonPath("$.fieldErrors[0].field").value("email"))
            .andExpect(MockMvcResultMatchers.jsonPath("$.fieldErrors[0].code").value("ALREADY_EXISTS"));
    }

    @Test
    void register_returnsInternalServerErrorWithoutBody_whenServiceThrowsUnexpectedException() throws Exception {
        doThrow(new RuntimeException())
            .when(registrationService).register(any(UserDto.class));
        mockMvc.perform(MockMvcRequestBuilders.post("/api/v1/register")
            .contentType(MediaType.APPLICATION_JSON_VALUE)
            .content("""
                {"email": "new@email.com", "password": "Abcdefgh12!"}
                """))
            .andExpect(MockMvcResultMatchers.status().isInternalServerError())
            .andExpect(MockMvcResultMatchers.content().string(""));
    }

    @Test
    void verifyEmail_passesTokenToService_whenTokenIsNotBlank() throws Exception {
        mockMvc.perform(MockMvcRequestBuilders.post("/api/v1/register/verify-email")
            .contentType(MediaType.APPLICATION_JSON_VALUE)
            .content("""
                {"token": "raw-email-verification-token"}
                """))
            .andExpect(MockMvcResultMatchers.status().isOk());

        verify(registrationService, times(1)).verifyEmail(new EmailVerificationDto("raw-email-verification-token"));
    }

    @ParameterizedTest
    @ValueSource(strings = { "", " " })
    void verifyEmail_returnsNotBlankError_whenTokenIsBlank(String token) throws Exception {
        mockMvc.perform(MockMvcRequestBuilders.post("/api/v1/register/verify-email")
            .contentType(MediaType.APPLICATION_JSON_VALUE)
            .content("""
                {"token": "%s"}
                """.formatted(token)))
            .andExpect(MockMvcResultMatchers.status().isBadRequest())
            .andExpect(MockMvcResultMatchers.jsonPath("$.fieldErrors.length()").value(1))
            .andExpect(MockMvcResultMatchers.jsonPath("$.fieldErrors[0].field").value("token"))
            .andExpect(MockMvcResultMatchers.jsonPath("$.fieldErrors[0].code").value("NOT_BLANK"));

        verify(registrationService, times(0)).verifyEmail(any());
    }

    @Test
    void verifyEmail_returnsNotBlankError_whenTokenIsNull() throws Exception {
        mockMvc.perform(MockMvcRequestBuilders.post("/api/v1/register/verify-email")
            .contentType(MediaType.APPLICATION_JSON_VALUE)
            .content("""
                {"token": null}
                """))
            .andExpect(MockMvcResultMatchers.status().isBadRequest())
            .andExpect(MockMvcResultMatchers.jsonPath("$.fieldErrors.length()").value(1))
            .andExpect(MockMvcResultMatchers.jsonPath("$.fieldErrors[0].field").value("token"))
            .andExpect(MockMvcResultMatchers.jsonPath("$.fieldErrors[0].code").value("NOT_BLANK"));

        verify(registrationService, times(0)).verifyEmail(any());
    }

    @Test
    void verifyEmail_returnsNotFoundError_whenTokenDoesNotExist() throws Exception {
        doThrow(AppException.field("token", ErrorCode.NOT_FOUND, "email verification token not found"))
            .when(registrationService).verifyEmail(any(EmailVerificationDto.class));

        mockMvc.perform(MockMvcRequestBuilders.post("/api/v1/register/verify-email")
            .contentType(MediaType.APPLICATION_JSON_VALUE)
            .content("""
                {"token": "raw-email-verification-token"}
                """))
            .andExpect(MockMvcResultMatchers.status().isBadRequest())
            .andExpect(MockMvcResultMatchers.jsonPath("$.fieldErrors.length()").value(1))
            .andExpect(MockMvcResultMatchers.jsonPath("$.fieldErrors[0].field").value("token"))
            .andExpect(MockMvcResultMatchers.jsonPath("$.fieldErrors[0].code").value("NOT_FOUND"));
    }

    @Test
    void verifyEmail_returnsExpiredError_whenTokenIsExpired() throws Exception {
        doThrow(AppException.field("token", ErrorCode.EXPIRED, "email verification token expired"))
            .when(registrationService).verifyEmail(any(EmailVerificationDto.class));

        mockMvc.perform(MockMvcRequestBuilders.post("/api/v1/register/verify-email")
            .contentType(MediaType.APPLICATION_JSON_VALUE)
            .content("""
                {"token": "raw-email-verification-token"}
                """))
            .andExpect(MockMvcResultMatchers.status().isBadRequest())
            .andExpect(MockMvcResultMatchers.jsonPath("$.fieldErrors.length()").value(1))
            .andExpect(MockMvcResultMatchers.jsonPath("$.fieldErrors[0].field").value("token"))
            .andExpect(MockMvcResultMatchers.jsonPath("$.fieldErrors[0].code").value("EXPIRED"));
    }
}
