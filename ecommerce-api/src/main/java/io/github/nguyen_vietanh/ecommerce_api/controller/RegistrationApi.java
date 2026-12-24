package io.github.nguyen_vietanh.ecommerce_api.controller;

import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;

import io.github.nguyen_vietanh.ecommerce_api.dto.EmailVerificationDto;
import io.github.nguyen_vietanh.ecommerce_api.dto.ErrorResponse;
import io.github.nguyen_vietanh.ecommerce_api.dto.UserDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.parameters.RequestBody;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;

@Tag(name = "Registration")
public interface RegistrationApi {

    @Operation(
        summary = "Register a new user",
        description = """
            Creates an account and sends a verification email. The link in the email expires after 15 minutes.

            The email address is trimmed and lowercased before validation.""",
        requestBody = @RequestBody(content = @Content(examples = @ExampleObject("""
            {"email": "new@email.com", "password": "Abcdefgh12!"}"""))))
    @ApiResponse(responseCode = "201", description = "User registered")
    @ApiResponse(responseCode = "400", description = "Invalid field, email already registered, or malformed JSON", content = {
        @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ErrorResponse.class)),
        @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = ProblemDetail.class))
    })
    void register(UserDto userDto);

    void verifyEmaill(EmailVerificationDto emailVerificationDto);
}
