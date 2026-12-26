package io.github.nguyen_vietanh.ecommerce_api.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import org.springframework.test.web.servlet.result.MockMvcResultMatchers;

import io.github.nguyen_vietanh.ecommerce_api.config.SecurityFilterChainConfig;
import io.github.nguyen_vietanh.ecommerce_api.dto.TokenDto;
import io.github.nguyen_vietanh.ecommerce_api.dto.UserDto;
import io.github.nguyen_vietanh.ecommerce_api.service.AuthService;

@WebMvcTest(AuthController.class)
@Import(SecurityFilterChainConfig.class)
public class AuthControllerTests {

    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    AuthService authService;

    @Test
    void login_setsTokenCookies_whenRequestIsValid() throws Exception {
        when(authService.login(any(UserDto.class)))
            .thenReturn(new TokenDto("access-token-value", "refresh-token-value"));
        mockMvc.perform(MockMvcRequestBuilders.post("/api/v1/auth/login")
            .contentType(MediaType.APPLICATION_JSON_VALUE)
            .content("""
                {"email": "new@email.com", "password": "Abcdefgh12!"}
                """))
            .andExpect(MockMvcResultMatchers.status().isOk())
            .andExpect(MockMvcResultMatchers.cookie().value("access_token", "access-token-value"))
            .andExpect(MockMvcResultMatchers.cookie().httpOnly("access_token", true))
            .andExpect(MockMvcResultMatchers.cookie().secure("access_token", true))
            .andExpect(MockMvcResultMatchers.cookie().sameSite("access_token", "Strict"))
            .andExpect(MockMvcResultMatchers.cookie().path("access_token", "/"))
            .andExpect(MockMvcResultMatchers.cookie().maxAge("access_token", 15 * 60))
            .andExpect(MockMvcResultMatchers.cookie().value("refresh_token", "refresh-token-value"))
            .andExpect(MockMvcResultMatchers.cookie().httpOnly("refresh_token", true))
            .andExpect(MockMvcResultMatchers.cookie().secure("refresh_token", true))
            .andExpect(MockMvcResultMatchers.cookie().sameSite("refresh_token", "Strict"))
            .andExpect(MockMvcResultMatchers.cookie().path("refresh_token", "/"))
            .andExpect(MockMvcResultMatchers.cookie().maxAge("refresh_token", 7 * 24 * 60 * 60));
    }

    @Test
    void login_returnsNotNullError_whenPasswordIsNull() throws Exception {
        mockMvc.perform(MockMvcRequestBuilders.post("/api/v1/auth/login")
            .contentType(MediaType.APPLICATION_JSON_VALUE)
            .content("""
                {"email": "new@email.com", "password": null}
                """))
            .andExpect(MockMvcResultMatchers.status().isBadRequest())
            .andExpect(MockMvcResultMatchers.jsonPath("$.fieldErrors.length()").value(1))
            .andExpect(MockMvcResultMatchers.jsonPath("$.fieldErrors[0].field").value("password"))
            .andExpect(MockMvcResultMatchers.jsonPath("$.fieldErrors[0].code").value("NOT_NULL"))
            .andExpect(MockMvcResultMatchers.cookie().doesNotExist("access_token"))
            .andExpect(MockMvcResultMatchers.cookie().doesNotExist("refresh_token"));

        verify(authService, never()).login(any(UserDto.class));
    }

    @ParameterizedTest
    @ValueSource(strings = { "i2hLg&.", "d9]qXQY;rv{;$[0O1" })
    void login_returnsInvalidLengthError_whenPasswordLengthIsOutOfRange(String password) throws Exception {
        mockMvc.perform(MockMvcRequestBuilders.post("/api/v1/auth/login")
            .contentType(MediaType.APPLICATION_JSON_VALUE)
            .content("""
                {"email": "new@email.com", "password": "%s"}
                """.formatted(password)))
            .andExpect(MockMvcResultMatchers.status().isBadRequest())
            .andExpect(MockMvcResultMatchers.jsonPath("$.fieldErrors.length()").value(1))
            .andExpect(MockMvcResultMatchers.jsonPath("$.fieldErrors[0].field").value("password"))
            .andExpect(MockMvcResultMatchers.jsonPath("$.fieldErrors[0].code").value("INVALID_LENGTH"))
            .andExpect(MockMvcResultMatchers.cookie().doesNotExist("access_token"))
            .andExpect(MockMvcResultMatchers.cookie().doesNotExist("refresh_token"));

        verify(authService, never()).login(any(UserDto.class));
    }

    @ParameterizedTest
    @ValueSource(strings = { "ABCDEFGH12!", "abcdefgh12!", "Abcdefghij!", "Abcdefgh123" })
    void login_returnsInvalidFormatError_whenPasswordLacksRequiredCharacter(String password) throws Exception {
        mockMvc.perform(MockMvcRequestBuilders.post("/api/v1/auth/login")
            .contentType(MediaType.APPLICATION_JSON_VALUE)
            .content("""
                {"email": "new@email.com", "password": "%s"}
                """.formatted(password)))
            .andExpect(MockMvcResultMatchers.status().isBadRequest())
            .andExpect(MockMvcResultMatchers.jsonPath("$.fieldErrors.length()").value(1))
            .andExpect(MockMvcResultMatchers.jsonPath("$.fieldErrors[0].field").value("password"))
            .andExpect(MockMvcResultMatchers.jsonPath("$.fieldErrors[0].code").value("INVALID_FORMAT"))
            .andExpect(MockMvcResultMatchers.cookie().doesNotExist("access_token"))
            .andExpect(MockMvcResultMatchers.cookie().doesNotExist("refresh_token"));

        verify(authService, never()).login(any(UserDto.class));
    }

    @Test
    void login_returnsNotBlankError_whenEmailIsNull() throws Exception {
        mockMvc.perform(MockMvcRequestBuilders.post("/api/v1/auth/login")
            .contentType(MediaType.APPLICATION_JSON_VALUE)
            .content("""
                {"email": null, "password": "Abcdefgh12!"}
                """))
            .andExpect(MockMvcResultMatchers.status().isBadRequest())
            .andExpect(MockMvcResultMatchers.jsonPath("$.fieldErrors.length()").value(1))
            .andExpect(MockMvcResultMatchers.jsonPath("$.fieldErrors[0].field").value("email"))
            .andExpect(MockMvcResultMatchers.jsonPath("$.fieldErrors[0].code").value("NOT_BLANK"))
            .andExpect(MockMvcResultMatchers.cookie().doesNotExist("access_token"))
            .andExpect(MockMvcResultMatchers.cookie().doesNotExist("refresh_token"));

        verify(authService, never()).login(any(UserDto.class));
    }

    @ParameterizedTest
    @ValueSource(strings = { "", " " })
    void login_returnsNotBlankError_whenEmailIsBlank(String email) throws Exception {
        mockMvc.perform(MockMvcRequestBuilders.post("/api/v1/auth/login")
            .contentType(MediaType.APPLICATION_JSON_VALUE)
            .content("""
                {"email": "%s", "password": "Abcdefgh12!"}
                """.formatted(email)))
            .andExpect(MockMvcResultMatchers.status().isBadRequest())
            .andExpect(MockMvcResultMatchers.jsonPath("$.fieldErrors.length()").value(1))
            .andExpect(MockMvcResultMatchers.jsonPath("$.fieldErrors[0].field").value("email"))
            .andExpect(MockMvcResultMatchers.jsonPath("$.fieldErrors[0].code").value("NOT_BLANK"))
            .andExpect(MockMvcResultMatchers.cookie().doesNotExist("access_token"))
            .andExpect(MockMvcResultMatchers.cookie().doesNotExist("refresh_token"));

        verify(authService, never()).login(any(UserDto.class));
    }

    @ParameterizedTest
    @ValueSource(strings = { "not-an-email", "@email.com", "new@" })
    void login_returnsInvalidFormatError_whenEmailIsMalformed(String email) throws Exception {
        mockMvc.perform(MockMvcRequestBuilders.post("/api/v1/auth/login")
            .contentType(MediaType.APPLICATION_JSON_VALUE)
            .content("""
                {"email": "%s", "password": "Abcdefgh12!"}
                """.formatted(email)))
            .andExpect(MockMvcResultMatchers.status().isBadRequest())
            .andExpect(MockMvcResultMatchers.jsonPath("$.fieldErrors.length()").value(1))
            .andExpect(MockMvcResultMatchers.jsonPath("$.fieldErrors[0].field").value("email"))
            .andExpect(MockMvcResultMatchers.jsonPath("$.fieldErrors[0].code").value("INVALID_FORMAT"))
            .andExpect(MockMvcResultMatchers.cookie().doesNotExist("access_token"))
            .andExpect(MockMvcResultMatchers.cookie().doesNotExist("refresh_token"));

        verify(authService, never()).login(any(UserDto.class));
    }

    @Test
    void login_returnsUnauthorizedWithouBody_whenAuthServiceThrowsBadCredentialsException() throws Exception {
        doThrow(new BadCredentialsException("Bad credentials")).when(authService).login(any(UserDto.class));
        mockMvc.perform(MockMvcRequestBuilders.post("/api/v1/auth/login")
            .contentType(MediaType.APPLICATION_JSON_VALUE)
            .content("""
                {"email": "new@email.com", "password": "Abcdefgh12!"}
                """))
            .andExpect(MockMvcResultMatchers.status().isUnauthorized())
            .andExpect(MockMvcResultMatchers.content().string(""))
            .andExpect(MockMvcResultMatchers.cookie().doesNotExist("access_token"))
            .andExpect(MockMvcResultMatchers.cookie().doesNotExist("refresh_token"));
    }

    @Test
    void login_returnsUnauthorizedWithouBody_whenAuthServiceThrowsDisabledException() throws Exception {
        doThrow(new DisabledException("User is disabled")).when(authService).login(any(UserDto.class));
        mockMvc.perform(MockMvcRequestBuilders.post("/api/v1/auth/login")
            .contentType(MediaType.APPLICATION_JSON_VALUE)
            .content("""
                {"email": "new@email.com", "password": "Abcdefgh12!"}
                """))
            .andExpect(MockMvcResultMatchers.status().isUnauthorized())
            .andExpect(MockMvcResultMatchers.content().string(""))
            .andExpect(MockMvcResultMatchers.cookie().doesNotExist("access_token"))
            .andExpect(MockMvcResultMatchers.cookie().doesNotExist("refresh_token"));
    }

    @Test
    void login_returnsInternalServerErrorWithoutBody_whenServiceThrowsUnexpectedException() throws Exception {
        doThrow(new RuntimeException())
            .when(authService).login(any(UserDto.class));
        mockMvc.perform(MockMvcRequestBuilders.post("/api/v1/auth/login")
            .contentType(MediaType.APPLICATION_JSON_VALUE)
            .content("""
                {"email": "new@email.com", "password": "Abcdefgh12!"}
                """))
            .andExpect(MockMvcResultMatchers.status().isInternalServerError())
            .andExpect(MockMvcResultMatchers.content().string(""))
            .andExpect(MockMvcResultMatchers.cookie().doesNotExist("access_token"))
            .andExpect(MockMvcResultMatchers.cookie().doesNotExist("refresh_token"));
    }
}
